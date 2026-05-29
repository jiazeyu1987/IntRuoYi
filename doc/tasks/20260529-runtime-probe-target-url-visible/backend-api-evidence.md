# Backend API Evidence

## Endpoint, Service, Job, Or Handler Scope

- Service: `RuntimeOpsProbeServiceImpl`
- Endpoint behavior affected through existing calls:
  - `POST /admin-api/infra/runtime-control/probes/run`
  - `GET /admin-api/infra/runtime-control/probes/latest`

## API Contract And Data Contract

- No API shape change.
- Existing data contract: `RuntimeControlProbeRespVO.url` carries the real probe target address.
- Alert content should include the target URL when the failed probe has one.

## Auth, Permissions, Validation, And Error Behavior

- No auth or permission change.
- Missing `url` remains a visible BLOCKED/error condition; no default address is generated.
- Probe failures continue to surface real status/error details.

## Required Config, Services, Fixtures, And Migrations

- No schema migration.
- No new config.
- Unit fixture: `RuntimeProbeServiceImplTest.FixtureProbeHttpClient`.

## BDD Scenarios

- BDD: 探针失败告警包含目标地址 -> Given 探针结果中存在 NO_GO 或 BLOCKED 记录且记录包含 `url` / When 后端创建探针失败告警 / Then 告警内容和站内信模板参数必须包含失败探针的真实 URL。
- BDD: 探针目标地址缺失时不伪造地址 -> Given 失败探针没有 `url` / When 后端创建探针失败告警 / Then 告警内容不生成默认 IP 或备用地址，只展示已有错误详情。

## RED Command And Expected Failure

- RED: `mvn -pl yudao-module-infra -Dtest=RuntimeProbeServiceImplTest test` -> FAIL，站内信模板参数和告警内容缺少失败探针目标地址。

## GREEN Command And Passing Result

- GREEN: `mvn -pl yudao-module-infra -Dtest=RuntimeProbeServiceImplTest test` -> PASS。
- GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeProbeServiceImplTest,RuntimeOpsProbeDefaultHttpClientTest" test` -> PASS。

## Contract Or Integration Verification

- API contract unchanged: `RuntimeControlProbeRespVO.url` remains the source of target address data.
- Real readonly verification: `GET /admin-api/infra/runtime-control/probes/latest` returned `local/intruoyi-frontend` URL `http://127.0.0.1:8081/` and `local/website-frontend` URL `http://127.0.0.1:4173/`.

## Observability Touchpoints

- Probe failure alert title/content and site message template params.

## Blockers And Downstream Skill Needs

- None currently.
