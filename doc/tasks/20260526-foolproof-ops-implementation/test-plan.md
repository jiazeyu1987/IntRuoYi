# Test Plan

## Task-Level Tests

### TC-T0

- test_case_id: TC-T0
- mapped_task_ids: T0
- mapped_acceptance_ids: AC-01, AC-02, AC-03, AC-04, AC-05, AC-06, AC-07, AC-08, AC-09, AC-10, AC-11
- environment or setup: 后端和前端实现 worktree。
- steps: 写入并运行 canonical contract RED 测试。
- expected_result: 测试失败原因来自缺少目标能力或接口，而不是语法错误、编码错误或路径错误。
- evidence: RED 命令输出和 `execution-log.md`。

### TC-T1

- test_case_id: TC-T1
- mapped_task_ids: T1
- mapped_acceptance_ids: AC-01, AC-02
- environment or setup: 后端单元测试，站内信 API 使用明确失败/成功替身，仅用于断言异常路径，不冒充真实 E2E。
- steps: 运行告警发送、缺模板、缺责任人、站内信失败、责任人矩阵门禁测试。
- expected_result: 成功发送记录 `SENT`；失败记录 `FAILED/BLOCKED` 并抛明确错误；高危动作缺责任人被阻断。
- evidence: Maven 测试输出。

### TC-T2

- test_case_id: TC-T2
- mapped_task_ids: T2
- mapped_acceptance_ids: AC-03, AC-04, AC-05
- environment or setup: 后端单元测试和现有 RuntimeControlService 回归。
- steps: 运行向导、回滚候选、恢复候选、非法 candidateId、高危动作 gate 测试。
- expected_result: 未知候选、缺 manifest、缺演练、缺现场快照、缺责任人均失败且不调用脚本。
- evidence: Maven 测试输出。

### TC-T3

- test_case_id: TC-T3
- mapped_task_ids: T3
- mapped_acceptance_ids: AC-06, AC-07, AC-08
- environment or setup: 后端只读采集测试。
- steps: 运行巡检、业务健康、探针成功和失败联动测试。
- expected_result: 缺关键证据为 `BLOCKED/NO_GO`；探针失败记录原因并生成站内信告警事件。
- evidence: Maven 测试输出。

### TC-T4

- test_case_id: TC-T4
- mapped_task_ids: T4
- mapped_acceptance_ids: AC-09, AC-10, AC-11
- environment or setup: 后端测试 fixture 使用真实格式 manifest/checksum/演练报告样本。
- steps: 运行容量阈值、备份可恢复状态、事故创建和关闭门禁测试。
- expected_result: 超阈值生成告警；缺 manifest/checksum/演练报告不可恢复；事故关闭缺验证证据失败。
- evidence: Maven 测试输出。

### TC-T5

- test_case_id: TC-T5
- mapped_task_ids: T5
- mapped_acceptance_ids: AC-01, AC-02, AC-03, AC-04, AC-05, AC-06, AC-07, AC-08, AC-09, AC-10, AC-11
- environment or setup: 前端实现 worktree，测试租户和显式本地入口；普通候选路径使用当前可用前端入口，真实 DR 放行路径必须显式设置 `RUNTIME_CONTROL_E2E_BASE_URL=http://127.0.0.1:8098` 和 `RUNTIME_CONTROL_E2E_ACTION_ORIGIN=http://127.0.0.1:48098` 或等价当前分支部署目标。
- steps: 运行静态契约、类型检查、Playwright 真实候选路径；验证 runtime-control E2E helper、publish-test submit-route、publish-test real-flow、promote-prod real-flow 和 real DR flow 均不提供旧远端或固定本地默认目标。
- expected_result: 页面可见十项能力入口和阻断态；高危动作不可手填未知值；现有按钮和日志查看不回归。
- evidence: Node/Playwright 输出、截图或 trace 路径。

### TC-T6

