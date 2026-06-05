# Smart Release 构建部署策略子设计

## 1. 范围与设计原则

本设计只覆盖长期 Smart Release 的构建、发布包、部署、缓存和目标环境门禁部分。目标是：

- 更快打包：未变化的后端、管理前端、Website、Docker image tar、数据和资源清单不重复构建、导出或上传。
- 部署前发现风险：目标配置、artifact cache、发布包完整性、schema/data/resource 计划和目标 profile 不匹配必须在执行部署前暴露。
- 无 fallback：`smart-release` 不因缓存缺失、目标缺配置、manifest 缺字段或资源缺证明而自动全量重建、跳过校验或改走 legacy 路径。

本设计不改变现有源码，只为后续分阶段实现提供接口和验收基线。

## 2. 当前链路问题与仓库证据

### 2.1 构建与部署决策仍集中在单脚本

证据：

- `script/deploy/publish-int-ruoyi.ps1:1-71` 同时定义 `direct/build-release/deploy-release/mark-tested`、`Component full/backend/frontend/website`、`Environment test/prod/backup`、NAS、服务器、端口、MinIO、DCC、基础镜像等参数。
- `script/deploy/publish-int-ruoyi.ps1:2531-2548` 在 `deploy-release` 中复制 NAS 包、解析 manifest、决定 `code-only/with-data`、应用 runtime env。
- `doc/tasks/20260605-smart-release-platform-architecture/system-design.md:5-18` 已明确 Smart Release Platform 应由 `release-intake`、`manifest-builder`、`artifact-cache`、`package-builder`、`deploy-precheck`、`manifest-executor`、`post-verify` 等组件组成，而不是单个 PowerShell 脚本。

问题：

- 构建内容、目标绑定、部署动作、数据同步和验证动作耦合在脚本中，后续很难证明“为什么这次重建/复用某个产物”。
- 现有 `release-manifest.json` 只记录包内文件 hash 和少量发布字段，缺少 `build-decisions`、`artifactCacheUri`、依赖闭包 hash、目标要求、precheck 结果绑定。

### 2.2 现有构建默认重建，无法支撑更快打包

证据：

- 后端构建：`script/deploy/publish-int-ruoyi.ps1:2691-2700` 固定执行 `mvn -f pom.xml -pl yudao-server -am -DskipTests clean package`。
- 前端构建：`script/deploy/publish-int-ruoyi.ps1:2703-2724` 设置 Vite 环境后构建，并删除 `node_modules\.vite`。
- Website 构建：`script/deploy/publish-int-ruoyi.ps1:2733-2751` 固定运行 `npm run build -- --outDir <release>\website\dist --emptyOutDir`。
- Docker image：`script/deploy/publish-int-ruoyi.ps1:2754-2774` 后端和前端 `docker build` 都使用 `--no-cache`。
- Docker tar：`script/deploy/publish-int-ruoyi.ps1:2786-2793` 每次把选中镜像重新 `docker save` 到单个 `intruoyi-images_<tag>.tar`。
- 既有最终方案：`doc/tasks/20260605-smart-release-package-design/final-design.md:54-78` 要求未变化组件不重建，并从 immutable artifact cache 复用。

问题：

- `clean package` 和 Docker `--no-cache` 会主动抹掉可复用构建结果。
- 单个 image tar 由当次 Docker daemon 导出，未表达“哪些镜像复用、哪些镜像变化”。
- Vite cache 被无条件清理，前端无法利用可验证依赖闭包和源码 hash 做产物复用。

### 2.3 构建产物仍混入目标信息

证据：

- 目标 host 参数由 `Environment`、`TestServerHost/ProdServerHost/BackupServerHost` 或 `ServerHost` 决定：`script/deploy/publish-int-ruoyi.ps1:119-195`。
- 管理前端非 `build-release` 时把 `VITE_BASE_URL` 写成 `http://${ServerHost}:$BackendPort`：`script/deploy/publish-int-ruoyi.ps1:2711-2718`。
- Website nginx 在非 `build-release` 时把 `__BACKEND_ORIGIN__` 替换成 `${ServerHost}:$BackendPort`：`script/deploy/publish-int-ruoyi.ps1:2745-2751`；`deploy-release` 时也会按目标重新渲染：`script/deploy/publish-int-ruoyi.ps1:2849-2858`。
- 远端 `.env` 写入 `SERVER_HOST`、三套 `RUNTIME_CONTROL_*_SERVER_HOST`、端口、密钥、基础镜像参数：`script/deploy/publish-int-ruoyi.ps1:2931-2970`。
- precheck 规格要求 manifest 不保存具体服务器地址，目标配置由服务器侧发布配置管理：`doc/tasks/20260605-smart-release-phase1-manifest-intake-plan/deploy-precheck-report-only-spec.md:27-52`。

