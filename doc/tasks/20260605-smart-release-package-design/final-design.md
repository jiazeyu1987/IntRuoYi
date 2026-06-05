# IntRuoyi Smart Release 最终发布方案

## 1. 目标

本方案同时解决两个问题：

- 更快打包：没有变化的组件、模块、SQL、必要数据、资源清单不重复构建、导出或上传。
- 更稳发布：表结构、必要数据、资源引用变化必须在构建前被捕获并进入发布契约；测试服、备份服部署前能发现缺 SQL、缺数据、缺资源、目标配置不匹配等问题。

核心原则：发布包由 manifest 驱动；未声明变化不得发布；缺少前置条件必须 fail fast；不得静默降级为全量构建，也不得跳过校验。

## 2. 发布职责边界

发布流程负责：

- 后端、管理前端、Website 构建与部署。
- 数据库 schema migration。
- 菜单、权限、字典、配置、审批矩阵、必要业务基础数据等 required-data。
- 文件配置、URL domain、bucket、object key、MinIO 对象存在性的引用一致性检查。

备份/恢复流程负责：

- 数据库快照和恢复。
- MinIO/NAS 大文件实体的全量索引、增量同步和恢复。
- 文件对象与数据库引用关系的一致性校验。

发布阶段默认不搬运 DCC/展厅等真实大文件。若本次数据引用新增文件，发布包必须绑定已完成的 `resourceSnapshotId` 或 `resourceDeltaId`，证明目标环境文件实体已由备份/恢复链路增量同步并校验完成。

## 3. 发布包类型

- `full-release`：显式全量基线构建。用于首次发布、缓存重建、重大依赖升级。不能由 `smart-release` 自动降级产生。
- `smart-release`：日常默认模式。先做变更捕获和 manifest 校验，只构建变化组件，未变化产物从 NAS/制品库 immutable cache 复用。
- `data-release`：只发布 schema migration 和 required-data，不构建应用镜像。
- `resource-check-only`：只检查数据库文件引用、目标文件配置、domain、bucket、MinIO 对象，不搬真实文件。
- `backup-restore-resource-delta`：备份/恢复专用资源增量包，不作为普通发布包默认类型。

## 4. 构建前 Release Intake

所有 `full-release`、`smart-release`、`data-release` 在生成发布包前必须执行 `release-intake`。

`release-intake` 要做三类捕获：

- 源码变更：后端、前端、Website、Dockerfile、配置模板、构建工具版本。
- 本地数据库 schema 变更：读取 `information_schema` 生成 `local-schema-fingerprint.json`，与上一基线 `schema-manifest.json` 对比。
- 必要数据变更：通过 `data-ownership-registry` 定义的 extractor 生成 `data-change-manifest.json`。

门禁：

- 每个 schema 差异必须绑定版本化 migration SQL；未绑定、checksum 缺失、顺序不明确，构建失败。
- 本地数据库存在未声明 schema drift，`smart-release` 失败，提示补 migration。
- 必要数据只能从 registry 声明的表、字段、自然键抽取；未分类本地数据变化不得进入发布包。
- 资源引用变化必须生成 `resource-reference-manifest.json`；新增文件引用必须绑定资源准备结果。

## 5. 增量构建策略

组件级：

- 后端未变：不重新 `mvn package`，不重建 backend image，只复用已验证 backend artifact。
- 管理前端未变：不跑 Vite build，不重建 frontend image。
- Website 未变：不重新构建 Website dist。
- schema/required-data 变化：不触发应用构建，除非 manifest 声明代码依赖。
- 资源引用变化：不触发应用构建，除非资源字段结构或展示逻辑变化。

后端模块级：

- 当前后端仍以 `yudao-server.jar` 和 backend 镜像为部署单位。
- 模块级增量只用于减少 Maven 编译、测试和影响分析范围，不把 DCC/MES/展厅拆成独立服务。
- 模块内部实现变化：编译变化模块和最终聚合产物。
- DTO/API/枚举/事件/配置属性变化：编译反向依赖闭包和最终聚合产物。
- 父 POM、dependencyManagement、公共模块变化：后端全模块重建。
- mapper/entity/schema 相关变化没有 SQL migration 时构建失败。

缓存复用：

- 复用产物必须来自 NAS/制品库 immutable artifact cache，不依赖构建机器本地缓存或目标服务器残留文件。
- manifest 必须记录 `artifactCacheUri`、`artifactDigest`、`sha256`、`size`、构建参数 hash、依赖闭包 hash。
- 缓存缺失或 digest 不匹配时，`smart-release` 失败，提示显式运行 `full-release` 重建基线。

## 6. 数据库与必要数据

schema migration：

- 使用版本化 SQL，例如 `VYYYYMMDD_NNN__description.sql`。
- SQL 必须幂等或具备严格前置检查。
- 执行历史写入 `release_schema_history`；同版本 checksum 变化直接失败。
- schema migration 先于 required-data 执行。

required-data：

