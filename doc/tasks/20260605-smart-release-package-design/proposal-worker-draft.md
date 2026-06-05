# IntRuoyi Smart Release 发布方案 worker 草案

## 0. 方案立场

本草案只定义后续实现应遵守的发布契约，不修改现有发布脚本、代码或测试。方案核心是：发布包以 `manifest` 为唯一可信入口，构建缓存、SQL、必要数据、资源索引和目标环境配置任一缺失时都 fail fast；`smart-release` 不允许静默降级为全量构建或跳过校验。

目标环境不得在发布逻辑中写死 IP。正式服 `172.30.30.57`、测试服 `172.30.30.58`、备份服 `172.30.30.59` 只能作为服务器侧配置项或运维文档事实存在；构建端、发布包、发布逻辑只引用 `targetProfile`、`environmentCode`、`serverConfigId`、`storageProfileId` 等逻辑标识，并在目标端读取已签名或受控的环境配置。

## 1. 目标与非目标

### 1.1 目标

- 更快打包：前端、后端、Website、SQL、必要数据、资源清单按组件、模块和内容 hash 增量处理；未变化产物复用已有缓存，但必须校验 digest、构建参数和依赖闭包。
- 更稳发布：数据库表结构、必要数据、权限菜单、文件配置、资源引用变化必须显式进入发布包契约，部署前可预检，部署后可核验。
- 大文件友好：发布阶段默认不搬运 DCC、展厅、知识库等真实大文件，只检查引用一致性；备份/恢复阶段负责 MinIO 大文件增量同步、数据库关系一致性和 checksum 校验。
- 无 fallback：缺少 manifest、缓存、SQL、数据包、资源清单、目标配置、checksum 或执行历史时立即失败，给出缺失项、影响范围和下一步需要人工执行的明确动作。
- 环境解耦：目标环境地址、MinIO endpoint、bucket、Docker 容器名、数据盘路径、release 根目录均由目标端受控配置提供，不写入发布脚本逻辑分支。

### 1.2 非目标

- 不把智能发布实现成“猜测式自动修复”：缺对象、域名错、SQL 未声明、缓存缺失时不自动上传、不自动改库、不自动全量重建。
- 不用发布阶段替代备份/恢复阶段：发布包可携带必要小数据和资源引用清单，但不默认搬运 10000 个真实文件。
- 不在发布包中携带密钥、SSH 口令、MinIO access key、数据库密码或生产私有配置。
- 不把正式服数据直接覆盖测试服或备份服的业务数据；数据迁移必须声明租户范围、自然键、幂等策略和禁止覆盖规则。
- 不承诺一次性改造所有脚本；落地应分阶段加门禁，先把契约和校验做稳，再逐步替换现有发布路径。

## 2. 发布包类型

### 2.1 `full-release`

用途：显式构建完整应用发布包，用于基线版本、缓存重建、首次部署或重大依赖升级。

约束：

- 必须由调用者显式选择 `packageType=full-release`，不得由 `smart-release` 因缓存缺失自动降级产生。
- 包含所有已声明组件的产物、schema migration、required-data、resource reference manifest 和完整 verify 计划。
- 仍然不默认携带大文件；如需携带资源实体，必须另行声明 `resourcePayloadMode=include-small-objects` 或进入备份/恢复链路。

### 2.2 `smart-release`

用途：日常快速发布，只构建变化组件，未变化组件复用已验证产物。

约束：

- 必须有上一份可追溯 `baselineManifest` 和本次 `changeSet`。
- 复用产物必须满足：source hash、依赖闭包 hash、构建工具版本、环境无关配置 hash、产物 checksum 全部一致。
- 任何复用条件缺失或不匹配直接失败，提示用户显式运行 `full-release` 重建基线，而不是自动全量构建。

### 2.3 `data-release`

用途：仅发布数据库 schema migration 和必要数据迁移，例如菜单、权限、字典、配置、业务基础数据。

约束：

- 不包含应用镜像或前端静态资源。
- 必须声明迁移顺序、幂等键、租户范围、禁止覆盖字段、执行历史记录方式和回滚/补偿策略。
- 适用于测试服、备份服补齐必要数据，但禁止覆盖目标环境非发布数据。

### 2.4 `resource-check-only`

用途：不发布代码或数据，只校验数据库文件引用、文件配置、域名、bucket、MinIO object 是否一致。

约束：

- 包含 `resource-reference-manifest.json`，不包含真实大文件。
- 对每条资源引用执行解析、配置映射、object HEAD/stat、size/sha256 或可用 checksum 校验。
- 任一引用指向错误域、未声明 storage profile、缺对象、bucket 不匹配、config_id 不匹配时失败。

