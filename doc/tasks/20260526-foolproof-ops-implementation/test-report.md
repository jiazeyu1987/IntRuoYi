# Test Report

## T1 Independent Tester Report

- task id: `20260526-foolproof-ops-implementation`
- tester: T1 independent tester
- tested scope: T1 站内信告警与责任人矩阵
- tested acceptance criteria: AC-01, AC-02
- tested cases: TC-T1
- test time: 2026-05-26 13:27-13:28 Asia/Shanghai
- worktree: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-implementation\ruoyi-vue-pro`

## Expected Result

- AC-01: 运维异常生成站内信告警事件，发送状态 `SENT/FAILED/BLOCKED` 可追溯，发送失败不能伪成功。
- AC-02: 责任人矩阵可查询和配置，缺必填责任人会阻断生产发布、生产回滚、数据恢复和告警关闭。
- TC-T1: 成功发送记录 `SENT`；失败记录 `FAILED/BLOCKED` 并抛明确错误；高危动作缺责任人被阻断。

## Actual Result

- `RuntimeOpsAlertServiceImplTest` 通过：4 tests, 0 failures, 0 errors, 0 skipped。
- `RuntimeOpsResponsibilityServiceImplTest` 通过：3 tests, 0 failures, 0 errors, 0 skipped。
- `RuntimeControlServiceImplTest` 通过：16 tests, 0 failures, 0 errors, 0 skipped。
- `RuntimeControlHighRiskActionContractTest` 通过：3 tests, 0 failures, 0 errors, 0 skipped。
- `RuntimeControlCanonicalContractTest` 失败 1 个用例，失败原因是 T2/T3/T4/T5 相关 canonical endpoints 尚未实现；actual endpoints 已包含 T1 相关 `alerts` 与 `owner-matrix` 接口。

## Pass/Fail

- T1 conclusion: PASS。
- AC-01: PASS。
- AC-02: PASS。
- TC-T1: PASS。
- Overall command set conclusion: PASS_WITH_NON_T1_REMAINING_FAILURES。

## Evidence

### Command 1

- command: `mvn -pl yudao-module-infra "-Dtest=RuntimeOpsAlertServiceImplTest,RuntimeOpsResponsibilityServiceImplTest" test`
- result: PASS
- evidence: Tests run: 7, Failures: 0, Errors: 0, Skipped: 0; BUILD SUCCESS。

### Command 2

- command: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest" test`
- result: PASS
- evidence: Tests run: 16, Failures: 0, Errors: 0, Skipped: 0; BUILD SUCCESS。

### Command 3

- command: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlCanonicalContractTest,RuntimeControlHighRiskActionContractTest" test`
- result: EXPECTED FAILURE, non-T1 failure only
- evidence: `RuntimeControlHighRiskActionContractTest` passed with Tests run: 3, Failures: 0, Errors: 0, Skipped: 0。
- evidence: `RuntimeControlCanonicalContractTest.controllerShouldExposeCanonicalFoolproofOpsEndpointsWithoutOpsSubPrefix` failed because the following non-T1 endpoints are missing:
  - `GET /infra/runtime-control/wizard/scenarios`
  - `GET /infra/runtime-control/rollback-candidates`
  - `GET /infra/runtime-control/restore-candidates`
  - `POST /infra/runtime-control/inspection-runs`
  - `GET /infra/runtime-control/business-health`
  - `GET /infra/runtime-control/probes/latest`
  - `GET /infra/runtime-control/capacity/status`
  - `GET /infra/runtime-control/backup-points`
  - `GET /infra/runtime-control/incidents/page`
- evidence: actual endpoints included the T1 endpoints `GET /infra/runtime-control/owner-matrix`, `POST /infra/runtime-control/owner-matrix`, `PUT /infra/runtime-control/owner-matrix/{id}`, `GET /infra/runtime-control/alerts/page`, `POST /infra/runtime-control/alerts`, `POST /infra/runtime-control/alerts/{id}/resend-site-message`, and `POST /infra/runtime-control/alerts/{id}/acknowledge`。

## Blockers

