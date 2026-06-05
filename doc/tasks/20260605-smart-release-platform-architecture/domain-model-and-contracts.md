# Smart Release 领域模型与数据契约

## 1. 领域对象

### ReleasePackage

发布包的顶层对象。

关键字段：

- `packageId`
- `packageType`
- `manifestVersion`
- `createdAt`
- `createdBy`
- `sourceRepos`
- `baselineManifestId`
- `changeSetId`
- `artifactSetId`
- `databasePlanId`
- `resourcePlanId`
- `targetRequirements`
- `precheckPlanId`
- `verifyPlanId`
- `rollbackPlanId`
- `manifestChecksum`

不允许：

- 密钥。
- 明文 IP。
- 本地绝对临时路径作为目标执行依据。

### ChangeSet

构建前变化清单。

分类：

- `code`
- `backendModule`
- `frontendAdmin`
- `website`
- `schema`
- `requiredData`
- `resourceReference`
- `runtimeConfigContract`

每个 change item 必须包含：

- `changeType`
- `source`
- `owner`
- `hashBefore`
- `hashAfter`
- `requiresBuild`
- `requiresMigration`
- `requiresResourcePrepared`
- `blockingReason`

### Artifact

可复用或随包携带的产物。

字段：

- `artifactId`
- `componentName`
- `artifactType`
- `artifactCacheUri`
- `includedInPackage`
- `sha256`
- `size`
- `digest`
- `buildCacheKey`
- `sourceHash`
- `dependencyClosureHash`
- `buildToolchainHash`
- `createdByPackageId`

规则：

- `includedInPackage=false` 时必须有 `artifactCacheUri`。
- 只能从 immutable artifact cache 读取。
- digest 不匹配阻断部署。

### SchemaMigration

表结构迁移。

字段：

- `version`
- `description`
- `file`
- `sha256`
- `order`
- `idempotencyMode`
- `precheckSql`
- `verifySql`
- `rollbackFile`
- `irreversible`
- `affectedObjects`

规则：

- 同版本 checksum 变化失败。
- 删除字段、改类型、删除索引必须声明风险和回滚边界。

### RequiredDataSet

必要数据迁移。

字段：

- `dataSetId`
- `moduleName`
- `registryEntryId`
- `tenantScope`
- `naturalKey`
- `ownedFields`
- `forbiddenOverwriteFields`
- `file`
- `sha256`
- `verifySql`
- `rollbackFile`
- `resourceBindings`

规则：

- 没有 registry entry 不允许执行。
- 不允许跨环境主键覆盖。
- 不允许覆盖 forbidden 字段。

### ResourceReference

数据库中引用的文件对象。

字段：

- `sourceTable`
- `sourceColumn`
- `rowBusinessKey`
- `tenantCode`
- `fileConfigIdReadback`
- `storageProfileId`
- `bucket`
- `objectKey`
- `objectVersion`
- `urlDomain`
- `expectedDomainPolicy`
- `size`
- `sha256`
- `contentType`
- `lastModified`
- `requiredForRelease`

### ResourceSnapshot

某次数据库快照或业务快照对应的资源集合。

字段：

- `resourceSnapshotId`
- `dbSnapshotId`
- `sourceEnvironmentCode`
- `databaseReferenceSetHash`
- `objects`
- `deletedObjects`
- `createdAt`
- `checksum`

### ResourceDelta

从源资源集合到目标资源索引的增量计划。

字段：

- `resourceDeltaId`
- `sourceResourceSnapshotId`
- `targetEnvironmentCode`
- `status`
- `copyObjects`
- `verifyOnlyObjects`
- `tombstoneObjects`
- `conflictObjects`
- `startedAt`
- `finishedAt`
- `verifiedAt`

允许状态：

- `planned`
- `running`
- `completed_verified`
- `failed`
- `partial`
- `conflict`

普通发布只接受 `completed_verified`。

### EnvironmentProfile

目标环境逻辑配置。

字段：

- `environmentCode`
- `serverConfigId`
- `storageProfileId`
- `dockerProfileId`
- `releaseRoot`
- `dataRoot`
- `minioContainerName`
- `diskMount`
- `diskDevice`
- `configVersion`

实际 IP 可存在于受控配置和运维文档中，但不得写入发布包逻辑。

### OperationEvidence

发布过程证据。

字段：

- `operationId`
- `packageId`
- `step`
- `status`
- `startedAt`
- `finishedAt`
- `logPath`
- `summary`
- `errorCode`
- `evidenceFiles`

