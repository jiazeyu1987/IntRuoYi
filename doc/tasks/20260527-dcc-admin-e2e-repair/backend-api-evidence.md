# Backend API Evidence

## Scope

- DCC 电子签名后端启动配置、签名证据查询与导出相关行为。

## RED

- `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> FAIL, compose/publish 缺少 DCC 签名证据配置，和测试环境后端启动失败症状一致。

## GREEN

- `node doc\tasks\20260527-dcc-admin-e2e-repair\scripts\assert-dcc-deploy-config.mjs` -> PASS。
- `mvn -pl yudao-module-dcc "-Dtest=DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureManagementServiceTest" test` -> PASS, 29 tests。
- `mvn -pl yudao-module-dcc "-Dtest=DccElectronicSignatureManagementServiceTest,DccElectronicSignatureAuthorizationServiceTest,DccControlledFileSignatureEvidenceServiceTest" test` -> PASS, 42 tests。
- `mvn -f pom.xml -pl yudao-server -am -DskipTests package` -> PASS。
- 测试环境 `http://172.30.30.58:48081/actuator/health` -> PASS, `{"status":"UP"}`。
- `芋道源码/admin` 严格只读 E2E -> PASS，签名记录接口返回 `VALID` 证据字段，授权接口返回 `authorizationState`、`locked`、`lockedUntil`，导出摘要 `allRequiredEvidenceValid=true`。

## Risk

- DCC 证据配置为启动必需项；缺少配置必须 fail-fast，不允许默认 secret 或静默降级。
- `HISTORICAL_UNBOUND` 历史签名仍会阻塞同一文件的严格导出；正向 E2E 必须使用所有签名均可验证的测试文件。