### 2.5 `backup-restore-resource-delta`

用途：备份/恢复链路专用，不作为日常发布包默认类型。

约束：

- 包含 `resource-index`、`resource-manifest`、delta 清单、sha256、size、对象元数据、删除标记。
- 与数据库备份或数据快照绑定，通过 `dbSnapshotId` 和 `resourceSnapshotId` 建立一致性边界。

## 3. 发布包目录结构和 manifest 字段

### 3.1 目录结构

```text
release-package/
  manifest.json
  signatures/
    manifest.sha256
    artifacts.sha256
  components/
    backend/
      yudao-server/
        artifact.jar
        artifact.sha256
        module-build.json
      modules/
        yudao-module-system.json
        yudao-module-infra.json
    frontend-admin/
      dist.tar.zst
      build-info.json
      dist.sha256
    website/
      dist.tar.zst
      build-info.json
      dist.sha256
  database/
    schema/
      migrations.json
      V20260605_001__example.sql
    required-data/
      data-manifest.json
      D20260605_001__menu_permissions.sql
    rollback/
      rollback-plan.json
      R20260605_001__example.sql
  resources/
    resource-reference-manifest.json
    resource-domain-policy.json
    resource-check-plan.json
  precheck/
    precheck-plan.json
  verify/
    verify-plan.json
  rollback/
    app-rollback-plan.json
```

`smart-release` 中未变化组件可以不携带实体产物，但必须在 `manifest.json` 中引用已验证缓存产物的 immutable digest 和缓存位置。部署端只允许使用 manifest 中声明的缓存产物；缓存不存在或 digest 不一致时失败。

### 3.2 `manifest.json` 必填字段

- `manifestVersion`：发布包契约版本，部署端不支持时失败。
- `packageId`：全局唯一发布包 ID。
- `packageType`：`full-release`、`smart-release`、`data-release`、`resource-check-only`、`backup-restore-resource-delta`。
- `createdAt`、`createdBy`、`sourceRepos`：包含后端、前端、Website 的 commit、branch、dirty 状态摘要。
- `baselineManifestId`：`smart-release` 必填，指向上一份已验证基线。
- `changeSet`：文件、模块、SQL、数据、资源引用变化清单。
- `componentGraph`：组件依赖图和构建顺序。
- `artifacts`：组件产物路径、sha256、size、buildCacheKey、artifactDigest、是否随包携带。
- `backendModules`：Maven 模块、依赖闭包 hash、受影响模块、测试范围。
- `database`：schema migrations、required-data migrations、执行顺序、checksum、租户范围、历史表要求。
- `resources`：引用清单、storage profile、bucket、object key、size、sha256、domain policy、是否携带真实对象。
- `targetRequirements`：部署端必须满足的逻辑配置项，例如 `environmentCode`、`serverConfigSchemaVersion`、`storageProfileId`、`dockerProfileId`，不包含硬编码 IP。
- `precheckPlan`：部署前门禁。
- `verifyPlan`：部署后校验。
- `rollbackPlan`：应用回滚、数据补偿、资源恢复边界。
- `forbiddenFieldsCheck`：密钥、口令、私钥、access key、硬编码 IP、未声明 endpoint 的扫描结果。

### 3.3 manifest 校验规则

- manifest 缺失、字段缺失、schema 版本不支持、checksum 不匹配、签名不匹配时立即失败。
- 包内文件多于 manifest 声明或 manifest 声明文件缺失都失败。
- `packageType` 与目录内容不一致时失败，例如 `resource-check-only` 携带真实对象、`data-release` 携带应用产物。
- `targetRequirements` 只能声明逻辑标识和配置 schema，不得写死主机 IP、SSH 用户、数据库密码、MinIO 密钥。

### 3.4 构建前 `release-intake`

所有 `full-release`、`smart-release`、`data-release` 在生成发布包前必须先执行 `release-intake`。该阶段负责捕获“源码没有改，但本地数据库被手工改表、改数据”的情况；未通过 intake 不得进入构建。

`release-intake` 输入：

- 本地开发/集成数据库连接，只读账号优先，执行 schema 和必要数据抽取。
- 上一份已验证 `baselineManifest`，其中包含 `schemaManifest`、`dataChangeManifest`、`resourceReferenceManifest`。
- 本次源码 change set、SQL 目录、data ownership registry、resource registry。

schema 捕获规则：

