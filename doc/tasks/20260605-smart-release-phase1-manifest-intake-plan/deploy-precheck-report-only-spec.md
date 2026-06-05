# Deploy Release Precheck Report-only Spec

## 1. 目标

在不改变现有 `deploy-release` 执行路径的情况下，生成部署前结构化检查报告：

- 发布包 Manifest v1 或 legacy 状态。
- 选择的逻辑环境与 manifest `targetRequirements` 是否兼容。
- 服务器侧 target config 是否存在、schema 是否支持、profile 是否匹配。
- artifact 完整性和 smart-release cache 可用性。
- resource reference 的 snapshot/delta 准备状态。
- 禁止项扫描结果。

本规格只覆盖部署行为。构建行为由 `release-intake-report-only-spec.md` 覆盖。

## 2. 命令

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File script/release/run-deploy-precheck-report.ps1 `
  -PackagePath <package> `
  -Environment <test|prod|backup> `
  -TargetConfigPath <config> `
  -Mode report-only `
  -OutputPath <out>\deploy-precheck-result.json
```

## 3. 目标配置

`TargetConfigPath` 示例：

```json
{
  "schemaVersion": "1.0",
  "targetConfigId": "test-default",
  "environmentCode": "test",
  "hostRef": "runtime-control-managed-host",
  "dockerProfileId": "intruoyi-docker-compose",
  "storageProfileIds": ["minio-yudao-default"],
  "artifactCacheProfiles": ["nas-release-cache"],
  "remoteReadOnlyProbe": {
    "enabled": false,
    "authorizationRef": null
  }
}
```

规则：

- 目标配置由服务器侧发布配置管理，不由前端临时输入。
- manifest 不保存具体服务器地址。
- 缺少目标配置时 fail fast 输出报告，不推断默认目标。
- 如果目标配置里包含 host，也只能作为受控配置读取，不写入发布包 manifest。

## 4. deploy-precheck-result.json

```json
{
  "status": "passed|warning|failed",
  "mode": "report-only",
  "deployBehavior": "deploy-release",
  "packageId": "rel-...",
  "manifestVersion": "1.0",
  "environment": "test",
  "targetConfigId": "test-default",
  "checkedAt": "...",
  "changesDeployExitCode": false,
  "errors": [],
  "warnings": [],
  "checks": [
    {
      "code": "DEPLOY_TARGET_REQUIREMENT_MISMATCH",
      "status": "failed",
      "scope": "targetRequirements.environmentCodes",
      "message": "Selected environment is not allowed by manifest targetRequirements.",
      "impact": "The package may be deployed to a target it was not built or verified for.",
      "nextStep": "Select a compatible target or rebuild the package with matching target requirements."
    }
  ]
}
```

## 5. 检查项

### Package and Manifest

- `manifest.json` 是否存在。
- legacy 包是否只输出 warning。
- Manifest v1 是否通过 validator。
- manifest、目标配置和包内文本是否命中硬编码目标 IP 或密钥模式。

### Target Config

- `TargetConfigPath` 是否存在。
- JSON 是否合法。
- `schemaVersion` 是否支持。
- `environmentCode` 是否等于命令参数 `Environment`。
- `dockerProfileId` 是否匹配 manifest。
- `storageProfileIds` 是否覆盖 manifest 要求。

### Artifact

- manifest 声明 artifact 是否存在。
- artifact sha256 是否匹配。
- `includedInPackage=false` 的 smart-release artifact 是否声明 `artifactCacheUri`。
- 当前部署目标是否声明可读取该 cache profile。

### Database and Required Data

- manifest 是否声明 schema migration plan。
- manifest 是否声明 required data set。
- Phase 1 不执行 SQL，只报告计划完整性。

### Resources

- resource reference manifest 是否存在。
- `resourceDeltaPrepared=true` 时是否有 `resourceDeltaId` 或 `resourceDeltaProofPath`。
- `requiresResourceDeltaProof=true` 但缺少 delta/snapshot 证明时输出 `DEPLOY_RESOURCE_DELTA_NOT_VERIFIED`。
- Phase 1 不连接 MinIO，不备份全量历史文件。

## 6. Phase 1 状态规则

- 工具运行异常：命令失败，并尽量写出 `status=failed`。
- legacy 包：`status=warning`，code=`LEGACY_DEPLOY_PRECHECK_REPORT_ONLY`。
- 检查成功但存在 blocker candidate：`status=warning` 或 `failed` 按检查项定义写入报告，但不改变 `deploy-release` 返回码。
- 无异常、无 blocker candidate：`status=passed`。

## 7. 错误码

- `DEPLOY_TARGET_CONFIG_MISSING`
- `DEPLOY_TARGET_CONFIG_INVALID`
- `DEPLOY_TARGET_CONFIG_SCHEMA_UNSUPPORTED`
- `DEPLOY_ENVIRONMENT_INVALID`
- `DEPLOY_TARGET_CONFIG_ENVIRONMENT_MISMATCH`
- `DEPLOY_TARGET_REQUIREMENT_MISMATCH`
- `DEPLOY_STORAGE_PROFILE_MISMATCH`
- `DEPLOY_DOCKER_PROFILE_MISMATCH`
- `DEPLOY_ARTIFACT_MISSING`
- `DEPLOY_ARTIFACT_SHA256_MISMATCH`
- `DEPLOY_ARTIFACT_CACHE_UNAVAILABLE`
- `DEPLOY_SCHEMA_PLAN_MISSING`
- `DEPLOY_REQUIRED_DATA_PLAN_MISSING`
- `DEPLOY_RESOURCE_REFERENCE_MISSING`
- `DEPLOY_RESOURCE_DELTA_NOT_VERIFIED`
- `DEPLOY_REMOTE_READONLY_PROBE_NOT_AUTHORIZED`
- `LEGACY_DEPLOY_PRECHECK_REPORT_ONLY`

## 8. 与部署执行的关系

Phase 1：

- deploy-precheck 可以被 `deploy-release` 前置调用。
- report-only 不改变 `deploy-release` 返回码。
- 报告必须进入 Runtime Control 操作记录或部署输出目录。
- 如果报告为 failed，现阶段只展示风险；后续 Phase 2/3 再升级为 blocking。

后续 blocking 阶段：

- 目标配置缺失、目标环境不匹配、artifact 校验失败应阻断部署。
- 未验证 resource delta 的大文件场景应阻断部署或要求显式运维批准。
- schema/data plan 缺失应阻断部署，避免部署后才发现表结构或必要数据不兼容。
