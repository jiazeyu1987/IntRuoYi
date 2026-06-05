# Smart Release 数据库与资源设计子方案

## 1. 范围与结论摘要

本文件只覆盖长期 Smart Release 的数据库 schema、required-data、资源引用、大文件/多文件增量、备份恢复与部署门禁设计。它补齐发布包 manifest 之外的数据与资源执行契约，目标是让表结构、必要数据、资源引用变化在构建前被捕获，在部署前被证明，在部署后可回读验证，而不是在部署中途通过全库覆盖、全桶 mirror 或人工补 SQL 才暴露问题。

结论：

- 作为长期设计，本方案足以支撑“表结构/数据/资源变化不导致部署中途失败”和“大文件增量”，前提是 schema history、data ownership registry、resource-index/resource-delta、备份恢复门禁都实现并纳入 manifest executor。
- 当前 `script/deploy/publish-int-ruoyi.ps1` 仍是 v0 发布链路：它可以 fail fast 发现部分缺失项，但仍依赖全库 dump、required SQL 固定清单、MinIO 全量 mirror。当前实现本身不足以支撑稳定 smart-release 与 DCC 10000 文件增量。
- 主要 blocker：迁移工具选型与历史表落地、required-data registry 首版条目、resource-index 首次建立与存储位置、resource-delta 执行器、恢复演练证据、现有 `with-data` 全库/全桶发布向 manifest executor 的迁移计划。

## 2. 当前数据库/资源发布链路问题和证据

### 2.1 全库 dump 与远端重置会把业务数据风险推迟到部署阶段

证据：

- `script/deploy/publish-int-ruoyi.ps1:2795-2823` 在构建包时对本地 `ruoyi-vue-pro` 执行 `mysqldump --databases`，并生成 `DROP DATABASE` / `CREATE DATABASE` 的 `reset-db.sql`。
- `script/deploy/publish-int-ruoyi.ps1:3044-3065` 部署时删除远端 MySQL 数据目录，并导入 `reset-db.sql` 与整库 dump。

问题：

- 表结构变化、必要数据变化和业务数据变化混在一个 dump 里，无法在构建前区分 schema migration、required-data 与环境业务数据。
- 远端全库替换会覆盖目标环境业务数据，无法满足“禁止覆盖业务数据”和“测试租户真实数据路径”的长期要求。
- 任一 dump、导入、post-import 失败都会发生在远端容器和数据目录已被重置之后，恢复边界过晚。

长期方向：

- Smart Release 默认禁止全库覆盖。schema 由版本化 migration 执行，required-data 由 registry 限定字段幂等写入，业务数据只由备份/恢复链路处理。

### 2.2 required SQL 是脚本硬编码清单，缺少 registry、history、checksum 与租户边界

证据：

- `script/deploy/publish-int-ruoyi.ps1:2405-2411` 将 required SQL 固定为 5 个 `sql/mysql/*.sql` 文件。
- `script/deploy/publish-int-ruoyi.ps1:2467-2491` 只检查固定文件是否存在并复制到 `required-sql`。
- `script/deploy/publish-int-ruoyi.ps1:2514-2522` 部署后逐个执行 SQL，但没有 release data history、自然键验证、owned/forbidden 字段检查或幂等证明。

问题：

- 新增必要数据时容易遗漏脚本清单，遗漏会在构建或部署阶段才暴露。
- 同一 SQL 被修改后没有 checksum 历史约束，无法判断“同版本不同内容”。
- SQL 可以覆盖目标环境字段，缺少发布系统拥有字段与禁止覆盖字段边界。

长期方向：

- required-data 必须先进入 `data-ownership-registry`，再生成 `RequiredDataSet` manifest，并写入 `release_data_history`。

### 2.3 MinIO 当前是全桶 mirror，不能支撑 DCC 10000 文件增量

证据：

- `script/deploy/publish-int-ruoyi.ps1:2825-2833` 构建包时使用 `mc mirror --overwrite src/yudao /snapshot/yudao` 导出本地 `yudao` 桶。
- `script/deploy/publish-int-ruoyi.ps1:3027-3039` 部署时使用 `mc mirror --overwrite` 从包或本地同步到目标 `yudao` 桶。
- `script/deploy/publish-int-ruoyi.ps1:2066-2079` `with-data` 包强制要求 MySQL dump、MinIO snapshot 和 DCC object inventory 同时存在。

问题：