- 从本地 DB 读取 `information_schema`，生成 `local-schema-fingerprint.json`，字段至少包括库名、表、字段、类型、长度、默认值、nullable、索引、唯一约束、外键、视图、函数、触发器。
- 与上一基线 `schema-manifest.json` 对比，生成 `schema-change-report.json`，分类为 `added-table`、`changed-column`、`added-index`、`dropped-object`、`definition-drift`。
- 每一个 schema 差异都必须绑定一个版本化 schema migration 文件和 migration manifest 条目。
- 差异无法绑定、SQL 缺失、SQL checksum 缺失、migration 顺序不明确、或本地结构与 migration 预期不一致时，构建失败。
- `smart-release` 发现本地 DB 存在未声明 schema 变化时必须 fail fast，提示补齐 migration，而不是继续复用缓存或发布应用。

必要数据捕获规则：

- 不允许对全库做猜测式同步，不允许把“本地多出来的数据”直接打包。
- 只允许通过 `data-ownership-registry` 声明的表、字段、自然键和 extractor 捕获必要业务数据变化。
- extractor 输出 `data-change-manifest.json`，按 `required-data`、`reference-only`、`environment-local`、`forbidden` 分类。
- `required-data` 必须绑定 data migration SQL 或结构化 data package；`reference-only` 只进入资源或引用校验；`environment-local` 不得进入发布包；`forbidden` 直接阻断构建。
- 本地 DB 存在 registry 未覆盖的表/字段变化时，`smart-release` 和 `data-release` 均失败，提示补 registry 或确认该变化不属于发布范围。

## 4. 组件级增量构建策略

### 4.1 组件边界

建议把发布组件固定为以下层级：

- `backend-runtime-base`：后端基础镜像、JDK、Maven、系统依赖。
- `backend-app`：`ruoyi-vue-pro` 后端应用产物。
- `frontend-admin`：`yudao-ui-admin-vue3` 管理端静态资源。
- `website`：展厅前端。
- `database-schema`：表结构、索引、约束、视图、存储过程等 schema 迁移。
- `required-data`：菜单、权限、字典、配置、审批矩阵版本、业务基础数据等必要数据。
- `resource-reference`：数据库文件引用、domain、bucket、object key、config_id、content hash 清单。
- `runtime-config-contract`：目标环境配置 schema 和必要配置项，不包含密钥值。

### 4.2 变更检测输入

每个组件生成独立 `componentHash`，至少包含：

- 组件源文件 hash。
- 构建描述文件 hash，例如 `pom.xml`、lockfile、Dockerfile、Vite 配置、Nginx 配置。
- 相关共享代码 hash。
- 构建工具版本，例如 JDK、Maven、Node、pnpm、Docker buildx。
- 环境无关构建参数 hash。
- 对应测试契约 hash。

### 4.3 缓存复用规则

- `smart-release` 只复用 manifest 中存在、checksum 通过、构建参数完全一致的产物。
- 缓存 key 应为 `componentName + componentHash + dependencyClosureHash + buildToolchainHash`。
- 缓存命中后必须读取缓存产物 sha256，与 baseline manifest 记录一致才可复用。
- 缓存缺失、baseline manifest 缺失、缓存 checksum 缺失或不一致时失败，并提示显式构建 `full-release` 重建基线。
- 未随包携带的产物必须来自 NAS 或制品库中的 immutable artifact cache，例如按 `artifactDigest` 固定路径存放的只追加缓存。
- 部署端只能按 manifest 中的 `artifactCacheUri`、`artifactDigest`、`sha256` 拉取缓存产物；不能读取构建机器本地缓存，也不能依赖目标服务器上一次部署残留的临时文件。
- artifact cache 不允许覆盖同 digest 产物；如果同一 digest 路径已有不同 sha256，缓存仓库进入冲突状态并阻断发布。
- artifact cache 的访问地址、认证方式和挂载位置由目标端或构建环境受控配置提供，manifest 只记录逻辑 cache profile 和 immutable artifact URI，不携带密钥。

### 4.4 构建跳过规则

- 未变化组件不执行构建，但要执行缓存校验和 manifest 重新绑定。
- `database-schema` 或 `required-data` 变化不触发前端构建，除非 manifest 声明了前端页面、路由、权限菜单依赖变化。
- `resource-reference` 变化不触发应用构建，除非资源字段结构、解析代码或展示逻辑变化。
- 组件跳过是 manifest 决策，不是脚本临时判断；所有跳过原因必须写入 `build-decisions.json`。

## 5. 后端模块级增量构建策略及依赖影响规则

### 5.1 模块模型

后端以 Maven reactor 模块为最小分析单位，建立 `backend-module-graph.json`：

- `moduleName`：Maven artifactId。
- `sourceRoots`：模块源码、资源、SQL、mapper XML。
- `directDependencies`：直接依赖模块。
- `reverseDependencies`：被哪些模块依赖。
- `apiSurfaceHash`：公开接口、DTO、RPC 契约、枚举、事件、配置属性、数据库 mapper contract。
- `runtimeResourceHash`：mapper XML、配置模板、resources 文件。
- `testScope`：模块单测、集成测试、受影响 API 测试。

