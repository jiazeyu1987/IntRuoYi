# Development Plan：Phase 1 Build Intake + Deploy Precheck Report-only

## Milestones

- M1：Manifest v1 Schema。
- M2：Manifest Validator。
- M3：Build Release Intake Report-only。
- M4：Schema/Data/Resource 第一版报告。
- M5：Deploy Release Precheck Report-only。
- M6：Report-only 接入准备。

## 1. 实施策略

本阶段只做文档化开发计划，不直接改代码。后续实现时按以下原则执行：

- 新增工具和测试，不直接重写 `publish-int-ruoyi.ps1`。
- 先实现命令行 validator、build intake、deploy precheck，再接入发布脚本 report-only。
- build report-only 结果不得改变现有 `build-release` 返回码。
- deploy report-only 结果不得改变现有 `deploy-release` 返回码。
- 部署目标通过逻辑环境和服务器侧配置读取，不在发布包或脚本中写死 IP。
- 所有失败路径先写 RED 测试。

## 2. 建议文件边界

后续实现建议新增：

```text
script/release/manifest-v1.schema.json
script/release/validate-release-manifest.ps1
script/release/run-release-intake.ps1
script/release/run-deploy-precheck-report.ps1
script/release/lib/ReleaseManifestValidator.psm1
script/release/lib/ReleaseIntake.psm1
script/release/lib/DeployPrecheckReport.psm1
script/release/templates/data-ownership-registry.example.json
script/release/templates/deploy-target-config.schema.json
script/tests/test_release_manifest_validator.py
script/tests/test_release_intake_report_only.py
script/tests/test_release_deploy_precheck_report_only.py
```

可选后续接入：

```text
script/deploy/publish-int-ruoyi.ps1
yudao-module-infra/.../runtimecontrol
```

Phase 1 不要求接入 Runtime Control UI。

## 3. Milestone 1：Manifest v1 Schema

### 交付

- `manifest-v1.schema.json`
- schema 覆盖顶层字段、package type、source repos、artifacts、database、resources、targetRequirements、buildContract、deployContract、precheckPlan、verifyPlan、rollbackPlan。

### 关键字段

- `manifestVersion`
- `packageId`
- `packageType`
- `createdAt`
- `createdBy`
- `baselineManifestId`
- `sourceRepos`
- `changeSet`
- `artifacts`
- `database`
- `resources`
- `targetRequirements`
- `buildContract`
- `deployContract`
- `precheckPlan`
- `verifyPlan`
- `rollbackPlan`
- `forbiddenFieldsCheck`
- `manifestChecksum`

### 验收

- 缺必填字段失败。
- package type 非枚举失败。
- `smart-release` 缺 `baselineManifestId` 失败。
- `artifact.includedInPackage=false` 但缺 `artifactCacheUri` 失败。
- targetRequirements 出现硬编码 IP 失败。

## 4. Milestone 2：Manifest Validator

### 输入

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File script/release/validate-release-manifest.ps1 `
  -PackagePath <path> `
  -Mode report-only `
  -OutputPath <path>\manifest-validation-result.json
```

### 输出

`manifest-validation-result.json`：

```json
{
  "status": "passed|warning|failed",
  "manifestVersion": "1.0",
  "packageId": "rel-...",
  "checkedAt": "...",
  "errors": [],
  "warnings": [],
  "checks": [
    {
      "code": "MANIFEST_REQUIRED_FIELD_MISSING",
      "status": "failed",
      "path": "$.packageId",
      "message": "packageId is required"
    }
  ]
}
```

### 检查项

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

### 验收

- validator 对 legacy v0 包只输出 `warning legacy_manifest`，不判定为 v1 failed。
- validator 对 v1 包执行严格校验。
- report-only 不抛出非预期异常；工具级异常也要写 result。

## 5. Milestone 3：Build Release Intake Report-only

### 输入

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File script/release/run-release-intake.ps1 `
  -RepoRoot D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro `
  -BaselineManifestPath <path> `
  -LocalDatabaseConfigPath <path> `
  -DataOwnershipRegistryPath <path> `
  -OutputDir <path>\intake `
  -Mode report-only
```

### 输出目录

```text
intake/
  change-set.json
  local-schema-fingerprint.json
  schema-change-report.json
  data-change-manifest.json
  resource-reference-manifest.json
  intake-result.json
