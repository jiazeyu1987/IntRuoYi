# Smart Release 长期方案请求分析

## User Goal

用户目标是重新设计一份长期可维护的构建、发布、部署方案，而不是继续把发布判断堆叠到单个脚本里。方案必须同时覆盖：

- 更快打包：通过模块/组件/产物级 cache key 判定变化，未变化模块复用不可变产物，基础镜像在普通发布包构建阶段不访问外网。
- 构建发布包行为：`build-release` 必须生成 Manifest，捕获 schema migration、required-data、resource reference/delta、artifact cache 决策。
- 部署发布包行为：`deploy-release` 必须读取目标配置，校验目标环境兼容性，执行部署前 blocking gates，并提供 rollback/restore 边界。
- 数据库变化：schema migration、required data 必须幂等、可追踪、可回滚或可恢复，不允许静默覆盖业务数据。
- 资源变化：面向大文件、多文件场景，支持 MinIO/NAS snapshot/delta、引用关系校验和恢复校验。
- 目标环境：只使用 `test`、`prod`、`backup` 逻辑环境，不在 Manifest、发布包或通用逻辑中写死 IP。
- 工程过程：后续实施必须采用 BDD + Strict TDD + Subagent Driven，并由独立验收确认。

该文档是长期方案 PRD 的输入分析，不声明当前系统已实现这些能力。

## Current System

已阅读并基于以下证据：

- `doc/tasks/20260605-smart-release-platform-architecture/system-design.md`
- `doc/tasks/20260605-smart-release-platform-architecture/domain-model-and-contracts.md`
- `doc/tasks/20260605-smart-release-platform-architecture/implementation-roadmap.md`
- `doc/tasks/20260605-smart-release-package-design/final-design.md`
- `doc/tasks/20260605-smart-release-phase1-manifest-intake-plan/prd.md`
- `doc/tasks/20260605-smart-release-phase1-manifest-intake-plan/manifest-v1-contract.md`
- `doc/tasks/20260605-smart-release-phase1-manifest-intake-plan/deploy-precheck-report-only-spec.md`
- `script/deploy/publish-int-ruoyi.ps1`
- `script/deploy/int-ruoyi-test/Dockerfile.backend`
- `script/deploy/int-ruoyi-test/Dockerfile.backend-base`

当前架构文档已经确立 Smart Release Platform 的长期边界：它应由 `release-intake`、`manifest-builder`、`artifact-cache`、`package-builder`、`deploy-precheck`、`manifest-executor`、`post-verify`、`rollback-coordinator`、`resource-delta-service` 和 Runtime Control 组成，而不是单个 PowerShell 脚本。失败边界也已明确：intake 失败不生成发布包，Manifest 校验失败不构建不部署，cache 校验失败不自动 full-release，precheck 失败不部署，verify 失败不得标记成功。

领域模型文档已经定义了长期核心对象：`ReleasePackage`、`ChangeSet`、`Artifact`、`SchemaMigration`、`RequiredDataSet`、`ResourceReference`、`ResourceSnapshot`、`ResourceDelta`、`EnvironmentProfile`、`OperationEvidence`。其中 Manifest 是唯一可信入口，随包文件必须全部被 Manifest 声明，Manifest 不得保存密钥、明文 IP 或本地临时路径作为目标执行依据。

实施路线图已经给出从 report-only 到 blocking 再到 executor 接管的阶段路径。关键顺序是：Manifest v1 校验、Release Intake report-only、Release Intake blocking、Schema/Data History、Immutable Artifact Cache、Resource Check、Resource Delta、Runtime Control UI、Manifest Executor 接管。

最终发布方案已经把发布职责和备份/恢复职责拆开：普通发布负责代码、schema migration、required-data、文件引用一致性检查；备份/恢复负责数据库快照、MinIO/NAS 大文件实体索引、增量同步和恢复。普通发布默认不搬 DCC/展厅等真实大文件，只消费已验证的 `resourceSnapshotId` 或 `resourceDeltaId`。