问题：

- 同一源码在不同目标下可能生成不同前端 dist 或 nginx 内容，破坏 target-independent cache。
- 发布包/manifest 若携带 host 或密钥，无法安全复用到 `test/prod/backup`。
- 目标信息必须从发布产物中移出，改为部署阶段由受控 `target config` 渲染 runtime-only 文件。

### 2.4 基础镜像已有 fail-fast 雏形，但还不是 artifact-cache 契约

证据：

- `script/deploy/publish-int-ruoyi.ps1:470-532` 要求 `BackendRuntimeBaseMode=offline-tar`、tar 路径、tar sha256、基础镜像 tag、digest、version 全部存在。
- `script/deploy/publish-int-ruoyi.ps1:534-559` 会校验基础镜像 tar sha256、`docker load`、再校验 image id。
- `script/deploy/int-ruoyi-test/Dockerfile.backend` 通过 `ARG BACKEND_RUNTIME_BASE_IMAGE` 和 `FROM ${BACKEND_RUNTIME_BASE_IMAGE}` 使用基础镜像，并只 COPY `yudao-server.jar`。
- `script/deploy/int-ruoyi-test/Dockerfile.backend-base` 基于 `eclipse-temurin:21-jre-noble` 安装 `python3 docker.io docker-compose-v2`。

问题：

- 基础镜像校验只存在于脚本参数和 manifest 少量字段中，还没有成为可解析、可复用、可审计的 `baseImageHash` 和 `artifactCache` 条目。
- Dockerfile.backend-base 的 apt mirror、基础镜像 digest、安装包集合必须进入基础镜像 cache key，否则底层变化会被误判为可复用。

### 2.5 发布包完整性校验不足，缺少目标前置门禁闭环

证据：

- 现有 `Write-ReleaseManifest` 记录 `releaseTag`、`packageDirectoryName`、`builtAt`、`gitCommit`、`publishScope`、`onlyOfficeIncluded`、包内文件 sha256，以及部分基础镜像字段：`script/deploy/publish-int-ruoyi.ps1:2311-2354`。
- `deploy-release` 读取 manifest 时只校验 `publishScope` 和 `onlyOfficeIncluded` 等少量字段：`script/deploy/publish-int-ruoyi.ps1:2016-2055`。
- `Assert-DeployReleasePackageArtifactsForScope` 只按 `with-data` 检查部分包内文件，不能覆盖 cache、target profile、resource delta 等 Smart Release 条件：`script/deploy/publish-int-ruoyi.ps1:2057-2068` 起。
- precheck Phase 1 规格已要求检查 manifest、target config、artifact、schema/data、resource，并在后续 blocking 阶段阻断部署：`doc/tasks/20260605-smart-release-phase1-manifest-intake-plan/deploy-precheck-report-only-spec.md:82-160`。

问题：

- 现有部署可能在复制、加载镜像、同步 MinIO、重置数据库后才发现目标或产物问题。
- `deploy-precheck` 必须升级为 `manifest-executor` 的强前置条件，而不是仅输出 report-only 风险。

### 2.6 数据和资源同步仍偏全量，容易拖慢并扩大失败面

证据：

- 本地数据库 dump：`script/deploy/publish-int-ruoyi.ps1:2795-2823` 对本地 MySQL 执行全库 dump 并生成 reset SQL。
- MinIO snapshot：`script/deploy/publish-int-ruoyi.ps1:2825-2834` 在 `build-release` 中可导出本地 bucket。
- deploy-release MinIO 同步：`script/deploy/publish-int-ruoyi.ps1:3026-3040` 从发布包或本机同步到目标。
- 现有最终方案要求普通发布默认 `resourcePayloadMode=reference-check-only`，新增文件引用必须绑定 `resourceSnapshotId` 或已验证 `resourceDeltaId`：`doc/tasks/20260605-smart-release-package-design/final-design.md:100-131`。

问题：

- 普通 smart-release 不应通过全库 dump 或全量 MinIO mirror 来掩盖 schema/data/resource 契约缺失。
- 数据库和大文件的“变化捕获、准备、验证”应在构建前或部署前完成，部署执行只消费 manifest 中声明的计划和证明。

## 3. 目标架构接口

### 3.1 build-release

职责：面向 Runtime Control 或 CLI 的构建入口，编排 `release-intake -> manifest-builder -> package-builder -> package validation`，不直接部署。

输入接口：