- test_case_id: TC-T6
- mapped_task_ids: T6
- mapped_acceptance_ids: AC-01, AC-02, AC-03, AC-04, AC-05, AC-06, AC-07, AC-08, AC-09, AC-10, AC-11
- environment or setup: 完整实现后。
- steps: 独立 tester 复跑系统级验证，reviewer 运行 review-fix-loop。
- expected_result: reviewer 放行单 `final_decision=PASS_WITH_SCOPE_WAIVER`；真实 DR 未执行项明确记录为用户豁免残余风险。
- evidence: `test-report.md`、`.review-fix-loop/runs/**`、当前任务 `review-report.md` 和最终 `verification-report.md`。

## Integration Validation

- 后端：`mvn -pl yudao-module-infra -am -Dtest=RuntimeOps*Test,RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest,RuntimeInspectionServiceImplTest,RuntimeBusinessHealthServiceImplTest,RuntimeProbeServiceImplTest,RuntimeStorageGuardServiceImplTest,RuntimeBackupDrillServiceImplTest,RuntimeIncidentServiceImplTest test`
- 前端：`node tests/e2e/runtime-control-static.spec.js`
- 前端：`node tests/e2e/runtime-control-ops-static.spec.js`
- 前端：`pnpm ts:check`
- 前端 foolproof 合同：`node tests/e2e/runtime-control-foolproof-static.spec.js`
- 前端候选路径语法：`node --check tests/e2e/runtime-control-rollback-app.e2e.js`
- 前端候选路径语法：`node --check tests/e2e/runtime-control-restore-data.e2e.js`
- 真实 DR 门禁语法：`node --check tests/e2e/runtime-control-real-dr-flow.e2e.js`
- E2E 显式目标门禁：`node --check tests/e2e/runtime-control-ops-e2e-helper.js`
- E2E 显式目标门禁：`node --check tests/e2e/runtime-control-publish-test-submit-route.e2e.js`
- E2E 显式目标门禁：`node --check tests/e2e/runtime-control-publish-test-real-flow.e2e.js`
- E2E 显式目标门禁：`node --check tests/e2e/runtime-control-promote-prod-real-flow.e2e.js`
- backup-ops 手工 rehearsal 显式候选门禁：`python -m pytest script\tests\test_backup_ops_linux_runtime_ports.py -k "rehearsal_requires_explicit"`。
- backup-ops PowerShell rehearsal 调度语义：`powershell -NoProfile -ExecutionPolicy Bypass -File .\script\tests\test_backup_ops_rehearsal_evidence.ps1`。
- backup-ops 计划任务调度参数：`python -m pytest script\tests\test_backup_ops_scheduling_tooling.py -q`。
- 真实 DR 后续补验：本次用户已明确允许不执行真实 DR，仅按当前非破坏性证据放行；后续若要声明真实 DR readiness，仍需在用户明确批准、`RUNTIME_CONTROL_ALLOW_REAL_DR=1`、current-code Linux action origin、`RUNTIME_CONTROL_REAL_DR_ROLLBACK_TAG=20260524_035800`、已演练 `RUNTIME_CONTROL_REAL_DR_RESTORE_BACKUP_ID`、以及四个显式 post-action health proof URL（`RUNTIME_CONTROL_TEST_BACKEND_HEALTH_URL`、`RUNTIME_CONTROL_TEST_FRONTEND_URL`、`RUNTIME_CONTROL_TEST_WEBSITE_URL`、`RUNTIME_CONTROL_TEST_SHOWROOM_URL`）都齐备后运行 `node tests/e2e/runtime-control-real-dr-flow.e2e.js`。

## Regression Checks

- 现有 `/overview`、`/restart`、`/actions`、`/operations`、`/operations/{operationId}/log` 不删除。
- 现有发布测试服、提升正式服、立即备份、回滚版本、恢复数据仍保留权限和 `PROD` 确认。
- 站内信原生未读数、未读列表、我的消息分页不改变语义。
- 所有新增接口失败路径返回明确错误，不吞异常。