Phase 1 文档已经定义 Manifest v1、`build-release` intake report-only 和 `deploy-release` precheck report-only。Phase 1 的 report-only 不改变现有返回码，但为后续 blocking 阶段提供结构化报告和错误码，例如 `DEPLOY_TARGET_CONFIG_MISSING`、`DEPLOY_TARGET_REQUIREMENT_MISMATCH`、`DEPLOY_RESOURCE_DELTA_NOT_VERIFIED`。

现有 `publish-int-ruoyi.ps1` 观察到的行为：

- 支持 `direct`、`build-release`、`deploy-release`、`mark-tested` 四种模式，组件参数为 `full`、`backend`、`frontend`、`website`。
- 目标环境参数为 `test`、`prod`、`backup`，但当前脚本仍通过参数或环境变量解析具体目标 host，并在多个位置生成目标绑定 URL。
- 当前发布 Manifest 是 `release-manifest.json`，记录 releaseTag、packageDirectoryName、gitCommit、publishScope、onlyOfficeIncluded、artifacts、backend runtime base 信息；尚不是 Manifest v1 的完整发布契约。
- 后端构建执行 `mvn -pl yudao-server -am -DskipTests clean package`，仍是最终 jar 级构建。
- 前端构建会清理 `node_modules/.vite`，执行 Vite build；后端和前端 Docker image 构建都使用 `docker build --no-cache`。
- 后端运行时基础镜像已经有 fail-fast 的离线 tar 模式：要求 `BackendRuntimeBaseMode=offline-tar`、tar path、tar sha256、image、digest、version，并在构建前 `docker load` 后校验 image id。
- `Dockerfile.backend` 只从 `BACKEND_RUNTIME_BASE_IMAGE` 拷贝 jar，适合作为普通发布阶段的离线基础镜像消费者。
- `Dockerfile.backend-base` 当前基于 `eclipse-temurin:21-jre-noble` 并执行 `apt-get` 安装 `python3 docker.io docker-compose-v2`，这个基础镜像构建阶段存在外部源访问，长期方案必须把它移出普通发布包构建路径，转为受控基础镜像制品。
- 当前 with-data 发布会 dump 本地 MySQL，生成 `DROP DATABASE`/`CREATE DATABASE` 的 reset SQL，并在目标端替换远程数据库；这与长期 required-data/migration 增量和禁止覆盖业务数据的目标存在明显差距。
- 当前 required SQL 列表在脚本中硬编码，例如若干 `sql/mysql/2026...dcc...sql`；长期应改为 Manifest 声明的 schema migration 和 required-data 契约，而不是脚本内列表。
- 当前 MinIO 行为包括构建时 `mc mirror` 导出本地 `yudao` bucket，部署时从发布包或本地向目标 `mc mirror --overwrite` 同步；这不适合大文件、多文件日常增量，也可能掩盖资源 delta 缺失。
- 当前已有 DCC object inventory 的基础校验：检查 snapshotPath、sha256、对象缺失和 hash mismatch；长期应升级为通用 ResourceReference/ResourceSnapshot/ResourceDelta。
- 当前部署会复制 compose、env、image tar、DB dump、required SQL、Website runtime，执行 `docker load`、MinIO 同步、数据库替换、post-import SQL、required SQL、服务启动和 HTTP readiness。长期应由 Manifest Executor 执行 Manifest 声明动作，而不是让脚本自行决定发布内容。

## Constraints