- No T1 blocker found.
- The remaining canonical contract failure is not a T1 blocker; it maps to later capabilities:
  - T2: wizard, rollback candidates, restore candidates。
  - T3: inspection runs, business health, probes latest。
  - T4/T5: capacity status, backup points, incidents page。

## Unresolved Issues

- Non-T1 endpoints listed in Command 3 remain unresolved for later T2/T3/T4/T5 implementation.
- This report did not perform frontend E2E or real tenant station-message UI verification because the requested T1 validation scope only specified backend Maven commands.

## 2026-05-27 Final Scope Waiver Verification

- waiver: 用户明确授权 `允许不执行真实 DR，仅按当前非破坏性证据放行。`
- decision: `PASS_WITH_SCOPE_WAIVER`
- accepted evidence: 后端 runtime-control 单元/契约测试、backup-ops pytest 和 PowerShell 非破坏性门禁测试、前端 runtime-control 静态合同、E2E 脚本语法检查、只读候选验证、fail-fast 缺参验证、`git diff --check`、独立 reviewer 复审。
- final backend command: `mvn -pl yudao-module-infra "-Dtest=RuntimeOpsAlertServiceImplTest,RuntimeOpsResponsibilityServiceImplTest,RuntimeOpsGuideServiceImplTest,RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest,RuntimeInspectionServiceImplTest,RuntimeBusinessHealthServiceImplTest,RuntimeProbeServiceImplTest,RuntimeStorageGuardServiceImplTest,RuntimeBackupDrillServiceImplTest,RuntimeIncidentServiceImplTest,RuntimeControlCanonicalContractTest,RuntimeControlHighRiskActionContractTest,RuntimeControlServiceImplTest" test` -> PASS, 68 tests.
- final backup-ops command: `python -m pytest script\tests\test_backup_ops_linux_runtime_tooling.py script\tests\test_backup_ops_linux_runtime_rollback_tooling.py script\tests\test_backup_ops_linux_runtime_rehearsal_tooling.py script\tests\test_backup_ops_linux_runtime_ports.py script\tests\test_backup_ops_manifest_tooling.py script\tests\test_backup_ops_scheduling_tooling.py` -> PASS, 25 tests.
- final PowerShell gates: `test_backup_ops_rehearsal_evidence.ps1` and `test_backup_ops_manifest_ports.ps1` -> PASS.
- final frontend gates: `runtime-control-foolproof-static.spec.js` and seven runtime-control `node --check` scripts -> PASS.
- final plan gate: `check_plan_completion.py` -> PASS, `complete=true`.
- not executed: 真实备份、恢复数据、回滚版本串联；未生成真实 DR 的 `BACKUP_ID`、restore 成功、rollback 成功、四个 `HEALTH_OK` 和最终 PASS。
- residual risk: 真实 DR 未验证，后续声明生产级 DR readiness 前必须补验。

## 2026-05-26 T2/T3 independent verification