### 5.2 影响规则

- 模块内部实现变化，且 `apiSurfaceHash` 未变：重建该模块和最终 `yudao-server` 聚合产物，运行该模块测试及直接调用链 smoke。
- 公开接口、DTO、枚举、事件、配置属性变化：重建该模块、所有反向依赖模块和最终聚合产物。
- `pom.xml` 依赖版本变化：重建该模块、反向依赖闭包和最终聚合产物；若父 POM 或 dependencyManagement 变化，后端全模块重建。
- mapper XML、实体字段、DO/Mapper 变化：关联 `database-schema` 变更检查；如果没有对应 schema migration，构建失败。
- 权限注解、菜单编码、路由权限码变化：关联 `required-data` 变更检查；如果没有对应菜单/权限数据迁移，构建失败。
- 配置属性新增或必填项变化：关联 `runtime-config-contract`；目标端缺配置时 precheck 失败。
- 删除模块、删除字段、删除 API：必须声明兼容性影响、数据迁移和 rollback 边界，否则 fail fast。

### 5.3 产物策略

当前后端运行形态仍以最终可部署应用产物为单位，例如 `yudao-server` jar 或镜像。模块级增量用于减少编译、测试和影响分析范围，不建议把部署产物拆成多个未成熟运行单元。

`module-build.json` 必须记录：

- 参与构建的模块列表。
- 跳过模块列表和跳过理由。
- 受影响依赖闭包。
- 运行过的测试命令和结果摘要。
- 最终 jar/image digest。

## 6. 数据库迁移与必要数据包策略

### 6.0 `data-ownership-registry`

required-data 必须先被 `data-ownership-registry` 定义边界；没有 registry 的表、字段或数据变化不得进入 `data-release`，也不得被 `smart-release` 顺手打包。

registry 建议文件为 `database/required-data/data-ownership-registry.json`，每条记录至少包含：

- `moduleName`：拥有该数据的业务模块，例如 system、infra、dcc、showroom、edhr。
- `tableName`：允许发布必要数据的表。
- `naturalKey`：跨环境稳定自然键，例如 `tenant_code + menu_code`、`dict_type + dict_value`、`config_key`、`business_code + version`。
- `tenantScope`：允许发布的租户范围，例如 `all-tenants`、`specific-tenant-codes`、`system-tenant-only`、`test-tenant-only`。
- `ownedFields`：发布系统拥有并允许写入的字段。
- `forbiddenOverwriteFields`：禁止覆盖的目标环境字段，例如业务状态、人工维护名称、文件 URL、审批结果、用户上传内容、运行时统计。
- `extractSql`：从本地 DB 抽取候选变化的 SQL，只能读取 registry 声明的表和字段。
- `verifySql`：部署后 readback 校验 SQL。
- `deletePolicy`：禁止物理删除、允许禁用、允许 tombstone 或需要人工审批。
- `resourceBinding`：该数据字段是否引用 MinIO/NAS 对象，引用时必须输出 resource reference。

执行规则：

- extractor 只能输出 registry 覆盖的数据；输出字段超出 `ownedFields` 时失败。
- `extractSql` 和 `verifySql` 缺失时，该 registry 条目不可用于 data-release。
- registry 未声明的表/字段即使在本地 DB 与基线不同，也只能进入 `unclassified-local-change` 报告，不能发布。
- 同一个表字段被多个模块声明拥有时构建失败，必须先拆清 ownership。
- required-data migration 必须引用 registry 条目 ID；无法回溯 ownership 的 data SQL 不允许执行。

### 6.1 schema migration

schema migration 覆盖表、字段、索引、约束、视图、函数、触发器等结构变化。

规则：

- 每个 schema SQL 必须版本化，例如 `VYYYYMMDD_NNN__description.sql`。
- SQL 必须幂等或具备严格前置检查：已存在目标结构且定义一致可记录为已满足；结构不一致时失败，不允许强行覆盖。
- 执行前计算 SQL sha256，写入执行历史；同版本 checksum 变化时失败。
- 代码检测到实体、mapper、XML、Liquibase/Flyway 类似迁移源变化但没有 SQL 时失败。
- schema 迁移必须先于 required-data 执行。

建议新增执行历史表或等价记录：

- `release_schema_history(release_id, version, description, checksum, executed_at, executor, target_environment, status, error_message)`。
- `release_data_history(release_id, version, data_scope, tenant_scope, checksum, executed_at, executor, target_environment, status, error_message)`。

### 6.2 required-data