```json
{
  "requestId": "uuid",
  "releaseType": "full-release|smart-release|data-release|resource-check-only",
  "sourceRefs": {
    "backendRepo": "git commit or dirty snapshot digest",
    "frontendRepo": "git commit or dirty snapshot digest",
    "websiteRepo": "git commit or dirty snapshot digest"
  },
  "baselineManifestId": "manifest digest",
  "buildProfileId": "intruoyi-local-windows",
  "targetRequirements": {
    "environmentCodes": ["test", "prod", "backup"],
    "dockerProfileIds": ["intruoyi-docker-compose"],
    "storageProfileIds": ["minio-yudao-default"],
    "artifactCacheProfiles": ["nas-release-cache"]
  },
  "targetIndependentBuildArgs": {
    "frontendBasePath": "/",
    "websiteMode": "production",
    "includeOnlyOffice": false
  }
}
```

输出接口：

```json
{
  "packageId": "rel-20260605-...",
  "packageType": "smart-release",
  "manifestPath": ".../manifest.json",
  "manifestDigest": "sha256:...",
  "buildDecisionsPath": ".../build-decisions.json",
  "packagePath": "...",
  "status": "built|failed",
  "failureCode": null
}
```

约束：

- `build-release` 不接收真实目标 IP，不生成目标绑定 URL，不写密钥。
- `smart-release` 的 cache miss 必须失败，不能自动切换 `full-release`。
- `full-release` 是显式请求，只用于首次基线、依赖/工具链/基础镜像升级或人工批准的 cache 重建。

### 3.2 package-builder

职责：按 manifest 构建变化组件，绑定未变化组件的 cache artifact，并生成发布包目录。

输入：

- `intake-result.json`
- `manifest-draft.json`
- `artifact-cache-profile`
- `buildProfile`
- `componentImpactGraph`

输出：

- `build-decisions.json`
- `artifact-bindings.json`
- `package-artifacts/`
- `manifest.json`
- `package-checksum.json`

核心字段：

```json
{
  "component": "backend",
  "artifactKind": "jar|image-tar|dist|website-dist|docker-bundle",
  "decision": "build|reuse|skip",
  "reason": "sourceHashChanged|dependencyClosureChanged|unchanged|dataOnlyRelease",
  "cacheKey": "sr:v1:...",
  "artifactCacheUri": "nas://release-cache/...",
  "artifactDigest": "sha256:...",
  "includedInPackage": true,
  "targetIndependent": true
}
```

约束：

- `decision=reuse` 必须先由 `artifact-cache.verify` 校验 digest、size、schemaVersion。
- `decision=skip` 只允许 data-only 或 resource-check-only 且 manifest 明确不需要应用产物。
- 任何未声明文件进入包目录即失败。

### 3.3 artifact-cache

职责：保存不可变 jar、dist、image tar、基础镜像 tar、docker bundle、构建日志摘要和 artifact manifest。

接口：

```text
resolve(cacheKey, expectedDigest?) -> HIT(uri, digest, size, metadata) | MISS | DIGEST_MISMATCH
put(cacheKey, localPath, digest, metadata) -> STORED(uri) | ALREADY_EXISTS_SAME_DIGEST | CONFLICT
verify(uri, expectedDigest, expectedSize, metadataHash) -> PASS | FAIL
lock(cacheKey, operationId) -> ACQUIRED | BUSY
```

存储规则：

- 路径按 digest 和 key 分层，禁止覆盖。
- 同 digest 路径内容变化为 `ARTIFACT_CACHE_MUTATED`，立即失败。
- cache 元数据必须记录构建命令、工具链 hash、依赖闭包 hash、基础镜像 hash、目标无关参数 hash、输入源码 hash、产物 sha256、size、createdAt、builder version。

### 3.4 deploy-precheck

职责：部署前读取发布包、manifest 和服务器侧 `target config`，判断是否允许进入执行阶段。

输入：

```json
{
  "packageRef": "nas://Backup/ReleasePackage/rel-...",
  "environmentCode": "test|prod|backup",
  "targetConfigId": "test-default",
  "mode": "blocking",
  "requestedBy": "operator"
}
```

输出：

```json
{
  "precheckId": "uuid",
  "status": "passed|failed",
  "environmentCode": "test",
  "targetConfigId": "test-default",
  "manifestDigest": "sha256:...",
  "checks": [
    {
      "code": "DEPLOY_ARTIFACT_CACHE_UNAVAILABLE",
      "status": "failed",
      "scope": "artifacts.backend.imageTar",
      "message": "Artifact cache profile is not readable by target.",
      "impact": "Deploy would fail before docker load or start an incomplete version.",
      "nextStep": "Fix target artifact cache profile or rebuild explicit full-release into an accessible cache."
    }
  ]
}
```

