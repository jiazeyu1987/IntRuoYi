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
| `targetRequirements` | object | 是 | 目标环境逻辑要求，不保存具体服务器地址 |
| `buildContract` | object | 是 | 构建阶段 report-only 契约 |
| `deployContract` | object | 是 | 部署阶段 report-only 契约 |
| `precheckPlan` | object | 是 | 部署前门禁计划 |
| `verifyPlan` | object | 是 | 部署后校验计划 |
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

不得写具体 IP、SSH 用户、密码、NAS 明文凭据或目标服务器 endpoint secret。

## 4. buildContract

```json
{
  "mode": "report-only",
  "intakeReportPath": "intake/intake-result.json",
  "manifestValidationResultPath": "manifest-validation-result.json",
  "changesBuildExitCode": false,
  "writesDatabase": false,
  "syncsResources": false
}
```

规则：

- `changesBuildExitCode=false` 是 Phase 1 必填要求。
- build intake 可以报告 schema/data/resource blocker candidate，但不得改变 `build-release` 返回码。
- build intake 不连接远程部署目标。

## 5. deployContract

```json
{
  "mode": "report-only",
  "deployPrecheckResultPath": "deploy-precheck-result.json",
  "changesDeployExitCode": false,
  "targetConfigSource": "server-side-runtime-control-config",
  "allowsRemoteMutation": false,
  "allowsRemoteReadOnlyProbe": "authorized-only"
}
```

规则：

- `changesDeployExitCode=false` 是 Phase 1 必填要求。
- manifest 只声明部署所需的逻辑能力，不声明具体 host。
- deploy-precheck 必须使用运行控制台或服务器侧配置解析部署目标。
- 未取得部署授权时，不执行远程只读探测，只报告 `DEPLOY_REMOTE_READONLY_PROBE_NOT_AUTHORIZED`。

## 6. sourceRepos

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

## 7. artifacts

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
- deploy-precheck 必须在部署前重新校验包内 artifact 完整性。

## 8. database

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

## 9. resources

```json
{
  "resourcePayloadMode": "reference-check-only",
  "resourceReferenceManifest": "resources/resource-reference-manifest.json",
  "resourceSnapshotId": null,
  "resourceDeltaId": null,
  "resourceDeltaPrepared": false,
  "resourceDeltaProofPath": null
}
```

Phase 1：

- build intake 只报告资源引用。
- deploy-precheck 只校验资源引用、snapshot/delta 准备状态和目标 storage profile 逻辑匹配。
- 不检查远端对象、不同步文件、不备份全量文件。

大文件场景：

- 如果 DCC 等模块已有大量历史文件，本契约不要求每次部署全量打包或全量备份。
- 后续资源 delta/snapshot 阶段必须只证明新增、修改、删除的 object 集合。

## 10. targetRequirements

```json
{
  "environmentCodes": ["test", "backup"],
  "serverConfigSchemaVersion": "1.0",
  "storageProfileIds": ["minio-yudao-default"],
  "dockerProfileId": "intruoyi-docker-compose",
  "requiresDatabaseMigrationPrecheck": true,
  "requiresRequiredDataPrecheck": true,
  "requiresResourceDeltaProof": true
}
```

禁止：

- 具体目标服务器 IP。
- 明文 endpoint secret。
- SSH 用户密码。
- NAS 明文密码。

## 11. forbiddenFieldsCheck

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

- 受控运维文档可记录服务器地址，但该文档不应被复制为发布包 manifest 的目标配置来源。
- 测试 fixture 中的文档保留地址必须标识为 fixture，不得被真实发布包复用。

## 12. Validator 成功条件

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

## 13. Deploy Precheck 成功条件

`status=passed` 必须满足：

- manifest v1 有效。
- 选择环境属于 manifest `targetRequirements.environmentCodes`。
- 服务器侧 target config 存在且 schema 支持。
- storage profile、docker profile 与 manifest 要求匹配。
- artifact 完整性校验通过。
- resource delta/snapshot 要求已满足或 manifest 明确不要求。

`status=warning`：

- legacy 包。
- Phase 1 无授权远程只读探测。
- report-only 检测到后续 blocking candidate。

`status=failed`：

- 目标配置缺失。
- 目标环境不匹配。
- artifact 缺失或校验失败。
- manifest 包含硬编码目标 IP 或密钥。

## 14. 错误码

Manifest validator：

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

Deploy precheck：

- `DEPLOY_TARGET_CONFIG_MISSING`
- `DEPLOY_TARGET_CONFIG_INVALID`
- `DEPLOY_TARGET_CONFIG_SCHEMA_UNSUPPORTED`
- `DEPLOY_ENVIRONMENT_INVALID`
- `DEPLOY_TARGET_REQUIREMENT_MISMATCH`
- `DEPLOY_STORAGE_PROFILE_MISMATCH`
- `DEPLOY_ARTIFACT_MISSING`
- `DEPLOY_ARTIFACT_SHA256_MISMATCH`
- `DEPLOY_ARTIFACT_CACHE_UNAVAILABLE`
- `DEPLOY_RESOURCE_DELTA_NOT_VERIFIED`
- `DEPLOY_REMOTE_READONLY_PROBE_NOT_AUTHORIZED`
- `LEGACY_DEPLOY_PRECHECK_REPORT_ONLY`
