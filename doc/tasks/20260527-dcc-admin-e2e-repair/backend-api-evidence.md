# Backend API Evidence

## Scope

- DCC 电子签名后端启动配置、签名证据查询与导出相关行为。

## RED

- `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> FAIL, compose/publish 缺少 DCC 签名证据配置，和测试环境后端启动失败症状一致。

## GREEN

- `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> PASS。
- `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureManagementServiceTest" test` -> PASS, 29 tests。

## Risk

- DCC 证据配置为启动必需项；缺少配置必须 fail-fast，不允许默认 secret 或静默降级。