- 少量新增文件也会扫描或同步整个 bucket，DCC 文件增长到 10000 个后成本不可控。
- `--overwrite` 容易让目标同 key 不同内容被覆盖，无法表达 conflict、tombstone、orphaned。
- 普通发布阶段承担了大文件实体搬运职责，和最终方案中“发布只校验引用，备份/恢复处理大文件实体”的边界冲突。

长期方向：

- 普通发布使用 `resourcePayloadMode=reference-check-only`，只消费已经完成并验证的 `resourceDeltaId` 或 `resourceSnapshotId`。
- 大文件复制、删除标记和恢复由 resource-delta-service 与 backup/restore 流程负责。

### 2.4 当前 DCC inventory 能验证引用，但仍依赖全量快照

证据：

- `script/deploy/publish-int-ruoyi.ps1:2129-2157` 从 DCC 多张表收集 `file_id` 到 `infra_file` 的引用。
- `script/deploy/publish-int-ruoyi.ps1:2214-2262` 逐个检查 snapshot 文件是否存在，并计算 sha256 写入 `manifest/dcc-object-inventory.json`。
- `script/deploy/publish-int-ruoyi.ps1:2089-2104` 部署前验证 inventory 中列出的 snapshot 文件和 sha256。

价值：

- 已经有 DCC 引用枚举、文件存在性、hash 校验的原型。

不足：

- inventory 的来源是全量 MinIO snapshot，不是 resource-index/resource-delta。
- 只覆盖 DCC 当前列举字段，不是统一 ResourceReference contract。
- 没有目标环境 resource-index readback，不能证明“目标已经拥有相同对象且未被覆盖”。

### 2.5 展厅/文件配置已有保护检查，但应上升为资源门禁契约

证据：

- `script/deploy/publish-int-ruoyi.ps1:1088-1144` 为 `infra_file_config.id=28` 和 `showroom/%` URL 生成 post-import 检查，发现仍指向 `127.0.0.1:9000` 或未绑定目标 domain 时失败。

价值：

- 该检查体现了 fail-fast 和 protected resource 思路。

不足：

- 这是 post-import SQL，不是部署前 manifest/resource precheck。
- 不应通过发布脚本自动改 URL、自动换 bucket 或自动绑定 config 来掩盖漂移。长期应在 precheck 阶段发现目标 profile 与引用不一致并阻断。

## 3. Schema Migration 契约

### 3.1 Manifest 字段

每个 schema migration 必须在 manifest 的 `database.schemaMigrations[]` 中声明：

| 字段 | 要求 |
|---|---|
| `version` | 全局唯一，建议 `VYYYYMMDD_NNN`，同版本只允许一个 checksum |
| `description` | 可读说明，必须能对应业务/模块变更 |
| `file` | 包内 SQL 路径，必须被 manifest checksum 覆盖 |
| `sha256` | SQL 内容 checksum，部署前重新计算 |
| `order` | 执行顺序，必须连续、无重复 |
| `idempotencyMode` | `precheck` / `native-idempotent` / `repeatable-readonly`，禁止默认假设幂等 |
| `precheckSql` | 执行前验证目标状态、权限、对象存在性、数据风险 |
| `verifySql` | 执行后 readback 验证目标对象定义 |
| `rollbackFile` | 可逆变更必填，补偿 SQL 也必须 checksum |
| `irreversible` | 不可逆变更必须显式为 `true`，并绑定恢复门禁 |
| `affectedObjects` | 表、列、索引、约束、视图清单 |

### 3.2 History 表

建议新增发布专用 history 表，不复用业务表：

```sql
CREATE TABLE release_schema_history (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  package_id VARCHAR(128) NOT NULL,
  environment_code VARCHAR(32) NOT NULL,
  version VARCHAR(64) NOT NULL,
  checksum CHAR(71) NOT NULL,
  description VARCHAR(255) NOT NULL,
  execution_order INT NOT NULL,
  status VARCHAR(32) NOT NULL,
  irreversible BIT NOT NULL DEFAULT b'0',
  affected_objects JSON NOT NULL,
  executed_at DATETIME NOT NULL,
  verified_at DATETIME NULL,
  rollback_file VARCHAR(512) NULL,
  error_message TEXT NULL,
  UNIQUE KEY uk_release_schema_env_version (environment_code, version)
);
```

规则：