必须检查：

- manifest schema、signature/checksum、包内文件 sha256。
- `targetRequirements` 与 `target config` 的 `environmentCode/dockerProfileId/storageProfileIds/artifactCacheProfiles`。
- 目标配置存在且 schemaVersion 支持，不从环境变量推断默认目标。
- 包内或 manifest 文本不得写死 IP、SSH 密码、数据库密码、MinIO key、私钥、token。
- `includedInPackage=false` 的 artifact 必须可从 cache 读取且 digest 匹配。
- schema migration plan、required-data plan、resource-reference manifest、resource delta/snapshot proof。
- 远端只读探测授权、磁盘/compose/profile/端口/MinIO 容器配置完整性。

### 3.5 manifest-executor

职责：只执行 manifest 声明的部署动作，不自行决定构建、复用、目标、数据和资源策略。

输入：

- `manifest.json`
- `precheck-result.json(status=passed)`
- `target-config.json`
- `operator approval evidence`

输出：

- `deployment-record.json`
- `step-status.jsonl`
- `executor-log`
- `runtime-env-rendered-checksum.json`

执行规则：

- 未绑定通过的 `precheckId` 时拒绝执行。
- 只从 manifest 的 `artifacts[]` 和 `deploymentPlan[]` 复制、加载、启动。
- target-bound 文件只在部署工作目录中由 `target config` 渲染，例如 `.env`、Website nginx、前端 runtime config；渲染结果写 checksum，不回写发布包。
- 失败后状态停在具体 step，不标记成功，不自动切换目标或旧包。

### 3.6 post-verify

职责：部署后确认目标已经运行 manifest 声明版本，并能从真实用户路径和 readback 证明可用。

输入：

- `deploymentId`
- `manifestDigest`
- `targetConfigId`
- `verificationProfileId`

输出：

```json
{
  "status": "verified|deployed_not_verified",
  "checks": [
    "backendHealth",
    "frontendStaticReadback",
    "websiteShowroomReadback",
    "schemaHistoryReadback",
    "requiredDataReadback",
    "resourceReferenceReadback",
    "playwrightUserPath"
  ],
  "evidencePath": "..."
}
```

规则：

- 后端健康、前端静态资源、Website `/showroom`、schema/data history、resource reference readback 必须按 manifest 校验。
- 涉及页面路径必须用 Playwright 真实登录和真实用户路径。
- verify 失败时状态为 `deployed_not_verified`，不允许 `mark-tested` 或 promotion。

## 4. Cache Key 设计

统一格式：

```text
sr:v1:<repoFamily>:<component>:<artifactKind>:
  source=<sourceHash>:
  deps=<dependencyClosureHash>:
  toolchain=<buildToolchainHash>:
  base=<baseImageHash|none>:
  args=<buildArgsHash>:
  targetless=<targetIndependentParamsHash>:
  format=<artifactFormatVersion>
```

字段定义：

- `sourceHash`：组件拥有路径的 Git tree hash；dirty workspace 必须生成文件内容摘要并写入 `dirtySnapshotDigest`，未纳入摘要的 dirty 文件阻断构建。
- `dependencyClosureHash`：
  - 后端：根 `pom.xml`、`yudao-dependencies`、受影响模块 POM、`mvn help:effective-pom` 摘要、内部模块依赖闭包、外部依赖解析结果。
  - 管理前端：`package.json`、`package-lock.json`、`pnpm-lock.yaml`、Vite 配置、tsconfig、环境模板。
  - Website：`package.json`、`package-lock.json`、Vite 配置、构建入口和 release contract 相关配置。
- `buildToolchainHash`：JDK/Maven/Node/npm/pnpm/Docker 版本、构建脚本版本、OS 约束、Dockerfile.backend/Dockerfile.frontend/Dockerfile.backend-base 内容 hash。
- `baseImageHash`：后端基础镜像 tar sha256、image id digest、base image version、Dockerfile.backend-base 内容、apt mirror 与安装包集合；无基础镜像的 dist 类产物写 `none`。
- `buildArgsHash`：`includeOnlyOffice`、前端 base path、输出目录、构建 mode、Docker build args 等会影响产物字节的参数。
- `targetIndependentParamsHash`：只允许目标无关参数进入，例如 `/` base path、runtime config schema version、nginx template version；真实 host、IP、端口、密钥、bucket endpoint 不得进入该 hash，也不得进入 cache artifact。
- `artifactFormatVersion`：jar/image tar/dist/docker bundle/package manifest 的格式版本，格式升级时强制生成新 key。