required-data 覆盖没有它应用就无法正确运行的必要数据：

- 菜单、按钮权限、角色权限绑定。
- 字典类型和字典项。
- 系统配置、文件配置引用、流程定义元数据。
- DCC 审核矩阵确认版、审批路线版本。
- 展厅发布所需的产品/版本元数据，但不包含默认要避开的真实大文件实体。

规则：

- 必须用自然键或业务唯一键幂等 upsert，例如 `tenant_code + permission_code`、`dict_type + value`、`config_key`。
- 必须声明 `tenantScope`：`all-tenants`、`specific-tenant-codes`、`system-tenant-only`、`test-tenant-only`。
- 禁止默认按主键覆盖目标环境数据；主键只可作为 readback 结果，不作为跨环境写入依据。
- 禁止覆盖目标环境用户编辑字段，例如业务名称、审核状态、文件 URL、已发布版本，除非 migration 显式声明该字段由发布系统拥有。
- 删除必要数据必须使用软删除、禁用或 tombstone 策略，并可追溯；不得物理删除关键业务数据。
- required-data SQL 缺失、checksum 缺失、租户范围缺失、禁止覆盖规则缺失时失败。

### 6.3 执行与回滚

- 执行顺序由 `database/migrations.json` 和 `required-data/data-manifest.json` 固定，部署端不得自行排序。
- 每条迁移执行前检查历史表；未执行则执行，已执行且 checksum 一致则跳过并记录 `already_applied`，已执行但 checksum 不一致则失败。
- schema rollback 只支持明确写入 `rollback/` 的可逆迁移；不可逆变更必须在 manifest 标记 `irreversible=true` 并要求部署前人工确认。
- required-data 回滚优先使用补偿 SQL，例如恢复旧配置值、撤销菜单绑定、恢复启用状态；禁止把整库备份回灌当作普通发布回滚。

## 7. 发布阶段资源策略

### 7.1 原则

发布阶段默认 `resourcePayloadMode=reference-check-only`：只携带资源引用和校验计划，不搬运真实大文件。这样能避免每次发布都传 10000 个对象，同时保证代码、数据和文件引用不会错位。

### 7.2 资源引用清单

`resources/resource-reference-manifest.json` 必须记录：

- `sourceTable`、`sourceColumn`、`rowBusinessKey`：资源引用来自哪张表、哪个字段、哪条业务记录。
- `tenantCode` 或 `tenantIdReadback`：租户范围和只读核对值。
- `fileConfigIdReadback`、`storageProfileId`：数据库文件配置和逻辑存储 profile。
- `bucket`、`objectKey`、`objectVersion`。
- `urlDomain`、`expectedDomainPolicy`：URL 域名和目标端允许域策略。
- `size`、`sha256`、`contentType`、`lastModified`。
- `requiredForRelease`：是否为发布必需对象。

### 7.3 domain 与文件配置校验

- 发布包不能写死目标域名或 IP，只声明 `storageProfileId` 和 `expectedDomainPolicy`。
- 目标端 precheck 从本机受控配置读取实际 domain、endpoint、bucket、config_id，并与 manifest 的逻辑 profile 匹配。
- 数据库中引用的 URL 若指向未声明 domain、正式服 domain 漂移到测试服、测试服 domain 漂移到备份服，均失败。
- `infra_file_config` 的 id、bucket、endpoint、domain 与目标端 server config 不匹配时失败。
- 禁止自动改写 URL domain；如需迁移 domain，必须以 `data-release` 显式声明并通过 readback。

### 7.4 MinIO object 存在性校验

部署前和部署后都要对 `resource-reference-manifest.json` 做对象级校验：

- 对每个必需对象执行 HEAD/stat，确认 bucket、object key、size、etag 或 metadata。
- sha256 可直接取对象 metadata；若 metadata 缺失，发布阶段只允许在资源索引中读取已计算 sha256，不允许为了发布临时全量下载大文件计算。
- 对小对象可按阈值显式允许下载计算 sha256；阈值必须是配置项并写入 manifest。
- 缺对象、bucket 不匹配、sha256 不匹配、size 不匹配、无权限访问时失败。

### 7.5 新增文件引用的资源准备门禁

如果本次 schema migration、required-data 或业务数据引用了新增文件，而发布包仍采用 `resourcePayloadMode=reference-check-only`，发布包必须绑定资源准备结果：

- `resourceSnapshotId`：已完成备份/恢复资源快照 ID，证明本次引用对象已纳入资源 manifest。
- 或 `resourceDeltaPrepared=true` + `resourceDeltaId`：证明针对目标环境的资源 delta 已提前同步完成。

部署目标 precheck 必须检查：