- `environment_code + version` 已存在且 checksum 不同，立即失败：`MIGRATION_CHECKSUM_CHANGED`。
- 已成功执行的版本不得重新执行；repeatable migration 必须单独使用 `repeatable` 命名和 checksum 策略。
- history 写入必须和 migration 执行在同一事务边界内；MySQL DDL 隐式提交的对象必须记录 `started/running`，失败后由 verify 标记不一致并阻断继续。

### 3.3 Precheck

deploy-precheck 在执行任何 SQL 前必须验证：

- manifest schema 合法、SQL 文件存在、sha256 匹配。
- 目标 DB engine、字符集、时区、用户权限满足 migration 要求。
- `release_schema_history` 存在且 schema version 支持；不存在时只允许 bootstrap migration，且必须在 manifest 声明。
- 目标现有 history 无 checksum 冲突、无失败未处理记录。
- 目标 `information_schema` fingerprint 与 baseline 或 expected pre-state 匹配；未声明 drift 失败。
- 删除字段、改类型、删除索引、重建大表等高风险操作必须有备份/恢复证据和人工批准标记。

### 3.4 Verify

post-verify 必须执行每个 migration 的 `verifySql`，并额外检查：

- `release_schema_history.status = completed_verified`。
- `affectedObjects` 在 `information_schema` 中定义与 manifest expected hash 匹配。
- 后端关键 API 和 mapper/entity 依赖字段可读写。
- 不存在未声明新增/删除的表、列、索引或视图。

### 3.5 Rollback 与不可逆变更

可逆变更：

- rollback 只执行 manifest 声明的 `rollbackFile`。
- rollback SQL 也必须有 precheck、verify 和 checksum。
- rollback 后写入 rollback operation history，不删除原 migration history。

不可逆变更：

- `irreversible=true` 不代表允许冒险执行；它代表普通 rollback 不可用。
- 必须绑定 `dbSnapshotId`、恢复点、恢复负责人、恢复窗口、RTO/RPO 或明确 blocker。
- 删除字段、收缩字段长度、物理删除表、不可恢复数据转换，默认阻断；若确需执行，采用 expand-and-contract：先新增兼容结构和双写/回填验证，经过至少一个已验证发布周期后再移除旧结构。

## 4. Required-data 契约

### 4.1 Data Ownership Registry

required-data 必须由 `data-ownership-registry` 声明后才能进入发布包：

```json
{
  "entryId": "system-menu-permission",
  "moduleName": "system",
  "tableName": "system_menu",
  "tenantScope": "all-tenants",
  "naturalKey": ["tenant_code", "permission"],
  "ownedFields": ["name", "permission", "type", "status"],
  "forbiddenOverwriteFields": ["id", "creator", "create_time", "updater", "update_time"],
  "extractSql": "...",
  "verifySql": "...",
  "deletePolicy": "disable-only"
}
```

registry 规则：

- 每个 required-data set 必须绑定一个 registry entry。
- `ownedFields` 与 `forbiddenOverwriteFields` 不能重叠。
- 同一表同一字段在同一 tenant scope 下只能有一个 owner。
- `extractSql` 只能读取 registry 声明字段和自然键字段。
- 禁止以跨环境自增主键作为写入依据；主键只能作为目标环境 readback 结果，不进入匹配条件。

### 4.2 自然键与租户范围

支持的租户范围：

- `global`：全局配置，不含租户字段；必须证明目标全局唯一。
- `all-tenants`：每个租户都应存在；执行前枚举目标租户，逐租户生成自然键。
- `tenant-code-list`：manifest 明确列出租户 code；缺租户失败。
- `single-tenant`：manifest 指定一个租户 code；只允许测试租户或目标授权租户。

自然键要求：

- 自然键必须稳定、可读、跨环境一致，例如 `tenant_code + permission`、`tenant_code + dict_type + value`。
- 自然键在目标环境必须唯一；不唯一时失败：`REQUIRED_DATA_NATURAL_KEY_CONFLICT`。
- 自然键字段本身原则上不可更新；确需修改时必须作为 delete+insert 或 tombstone+new key 处理。

### 4.3 Owned / Forbidden 字段

owned 字段：

- 发布系统可以写入、更新和 verify 的字段。
- SQL 必须显式列出字段，不允许 `INSERT INTO table VALUES (...)`。

forbidden 字段：

- 发布系统不得覆盖，包括但不限于 `id`、审计字段、业务状态、审批结果、用户上传内容、文件 URL、目标环境 endpoint、人工维护配置。
- 执行前后应计算 forbidden 字段 readback hash；变化即失败。

特殊字段：

