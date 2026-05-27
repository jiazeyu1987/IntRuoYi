# Bug Regression Evidence

## Symptom

- `芋道源码/admin` DCC 电子签名只读 E2E 不通过：生产环境缺少签名记录和新授权字段；测试环境后端因缺少 DCC 证据配置无法健康启动。
- 严格 E2E 在测试环境恢复后仍不通过：测试租户只有历史 `HISTORICAL_UNBOUND` 签名，导出摘要 `allRequiredEvidenceValid=false`。
- 测试租户真实待办详情页曾因测试库缺少 `dcc_external_file_review`、`dcc_approval_print_template` 无法加载审批动作。

## Expected Behavior

- 测试环境与最终验证环境必须使用同一 DCC 电子签名加固契约。
- `芋道源码/admin` 只能做只读验证，不写入默认租户数据。

## RED

- `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> FAIL, expected reason: 部署契约缺少 DCC evidence secret/key-version。
- `$env:DCC_ADMIN_E2E_REQUIRE_VALID_SIGNATURE='true'; node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\dcc-admin-readonly-e2e.mjs` -> FAIL, expected reason: 无 `VALID` 签名证据，导出摘要阻塞。
- `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\dcc-test-tenant-signature-e2e.mjs` -> FAIL, expected reason: 登录未显式选择测试租户；修正后又暴露测试库缺少 DCC 外来评审和审批打印模板表。

## GREEN

- `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> PASS。
- `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureManagementServiceTest" test` -> PASS。
- `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\dcc-test-tenant-signature-e2e.mjs` with file `2054545668044045914` -> PASS，真实前端生成 `signatureId=128`，`evidenceStatus=VALID`，导出摘要 `allRequiredEvidenceValid=true`。
- `$env:DCC_ADMIN_E2E_REQUIRE_VALID_SIGNATURE='true'; node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\dcc-admin-readonly-e2e.mjs` -> PASS，`YUDAO_ADMIN_DCC_SIGNATURE_PASS`，`mutatingDccRequests=0`。

## Root Cause

- 测试环境后端部署缺少 DCC signature evidence HMAC/key-version 配置，导致后端启动 fail-fast。
- 测试库缺少后续 DCC 功能表，详情页读取链路在真实前端路径上失败。
- 历史签名未绑定证据不能作为严格导出正例；必须在测试租户通过真实前端审批动作生成新的 `VALID` 签名。

## Risk And Regression Scope

- `芋道源码/admin` 最终验证只读；测试租户真实前端审批会推进所选测试文件流程状态。
- 本次没有写入 `芋道源码` 租户数据；测试库 schema 补齐为真实功能前置条件。