- `resourceSnapshotId` 或 `resourceDeltaId` 存在于目标端资源执行历史。
- delta 状态为 `completed_verified`，不是 `planned`、`running`、`failed` 或 `partial`。
- 本次发布引用的所有新增对象都已同步到目标 MinIO，且 size/sha256 或既定快速校验字段匹配。
- `dbSnapshotId`、`resourceSnapshotId`、`packageId` 的关系一致。

缺少资源快照、资源 delta 未执行、执行结果未验证、目标 MinIO 缺对象或 checksum 不匹配时，部署前失败。该规则不要求发布阶段搬大文件，但把资源准备变成明确前置门禁，避免代码和数据先发布、文件对象后缺失。

## 8. 备份/恢复阶段资源增量策略

### 8.1 设计边界

大文件、多文件的实体同步属于备份/恢复职责，不属于普通发布职责。发布只保证引用一致；备份/恢复保证对象实体、数据库关系和 checksum 一致。

### 8.2 10000 文件场景

面对 10000 个文件时，禁止每次全量复制。应使用持久化 `resource-index` 和每次快照的 `resource-manifest` 做 delta：

- `resource-index`：目标环境长期维护的对象索引，按 `bucket + objectKey + size + sha256 + versionId` 建唯一记录。
- `resource-manifest`：某次数据库快照或业务快照引用到的资源集合。
- `delta`：由源 `resource-manifest` 与目标 `resource-index` 比较得到，分为 `copy`、`verify-only`、`tombstone`、`conflict`。

### 8.3 `resource-index` 字段

- `environmentCode`、`storageProfileId`、`bucket`、`objectKey`。
- `size`、`sha256`、`etag`、`versionId`、`contentType`。
- `firstSeenAt`、`lastVerifiedAt`、`lastBackupId`、`lastRestoreId`。
- `ownerTable`、`ownerBusinessKey`、`tenantCode`。
- `status`：`active`、`tombstoned`、`orphaned`、`conflict`。

### 8.4 `resource-manifest` 字段

- `resourceSnapshotId`、`dbSnapshotId`、`createdAt`、`sourceEnvironmentCode`。
- `databaseReferenceSetHash`：数据库引用集合 hash。
- `objects[]`：bucket、objectKey、size、sha256、contentType、tenantCode、owner business key、required flag。
- `deletedObjects[]`：仅记录 tombstone，不触发物理删除。

### 8.5 delta 同步规则

- `copy`：目标缺少对象或 sha256 不一致，复制后必须校验 size 和 sha256。
- `verify-only`：目标已有相同 sha256 对象，只做 HEAD/stat 和索引更新时间。
- `conflict`：相同 objectKey 但 sha256 不同，禁止覆盖，必须生成冲突报告并失败；除非后续实现显式版本化对象 key。
- `tombstone`：源快照已不再引用但目标仍存在，只标记索引状态，禁止物理删除 MinIO 对象。
- 所有 copy 操作必须可断点续传或可重试，但重试失败必须暴露；不得把失败对象从 delta 中移除。

### 8.6 数据库关系一致性

- 恢复前必须锁定 `dbSnapshotId` 与 `resourceSnapshotId` 的一致性，二者不匹配时失败。
- 恢复后从数据库重新抽取文件引用集合，计算 `databaseReferenceSetHash`，必须与 `resource-manifest` 一致。
- 数据库引用到的每个对象都必须在目标 MinIO 存在且 checksum 匹配。
- 目标 MinIO 有多余对象不阻塞恢复，但必须进入 `orphaned` 报告，不允许物理删除。

### 8.7 大文件 hash 策略

资源索引的 checksum 计算必须区分初次建索引和日常 delta，避免每次对 10000 个大文件全量下载、全量 hash。

初次建索引：

- 对尚未进入 `resource-index` 的对象计算 sha256，并写入对象 metadata 或资源索引。
- 初次索引可以分批、限速、断点执行；未完成前不能声明该 bucket/profile 已具备可用于发布门禁的完整索引。
- 初次索引结果必须生成 `resource-index-build-report.json`，记录对象数、总大小、失败对象、sha256 覆盖率。

日常 delta：

- 先使用 object metadata、size、etag、lastModified、versionId 和 prior sha256 做快速判定。
- 如果 `objectKey + size + etag/versionId + lastModified` 与索引一致，则判定为 `verify-only`，不重新下载大文件计算 sha256。
- 如果 size、etag、lastModified、versionId 任一变化，或对象缺 prior sha256，则标记为 `candidate-changed`，只对这些候选变化对象重新计算 sha256。
- 如果对象 metadata 中已有可信 sha256，可直接与索引比对；metadata sha256 与重新计算 sha256 冲突时进入 `conflict` 并失败。
- 不允许为了日常发布或日常 delta 对全量 10000 个对象重新下载计算 sha256。
- delta 报告必须分别统计 `verify-only`、`candidate-changed`、`rehashed`、`copied`、`conflict`、`failed` 数量。