- 文件 URL、bucket、domain、`infra_file_config.id=28` 等资源绑定字段默认 forbidden，除非有明确资源迁移任务和人工批准。

### 4.4 幂等执行

required-data SQL 必须满足：

- 用自然键匹配目标行。
- 只写 owned 字段。
- 多次执行结果一致。
- 缺少目标租户、自然键冲突、forbidden 字段冲突时失败。
- 删除策略默认 `disable-only` 或 `tombstone-only`，禁止物理删除业务数据。

建议 history 表：

```sql
CREATE TABLE release_data_history (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  package_id VARCHAR(128) NOT NULL,
  environment_code VARCHAR(32) NOT NULL,
  data_set_id VARCHAR(128) NOT NULL,
  registry_entry_id VARCHAR(128) NOT NULL,
  tenant_scope VARCHAR(64) NOT NULL,
  checksum CHAR(71) NOT NULL,
  affected_rows INT NOT NULL DEFAULT 0,
  status VARCHAR(32) NOT NULL,
  executed_at DATETIME NOT NULL,
  verified_at DATETIME NULL,
  error_message TEXT NULL,
  UNIQUE KEY uk_release_data_env_set (environment_code, data_set_id)
);
```

同 `data_set_id` checksum 改变必须失败，不能悄悄重跑。

## 5. 资源契约

### 5.1 ResourceReference

`resource-reference-manifest.json` 记录数据库引用，不代表携带文件实体：

| 字段 | 要求 |
|---|---|
| `sourceTable` / `sourceColumn` | 引用来源，例如 DCC 文件列、`infra_file.url` |
| `rowBusinessKey` | 业务自然键，不能只写自增 id |
| `tenantCode` | 可为空；有租户表必须填写 |
| `fileConfigIdReadback` | 从 DB 回读的配置 id |
| `storageProfileId` | 逻辑存储 profile，不写密钥 |
| `bucket` / `objectKey` / `objectVersion` | 对象身份，URL 只能作为 readback 字段 |
| `urlDomain` / `expectedDomainPolicy` | 用于检查 domain 漂移 |
| `size` / `sha256` / `contentType` / `lastModified` | 可用时必须填写；缺 sha256 时必须绑定 index 证明 |
| `requiredForRelease` | 本次发布必需对象必须被 delta/snapshot 覆盖 |

规则：

- 资源引用以 `bucket + objectKey + versionId/sha256` 为准，不以 URL 字符串作为唯一身份。
- 发现 URL 指向错误环境 domain 时 fail fast，禁止自动改 URL。
- 资源引用变化只触发 resource precheck，不触发应用构建，除非 manifest 声明代码依赖变化。

### 5.2 ResourceIndex

`resource-index` 是某环境某 storage profile 的对象索引：

```json
{
  "indexVersion": "1.0",
  "environmentCode": "backup",
  "storageProfileId": "minio-yudao-default",
  "bucket": "yudao",
  "objects": [
    {
      "objectKey": "dcc/example.pdf",
      "size": 123,
      "sha256": "sha256:...",
      "etag": "...",
      "versionId": "",
      "contentType": "application/pdf",
      "lastModified": "...",
      "status": "active",
      "lastVerifiedAt": "..."
    }
  ],
  "checksum": "sha256:..."
}
```

规则：

- 首次 index 可以分批建立，但未完成 index 不能作为发布门禁依据。
- 日常 delta 只对候选变化对象重新计算 sha256。
- index 自身必须有 checksum、生成时间、环境、bucket、storage profile。

### 5.3 ResourceSnapshot

`resource-snapshot` 绑定一次 DB snapshot 或业务引用集合：

- `resourceSnapshotId`
- `dbSnapshotId`
- `sourceEnvironmentCode`
- `databaseReferenceSetHash`
- `resourceIndexId`
- `objects`
- `deletedObjects`
- `createdAt`
- `checksum`

规则：

- snapshot 描述“某次数据库引用需要哪些对象”，不是复制命令。
- DB snapshot 与 ResourceSnapshot 必须能互相追溯；恢复时二者必须匹配。
- deleted objects 只记录 tombstone，不物理删除。

### 5.4 ResourceDelta

`resource-delta` 是从源 snapshot 到目标 index 的可执行增量计划：