- task id: `20260526-foolproof-ops-implementation`
- tester: independent tester
- tested scope: T2 AC-03/04/05 and T3 AC-06/07/08
- test time: 2026-05-26 14:28-14:29 Asia/Shanghai
- worktree: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-implementation\ruoyi-vue-pro`
- production-code changes by tester: none

### Requirement Coverage

- T2 AC-03/04/05: PASS.
- Evidence: `RuntimeOpsGuideServiceImplTest` covers decision wizard scenarios and recommendation output with action, evidence, owners, candidates and blocking reasons.
- Evidence: `RuntimeRollbackCandidateServiceImplTest` covers `servers.test.backupPointsRoot` from backup-ops config, missing config failure, blocked manifest candidate, server-generated candidate id and image tag, candidate-to-dispatch resolution, unknown candidate rejection and blocked candidate rejection.
- Evidence: `RuntimeRestoreCandidateServiceImplTest` covers `servers.test.backupPointsRoot` from backup-ops config, missing `backupPointsRoot` failure, manifest/checksum/rehearsal/snapshot evidence gates, available candidate only when all evidence passes, candidate-to-dispatch backup id resolution and missing snapshot rejection.
- Evidence: `RuntimeControlHighRiskActionContractTest` covers free-text `selectedImageTag` / `selectedBackupId` rejection in favor of `selectedImageCandidateId` / `selectedBackupCandidateId`, and missing owner matrix blocking before dispatch.
- T3 AC-06/07/08: PASS.
- Evidence: `RuntimeInspectionServiceImplTest` covers critical evidence missing -> persisted `NO_GO`, while non-critical probe evidence may remain `PASS`.
- Evidence: `RuntimeBusinessHealthServiceImplTest` covers stable required codes `login`, `erp`, `mes`, `file-object`, `api-error`, `slow-request`, `job-failure`; missing real evidence is not `PASS` and collector exceptions are surfaced as `BLOCKED` with original reason.
- Evidence: `RuntimeProbeServiceImplTest` covers backend/frontend/website probes recording pass/failure, HTTP status, error, duration/sample time, and threshold-triggered alert creation with site-message sender invocation.

### Commands

- command: `mvn -pl yudao-module-infra "-Dtest=RuntimeOpsGuideServiceImplTest,RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest" test`
- result: PASS.
- evidence: Tests run: 15, Failures: 0, Errors: 0, Skipped: 0; BUILD SUCCESS.

- command: `mvn -pl yudao-module-infra "-Dtest=RuntimeInspectionServiceImplTest,RuntimeBusinessHealthServiceImplTest,RuntimeProbeServiceImplTest" test`
- result: PASS.
- evidence: Tests run: 4, Failures: 0, Errors: 0, Skipped: 0; BUILD SUCCESS.

- command: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest" test`
- result: PASS.
- evidence: Tests run: 16, Failures: 0, Errors: 0, Skipped: 0; BUILD SUCCESS.

- command: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlCanonicalContractTest,RuntimeControlHighRiskActionContractTest" test`
- result: EXPECTED FAILURE with allowed non-T2/T3 residual gaps only.
- evidence: `RuntimeControlHighRiskActionContractTest` passed with Tests run: 3, Failures: 0, Errors: 0, Skipped: 0.
- evidence: `RuntimeControlCanonicalContractTest.controllerShouldExposeCanonicalFoolproofOpsEndpointsWithoutOpsSubPrefix` failed only because these T4 endpoints are missing: `GET /infra/runtime-control/capacity/status`, `GET /infra/runtime-control/backup-points`, `GET /infra/runtime-control/incidents/page`.
- evidence: actual endpoints include T2/T3 endpoints `GET /infra/runtime-control/wizard/scenarios`, `POST /infra/runtime-control/wizard/recommendation`, `GET /infra/runtime-control/rollback-candidates`, `GET /infra/runtime-control/restore-candidates`, `POST /infra/runtime-control/inspection-runs`, `GET /infra/runtime-control/inspection-runs/{id}`, `GET /infra/runtime-control/business-health`, `POST /infra/runtime-control/probes/run`, and `GET /infra/runtime-control/probes/latest`.

### Remaining Allowed Failures

- Allowed: `RuntimeControlCanonicalContractTest` still fails for T4 endpoint gaps only: `/capacity/status`, `/backup-points`, `/incidents/page`.
- Not allowed and not observed: T2/T3 endpoint gaps, high-risk candidate bypass, owner-gate bypass, silent PASS on missing inspection/business-health/probe evidence, or existing `RuntimeControlServiceImplTest` regression.

### Release Decision For T2/T3

- T2 decision: PASS.
- T3 decision: PASS.
- Overall T2/T3 conclusion: PASS_WITH_ALLOWED_T4_CONTRACT_FAILURES.

## 2026-05-26 T4 independent verification

### Verification scope

- AC-09：`/capacity/status` 容量状态、日志大小/增长、阈值状态、采样时间、T1 站内信告警、采集失败显式 `BLOCKED`。
- AC-10：`/backup-points`、`/backup-points/{backupId}` 从 backup-ops `servers.test.backupPointsRoot` 读取备份点，展示可恢复性证据与 `lastVerifiedAt`。
- AC-11：事故创建、动作记录、分页查询、关闭门禁和 `stateDir/runtime-ops/incidents.json` 落盘路径。
- 回归：canonical contract 与 `RuntimeControlServiceImplTest`。