命中规则：

- `smart-release` 只有 key 命中且 digest/size/metadataHash 全部匹配才可复用。
- `smart-release` cache miss、cache profile 不可达、digest mismatch 均失败，不自动 full rebuild。
- `full-release` 可以显式创建或更新新的 cache 条目，但不能覆盖已有 digest 路径。
- target-bound 渲染文件不进入 artifact cache，只作为 deployment record 证据保存。

## 5. 未变化模块/组件不重打包规则与边界

### 5.1 后端 jar 单体

当前边界：

- 根 POM 声明模块包括 `yudao-dependencies`、`yudao-framework`、`yudao-server`、`yudao-module-system`、`yudao-module-infra`、`yudao-module-bpm`、`yudao-module-report`、`yudao-module-crm`、`yudao-module-erp`、`yudao-module-dcc`、`yudao-module-mes`、`yudao-module-showroom`、`yudao-module-ai`。
- `yudao-server/pom.xml` 是最终 jar 容器，依赖 system、infra、report、bpm、crm、erp、dcc、ai、mes、showroom 等模块。
- `Dockerfile.backend` 只 COPY `yudao-server/target/yudao-server.jar`，部署单位仍是单体 `yudao-server.jar` 和 backend image。

规则：

- 后端完全未变且 cache 中存在同 key 的 `backend.jar`、`backend.image.tar`：不执行 Maven，不执行 Docker build，只绑定 cache artifact。
- 任一 yudao-server 运行时依赖模块源码变化：必须重新生成最终 `yudao-server.jar`；可以用 Maven 模块影响分析缩小编译、测试和校验范围，但不能只部署模块 jar。
- 仅 schema/data/resource manifest 变化不触发 jar/image 重建，除非 manifest 声明代码依赖变化。
- 只改测试代码：不重建生产 jar，但必须运行受影响测试并把测试证据写入 manifest evidence。
- jar 被本地进程锁定时继续 fail fast，保留现脚本 `Assert-BackendJarAvailableForMavenClean` 的精神，但长期目标是从 isolated build output 读取，不依赖运行中 target 目录。

### 5.2 Maven 模块影响分析

影响图输入：

- 根模块列表和每个模块 POM。
- `yudao-server` 依赖闭包。
- Java/Kotlin/XML Mapper/resources 路径归属。
- public API、DTO、VO、枚举、事件、配置属性、Mapper XML、entity/schema 关联规则。

重建边界：

- 父 POM、`dependencyManagement`、插件、Java 版本、Maven wrapper/settings、`yudao-dependencies` 变化：后端全模块影响，重建 jar 和 backend image。
- `yudao-framework` 或公共 starter 变化：计算反向依赖闭包；若无法精确证明影响范围，后端全模块影响并记录原因。
- module 内 private 实现变化：编译该模块及最终 `yudao-server` 聚合产物，运行该模块测试和 server smoke 测试。
- public API/DTO/VO/枚举/事件/配置属性变化：编译变化模块、反向依赖模块、`yudao-server`，运行 contract 和受影响模块测试。
- Mapper/entity/schema 相关变化：必须存在 migration plan；缺 SQL、checksum 缺失或顺序不明确时在 `release-intake` 阶段失败，不进入构建。
- 模块影响分析器缺失或无法生成依赖闭包时：`smart-release` 失败，不能假装“无变化”或自动全量构建。

### 5.3 管理前端

当前边界：

- 管理前端路径固定为 `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3`。
- 现有 Dockerfile.frontend COPY `yudao-ui-admin-vue3/dist-intruoyi-test/` 到 nginx。
- 现脚本会设置 `VITE_OUT_DIR=dist-intruoyi-test`。

规则：

- 源码、依赖锁定文件、Vite 配置、tsconfig、构建参数未变且 cache 命中：不执行 Vite build，不重建 frontend image。
- 真实目标 host/IP/port 不得进入前端 dist。若当前功能必须以 `VITE_BASE_URL=http://host:port` 编译，必须先改造成 runtime config 或相对路径；否则这是 Smart Release 前端 target-independent cache 的 blocker。
- 前端 dist artifact 和 frontend image tar 分别缓存。dist 未变但 nginx 基础镜像或 Dockerfile.frontend 变化时，只重建 frontend image。
- `node_modules\.vite` 不作为可信 cache；可信复用只能来自 artifact-cache 的 dist 和 image tar。

### 5.4 Website

当前边界：

- Website 路径固定为 `D:\ProjectPackage\Website`。
- 现脚本把 Website 构建到发布目录 `website/dist`，并在部署阶段渲染 nginx。