| 字段 | 说明 |
|---|---|
| `resourceDeltaId` | 全局唯一 |
| `sourceResourceSnapshotId` | 来源 snapshot |
| `targetEnvironmentCode` | 目标环境 |
| `targetResourceIndexId` | 目标 index 基线 |
| `copyObjects` | 目标缺失或需要新增版本的对象 |
| `verifyOnlyObjects` | 目标已有且 checksum 匹配的对象 |
| `tombstoneObjects` | 源 DB 不再引用，但目标保留的对象 |
| `conflictObjects` | 同 key 不同 checksum 或策略不明对象 |
| `status` | `planned` / `running` / `completed_verified` / `failed` / `partial` / `conflict` |
| `checksum` | delta plan checksum |

普通发布只接受 `completed_verified`。`partial`、`conflict`、`failed` 都必须阻断部署。

## 6. DCC 10000 文件场景

### 6.1 增量识别

输入：

- 源 DB 生成的 DCC ResourceReference 集合。
- 源 resource-index 或本次 snapshot。
- 目标 resource-index。

流程：

1. 用 DCC 业务引用枚举出本次所需对象集合，覆盖 `dcc_controlled_file`、stamp、review、signature、template、temporary file 等现有脚本已识别的文件列。
2. 按 `bucket + objectKey + versionId` 与目标 index 比对。
3. 目标无对象：加入 `copyObjects`。
4. 目标对象 size、etag、lastModified、versionId、sha256 全匹配：加入 `verifyOnlyObjects`。
5. 元数据有差异：只对该候选对象重新计算 sha256。
6. 同 key 不同 sha256：加入 `conflictObjects`，禁止覆盖。
7. 源 DB 不再引用但目标存在：加入 `tombstoneObjects`，不物理删除。

效果：

- 10000 个历史文件中只新增 3 个文件时，delta 只复制 3 个新对象，其他对象只做 index readback 或抽样 verify。
- 只有 metadata 差异对象需要重新 hash，不全量下载或全量 hash。

### 6.2 修改对象处理

推荐策略：

- DCC 文件内容变更应生成新的 `objectKey` 或新的 `versionId`，旧对象保留。
- 若业务必须复用同一 `objectKey`，manifest 必须声明 `replacePolicy=explicit-versioned-replace`，并绑定源 sha256、目标旧 sha256、恢复对象版本和人工批准。
- 未声明 replace policy 的同 key 不同 hash 一律 fail fast。

禁止：

- 禁止发布阶段 `mc mirror --overwrite` 覆盖同 key 对象。
- 禁止发现缺对象后自动从本地上传。

### 6.3 删除对象处理

删除只影响引用和索引状态：

- DB 引用删除或禁用后，resource-delta 记录 `tombstoneObjects`。
- 目标 MinIO/NAS 对象不物理删除，至少保留到备份保留期结束。
- 恢复时如果 DB snapshot 仍引用该对象，tombstone 对象必须可重新标记 active。

### 6.4 引用关系校验

deploy-precheck：

- 每个 DCC file reference 必须能从业务自然键解析到 `infra_file`。
- `infra_file.path` 必须能解析为安全 objectKey，禁止空路径、`..`、绝对路径。
- 每个 `requiredForRelease=true` 对象必须在 resource-delta proof 中为 `copyObjects` 或 `verifyOnlyObjects`，且 delta 状态为 `completed_verified`。

post-verify：

- 重新读取 DCC 业务引用和 `infra_file`，生成 referenceSetHash。
- referenceSetHash 必须与 manifest expected hash 或执行后 expected hash 匹配。
- 对本次新增/修改对象逐个 HEAD/size/sha256 验证；历史 verifyOnly 对象按 index checksum 验证，必要时抽样 HEAD。

### 6.5 恢复

恢复必须按一致性顺序执行：

1. 选择 `dbSnapshotId + resourceSnapshotId` 组合。
2. 恢复 DB snapshot 到目标。
3. 根据 ResourceSnapshot 检查目标 resource-index。
4. 对缺失对象执行 resource-delta copy。
5. 对 tombstone 但 DB 仍引用的对象恢复 active 标记。
6. 运行 DCC reference readback 和对象 checksum verify。

若 DB 已恢复但资源 delta 失败，状态必须是 `restored_db_resource_incomplete`，禁止标记恢复成功。

## 7. 发布阶段与备份/恢复阶段职责边界

发布阶段负责：

- manifest、artifact、schema migration、required-data 和 resource reference 校验。
- 执行 schema migration 与 required-data。
- 消费已完成的 `resourceDeltaId` / `resourceSnapshotId` 证明。
- 部署后 readback，确认 DB 引用、file config、domain、bucket、object metadata 与 manifest 匹配。

