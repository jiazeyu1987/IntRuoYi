# Backend API Evidence：电子签名 portal 子页签路径

## Scope

- Service/adapter scope：`DccSignatureGovernancePortalAdapter`、`MesEdhrSignatureGovernancePortalAdapter`、portal overview tests。
- API contract：`/admin-api/dcc/signature-governance/portal/overview` 字段结构不变，仅 `routes.primaryPath/secondaryPath` 值迁移到电子签名子页签路径。

## Auth Permissions Validation Error Behavior

- 不改变 portal 入口权限、登录用户校验、授权状态校验和 blocker 生成逻辑。
- 路径为空仍由 `SignatureGovernancePortalRouteOverview` fail fast 校验。

## Required Config Services Fixtures Migrations

- 不需要 schema 或菜单迁移。
- 单测使用既有 mock mapper/service。

## BDD Scenarios

- `BDD: portal 返回文件签名子页签 -> Given DCC adapter 生成电子签名入口 / When 查询 primary route / Then 返回 /signature-governance/file-signatures。`
- `BDD: portal 返回用户授权子页签 -> Given DCC adapter 生成授权入口 / When 查询 secondary route / Then 返回 /signature-governance/authorizations。`
- `BDD: portal 返回批记录签名子页签 -> Given eDHR adapter 生成签名入口 / When 查询 primary route / Then 返回 /signature-governance/batch-signatures。`

## Verification Plan

- RED：更新相关单测后先失败。
- GREEN：实现路径变更后相关单测通过。

## RED Command And Expected Failure

- RED: `mvn -pl yudao-module-dcc "-Dtest=DccSignatureGovernancePortalAdapterTest,SignatureGovernancePortalServiceTest,SignatureGovernanceControllerTest" test` -> FAIL，DCC adapter 仍返回 `DCC 电子签名` 与旧路径语义。
- RED: `mvn -pl yudao-module-mes -Dtest=MesEdhrSignatureGovernancePortalAdapterTest test` -> FAIL，eDHR adapter primary route 仍为 `/signature-governance?tab=batch-signatures`。

## GREEN Command And Passing Result

- GREEN: `mvn -pl yudao-module-dcc "-Dtest=DccSignatureGovernancePortalAdapterTest,SignatureGovernancePortalServiceTest,SignatureGovernanceControllerTest" test` -> PASS，16 tests。
- GREEN: `mvn -pl yudao-module-mes "-Dtest=MesEdhrSignatureGovernancePortalAdapterTest" test` -> PASS，1 test。

## Contract Or Integration Verification

- GREEN: 本机后端重启后健康检查 `http://127.0.0.1:48081/actuator/health` 返回 `{"status":"UP"}`。
- GREEN: 前端真实 E2E 观察到 portal overview 返回 DCC primary `/signature-governance/file-signatures`、secondary `/signature-governance/authorizations`、EDHR primary `/signature-governance/batch-signatures`。

## Observability

- 无新增日志；portal overview 响应继续通过现有 controller 返回路径值供前端验证。

## Blockers

- 暂无。