```

### 规则

- 使用只读数据库连接。
- 本阶段不执行 SQL 写入。
- 本阶段不上传或下载 MinIO 大文件。
- 所有 blocking candidate 只记录，不改变 `build-release` 执行路径。

## 6. Milestone 4：Schema/Data/Resource 第一版报告

### MySQL Schema Fingerprint

采集对象：

- table
- column
- index
- unique constraint
- foreign key
- view

Phase 1 暂不采集：

- function
- procedure
- trigger
- event

差异分类：

- `added-table`
- `removed-table`
- `added-column`
- `removed-column`
- `changed-column`
- `added-index`
- `removed-index`
- `changed-index`
- `definition-drift`

### Data Ownership Registry

registry 第一版字段包括：

- `entryId`
- `moduleName`
- `tableName`
- `naturalKey`
- `tenantScope`
- `ownedFields`
- `forbiddenOverwriteFields`
- `extractSqlRef`
- `verifySqlRef`
- `deletePolicy`
- `resourceBinding`

Phase 1 行为：

- registry 只用于分类报告。
- extractor SQL 可以先用内置模板或文件引用，但不能写库。
- registry 未覆盖的表变化进入 `unclassified-local-change`。

### Resource Reference Manifest

Phase 1 行为：

- 只抽取引用，不检查远端 MinIO。
- 不下载对象计算 sha256。
- 资源准备状态可以是 `unknown`，但必须在报告里显式显示。

## 7. Milestone 5：Deploy Release Precheck Report-only

### 输入

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File script/release/run-deploy-precheck-report.ps1 `
  -PackagePath <package> `
  -Environment <test|prod|backup> `
  -TargetConfigPath <config> `
  -Mode report-only `
  -OutputPath <out>\deploy-precheck-result.json
```

### 输出

`deploy-precheck-result.json`：

```json
{
  "status": "passed|warning|failed",
  "mode": "report-only",
  "packageId": "rel-...",
  "environment": "test",
  "targetConfigId": "test-default",
  "checkedAt": "...",
  "errors": [],
  "warnings": [],
  "checks": [
    {
      "code": "DEPLOY_TARGET_REQUIREMENT_MISMATCH",
      "status": "failed",
      "message": "Selected environment is not allowed by manifest targetRequirements."
    }
  ]
}
```

### 检查项

- 发布包 manifest 是否存在或是否为 legacy。
- `Environment` 是否为允许逻辑值。
- `TargetConfigPath` 是否存在、JSON 是否合法、schema version 是否支持。
- manifest `targetRequirements.environmentCodes` 是否包含当前选择环境。
- manifest `targetRequirements.storageProfileIds` 是否与目标配置匹配。
- manifest artifacts 是否存在、sha256 是否匹配。
- `smart-release` 缓存引用是否能被当前部署目标读取。
- resource reference 是否有可验证的 snapshot/delta 准备状态。
- manifest、目标配置和部署命令中不得写死正式服、测试服、备份服 IP。

### Phase 1 行为

- 只生成报告，不修改服务器。
- 不执行数据库 migration。
- 不同步 MinIO。
- 不改变 `deploy-release` 返回码。
- 如果需要远程探测，只允许在部署流程已授权时做只读检查；未授权则报告 `DEPLOY_REMOTE_READONLY_PROBE_NOT_AUTHORIZED`。

## 8. Milestone 6：接入现有发布脚本 report-only

推荐后续实现顺序：

1. 独立命令测试通过。
2. `publish-int-ruoyi.ps1 -Mode build-release` 结束前可选调用 validator/intake。
3. `publish-int-ruoyi.ps1 -Mode deploy-release` 开始前可选调用 validator/deploy-precheck。
4. 构建结果写入发布包 `intake/` 和 `manifest-validation-result.json`。
5. 部署结果写入 `deploy-precheck-result.json` 或 Runtime Control 操作输出目录。
6. 不改变 build-release/deploy-release exit code。

接入开关：

- `-EnableSmartReleaseReport`
- 或环境变量 `INTRUOYI_SMART_RELEASE_REPORT_ONLY=1`

默认值：

- 初期默认关闭。
- 在运行控制台配置里打开。

## 9. 完成定义

后续实现任务完成时必须满足：

- 所有 RED 测试先失败。
- 所有 GREEN 测试通过。
- 现有 `test_publish_int_ruoyi_to_test_tooling.py` 不回归。
- 运行一次真实 build-release report-only 不改变构建结果，但能生成报告。
- 运行一次真实 deploy-release report-only 不改变部署结果，但能生成部署前检查报告。

## Implementation Steps

1. 先新增 manifest schema 和 validator 测试 fixture。
2. 实现 validator 的结构校验、文件完整性校验和禁止项扫描。
3. 新增 release-intake fixture 和 schema fingerprint 对比测试。
4. 实现 build intake report-only 输出结构。
5. 新增 deploy-precheck fixture、target config fixture 和 legacy package fixture。
6. 实现 deploy-precheck report-only 输出结构。
7. 加入可选发布脚本 report-only 接入点。

## Verification Gates

- `python -X utf8 -m pytest script/tests/test_release_manifest_validator.py -q`
- `python -X utf8 -m pytest script/tests/test_release_intake_report_only.py -q`
- `python -X utf8 -m pytest script/tests/test_release_deploy_precheck_report_only.py -q`
- `python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -q`

## Rollback or Stop Conditions

- validator 误判 legacy 包导致现有 build-release/deploy-release 失败时停止接入。
- intake 需要写数据库时停止实现，必须改回只读。
- deploy-precheck 需要远程写操作时停止实现，必须改回本地和只读检查。
- report-only 改变现有发布 exit code 时停止并修复。