发布阶段不负责：

- 不导出或导入全库业务数据。
- 不对 DCC/展厅全量文件做 bucket mirror。
- 不自动上传缺失对象。
- 不自动改写 URL、bucket、config_id 或 endpoint。

备份/恢复阶段负责：

- DB snapshot、恢复点、保留策略、恢复演练。
- MinIO/NAS resource-index 首次建立、增量更新、delta copy、tombstone 管理。
- `dbSnapshotId` 与 `resourceSnapshotId` 的一致性证明。
- 灾难恢复时的对象补齐和 checksum verify。

边界规则：

- 普通发布前只检查资源 delta proof，不执行大文件同步。
- 备份/恢复可以执行资源复制，但必须留下 `completed_verified` 证据供发布消费。
- 全库恢复属于 recovery，不属于 smart-release deploy。

## 8. Deploy-precheck 与 Post-verify 数据/资源门禁

### 8.1 deploy-precheck 必须检查

数据库：

- manifest `database.schemaMigrations[]` 和 `requiredDataSets[]` schema 合法。
- SQL 文件存在且 sha256 匹配。
- `release_schema_history`、`release_data_history` 存在且版本支持。
- 目标 history 无 checksum 冲突、无失败未处理记录。
- 目标 schema fingerprint 与 migration pre-state 匹配。
- 不可逆 migration 已绑定可用 `dbSnapshotId`、恢复证据和人工批准。

required-data：

- registry 文件存在、checksum 匹配、entry 唯一。
- 每个 data set 都有 registry entry。
- 目标租户存在且租户范围匹配。
- 自然键在目标环境唯一。
- SQL 只写 owned 字段，不包含 forbidden 字段。
- forbidden 字段执行前 readback hash 已记录。

资源：

- `resourcePayloadMode` 与 packageType 匹配。
- 新增或变化资源引用已绑定 `resourceSnapshotId` 或 `resourceDeltaId`。
- resource delta 状态为 `completed_verified`，checksum 匹配。
- 目标 `storageProfileId`、bucket、domain policy 与 manifest 匹配。
- `infra_file_config.id=28` 等受保护配置未漂移。
- `showroom/%` 和 DCC 对象 URL 不指向错误环境 domain。
- 目标 resource-index 完成且覆盖所有 required objects。

v0 兼容门禁：

- legacy `with-data` 包可以继续检查 dump、MinIO snapshot、DCC inventory 是否存在，但不得作为 v1 smart-release 成功条件。

### 8.2 post-verify 必须检查

数据库：

- 每个 migration 的 `verifySql` 通过。
- schema history 与 manifest version/checksum/status 匹配。
- 无未声明 schema drift。

required-data：

- 每个 data set 的 `verifySql` 通过。
- owned 字段值与 expected hash 匹配。
- forbidden 字段执行前后 hash 未变化。
- release_data_history 为 `completed_verified`。

资源：

- DB readback 的 ResourceReference 集合与 expected referenceSetHash 匹配。
- 目标 file config、domain、bucket、objectKey 与 storage profile 匹配。
- 本次 copyObjects 逐个 size/sha256 匹配。
- verifyOnlyObjects 的 index checksum 与 target index 匹配。
- DCC 关键真实用户路径可读取文件；涉及前端路径时由 Playwright 登录后验证，不通过 API 绕过。

失败状态：

- precheck 失败：不部署。
- deploy 后 verify 失败：状态为 `deployed_not_verified`，不得标记测试通过或 promote。
- resource verify 失败：不得自动补传，必须回到 resource-delta 阶段处理。

## 9. Fail-fast 规则

必须失败并停止：

- manifest 缺 schema migration、required-data registry、resource manifest 或 checksum。
- 同 migration version checksum 变化。
- 目标 schema drift 未声明。
- required-data 无 owner、自然键冲突、目标租户缺失、SQL 写 forbidden 字段。
- 资源 delta 缺失、未验证、checksum 不匹配。
- 目标缺对象、同 key 不同 sha256、resource-index 未完成。
- file config、domain、bucket、URL 指向错误环境。
- 不可逆 migration 缺少恢复证据。
- artifact cache 缺失或 digest 不匹配。

明确禁止：

