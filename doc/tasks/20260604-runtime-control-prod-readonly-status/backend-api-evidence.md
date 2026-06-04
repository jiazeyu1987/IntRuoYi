# Backend API Evidence

## Scope

- 运行控制台概览 `RuntimeControlServiceImpl#getOverview`。
- 运行控制台探针 `RuntimeOpsProbeServiceImpl#runProbes`。
- 正式服写动作门禁 `RuntimeControlServiceImpl#validateActionEnvironmentEnabled` 保持不放开。

## Contract

- `prod.accessEnabled=false` 表示正式服写动作未授权，不再表示只读状态不可查询。
- 概览必须执行正式服只读状态脚本并返回真实 `status/httpStatus/runtimeState/url/currentReleaseTag`。
- 正式服状态卡片的 `actionEnabled=false`，`blockedReason` 说明写动作未授权。
- 探针目标包含正式服 backend/frontend/website URL，返回真实探针状态。

## Validation

- 缺少 `PROD`、候选或写动作授权时仍 fail fast。
- 状态脚本失败不伪造成功，按真实 `RuntimeControlStatusResult` 返回。
- 探针不可达时返回 `NO_GO` 或 `BLOCKED`，不吞异常。

## BDD:

- BDD: 正式服状态可见 -> Given `prod.accessEnabled=false` 用于保护写动作 / When 运行控制台加载概览 / Then 后端仍返回正式服组件状态卡片，并执行只读状态脚本。
- BDD: 正式服探针可检查 -> Given 探针配置包含正式服目标 / When 操作员运行探针 / Then 后端对正式服目标执行只读 HTTP 探针并返回真实 PASS/NO_GO/BLOCKED 结果。
- BDD: 正式服写动作继续受保护 -> Given 正式服发布、重启、回滚或恢复缺少 `PROD` 确认或有效候选 / When 操作员提交动作 / Then 后端继续阻断动作且不执行远端脚本。

## RED:

- `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest,RuntimeProbeServiceImplTest,RuntimeControlHighRiskActionContractTest" test` -> FAIL，旧实现返回正式服 `BLOCKED/access-disabled`，未执行正式服状态查询。

## GREEN:

- `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest,RuntimeProbeServiceImplTest,RuntimeControlHighRiskActionContractTest" test` -> PASS，47 tests passed。

## Verification

- `RuntimeControlHighRiskActionContractTest` 继续覆盖正式服高风险动作保护。
- `RuntimeProbeServiceImplTest` 覆盖 `prod.accessEnabled=false` 下正式服探针目标仍被采集。
- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc/tasks/20260604-runtime-control-prod-readonly-status/backend-api-evidence.md` -> PASS。
- `python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260604-runtime-control-prod-readonly-status --mode preview` -> PASS，delete/blocked/warnings 均为 `<none>`。

## Blockers

- 暂无。
