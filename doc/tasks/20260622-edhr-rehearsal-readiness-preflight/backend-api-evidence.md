# Backend API Evidence: eDHR 演练预检

## Scope

- Endpoint: `GET /admin-api/mes/pro/edhr-batch-execution/rehearsal-readiness`
- Service: `MesProEdhrRehearsalReadinessService`
- Purpose: read-only preflight for a rehearsal cast and route before users start submit / approve / archive.

## API Contract

- Request query fields:
  - `routeId`: required
  - `executorUserId`: required
  - `approverUserId`: required
  - `archiverUserId`: required
- Response fields:
  - `overallStatus`: `PASS` or `BLOCKED`
  - `items`: ordered readiness items with `code`, `status`, `severity`, `roleKey`, `subjectId`, `message`, `suggestion`

## Data Contract

- Reads role/menu bindings, eDHR route batch-record bindings, permission scope references, BPM process definition info, and DCC electronic signature authorization.
- Does not write tenant data, menu data, BPM data, signature data, or route config.
- Automatic schedule apply reuses schedule-order preflight and fails fast on BLOCKED results instead of publishing tasks with missing eDHR batch-record prerequisites.

## Auth And Permissions

- Endpoint permission: `mes:pro-edhr-batch-execution:query`
- Service reports missing business prerequisites as response items, not hidden exceptions.
- Invalid required request fields still fail through standard validation.

## BDD

- `BDD: 演练角色前置完整时预检通过 -> Given 执行人、审批人、归档员具备菜单权限、签名授权、BPM 发起资格和路线批记录配置 / When 调用 eDHR 演练预检 / Then 返回 overallStatus=PASS 且无 BLOCKER。`
- `BDD: 缺少关键前置时预检阻塞 -> Given 任一角色缺少菜单、签名授权、BPM startUserIds 或路线权限范围 / When 调用 eDHR 演练预检 / Then 返回 overallStatus=BLOCKED 且逐项说明 blocker code、责任角色和修复建议。`
- `BDD: 只读预检不自动修复数据 -> Given 预检发现缺口 / When 服务返回结果 / Then 不写入角色、菜单、BPM、签名或路线配置数据。`
- `BDD: 排产应用前预检发现批记录路线缺口必须阻塞 -> Given 排产工单启用了工艺批记录路线但缺少批次号、默认批记录或绑定无效 / When 应用自动排产 / Then 系统必须抛出明确阻塞错误且不写入任务。`

## RED

- `RED: mvn -pl yudao-module-mes "-Dtest=MesProEdhrRehearsalReadinessServiceTest,MesProEdhrBatchExecutionControllerTest" test -> FAIL, test compile failed because MesProEdhrRehearsalReadinessCommand, MesProEdhrRehearsalReadinessResult, MesProEdhrRehearsalReadinessService, MesProEdhrRehearsalReadinessServiceImpl, and rehearsalReadiness controller method did not exist.`

## GREEN

- `GREEN: mvn -pl yudao-module-mes "-Dtest=MesProEdhrRehearsalReadinessServiceTest,MesProEdhrBatchExecutionControllerTest" test -> PASS, 7 tests, 0 failures, 0 errors.`
- `GREEN: mvn -pl yudao-module-mes "-Dtest=MesProScheduleOrderPreflightServiceTest,MesProAutoScheduleAlgorithmContractTest,MesProAutoScheduleContractTest,MesProAutoScheduleServiceImplTest,MesProEdhrRehearsalReadinessServiceTest,MesProEdhrBatchExecutionControllerTest" test -> PASS, 46 tests, 0 failures, 0 errors.`

## Validation

- Targeted unit and controller-contract validation passed.
- `GREEN: python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260622-edhr-rehearsal-readiness-preflight\backend-api-evidence.md -> PASS`

## Verification

- The new endpoint is covered by controller reflection and delegation tests.
- The read-only service is covered for PASS and BLOCKED outcomes.
- The BLOCKED path asserts no automatic signature authorization repair is invoked.

## Observability

- Response item codes are stable enough for UI display and E2E assertions.
- No background repair or fallback is performed.

## Blockers

- None for this targeted backend slice.