- 禁止自动上传缺失对象。
- 禁止自动改 URL、bucket、config_id、endpoint。
- 禁止 smart-release 自动降级 full-release。
- 禁止普通发布全量覆盖数据库。
- 禁止普通发布全桶 `mc mirror --overwrite`。
- 禁止物理删除 MinIO/NAS 对象。
- 禁止吞掉 SQL、MinIO、checksum、history、verify 异常后返回成功。

## 10. 可测试 BDD/TDD 验收点

### AC-DR-01 Schema migration checksum 冲突必须阻断

BDD: Given 目标 `release_schema_history` 已存在 `V20260605_001` 且 checksum 为 A, When manifest 声明同 version checksum 为 B, Then deploy-precheck 返回 `MIGRATION_CHECKSUM_CHANGED` 且不执行 SQL。

TDD: 先写 precheck 单测构造 history checksum 冲突并断言失败，再实现 checksum 比对。

### AC-DR-02 未声明 schema drift 不得构建 v1 smart-release

BDD: Given local schema fingerprint 相比 baseline 多一个未绑定 migration 的列, When 生成 smart-release manifest, Then manifest validation 失败并返回 `INTAKE_SCHEMA_DRIFT_UNDECLARED`。

TDD: 先写 schema-change-report fixture 失败用例，再实现 drift-to-migration binding 校验。

### AC-DR-03 不可逆 migration 缺恢复证据必须阻断

BDD: Given migration `irreversible=true` 且 manifest 未绑定 `dbSnapshotId`, When deploy-precheck 运行, Then 返回 `MIGRATION_RECOVERY_EVIDENCE_MISSING`。

TDD: 先写不可逆 migration precheck 失败用例，再实现恢复证据校验。

### AC-DR-04 Required-data 没有 registry entry 必须阻断

BDD: Given manifest 含 `requiredDataSetId=system-menu-20260605` 但 registry 无对应 entry, When deploy-precheck 运行, Then 返回 `REQUIRED_DATA_REGISTRY_ENTRY_MISSING`。

TDD: 先写 registry lookup 失败用例，再实现 entry 强绑定。

### AC-DR-05 Required-data 自然键冲突必须阻断

BDD: Given 目标租户中同一自然键匹配两行, When required-data precheck 运行, Then 返回 `REQUIRED_DATA_NATURAL_KEY_CONFLICT` 且不执行 data SQL。

TDD: 先写目标 readback fixture 包含重复自然键，再实现唯一性检查。

### AC-DR-06 Required-data 不得覆盖 forbidden 字段

BDD: Given required-data SQL 或 manifest 声明写入 `creator/create_time/url`, When validator 扫描 data set, Then 返回 `REQUIRED_DATA_FORBIDDEN_FIELD_WRITE`。

TDD: 先写 SQL AST 或 structured data fixture 命中 forbidden 字段，再实现字段白名单校验。

### AC-DR-07 缺资源对象不得自动上传

BDD: Given resource reference 需要 `dcc/a.pdf` 但目标 index 缺失且 resource-delta 未包含 copy proof, When deploy-precheck 运行, Then 返回 `DEPLOY_RESOURCE_OBJECT_MISSING`，且无 MinIO upload 命令被执行。

TDD: 先写执行器 spy 断言 upload 调用次数为 0，再实现 fail-fast 分支。

### AC-DR-08 ResourceDelta 未 verified 不得部署

BDD: Given manifest 绑定 `resourceDeltaId=delta-1` 且状态为 `partial`, When deploy-precheck 运行, Then 返回 `DEPLOY_RESOURCE_DELTA_NOT_VERIFIED`。

TDD: 先写 delta status matrix 测试，仅 `completed_verified` 通过。

### AC-DR-09 DCC 10000 文件只处理新增/修改/删除候选对象

BDD: Given 源 snapshot 有 10000 个 DCC 对象且目标 index 已有 9998 个完全匹配对象，新增 2 个对象, When resource-delta-service 生成计划, Then `copyObjects=2`、`verifyOnlyObjects=9998`、不会执行全桶 mirror。

TDD: 先写 10000 对象 fixture 和 mirror 禁用断言，再实现 index diff。

### AC-DR-10 同 key 不同 sha256 必须进入 conflict

BDD: Given 源和目标都有 `dcc/a.pdf` 但 sha256 不同且无 replace policy, When 生成 resource delta, Then 该对象进入 `conflictObjects`，delta 状态为 `conflict`。

TDD: 先写冲突对象用例，再实现同 key hash 冲突分类。

### AC-DR-11 删除对象只 tombstone 不物理删除