规则：

- Website 源码、`package.json`、`package-lock.json`、Vite 配置、release contract 相关构建参数未变且 cache 命中：不执行 `npm run build`。
- Website dist 必须 target-independent；`__BACKEND_ORIGIN__` 这类目标绑定信息只允许部署阶段由 target config 渲染 nginx，不进入 dist cache。
- Website nginx 模板版本进入 deployment rendering hash，不进入 Website dist cache key。
- Website dist readback 必须校验 `index.html` 和 manifest 声明的静态资源 checksum。

### 5.5 Docker image tar

规则：

- backend image key = backend jar digest + Dockerfile.backend hash + backend runtime base image digest + Docker build args hash。
- frontend image key = frontend dist digest + Dockerfile.frontend hash + nginx base image digest + Docker build args hash。
- 单个 `intruoyi-images_<package>.tar` 只能作为 derived artifact：key 为有序 image digest 列表、tar format version、是否包含 OnlyOffice。
- 后端未变、前端未变时复用各自 image tar；如果只是组合包变了，只重新组装 bundle manifest，不重新 Docker build。
- `manifest-executor` 优先按 manifest 加载 `artifacts/images/*.tar`。是否保留 legacy 单 tar 只能作为显式兼容任务设计，不能作为 smart-release cache miss 的 fallback。
- 目标服务器已有镜像不得作为复用依据；目标残留镜像只能用于部署前冲突检测和部署后 readback。

## 6. 部署目标选择与 target config

### 6.1 逻辑环境

允许环境：

- `test`：测试服逻辑环境，用于验证发布包。
- `prod`：正式服逻辑环境，必须有 tested evidence、人工确认和生产审批。
- `backup`：备份服逻辑环境，是独立目标，不是 prod 失败后的 fallback；必须有 tested evidence、恢复集或资源 delta 兼容证明。

规则：

- 选择环境时传 `environmentCode` 和 `targetConfigId`，不传 IP。
- `build-release` 只能写 `targetRequirements.environmentCodes`，不得写实际服务器地址。
- `deploy-precheck` 从服务器侧配置读取 hostRef、SSH profile、remote dirs、docker profile、storage profile、artifact cache profile。
- `prod/backup` 需要生产级确认；确认文本和审批证据进入 operation record，不进入 artifact cache。

### 6.2 target config schema

建议 v1 字段：

```json
{
  "schemaVersion": "1.0",
  "targetConfigId": "test-default",
  "environmentCode": "test",
  "hostRef": "runtime-control-managed-host",
  "sshProfileId": "runtime-control-managed-ssh",
  "dockerProfileId": "intruoyi-docker-compose",
  "storageProfileIds": ["minio-yudao-default"],
  "artifactCacheProfiles": ["nas-release-cache"],
  "remoteLayout": {
    "appDir": "/opt/intruoyi/runtime",
    "releaseRoot": "/var/lib/docker/intruoyi-releases",
    "dataRoot": "/var/lib/docker/intruoyi-data/runtime-data",
    "dataDiskMount": "/var/lib/docker"
  },
  "services": {
    "mysql": "intruoyi-mysql",
    "redis": "intruoyi-redis",
    "backend": "intruoyi-backend",
    "frontend": "intruoyi-frontend",
    "website": "intruoyi-website",
    "minioContainer": "runtime-control-managed-minio"
  },
  "ports": {
    "frontend": 8081,
    "backend": 48081,
    "website": 8083,
    "onlyOffice": 8080
  }
}
```

禁止：

- 在 manifest、发布包或 cache key 中写死 `test/prod/backup` IP。
- 在缺少 `targetConfigId` 时从 `Environment` 推断默认 host。
- 从目标服务器残留 `.env` 中补齐缺失构建参数作为成功条件。
- 把 `backup` 当成 `prod` 部署失败后的自动替代目标。

## 7. Fail-fast 规则

以下情况必须失败，并输出 failure code、impact、nextStep：