## 9. 部署前 precheck、部署后 verify、rollback

### 9.1 precheck

部署前必须按 `precheck/precheck-plan.json` 执行：

- manifest schema、签名、checksum、包完整性校验。
- 目标端 server config schema 校验；目标环境逻辑标识、存储 profile、Docker profile、release root、data root 必须匹配。
- 禁止项扫描：硬编码 IP、密钥、未声明 endpoint、未声明 bucket、包外文件引用。
- 应用端口、容器名、数据盘挂载、磁盘容量、MinIO 连通性、数据库连通性、权限。
- schema migration 历史检查：版本、checksum、执行状态。
- required-data 历史和租户范围检查。
- 资源引用检查：domain、file_config、bucket、object key、size、sha256。
- 组件缓存检查：未随包携带的产物必须在目标可访问缓存中存在且 digest 匹配。

任一 precheck 失败不得进入部署阶段。

### 9.2 deploy

- 部署顺序建议为：precheck -> 上传/绑定产物 -> 数据库 schema -> required-data -> 应用容器切换 -> 资源引用 readback -> verify。
- 数据库 schema 和 required-data 必须在可记录事务边界内执行；不能事务化的大迁移必须写明分段检查点。
- 应用切换应保留上一版本 release slot，便于快速回滚。

### 9.3 verify

部署后必须按 `verify/verify-plan.json` 执行：

- 后端健康检查、关键 API smoke、数据库版本 readback。
- 前端静态资源 checksum、版本号或构建 ID readback。
- 权限菜单、字典、配置、必要业务数据 readback。
- 文件配置、domain、MinIO object 引用 readback。
- 对本次变化组件运行最小 E2E 或人工可复现验证清单；涉及前端路径时必须用 Playwright 真实用户路径。

verify 失败时发布状态为 `deployed_not_verified`，不得标记成功。

### 9.4 rollback

- 应用回滚：切回上一 release slot 或上一镜像 digest，回滚后重新执行健康检查和关键 API smoke。
- schema rollback：只执行 manifest 中明确声明的 rollback SQL；不可逆 schema 变更不得自动回滚。
- required-data rollback：执行补偿 SQL，不能用整库覆盖代替普通发布回滚。
- 资源回滚：发布阶段未搬运大文件时通常只回滚引用数据；备份/恢复阶段的对象 delta 只做 tombstone 状态调整，不物理删除对象。
- rollback 本身也要写执行历史和 verify 结果。

## 10. 分阶段落地计划与验收门禁

### 阶段 1：发布包契约和 manifest 校验

交付：

- 定义 `manifest.json` schema、目录结构、checksum 生成和禁止项扫描。
- 发布工具仅能读取 manifest 驱动行为，不允许脚本自行猜测。

验收门禁：

- 缺 manifest、缺字段、checksum 不匹配、包外文件、硬编码 IP、密钥样式字符串均能 fail fast。
- `smart-release` 在无 baseline manifest 时失败，不自动 full-release。

### 阶段 2：组件级构建缓存

交付：

- 建立组件 hash、依赖闭包 hash、build toolchain hash。
- 支持 `full-release` 生成基线缓存，`smart-release` 复用未变化组件。

验收门禁：

- 仅前端变化时不重建后端。
- 仅 required-data 变化时不重建应用。
- 删除缓存或篡改缓存 checksum 时 `smart-release` 失败。

### 阶段 3：后端模块影响分析

交付：

- Maven module graph、api surface hash、reverse dependency closure。
- mapper/entity 与 schema migration 关联检查。
- 权限注解与 required-data 关联检查。

验收门禁：

- 模块内部实现变化只触发受影响模块测试和最终聚合产物重建。
- DTO/API/POM 父级变化能扩大到反向依赖闭包或全模块。
- 结构变化没有 SQL、权限变化没有 required-data 时失败。

### 阶段 4：数据库迁移和必要数据包

交付：

- schema history、data history、迁移 manifest、租户范围和禁止覆盖规则。
- data-release 独立执行路径。

验收门禁：

- 同版本 checksum 变化失败。
- required-data 缺租户范围失败。
- 跨环境主键覆盖失败。
- 已执行且 checksum 一致的迁移只记录 `already_applied`，不重复破坏数据。

### 阶段 5：发布阶段资源引用一致性

交付：

- resource-reference-manifest、domain policy、storage profile precheck。
- MinIO object HEAD/stat、size、sha256 或索引校验。