### Commands and results

- `mvn -pl yudao-module-infra "-Dtest=RuntimeStorageGuardServiceImplTest,RuntimeBackupDrillServiceImplTest,RuntimeIncidentServiceImplTest" test` -> PASS, 10 tests run, 0 failures, 0 errors, 0 skipped.
- `mvn -pl yudao-module-infra "-Dtest=RuntimeControlCanonicalContractTest,RuntimeControlHighRiskActionContractTest" test` -> PASS, 6 tests run, 0 failures, 0 errors, 0 skipped.
- `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest" test` -> PASS, 16 tests run, 0 failures, 0 errors, 0 skipped.

### Independent coverage conclusion

- AC-09 PASS：`RuntimeStorageGuardServiceImpl` 返回 `sampledAt`、disk/log metrics 和 reasons；磁盘或日志采集异常显式置为 `BLOCKED`；告警触发按任一指标 `WARN/NO_GO` 判断，不依赖汇总状态。reviewer 修复点已覆盖：`RuntimeStorageGuardServiceImplTest.getCapacityStatusShouldStillAlertWhenLogThresholdExceededAndDiskMetricIsBlocked` 验证 disk `BLOCKED` + log `WARN` 时仍创建告警，且 response reasons 与 alert content 同时保留磁盘阻断和日志超阈值两类原因。
- AC-10 PASS：`RuntimeBackupDrillServiceImpl` 从 backup-ops config 的 `servers.test.backupPointsRoot` 读取备份点；manifest/checksum/恢复演练报告/现场快照缺失或解析失败均进入 `UNRECOVERABLE` reasons；合法备份点返回 `lastVerifiedAt`。
- AC-11 PASS：`RuntimeIncidentServiceImpl` 支持创建事故、记录动作和分页查询；关闭前校验责任人门禁、验证结果、剩余风险、复盘状态、关闭人，缺失或未通过即失败；`RuntimeIncidentStore` 写入 `stateDir/runtime-ops/incidents.json`，测试确认未写入 operation store 根目录 `incidents.json`。
- Regression PASS：canonical contract 全绿，高危动作契约全绿，`RuntimeControlServiceImplTest` 全绿。Maven 输出存在 Mockito 动态 agent 的 JDK warning，不影响本次测试结论。

### T4 release decision

- T4 independent verification: PASS.
- 放行结论：放行 T4。

## 2026-05-26 T5 frontend independent review

### Verification scope

- AC-01 到 AC-11 的前端入口和可视化集成。
- canonical API：只调用 `/infra/runtime-control/*` 真实端点，不调用 `/foolproof-overview`、`/ops` 子路径或 `/inspection-reports`。
- candidate-only：回滚/恢复只通过 `selectedImageCandidateId` / `selectedBackupCandidateId`，候选缺失、加载失败或 `BLOCKED` 时显式阻断。
- 原运行控制台能力：总览矩阵、重启、发布/备份/回滚/恢复动作、最近操作、日志弹窗不回归。

### Commands and results

- `node tests/e2e/runtime-control-static.spec.js` -> PASS.
- `node tests/e2e/runtime-control-ops-static.spec.js` -> PASS.
- `node tests/e2e/runtime-control-foolproof-static.spec.js` -> PASS.
- `node --check tests/e2e/runtime-control-rollback-app.e2e.js` -> PASS.
- `node --check tests/e2e/runtime-control-restore-data.e2e.js` -> PASS.
- `node --check tests/e2e/runtime-control-real-dr-flow.e2e.js` -> PASS.
- `NODE_OPTIONS=--max-old-space-size=16384 pnpm ts:check` with runtime-control filter -> PASS for current scope, evidence: `NO_RUNTIME_CONTROL_TYPE_ERRORS; pnpm_ts_check_exit=2`.

### Independent reviewer conclusion

- reviewer: `019e6368-3566-76c1-a8cd-d78a01513050`
- logic_status: PASS.
- usability_status: PASS.
- ui_status: PASS.
- blocking_issues: none.
- required_changes: none.
- final_decision: PASS.