BDD: Given 目标 index 中 `dcc/old.pdf` 不再被源 DB 引用, When 生成 resource delta, Then 对象进入 `tombstoneObjects`，不调用 MinIO delete。

TDD: 先写 MinIO delete spy 断言 0 次，再实现 tombstone-only。

### AC-DR-12 资源 URL domain 漂移必须阻断

BDD: Given `infra_file_config.id=28` 或 `showroom/%` URL 指向 `127.0.0.1:9000`, When deploy-precheck 运行, Then 返回 `DEPLOY_RESOURCE_DOMAIN_MISMATCH`，不进入部署。

TDD: 先写 file config readback fixture，再把现有 post-import 检查前移到 precheck。

### AC-DR-13 恢复必须同时验证 DB snapshot 与 ResourceSnapshot

BDD: Given DB snapshot 已恢复但 ResourceSnapshot 中一个 required object 缺失, When restore verify 运行, Then 状态为 `restored_db_resource_incomplete` 且恢复不成功。

TDD: 先写 restore verify 缺对象用例，再实现 DB/resource 双门禁。

### AC-DR-14 v1 smart-release 不得执行全库 reset/import

BDD: Given packageType 为 `smart-release` 且 manifestVersion 为 `1.0`, When manifest executor 部署, Then 不执行 `DROP DATABASE`、不删除远端 MySQL data dir、只执行 manifest 声明 migration/data。

TDD: 先写 executor command log 断言不含 reset/import，再实现 v1 执行路径。

### AC-DR-15 post-verify 失败不得标记 tested

BDD: Given schema/data 执行完成但 resource readback checksum 不匹配, When post-verify 运行, Then release 状态为 `deployed_not_verified`，`mark-tested` 被拒绝。

TDD: 先写状态机测试，再实现 verify gate。

### AC-DR-16 legacy with-data 包不得冒充 v1 资源增量证明

BDD: Given 包只包含 legacy MinIO snapshot 和 DCC inventory，没有 `resourceDeltaProofPath`, When v1 deploy-precheck 运行, Then 返回 `DEPLOY_RESOURCE_DELTA_PROOF_MISSING`。

TDD: 先写 legacy package fixture，再实现 v0/v1 分流。

## 11. Blocker 清单

必须先解决：

- 选择 schema migration 执行方式：继续自定义 SQL executor，还是引入 Flyway/Liquibase。无论选型如何，都必须落地 checksum history、precheck、verify、rollback。
- 建立首版 `data-ownership-registry`，至少覆盖菜单、权限、字典、配置、DCC 必要基础数据、审批矩阵相关 required-data。
- 确认 required-data 的自然键与租户 code 来源，禁止使用跨环境主键。
- 建立 `resource-index` 存储位置、索引更新任务、checksum 计算策略和失败重试策略。
- 完成 DCC ResourceReference 字段清单并纳入统一 resource manifest，不再只依赖脚本内 hard-coded SQL。
- 明确 resource-delta-service 的执行位置、凭据来源、日志与 proof 文件格式。
- 完成 DB snapshot 与 ResourceSnapshot 的恢复演练证据；没有 restore test 之前，不得声称灾备就绪。
- 制定现有 `with-data` 全库 dump / 全桶 mirror 到 v1 manifest executor 的迁移路径；迁移前 v0 只能作为兼容链路，不作为 smart-release 达标依据。

## 12. 最终判断

本设计从契约层面把 schema、required-data、resource reference、resource-index、resource-snapshot、resource-delta、备份恢复和部署门禁拆清楚，并明确禁止自动上传缺失对象、自动改 URL、自动全量覆盖数据库。因此，在这些组件实现并通过 AC-DR-01 到 AC-DR-16 验收后，可以支撑：

- 表结构变化在构建前绑定 migration，在部署前通过 history/checksum/precheck 验证，不再部署中途才失败。
- 必要数据变化通过 registry、自然键、owned/forbidden 字段和幂等 SQL 进入 manifest，不覆盖业务数据。
- 资源引用变化通过 resource-delta proof 和 target resource-index 证明，不靠发布阶段全桶 mirror。
- DCC 10000 文件场景只处理新增、修改、删除候选对象，冲突 fail fast，可按 snapshot+delta 恢复。

但在 blocker 未完成前，当前仓库现有发布脚本仍不能被视为已经具备这些能力。短期可以保留 v0 兼容发布，但所有 v1 Smart Release 放行判断必须以本文件的契约和验收点为准。