- `BUILD_MANIFEST_MISSING`：manifest draft 缺失或 schema 不支持。
- `BUILD_DIRTY_SOURCE_UNACCOUNTED`：dirty 文件未进入 source hash。
- `BUILD_DEPENDENCY_LOCK_MISSING`：前端/Website 依赖锁定证据缺失或与包管理器不一致。
- `BUILD_MODULE_IMPACT_UNKNOWN`：Maven 模块影响分析无法证明影响范围。
- `BUILD_SCHEMA_PLAN_MISSING`：schema/entity/mapper 变化缺 migration plan。
- `BUILD_REQUIRED_DATA_UNOWNED`：必要数据变化未在 registry 声明。
- `BUILD_RESOURCE_REFERENCE_MISSING`：资源引用 manifest 缺失。
- `ARTIFACT_CACHE_MISS`：`smart-release` 复用产物缺失。
- `ARTIFACT_DIGEST_MISMATCH`：cache 或包内 artifact digest 不匹配。
- `BASE_IMAGE_DIGEST_MISMATCH`：基础镜像 tar sha256 或 image id 不匹配。
- `TARGET_CONFIG_MISSING`：部署缺 target config。
- `TARGET_PROFILE_MISMATCH`：target config 与 manifest 要求不匹配。
- `TARGET_HARDCODED_IP_OR_SECRET`：manifest、包内文本或 runtime 渲染输入命中硬编码 IP/密钥模式。
- `DEPLOY_RESOURCE_DELTA_NOT_VERIFIED`：新增资源引用缺已验证 snapshot/delta 证明。
- `EXECUTOR_PRECHECK_NOT_PASSED`：未绑定 passed precheck 即执行部署。
- `VERIFY_FAILED`：部署后 readback 或 Playwright 真实路径失败。

禁止行为：

- cache miss 后自动 full rebuild。
- digest mismatch 后重新计算并接受新 digest。
- target config 缺失后读取环境变量或远端 `.env` 当默认配置。
- resource 缺失后自动同步全量 MinIO 或改写 URL/domain/bucket。
- verify 失败后标记 tested、promote 或写成功历史。

## 8. BDD/TDD 验收点

### AC-BD-01 Cache key 可重复且包含完整输入

BDD: Given 同一后端源码、依赖闭包、工具链、基础镜像、构建参数和目标无关参数；When 运行两次 cache key 计算；Then 得到相同 key，并且 key 不包含 IP、host、密码或 token。

TDD:

- RED：构造缺少 `baseImageHash` 的 backend image 输入，key validator 必须失败。
- GREEN：补齐所有字段后 key validator 通过，并断言 key 中无目标地址。

### AC-BD-02 smart-release cache miss 必须失败

BDD: Given manifest 决定复用 backend image tar；When artifact-cache 返回 MISS；Then package-builder 返回 `ARTIFACT_CACHE_MISS`，不执行 Maven、Docker build 或 full-release。

TDD:

- RED：模拟 cache miss 时仍调用 build command，测试失败。
- GREEN：cache miss 返回失败结果，命令调用列表为空。

### AC-BD-03 后端未变化不重打 jar 和 image

BDD: Given backend sourceHash、dependencyClosureHash、toolchainHash、baseImageHash 均与 baseline 相同且 cache 命中；When 构建 smart-release；Then `build-decisions.json` 对 backend jar/image tar 记录 `reuse`，且不执行 `mvn clean package` 和 `docker build`。

TDD:

- RED：现有脚本式构建会调用 `mvn`，测试先失败。
- GREEN：package-builder 根据 cache hit 绑定 artifact，并记录 digest。

### AC-BD-04 Maven 模块影响分析决定后端重建边界

BDD: Given 只修改 `yudao-module-dcc` private implementation；When 运行 impact analyzer；Then 影响范围包含变化模块和最终 `yudao-server` 聚合产物，但不把 DCC 拆成独立部署单元。

TDD:

- RED：缺模块依赖图时 smart-release 失败 `BUILD_MODULE_IMPACT_UNKNOWN`。
- GREEN：依赖图完整时生成受影响模块列表和最终 jar rebuild 决策。

### AC-BD-05 前端未变化不跑 Vite build

BDD: Given 管理前端源码、`package.json`、`package-lock.json`、`pnpm-lock.yaml`、Vite 配置和目标无关构建参数未变；When 构建 smart-release；Then 复用 dist 和 frontend image tar，不删除 Vite cache，不运行 Vite build。

TDD:

- RED：如果输入中出现 `VITE_BASE_URL=http://<target-host>`，target-independent validator 失败。
- GREEN：使用 runtime config 或相对路径参数后，dist cache key 通过。

### AC-BD-06 Website 未变化不重新构建

BDD: Given Website 源码和依赖闭包未变但目标从 test 切换到 backup；When 构建 smart-release；Then Website dist 复用同一 cache artifact，nginx 只在部署阶段按 backup target config 渲染。

TDD:

- RED：Website dist hash 受 host 影响时测试失败。
- GREEN：dist hash 与 host 无关，deployment rendering hash 单独变化。

### AC-BD-07 Docker image tar 支持组件级复用