### Remaining T6 risk

- Full `pnpm ts:check` still fails due to existing project-wide auto-import type baseline noise outside `runtime-control`; current T5 scope has no `runtime-control` / `runtimeControl` type errors.
- Real Playwright E2E remains part of T6 because it requires a running frontend/backend path and real tenant login.

## 2026-05-26 T6 overall verification

### Verification scope

- 后端 AC-01 到 AC-11 的服务、控制器、候选门禁、责任人门禁、巡检/健康/探针、容量/备份/事故闭环。
- 前端 canonical API、10 个组件、candidate-only 回滚/恢复、原运行控制台动作入口和日志入口。
- 真实 Playwright 登录路径：优先测试租户 `测试租户/aoteman`，最终只读复核 `芋道源码/admin`，不提交高危动作。
- 高危真实 DR 链路：必须有显式审批和真实回滚标签，否则 fail fast。

### Backend commands

- `mvn -pl yudao-module-infra -DskipTests compile` -> PASS, BUILD SUCCESS。
- `mvn -pl yudao-module-infra "-Dtest=RuntimeControlHighRiskActionContractTest" test` -> RED then GREEN for stricter free-text rejection; final PASS, 5 tests, 0 failures, 0 errors, 0 skipped。
- `mvn -pl yudao-module-infra "-Dtest=RuntimeOpsGuideServiceImplTest,RuntimeInspectionServiceImplTest,RuntimeControlServiceImplTest,RuntimeOpsAlertServiceImplTest,RuntimeIncidentServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS after final reviewer backend fixes, 32 tests, 0 failures, 0 errors, 0 skipped。
- `mvn -pl yudao-module-infra "-Dtest=RuntimeOpsAlertServiceImplTest,RuntimeOpsResponsibilityServiceImplTest,RuntimeOpsGuideServiceImplTest,RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest,RuntimeInspectionServiceImplTest,RuntimeBusinessHealthServiceImplTest,RuntimeProbeServiceImplTest,RuntimeStorageGuardServiceImplTest,RuntimeBackupDrillServiceImplTest,RuntimeIncidentServiceImplTest,RuntimeControlServiceImplTest,RuntimeControlHighRiskActionContractTest,RuntimeControlCanonicalContractTest" test` -> PASS after final reviewer backend fixes, 65 tests, 0 failures, 0 errors, 0 skipped。

### Frontend commands

- `pnpm install --frozen-lockfile` -> PASS。
- `node tests/e2e/runtime-control-static.spec.js` -> PASS。
- `node tests/e2e/runtime-control-ops-static.spec.js` -> PASS。
- `node tests/e2e/runtime-control-foolproof-static.spec.js` -> PASS。
- `node --check tests/e2e/runtime-control-ops-e2e-helper.js` -> PASS。
- `node --check tests/e2e/runtime-control-rollback-app.e2e.js` -> PASS。
- `node --check tests/e2e/runtime-control-restore-data.e2e.js` -> PASS。
- `node --check tests/e2e/runtime-control-real-dr-flow.e2e.js` -> PASS。
- `NODE_OPTIONS=--max-old-space-size=16384 pnpm ts:check` -> PASS, full command exited 0。

### Real Playwright evidence

- RED: test tenant rollback dialog initially failed because `button:has-text("回滚版本")` was disabled; root cause was missing `infra:runtime-control:operate` for `tenant_id=122/user_id=113`。
- RED: test tenant restore dialog initially failed because `button:has-text("恢复数据")` was disabled for the same permission reason。
- GREEN: SQL query verified only test tenant state: `aoteman tenant_id=122,user_id=113`, `tenant_admin role_id=111`, query/restart present and operate missing。
- GREEN: SQL grant inserted exactly one row into `system_role_menu`: `role_id=111, menu_id=900103, tenant_id=122, permission=infra:runtime-control:operate`。
- GREEN: precise Redis cache cleanup ran for `permission_menu_ids:infra:runtime-control:operate` and `menu_role_ids:900103`; Redis returned `0` deleted keys, meaning no stale related key existed after repair。
- GREEN: `测试租户/aoteman` Playwright rollback candidate picker -> PASS, no manual image tag input visible。
- GREEN: `测试租户/aoteman` Playwright restore candidate picker -> PASS, no manual backup id input visible。
- GREEN: after Redis cleanup, `测试租户/aoteman` Playwright rollback and restore candidate picker checks were run again and both remained PASS。
- GREEN: `芋道源码/admin` read-only rollback and restore candidate picker checks -> PASS; this was final read-only verification only and submitted no operation。

### Remaining explicit blocker

- Real destructive DR flow was not executed. `node tests/e2e/runtime-control-real-dr-flow.e2e.js` fails fast unless `RUNTIME_CONTROL_ALLOW_REAL_DR=1` and `RUNTIME_CONTROL_REAL_DR_ROLLBACK_TAG` are provided. This is an intentional high-risk gate, not a fallback. Impact: no evidence yet for actually submitting real backup/restore/rollback in one E2E chain.
- Final reviewer `019e6397-9b9b-7830-921e-d5480febcf19` initially failed release because AC-03/AC-06/operator fail-fast evidence was incomplete. Those backend blockers are repaired and re-verified by the 32-test target run and 65-test runtime-control regression above. The real DR chain remains the only unresolved explicit blocker unless the user grants a scope waiver.

### T6 decision before reviewer

- Backend automated verification: PASS。
- Frontend automated verification: PASS。
- Real browser candidate-only path: PASS for test tenant after minimal test-tenant permission repair。
- High-risk real DR submission: BLOCKED by missing explicit approval and rollback tag。
- Overall supervisor decision before final reviewer: not yet released; waiting independent reviewer to decide whether the high-risk DR gate is acceptable or must remain blocking.

### Historical pre-waiver final reviewer decision

- reviewer: `019e63bc-5aaf-72a0-b240-2d72bc408f28`.
- logic_status: FAIL.
- usability_status: PASS.
- ui_status: PASS.
- final_decision: FAIL.
- reviewer evidence: backend runtime-control 65-test regression PASS; frontend runtime-control static contract 3 tests PASS; `runtime-control-real-dr-flow.e2e.js` syntax check PASS.
- blocking issue: real destructive DR chain was not executed with explicit approval, `RUNTIME_CONTROL_ALLOW_REAL_DR=1`, and a real `RUNTIME_CONTROL_REAL_DR_ROLLBACK_TAG`.
- historical release decision: BLOCKED before scope waiver. Superseded on 2026-05-27 by the user instruction `允许不执行真实 DR，仅按当前非破坏性证据放行。`; current release decision is `PASS_WITH_SCOPE_WAIVER`, with real DR retained as residual risk.

### Real DR execution checklist

- approval required: explicit user approval to submit real operations against the test server.
- required env: `RUNTIME_CONTROL_ALLOW_REAL_DR=1`.
- required env: `RUNTIME_CONTROL_E2E_BASE_URL=<当前 worktree 前端或当前分支部署前端>`; the real DR script now fails fast instead of defaulting to the old remote frontend.
- required env: `RUNTIME_CONTROL_E2E_ACTION_ORIGIN=<当前代码后端 origin>`; the real DR script now fails fast instead of defaulting to the old remote backend.
- required env: `RUNTIME_CONTROL_REAL_DR_ROLLBACK_TAG=<真实回滚标签>`.
- required env: `RUNTIME_CONTROL_REAL_DR_RESTORE_BACKUP_ID=<已演练可恢复备份点>`; the real DR script now fails fast instead of restoring the just-created backup before rehearsal evidence exists.
- read-only candidate found: `RUNTIME_CONTROL_REAL_DR_ROLLBACK_TAG=20260524_035800`, from test-server backup point `/mnt/nas/备份/20260525-103432`; `deploy/image-tag.txt` and `manifest.deploy.imageTag` match. This does not grant execution approval by itself.
- read-only restore candidate check: `/mnt/nas/备份/20260525-103432` lacks `manifest/rehearsal-report.json` and `manifest/现场快照.md`, so it cannot be used as `RUNTIME_CONTROL_REAL_DR_RESTORE_BACKUP_ID` under the current restore candidate gate.
- current-code backend required: remote test backend is UP but does not expose `/admin-api/infra/runtime-control/rollback-candidates` for the current implementation. Real DR E2E must use a current-code backend action origin or a deployed current backend before it can be considered final evidence.
- run directory: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-implementation\yudao-ui-admin-vue3`.
- command: `node tests\e2e\runtime-control-real-dr-flow.e2e.js`.
- expected evidence: accepted `backup-now`, parsed `BACKUP_ID`, succeeded `restore-data`, succeeded `rollback-app`, four `HEALTH_OK` checks, and final `PASS: runtime control real test-server backup restore rollback flow`.