- 不引入 fallback、mock success、静默降级或自动全量重建。缓存缺失、digest 不匹配、目标不匹配、缺 migration、缺 data registry、缺 resource delta 必须 fail fast 或在 report-only 阶段明确记录为未放行 blocker。
- 本任务仅产出长期方案文档，不修改生产代码、脚本、任务状态、执行日志、测试报告或服务器环境。
- 发布包不得携带密钥、SSH 密码、数据库密码、MinIO access key、私钥、token 或明文目标 IP。
- Manifest 不写死 `test`、`prod`、`backup` 的 IP、endpoint 或本地绝对临时路径；目标解析必须通过受控 `EnvironmentProfile`/target config。
- 普通发布不得自动搬运所有 DCC/展厅历史大文件；新增或变化资源必须通过 resource snapshot/delta 证明目标已准备并验证。
- 数据库变更必须通过 schema migration 和 required-data 契约进入发布，不得用全库覆盖、主键跨环境覆盖或 post-import 脚本绕过归属规则。
- required-data 必须有 data ownership registry，明确自然键、租户范围、ownedFields、forbiddenOverwriteFields、verifySql、rollback/compensation 边界。
- rollback/restore 必须区分应用镜像回滚、schema rollback、required-data 补偿、资源引用/快照恢复；不可逆操作必须在构建或部署前阻断或要求明确人工批准范围。
- E2E 验证必须走真实用户路径；涉及前端路径时使用 Playwright；接口只用于最终校验。
- 文档与后续实施必须记录 BDD 场景、RED/GREEN/REGRESSION 证据和独立验收结论。

## Unknowns

- Artifact cache 最终落地为 NAS 目录、制品库，还是二者组合；cache URI、权限、保留策略和不可变写入策略未定。
- 组件/模块级 dependency closure hash 的精确算法未定，尤其后端 Maven 多模块、公共模块、父 POM、DTO/API/枚举/配置属性变化的影响闭包。
- 基础镜像制品的构建、签名、内部镜像仓库或离线 tar 分发流程未定；当前 `Dockerfile.backend-base` 的外网依赖需要从普通发布构建中剥离。
- schema migration 工具未定：继续使用自定义 SQL 历史，还是引入 Flyway/Liquibase。
- 第一批 data ownership registry 的表、字段、自然键、租户范围和 forbiddenOverwriteFields 需要业务负责人逐表确认。
- 资源引用抽取范围未定：DCC、展厅、eDHR、通用 `infra_file` 与其他业务表的引用关系需要梳理。
- Resource index 首次建立由哪个运维流程触发、如何分批、如何记录断点、如何处理已有冲突对象尚未确定。
- ResourceDelta 与数据库快照/业务快照的绑定关系、`databaseReferenceSetHash` 计算方式和恢复校验责任边界需要明确。
- Target config 的 schema、存放位置、权限模型、Runtime Control 读取方式和远程只读探测授权流程未定。
- prod/backup 发布的 rollback/restore 权限边界、保留窗口、RTO/RPO 目标和人工审批流程未定。

## Risks

- Cache key 不完整会导致错误复用旧产物；必须将 sourceHash、dependencyClosureHash、buildToolchainHash、环境无关构建参数 hash 纳入校验，并记录 build-decisions。
- Artifact cache 如果允许覆盖，会破坏发布可追溯性；必须使用 digest 路径和不可变写入。
- schema migration 顺序或 checksum 管理不严会造成目标环境结构漂移；同版本 checksum 改变必须失败。
- required-data registry 归属错误可能覆盖目标环境业务状态、审批结果、用户上传内容或人工维护字段；必须通过 forbiddenOverwriteFields 和自然键冲突检测阻断。
- 继续使用全库 dump/reset 会覆盖业务数据，与长期目标冲突；必须作为旧链路风险而非新方案默认行为。
- 大文件同步如果继续全量 `mc mirror --overwrite`，会导致打包慢、部署慢、冲突难发现，也可能覆盖目标对象；长期必须转为 snapshot/delta 和 conflict gate。
- 资源 URL、bucket、file_config、domain 若自动改写，会掩盖目标配置漂移；新方案只能检查并阻断，除非 Manifest 明确声明受控迁移动作。
- 目标环境配置漂移或写死 IP 会导致包在错误环境执行；必须由 target config 和 Manifest targetRequirements 双向校验。
- report-only 阶段容易被误解为已放行；文档必须明确 report-only 只产生证据，不是通过 gate。
- 旧脚本包含目标绑定 env、post-import SQL、required SQL、MinIO 同步等执行逻辑；Manifest Executor 接管前必须避免把旧逻辑包装成新契约造成假安全。