验收门禁：

- 发布包不带真实大文件也能发现缺对象、错 domain、错 bucket、错 config_id。
- 目标端配置不匹配失败。
- 不自动改写 URL 或上传缺失对象。

### 阶段 6：备份/恢复资源 delta

交付：

- resource-index、resource-manifest、delta plan、sha256 校验、tombstone 策略。
- 绑定数据库快照和资源快照的一致性校验。

验收门禁：

- 10000 文件仅新增少量对象时，只复制新增或变化对象。
- 相同 objectKey 不同 sha256 报 conflict 并失败。
- 恢复后数据库引用集合 hash 与资源 manifest 一致。
- 删除策略只产生 tombstone，不物理删除 MinIO 对象。

### 阶段 7：precheck、verify、rollback 闭环

交付：

- 部署前门禁、部署后 verify、应用 rollback、数据补偿和状态记录。

验收门禁：

- precheck 失败不得部署。
- verify 失败不得标记成功。
- rollback 后必须重新 verify。
- 所有状态写入发布历史，能追溯到 packageId、manifest checksum、操作者和目标环境逻辑标识。

## 11. 明确禁止项

- 禁止 `smart-release` 因缓存缺失、manifest 缺失、checksum 缺失而静默全量重建。
- 禁止跳过 manifest、SQL、required-data、资源引用、目标配置、checksum、执行历史校验。
- 禁止在发布逻辑、发布包或构建缓存 key 中写死正式服、测试服、备份服 IP；IP 只能作为服务器侧配置项或文档事实。
- 禁止发布包内携带 SSH 密码、数据库密码、MinIO access key、私钥、token、生产密钥。
- 禁止发布阶段为了“修好”引用而自动改写 URL domain、bucket、config_id 或上传缺失对象。
- 禁止用主键跨环境覆盖必要数据，禁止覆盖目标环境非发布系统拥有字段。
- 禁止缺 schema SQL 时继续发布依赖新表新字段的代码。
- 禁止缺 required-data SQL 时继续发布依赖新菜单、权限、字典、配置的代码。
- 禁止物理删除 MinIO 对象；删除只能记录 tombstone 或 orphaned 状态，后续清理必须另走受控归档与审批流程。
- 禁止把备份/恢复大文件 delta 失败伪装成发布成功。
- 禁止把测试服、备份服目标配置不匹配当作警告继续发布。

## 12. 待 reviewer 重点审查的问题

- manifest schema 是否足够覆盖当前 IntRuoyi 后端、管理端、Website、数据库、MinIO 和运行控制台的真实边界。
- 后端模块影响分析是否需要先接入 Maven reactor 的真实模块图，还是先以组件级增量落地。
- required-data 的“发布系统拥有字段”需要按模块建立白名单，否则 upsert 容易扩大覆盖范围。
- sha256 的来源需要统一：对象 metadata、resource-index、备份快照生成时计算三者必须有优先级和冲突处理规则。
- 现有备份/恢复脚本是否已有 resource-index 雏形，后续实现应复用还是迁移。

## Reviewer-required Changes Addressed

- 本地数据库手工改表/改数据捕获：已新增 `3.4 构建前 release-intake`，要求读取本地 DB schema fingerprint，与基线 schema manifest 对比生成 schema change report；每个差异必须绑定版本化 schema migration，未绑定则 build fail；必要数据只能通过 registry/extractor/data change manifest 分类捕获，未声明变化会让 `smart-release` fail fast。
- required-data 可执行边界：已新增 `6.0 data-ownership-registry`，明确模块、表、自然键、租户范围、发布系统拥有字段、禁止覆盖字段、提取 SQL、校验 SQL、删除策略和资源绑定；没有 registry 的表/字段不得进入 `data-release`。
- 不搬真实大文件时的目标缺对象防护：已新增 `7.5 新增文件引用的资源准备门禁`，要求新增文件引用必须绑定已完成的 `resourceSnapshotId` 或 `resourceDeltaPrepared=true` 的同步结果；目标 precheck 检查资源快照或 delta 已在目标 MinIO 完成并验证。
- 大文件 hash 策略：已新增 `8.7 大文件 hash 策略`，区分初次建索引和日常 delta；初次索引计算 sha256，日常 delta 使用 metadata/size/etag/lastModified/prior sha256 快速判定，只对候选变化对象重新计算 sha256，禁止每次全量下载/全量 hash。
- 缓存复用位置：已在 `4.3 缓存复用规则` 补充，未随包携带的产物必须来自 NAS 或制品库中的 immutable artifact cache，不能依赖构建机器本地缓存，也不能依赖目标服务器临时残留；部署端按 manifest 拉取并校验 sha256/digest。