### 2026-05-26 real DR target contract tightening

- RED: `node tests\e2e\runtime-control-foolproof-static.spec.js` -> FAIL because the real DR script still had old remote frontend/backend defaults and no explicit target requirement.
- GREEN: `node tests\e2e\runtime-control-foolproof-static.spec.js` -> PASS after requiring explicit `RUNTIME_CONTROL_E2E_BASE_URL` and `RUNTIME_CONTROL_E2E_ACTION_ORIGIN`.
- GREEN: `node --check tests\e2e\runtime-control-real-dr-flow.e2e.js` -> PASS.
- BLOCKED: same script with current target env and rollback tag candidate still fails before browser/action submission until `RUNTIME_CONTROL_ALLOW_REAL_DR=1` is explicitly provided.

### 2026-05-26 real DR restore candidate contract tightening

- RED: `node tests\e2e\runtime-control-foolproof-static.spec.js` -> FAIL because the real DR script reused the just-created `backupId` for restore and did not require an explicit verified restore candidate.
- GREEN: `node tests\e2e\runtime-control-foolproof-static.spec.js` -> PASS after requiring `RUNTIME_CONTROL_REAL_DR_RESTORE_BACKUP_ID`.
- GREEN: `node --check tests\e2e\runtime-control-real-dr-flow.e2e.js` -> PASS.
- BLOCKED: with current-target env, rollback tag candidate and `RUNTIME_CONTROL_ALLOW_REAL_DR=1`, but without `RUNTIME_CONTROL_REAL_DR_RESTORE_BACKUP_ID`, the script fails before browser/action submission with `RUNTIME_CONTROL_REAL_DR_RESTORE_BACKUP_ID is required`.
- REGRESSION: `node tests\e2e\runtime-control-static.spec.js`, `node tests\e2e\runtime-control-ops-static.spec.js`, `node --check tests\e2e\runtime-control-rollback-app.e2e.js`, and `node --check tests\e2e\runtime-control-restore-data.e2e.js` -> PASS.

