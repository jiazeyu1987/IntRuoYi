# Manifest v1 Contract Draft

## 1. 文件名

建议 Phase 1 使用：

- `manifest.json`：v1 顶层 manifest。
- `legacy-release-manifest.json`：如果需要保留当前 `release-manifest.json` 原样，可在 v1 生成时另存 legacy 副本。

过渡期允许：

- 旧包继续只有 `release-manifest.json`。
- 新包可以同时包含 `release-manifest.json` 和 `manifest.json`。

## 2. 顶层字段

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `manifestVersion` | string | 是 | 固定 `1.0` |
| `packageId` | string | 是 | 全局唯一 |
| `packageType` | enum | 是 | `full-release` / `smart-release` / `data-release` / `resource-check-only` |
| `createdAt` | string | 是 | ISO 时间 |
| `createdBy` | string | 是 | 构建发起人或系统 |
| `baselineManifestId` | string | 条件必填 | `smart-release` 必填 |
| `sourceRepos` | array | 是 | 后端、前端、Website 来源 |
| `changeSet` | object | 是 | 变化摘要 |
| `artifacts` | array | 是 | 产物清单 |
| `database` | object | 是 | schema/data 计划 |
| `resources` | object | 是 | 资源引用计划 |
| `targetRequirements` | object | 是 | 目标环境逻辑要求 |
| `precheckPlan` | object | 是 | 部署前门禁 |
| `verifyPlan` | object | 是 | 部署后校验 |
| `rollbackPlan` | object | 是 | 回滚边界 |
| `forbiddenFieldsCheck` | object | 是 | 禁止项扫描 |
| `manifestChecksum` | string | 是 | `sha256:<hex>` |

## 3. 枚举

### packageType

- `full-release`
- `smart-release`
- `data-release`
- `resource-check-only`

Phase 1 不启用：

- `backup-restore-resource-delta`

该类型属于备份/恢复后续阶段。

### environmentCode

Manifest 只允许逻辑值：

- `test`
- `prod`
- `backup`
- `release`

不得写具体 IP。

## 4. sourceRepos

```json
[
  {
    "name": "ruoyi-vue-pro",
    "pathRole": "backend",
    "commit": "abc",
    "branch": "int_main",
    "dirty": true,
    "dirtySummaryHash": "sha256:..."
  }
]
```

规则：

- `dirty=true` 允许 report-only，但必须在 manifest 中显式记录。
- 后续 blocking 阶段可决定是否禁止 dirty。

## 5. artifacts

```json
[
  {
    "artifactId": "backend-image",
    "componentName": "backend-app",
    "artifactType": "docker-image-tar",
    "path": "backend/image.tar",
    "includedInPackage": true,
    "artifactCacheUri": null,
    "sha256": "sha256:...",
    "size": 123,
    "digest": "sha256:...",
    "buildCacheKey": "backend-app:...",
    "sourceHash": "sha256:...",
    "dependencyClosureHash": "sha256:...",
    "buildToolchainHash": "sha256:..."
  }
]
```

规则：

- `includedInPackage=true` 时 `path` 必须存在。
- `includedInPackage=false` 时 `artifactCacheUri` 必须存在。
- `sha256` 必须覆盖实际文件内容。

## 6. database

```json
{
  "schemaMigrations": [
    {
      "version": "V20260605_001",
      "file": "database/schema/V20260605_001__example.sql",
      "sha256": "sha256:...",
      "order": 1,
      "idempotencyMode": "precheck",
      "irreversible": false
    }
  ],
  "requiredDataSets": [
    {
      "dataSetId": "system-menu-20260605",
      "registryEntryId": "system-menu",
      "tenantScope": "all-tenants",
      "file": "database/required-data/D20260605_001__system_menu.sql",
      "sha256": "sha256:..."
    }
  ]
}
```

Phase 1 只校验结构，不执行 SQL。

## 7. resources

```json
{
  "resourcePayloadMode": "reference-check-only",
  "resourceReferenceManifest": "resources/resource-reference-manifest.json",
  "resourceSnapshotId": null,
  "resourceDeltaId": null,
  "resourceDeltaPrepared": false
}
```

Phase 1 只报告，不检查远端对象。

## 8. targetRequirements

```json
{
  "environmentCodes": ["test", "backup"],
  "serverConfigSchemaVersion": "1.0",
  "storageProfileIds": ["minio-yudao-default"],
  "dockerProfileId": "intruoyi-docker-compose"
}
```

禁止：

- `172.30.30.57`
- `172.30.30.58`
- `172.30.30.59`
- 明文 endpoint secret。
- SSH 用户密码。

## 9. forbiddenFieldsCheck

```json
{
  "status": "passed",
  "hardcodedIpMatches": [],
  "secretPatternMatches": [],
  "packageExternalPathReferences": []
}
```

Phase 1 validator 必须扫描：

- manifest JSON。
- package 内 `.json`、`.yaml`、`.yml`、`.env`、`.ps1`、`.sql`、`.md`。

允许的例外：

- 文档里的 IP 如果明确位于受控运维文档，不应出现在发布包 manifest。
- 测试 fixture 中的 RFC 5737 地址可允许。

## 10. Validator 成功条件

`status=passed` 必须满足：

- schema valid。
- required fields present。
- file declaration complete。
- sha256 matches。
- forbidden scan pass。

`status=warning`：

- legacy v0。
- dirty source repo。
- report-only 检测到后续 blocking candidate。

`status=failed`：

- v1 schema 不合法。
- 文件不一致。
- secret/IP 命中。
- smart-release 缺 baseline。

## 11. 错误码

- `MANIFEST_MISSING`
- `MANIFEST_JSON_INVALID`
- `MANIFEST_SCHEMA_UNSUPPORTED`
- `MANIFEST_REQUIRED_FIELD_MISSING`
- `MANIFEST_PACKAGE_TYPE_INVALID`
- `MANIFEST_SMART_BASELINE_MISSING`
- `PACKAGE_UNDECLARED_FILE`
- `PACKAGE_DECLARED_FILE_MISSING`
- `PACKAGE_FILE_SHA256_MISMATCH`
- `FORBIDDEN_HARDCODED_TARGET_IP`
- `FORBIDDEN_SECRET_PATTERN`
- `LEGACY_MANIFEST_V0`