- 必须由 `data-ownership-registry` 声明：模块、表、自然键、租户范围、发布系统拥有字段、禁止覆盖字段、提取 SQL、校验 SQL、删除策略。
- 禁止按主键跨环境覆盖。
- 禁止覆盖目标环境人工维护字段、业务状态、文件 URL、审批结果、用户上传内容，除非 registry 明确声明发布系统拥有。
- required-data 执行历史写入 `release_data_history`。

删除策略：

- schema 删除、字段删除、数据禁用必须声明兼容性影响和 rollback/补偿边界。
- required-data 默认只能软删除、禁用或 tombstone；不得物理删除关键业务数据。

## 7. 资源引用与大文件

发布阶段默认 `resourcePayloadMode=reference-check-only`。

`resource-reference-manifest.json` 必须记录：

- 来源表、字段、业务自然键、租户范围。
- `fileConfigIdReadback`、`storageProfileId`、bucket、object key、object version。
- URL domain、目标 domain policy。
- size、sha256、contentType、lastModified。
- 是否为本次发布必需对象。

部署前和部署后必须检查：

- 目标 `infra_file_config` 与 storage profile 匹配。
- 数据库 URL 不指向错误环境 domain。
- MinIO bucket/object 存在。
- size/sha256 或 resource-index 中已验证 checksum 匹配。

新增文件引用门禁：

- 如果发布包不携带真实文件，必须声明 `resourceSnapshotId` 或 `resourceDeltaPrepared=true + resourceDeltaId`。
- 目标端必须确认该资源快照或 delta 已完成并验证，状态为 `completed_verified`。
- 缺对象、缺资源快照、delta 未验证、checksum 不匹配时部署前失败。

大文件增量：

- 初次建立 `resource-index` 时可分批计算 sha256，并写入索引或对象 metadata。
- 日常 delta 先用 object metadata、size、etag、lastModified、versionId、prior sha256 快速判定。
- 只有候选变化对象才重新计算 sha256。
- 10000 个文件只新增少量对象时，只复制新增或变化对象；相同 object key 不同 sha256 视为 conflict，禁止覆盖。
- 删除只记录 tombstone/orphaned，不物理删除 MinIO 对象。

## 8. 部署门禁

precheck 必须验证：

- manifest schema、checksum、签名、包完整性。
- 目标环境逻辑配置：server config、storage profile、Docker profile、release root、data root、MinIO 容器、磁盘挂载。
- 禁止项扫描：硬编码 IP、密钥、未声明 endpoint、包外文件引用。
- schema/data 历史、checksum、租户范围。
- 资源引用、file config、domain、bucket、object、checksum。
- 未随包携带产物的 artifact cache 可访问且 digest 匹配。

verify 必须验证：

- 后端健康检查、关键 API、数据库版本 readback。
- 前端和 Website 静态资源版本或 checksum readback。
- 菜单、权限、字典、配置、required-data readback。
- 文件配置、domain、MinIO 对象引用 readback。
- 涉及前端路径时使用 Playwright 真实用户路径。

verify 失败时状态为 `deployed_not_verified`，不得标记发布成功。

rollback：

- 应用回滚到上一 release slot 或上一镜像 digest。
- schema rollback 只执行 manifest 明确声明的 rollback SQL。
- required-data 使用补偿 SQL。
- 资源回滚不物理删除对象，只回滚引用或 tombstone 状态。

## 9. 分阶段实施顺序

1. 发布包 manifest 契约和禁止项扫描。
2. `release-intake`：schema fingerprint、schema-change-report、data ownership registry、data-change-manifest。
3. 组件级 smart-release 缓存和 immutable artifact cache。
4. 数据库 schema/data migration history。
5. 发布阶段资源引用一致性和 resource-check-only。
6. 备份/恢复 resource-index、resource-manifest、resource-delta。
7. 后端 Maven 模块影响分析。
8. Runtime Control UI 集成：展示 changeSet、复用产物、缺失 SQL/数据/资源门禁、资源 delta 状态。

## 10. 禁止项

- 禁止 `smart-release` 因缓存缺失自动全量重建。
- 禁止缺 SQL、缺 data registry、缺 resource manifest 继续构建或部署。
- 禁止写死正式服、测试服、备份服 IP 到发布逻辑。
- 禁止发布包携带 SSH 密码、数据库密码、MinIO access key、私钥、token。
- 禁止自动改写 URL domain、bucket、config_id 或自动上传缺失对象来掩盖问题。
- 禁止用本地全库数据覆盖测试服或备份服。
- 禁止每次对 10000 个大文件全量复制或全量下载 hash。
- 禁止物理删除 MinIO 对象。

## 11. 放行结论

该方案可作为后续实施基线。它不承诺“任何本地变化都自动发布成功”，而是要求所有表结构、必要数据、资源引用变化先被 `release-intake` 捕获并进入 manifest。未声明变化会在构建阶段失败；目标缺资源或配置不匹配会在部署前失败；通过门禁的发布包才能进入测试服或备份服部署。