## 2. Manifest 契约

### 顶层 manifest

```json
{
  "manifestVersion": "1.0",
  "packageId": "rel-20260605-001",
  "packageType": "smart-release",
  "createdAt": "2026-06-05T00:00:00+08:00",
  "createdBy": "runtime-control",
  "baselineManifestId": "rel-previous",
  "sourceRepos": [],
  "changeSet": {},
  "artifacts": [],
  "database": {},
  "resources": {},
  "targetRequirements": {},
  "precheckPlan": {},
  "verifyPlan": {},
  "rollbackPlan": {},
  "forbiddenFieldsCheck": {},
  "manifestChecksum": "sha256:..."
}
```

规则：

- 所有随包文件必须在 manifest 或子 manifest 声明。
- manifest 声明的文件必须存在。
- manifest checksum 覆盖所有子 manifest 和 artifact checksum。
- 部署端不支持 `manifestVersion` 时失败。

### release-intake 输出

```text
intake/
  change-set.json
  local-schema-fingerprint.json
  schema-change-report.json
  data-change-manifest.json
  resource-reference-manifest.json
  intake-result.json
```

`intake-result.json` 必须包含：

- `status`
- `blockingIssues`
- `warnings`
- `schemaDriftCount`
- `unownedDataChangeCount`
- `resourceReferenceCount`
- `resourcePreparedStatus`

### data-ownership-registry

```json
{
  "registryVersion": "1.0",
  "entries": [
    {
      "entryId": "system-menu-permission",
      "moduleName": "system",
      "tableName": "system_menu",
      "naturalKey": ["tenant_code", "permission"],
      "tenantScope": "all-tenants",
      "ownedFields": ["name", "permission", "type", "status"],
      "forbiddenOverwriteFields": ["creator", "create_time"],
      "extractSql": "...",
      "verifySql": "...",
      "deletePolicy": "disable-only"
    }
  ]
}
```

规则：

- `extractSql` 只能读取 registry 声明字段。
- `ownedFields` 与 `forbiddenOverwriteFields` 不能重叠。
- 同一字段只能有一个 owner。

### resource-index

```json
{
  "indexVersion": "1.0",
  "environmentCode": "backup",
  "storageProfileId": "minio-yudao",
  "objects": [
    {
      "bucket": "yudao",
      "objectKey": "dcc/example.pdf",
      "size": 123,
      "sha256": "abc",
      "etag": "etag",
      "versionId": "",
      "contentType": "application/pdf",
      "firstSeenAt": "",
      "lastVerifiedAt": "",
      "status": "active"
    }
  ]
}
```

规则：

- 初次索引允许分批生成。
- 未完成索引不能用于发布门禁。
- 日常 delta 只对候选变化对象重新计算 sha256。

## 3. 数据库表建议

### release_package_history

记录发布包生命周期。

字段建议：

- `id`
- `package_id`
- `manifest_version`
- `package_type`
- `manifest_checksum`
- `baseline_manifest_id`
- `created_by`
- `created_at`
- `status`

### release_operation_history

记录每次操作。

字段建议：

- `id`
- `operation_id`
- `package_id`
- `environment_code`
- `action`
- `status`
- `requested_by`
- `started_at`
- `finished_at`
- `summary`
- `log_path`

### release_schema_history

记录 schema migration。

字段建议：

- `id`
- `package_id`
- `version`
- `checksum`
- `target_environment`
- `status`
- `executed_at`
- `error_message`

### release_data_history

记录 required-data migration。

字段建议：

- `id`
- `package_id`
- `data_set_id`
- `registry_entry_id`
- `tenant_scope`
- `checksum`
- `target_environment`
- `status`
- `executed_at`
- `error_message`

### release_resource_delta_history

记录资源 delta。

字段建议：

- `id`
- `resource_delta_id`
- `resource_snapshot_id`
- `target_environment`
- `status`
- `copy_count`
- `verify_only_count`
- `conflict_count`
- `checksum`
- `started_at`
- `finished_at`
- `verified_at`

## 4. 兼容现有链路

当前 `release-manifest.json` 可作为 manifest v0。

迁移规则：

- v0 包只能走现有兼容部署。
- v1 包必须走 manifest 校验器。
- Runtime Control 展示时应区分 `legacyPackage` 与 `manifestDrivenPackage`。
- promote 到 backup/prod 时，v0 包继续按现有 tested/restore gate；v1 包额外校验 intake、artifact、schema/data/resource gates。