BDD: Given backend image 未变、frontend image 变化；When 生成发布包；Then backend image tar 从 cache 绑定，frontend image tar 重建，docker bundle manifest 只记录两个 image digest 的新组合。

TDD:

- RED：单 tar 缺少 per-image digest 时 bundle validator 失败。
- GREEN：`artifacts/images/backend.tar` 和 `frontend.tar` 均有 digest，bundle manifest 通过。

### AC-BD-08 部署目标只能通过 target config 选择

BDD: Given 用户选择 `environmentCode=prod` 和 `targetConfigId=prod-default`；When deploy-precheck 运行；Then 从服务器侧 target config 解析 hostRef 和 profile，manifest 中不出现具体 IP。

TDD:

- RED：manifest 出现 IPv4 地址或 `ServerHost` 字段时禁止项扫描失败。
- GREEN：manifest 只包含 `targetRequirements`，target config 单独保存受控 hostRef。

### AC-BD-09 precheck 阻断目标和 artifact 风险

BDD: Given 发布包引用 cache 中的 backend image tar 且目标 cache profile 不可读；When deploy-precheck blocking 运行；Then 返回 `DEPLOY_ARTIFACT_CACHE_UNAVAILABLE`，manifest-executor 不启动。

TDD:

- RED：precheck failed 仍进入 executor，测试失败。
- GREEN：executor 要求 `precheck.status=passed`。

### AC-BD-10 schema/data/resource 计划缺失不部署

BDD: Given manifest 声明 mapper/schema 或 required-data/resource 变化；When 缺 migration、data registry 或 resource delta proof；Then deploy-precheck 失败，不复制包、不 load image、不重置数据库。

TDD:

- RED：缺 resource proof 仍返回 passed，测试失败。
- GREEN：返回 `DEPLOY_RESOURCE_DELTA_NOT_VERIFIED`。

### AC-BD-11 post-verify 失败不能标记 tested

BDD: Given manifest-executor 完成容器启动但 Website readback 或 Playwright 真实路径失败；When post-verify 输出失败；Then deployment 状态为 `deployed_not_verified`，`mark-tested` 被拒绝。

TDD:

- RED：verify failed 后仍允许 mark-tested，测试失败。
- GREEN：mark-tested validator 检查 verified evidence。

### AC-BD-12 无 fallback 和硬编码默认值

BDD: Given 目标缺密钥、host、storage profile 或基础镜像参数；When build-release 或 deploy-precheck 运行；Then 返回明确失败，不读取 hardcoded 默认值、不复用远端残留 `.env` 补齐缺项。

TDD:

- RED：检测到 hardcoded secret default 或缺 target config 仍成功，测试失败。
- GREEN：缺项返回 fail-fast code，并包含 impact 和 nextStep。

## 9. 结论与 blocker

结论：本设计足以支撑“更快打包”和“部署前发现风险”的长期方向。

- 更快打包的支撑点：组件级 `build-decisions`、可复现 cache key、immutable artifact-cache、后端 Maven 影响分析、前端/Website target-independent dist、per-image tar 复用、显式禁止 cache miss 自动全量重建。
- 部署前发现风险的支撑点：manifest 驱动、target config 强制化、blocking deploy-precheck、artifact/cache digest 校验、schema/data/resource 计划校验、manifest-executor 只消费 passed precheck、post-verify 阻断 tested/promotion。

实施前 blocker：

- B1：artifact-cache 的最终介质和 profile 未定，是 NAS 目录、独立制品库还是组合模式；必须先确定 URI、权限、immutable 写入和 digest 校验规则。
- B2：target config 的服务器侧存储、schemaVersion、审批模型和 Runtime Control 管理入口未实现；没有它就不能禁止写死 IP。
- B3：manifest v1 schema、签名/checksum、`build-decisions.json`、`artifact-bindings.json` 尚未固化。
- B4：Maven 模块影响分析器和依赖闭包 hash 生成器尚未实现；没有它不能安全判断后端未变化或局部影响。
- B5：管理前端当前存在 target-bound `VITE_BASE_URL` 构建路径；若不能改为 runtime config 或相对路径，前端 dist 不能跨目标复用。
- B6：resource delta/snapshot proof 与 resource-index 的生产流程未落地；涉及新增文件引用的发布必须继续阻断。
- B7：现有脚本存在硬编码默认密钥和读取远端 `.env` 补齐运行参数的路径，长期 executor 化前必须移除或改为受控配置 fail-fast。
- B8：Phase 1 deploy-precheck 仍是 report-only；要达到“部署不因目标配置/缓存/产物问题中途失败”，必须在 Phase 2/3 升级为 blocking 并成为 executor 前置条件。