### 2026-05-26 manifest.deploy.imageTag candidate parsing

- RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest" test` -> FAIL because rollback/restore candidates did not read `manifest.deploy.imageTag`, and a mismatch with `deploy/image-tag.txt` did not block.
- GREEN: same command -> PASS, 16 tests, 0 failures, 0 errors, 0 skipped.
- REGRESSION: full runtime-control backend command -> PASS, 68 tests, 0 failures, 0 errors, 0 skipped.
- Independent read-only explorer conclusion: local worktree ports are `8098/48098`; local Windows backend may verify current-code HTTP endpoints after startup, but final destructive DR should use a current-code Linux test-server backend/frontend action origin because linux-local backup-ops depends on Linux runtime paths and mounts.

### 2026-05-26 current-code local HTTP read-only verification

- GREEN: `mvn -pl yudao-server -am -DskipTests package` -> PASS; current worktree backend jar was built for local HTTP verification.
- GREEN: launched the built backend on `http://127.0.0.1:48098` with a generated read-only backup-ops config pointing at `D:\ProjectPackage\Int\IntRuoyi\output\runtime\20260526-foolproof-ops-implementation\real-backup-readonly-mirror`; `Get-NetTCPConnection -LocalPort 48098 -State Listen` confirmed the listener.
- GREEN: `Invoke-RestMethod http://127.0.0.1:48098/actuator/health` -> PASS, `status=UP`.
- GREEN: direct API login against current-code backend with `tenant-id=122`, `aoteman/admin123` -> PASS, `userId=113`, access token returned.
- GREEN: `GET /admin-api/infra/runtime-control/rollback-candidates` -> PASS, one candidate `rollback:20260525-103432`, `imageTag=20260524_035800`, `status=AVAILABLE`, no blocked reasons.
- GREEN: `GET /admin-api/infra/runtime-control/restore-candidates` -> PASS, one candidate `restore:20260525-103432`, `imageTag=20260524_035800`, `status=BLOCKED`, blocked by `缺少恢复演练报告` and `缺少恢复前现场快照`.
- BLOCKED: this remains read-only current-code HTTP evidence only. It does not satisfy the final destructive DR chain, which still needs explicit approval, a current-code Linux action origin, and a rehearsed restore backup id.

