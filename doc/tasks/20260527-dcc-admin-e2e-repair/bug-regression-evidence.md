# Bug Regression Evidence

## Symptom

- `芋道源码/admin` DCC 电子签名只读 E2E 不通过：生产环境缺少签名记录和新授权字段；测试环境后端因缺少 DCC 证据配置无法健康启动。

## Expected Behavior

- 测试环境与最终验证环境必须使用同一 DCC 电子签名加固契约。
- `芋道源码/admin` 只能做只读验证，不写入默认租户数据。

## RED

- `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> FAIL, expected reason: 部署契约缺少 DCC evidence secret/key-version。

## GREEN

- `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> PASS。
- `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureManagementServiceTest" test` -> PASS。
