# Build Release Intake Report-only Spec

## 1. 目标

在不改变现有 `build-release` 执行路径的情况下，生成本地变化报告：

- 源码 change set。
- MySQL schema fingerprint 和差异。
- required-data 分类。
- resource reference 清单。
- 汇总结果。

本规格只覆盖构建行为。部署行为由 `deploy-precheck-report-only-spec.md` 覆盖。

## 2. 命令

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File script/release/run-release-intake.ps1 `
  -RepoRoot <repo> `
  -BaselineManifestPath <manifest> `
  -LocalDatabaseConfigPath <db-config> `
  -DataOwnershipRegistryPath <registry> `
  -OutputDir <out>\intake `
  -Mode report-only
```

## 3. 数据库连接配置

`LocalDatabaseConfigPath` 示例：

```json
{
  "driver": "mysql",
  "host": "127.0.0.1",
  "port": 3306,
  "database": "ruoyi-vue-pro",
  "usernameEnv": "INTRUOYI_INTAKE_DB_USER",
  "passwordEnv": "INTRUOYI_INTAKE_DB_PASSWORD",
  "readOnly": true
}
```

规则：

- 密码只从环境变量读取。
- 配置文件不保存密码。
- Phase 1 不连接远程测试服、备份服或正式服数据库。

## 4. change-set.json

```json
{
  "repoRoot": "...",
  "capturedAt": "...",
  "sourceRepos": [
    {
      "name": "ruoyi-vue-pro",
      "commit": "...",
      "branch": "int_main",
      "dirtyFiles": [],
      "sourceHash": "sha256:..."
    }
  ],
  "components": [
    {
      "componentName": "backend-app",
      "changed": true,
      "changeReasons": ["source-dirty"]
    }
  ]
}
```

## 5. local-schema-fingerprint.json

采集：

- `information_schema.tables`
- `information_schema.columns`
- `information_schema.statistics`
- `information_schema.key_column_usage`
- `information_schema.views`

不采集：

- procedure。
- function。
- trigger。
- event。

输出：

```json
{
  "databaseName": "ruoyi-vue-pro",
  "capturedAt": "...",
  "schemaHash": "sha256:...",
  "tables": [],
  "views": []
}
```

## 6. schema-change-report.json

```json
{
  "status": "passed|warning|failed",
  "baselineManifestId": "...",
  "schemaDriftCount": 1,
  "changes": [
    {
      "changeType": "added-column",
      "objectType": "column",
      "tableName": "system_menu",
      "columnName": "example",
      "currentDefinitionHash": "sha256:...",
      "baselineDefinitionHash": null,
      "migrationBinding": null,
      "blockingCandidate": true,
      "message": "Column exists locally but no migration binding was found."
    }
  ]
}
```

Phase 1：

- `blockingCandidate=true` 只报告，不阻断 `build-release`。

## 7. data-change-manifest.json

```json
{
  "status": "passed|warning|failed",
  "registryVersion": "1.0",
  "changes": [
    {
      "classification": "required-data",
      "registryEntryId": "system-menu",
      "tableName": "system_menu",
      "naturalKeyValue": {
        "permission": "system:user:list"
      },
      "changedFields": ["name", "status"],
      "tenantScope": "all-tenants",
      "migrationBinding": null,
      "blockingCandidate": true
    },
    {
      "classification": "unclassified-local-change",
      "tableName": "dcc_controlled_file",
      "reason": "No registry entry owns this table."
    }
  ]
}
```

分类：

- `required-data`
- `reference-only`
- `environment-local`
- `forbidden`
- `unclassified-local-change`

Phase 1：

- 不生成 data SQL。
- 只输出分类报告。

## 8. resource-reference-manifest.json

```json
{
  "manifestVersion": "1.0",
  "capturedAt": "...",
  "referenceSetHash": "sha256:...",
  "references": [
    {
      "sourceTable": "infra_file",
      "sourceColumn": "url",
      "rowBusinessKey": "config_id=28,path=showroom/example.png",
      "tenantCode": null,
      "fileConfigIdReadback": 28,
      "storageProfileId": "minio-yudao-default",
      "bucket": "yudao",
      "objectKey": "showroom/example.png",
      "urlDomain": "http://127.0.0.1:9000/yudao",
      "expectedDomainPolicy": "target-profile-domain",
      "size": null,
      "sha256": null,
      "contentType": null,
      "requiredForRelease": true,
      "resourcePreparedStatus": "unknown"
    }
  ]
}
```

Phase 1：

- 只从本地数据库解析 URL。
- 不连接 MinIO。
- 不检查目标环境。
- 不备份或复制全量历史文件。

## 9. intake-result.json

```json
{
  "status": "passed|warning|failed",
  "mode": "report-only",
  "buildBehavior": "build-release",
  "createdAt": "...",
  "schemaDriftCount": 1,
  "requiredDataChangeCount": 2,
  "unclassifiedLocalChangeCount": 1,
  "resourceReferenceCount": 3,
  "blockingCandidateCount": 2,
  "reports": {
    "changeSet": "change-set.json",
    "schemaFingerprint": "local-schema-fingerprint.json",
    "schemaChangeReport": "schema-change-report.json",
    "dataChangeManifest": "data-change-manifest.json",
    "resourceReferenceManifest": "resource-reference-manifest.json"
  },
  "errors": [],
  "warnings": []
}
```

Phase 1 状态规则：

- 工具运行异常：`failed`。
- 报告成功但存在 blocking candidate：`warning`。
- 无异常、无 blocking candidate：`passed`。

## 10. 错误码

- `INTAKE_DB_CONFIG_MISSING`
- `INTAKE_DB_READONLY_CONNECTION_FAILED`
- `INTAKE_BASELINE_MANIFEST_MISSING`
- `INTAKE_SCHEMA_CAPTURE_FAILED`
- `INTAKE_SCHEMA_DRIFT_UNDECLARED`
- `INTAKE_DATA_REGISTRY_MISSING`
- `INTAKE_DATA_REGISTRY_INVALID`
- `INTAKE_DATA_UNOWNED`
- `INTAKE_RESOURCE_REFERENCE_PARSE_FAILED`
- `INTAKE_OUTPUT_WRITE_FAILED`

Phase 1 中这些错误码可以出现在 `warnings` 或 `errors`，但只有工具级异常导致命令失败。