### 2026-05-26 backup-ops rehearsal evidence writeback

- RED: pre-fix Linux runner did not contain `write_rehearsal_evidence`; command against `d7b4891fd9^` failed with `missing linux rehearsal manifest evidence writer`.
- RED: pre-fix PowerShell runner did not contain `Write-BackupOpsRehearsalEvidence`; command against `7ea290f68c^` failed with `missing powershell rehearsal manifest evidence writer`.
- RED: worker A initial PowerShell implementation still referenced non-exported helper commands; reviewer check against `7ea290f68c` failed with `worker A initial implementation depended on non-exported helper commands`.
- GREEN: `powershell -NoProfile -ExecutionPolicy Bypass -File .\script\tests\test_backup_ops_rehearsal_evidence.ps1` -> PASS, including success writeback, failed upload no forged `PASSED`, and missing SSH key fail-fast scenarios.
- GREEN: `python -m pytest script\tests\test_backup_ops_linux_runtime_tooling.py script\tests\test_backup_ops_linux_runtime_rehearsal_tooling.py script\tests\test_backup_ops_manifest_tooling.py` -> PASS, 9 tests.
- GREEN: `python -m py_compile script\backup-ops\linux\backup_ops_linux.py` -> PASS.
- REVIEW: committed `d7b4891fd9`, `7ea290f68c`, and reviewer fix `c4b343df7f` cover Linux and PowerShell rehearsal evidence writeback. This resolves the prior production-path gap for generating `manifest/rehearsal-report.json` and `manifest/现场快照.md` during a real rehearsal.
- BLOCKED: no real Linux rehearsal has been executed yet, so no server restore candidate id can be supplied to `RUNTIME_CONTROL_REAL_DR_RESTORE_BACKUP_ID`.

### 2026-05-26 rehearsal latest explicit scheduler policy

- RED: `python -m pytest script\tests\test_backup_ops_linux_runtime_ports.py -k "rehearsal_requires_explicit"` -> FAIL because Linux `rehearsal()` could not distinguish manual and scheduled operators.
- RED: `powershell -NoProfile -ExecutionPolicy Bypass -File .\script\tests\test_backup_ops_rehearsal_evidence.ps1` -> FAIL because manual operator `worker-a` without `SelectedBackupId` still succeeded.
- RED: `python -m pytest script\tests\test_backup_ops_scheduling_tooling.py -q` -> FAIL because the scheduled task registration did not pass `-OperatorName "scheduler"`.
- GREEN: the same three commands -> PASS after manual/external rehearsal now blocks without explicit backup id, while the Windows `IntRuoyi Rehearsal` task explicitly marks the scheduled path as `scheduler`.
- RED: reviewer follow-up found direct PowerShell `Invoke-RehearsalUseCase` still defaulted `OperatorName` to `scheduler`; the rehearsal evidence harness failed until default/no-operator calls were expected to block.
- GREEN: `powershell -NoProfile -ExecutionPolicy Bypass -File .\script\tests\test_backup_ops_rehearsal_evidence.ps1` -> PASS after the default `OperatorName` became empty; default/no-operator and manual calls both block without `SelectedBackupId`, explicit scheduler still passes.
- BLOCKED: this closes the implicit latest fallback risk, but no real Linux rehearsal has been executed, so final DR release remains blocked.