## Validation Surface

后续主 agent 和实施 agent 应从以下表面验证方案，而不是只看文档文字：

- Manifest validation：缺 manifest、manifest schema unsupported、必填字段缺失、未声明文件、声明文件缺失、sha256 不匹配、硬编码 IP、密钥样式字符串、`smart-release` 缺 baseline 必须可测试。
- Build release intake：源码 changeSet、schema fingerprint/schema-change-report、data-change-manifest、resource-reference-manifest、intake-result、build-decisions 必须可生成、可校验、可复现。
- Artifact cache：未变化后端/前端/Website 产物可复用；cache miss、digest mismatch、同 digest 路径内容变化必须失败，不自动 full-release。
- Base image：普通发布包构建只能加载和校验内部离线基础镜像 tar 或受控制品，不执行外网 apt/docker pull；基础镜像制品缺失或 digest 不匹配必须失败。
- Database：新增表/字段/索引必须绑定 migration；同版本 checksum 改变失败；幂等 precheck/readback 通过；required-data 使用自然键和 ownedFields 更新，禁止覆盖 forbidden fields。
- Resource：新增/变化资源引用必须绑定 snapshot/delta；MinIO/NAS object size/sha256/domain/storage profile/readback 可校验；10000 文件只变化少量时只复制变化对象；冲突对象阻断。
- Deploy precheck：目标配置缺失、逻辑环境不匹配、storage/docker profile 不匹配、artifact 不完整、schema/data/resource gate 未通过必须阻断部署。
- Rollback/restore：应用 digest 回滚、schema rollback SQL、required-data compensation、资源引用或 snapshot/delta 恢复必须有 verify。
- Runtime Control/operation evidence：每个操作记录 operationId、packageId、manifest checksum、environmentCode、step status、log path、errorCode、impact、nextStep。
- BDD/TDD/Subagent：每个后续实施 milestone 必须先记录 Given/When/Then，再有 RED/GREEN/REGRESSION 证据，并由独立验收 agent 检查 AC 覆盖。

## Blocking Prerequisites

以下前置条件缺失时，后续实现或放行必须阻断，不得通过 mock、默认成功或临时降级继续：

- Manifest v1 schema、错误码、package type、targetRequirements、artifact/database/resources/rollback 契约经主 agent review 放行。
- baseline manifest 生成策略明确，并能绑定上一份已验证发布包。
- Artifact cache 的存储位置、不可变写入规则、digest 校验规则、清理/保留策略和访问权限明确。
- 后端基础镜像离线制品或内部制品库流程明确，包含 tar sha256、image digest、version 和生成证据。
- 本地只读数据库连接和目标环境只读探测授权明确；缺授权时只能记录 blocker，不可推断成功。
- schema migration 目录规范、版本规范、历史表或工具选型、rollback/irreversible 标记规则明确。
- data ownership registry 第一批表字段经业务确认，尤其 required-data 的 naturalKey、tenantScope、ownedFields、forbiddenOverwriteFields。
- ResourceReference 抽取范围、ResourceSnapshot/ResourceDelta 存储位置、resource-index 首次建立流程和 completed_verified 判定规则明确。
- `test`、`prod`、`backup` target config schema、配置来源、权限和 Runtime Control 绑定方式明确。
- rollback/restore 所需上一版本 image digest、数据库恢复点、required-data compensation、资源 snapshot/delta 证据可用。
- 后续验收所需真实测试租户、真实数据路径、Playwright 登录方式和禁止修改受保护资源的边界明确。
