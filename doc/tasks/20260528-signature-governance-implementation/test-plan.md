# Test Plan：电子签名治理增强

## Purpose

本测试计划为后续 worker、主 reviewer、独立 tester 提供严格 TDD 和真实 E2E 验收边界。所有功能点必须先 RED，再 GREEN，再 REGRESSION。缺真实前置条件时，正确结果是可验证的 `BLOCKED`，不是 skip、mock 成功、接口直写状态或静态脚本替代真实用户路径。

## Common Test Rules

- 后端测试优先 Maven 定向测试，覆盖 fail-fast、状态机、审计、hash、权限、幂等和无 fallback。
- 前端静态验证必须包含 `npm run ts:check`；E2E 文件至少通过 `node --check`。
- E2E 必须用 Playwright 从 `http://localhost:8081` 登录真实测试租户账号操作前端，API 只用于最终核验。
- 缺真实账号、测试数据、Object Lock bucket、恢复权限、质量 owner、审阅签字策略或 IntAuth 可访问环境时，E2E 用真实页面断言 `BLOCKED` 和影响，不得跳过。
- 所有 BDD、RED、GREEN、REGRESSION 证据后续必须写入 `execution-log.md`，本文件只定义计划。

## Command Matrix

### Backend Maven

- RED focused: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceRetention* test`
- RED focused: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceReview* test`
- RED focused: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceCsv* test`
- RED focused: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernancePolicy* test`
- GREEN focused: same focused command after minimal implementation.
- REGRESSION governance: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernance* test`
- REGRESSION DCC signature: `mvn -pl yudao-module-dcc -Dtest=*DccControlledFileSignatureEvidence*,*DccSignatureVerification*,*DccElectronicSignatureAuthorization* test`

### Frontend Static

- RED/GREEN typecheck: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
- E2E syntax check: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`node --check tests/e2e/signature-governance-retention-recovery.e2e.js`
- E2E syntax check: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`node --check tests/e2e/signature-governance-periodic-review.e2e.js`
- E2E syntax check: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`node --check tests/e2e/signature-governance-csv-package.e2e.js`
- E2E syntax check: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`node --check tests/e2e/signature-governance-policy.e2e.js`

### Playwright E2E

- F1: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-retention-recovery.e2e.js`
- F2: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-periodic-review.e2e.js`
- F3: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-csv-package.e2e.js`
- F4: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-policy.e2e.js`
- Full governance regression: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-*.e2e.js`

## BDD and TDD Plan

### F1 Retention / Recovery

BDD: Object Lock 前置检查失败即阻断留存启用 -> Given 测试 bucket 未启用 Object Lock 或权限不足 / When 运维在留存恢复页面执行预检 / Then 系统显示 blocker，不写普通 bucket 成功 receipt。

- RED backend:
  - Add tests for missing Object Lock, missing Versioning, missing Default Retention, missing owner, missing sample DCC signature, missing eDHR archive.
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceRetention* test`
  - Expected RED reason: controller/service/precheck does not exist or does not return typed blocker.
- GREEN backend:
  - Minimal implementation returns explicit blocker and impact; no fallback receipt.
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceRetention* test`
- REGRESSION backend:
  - Command: `mvn -pl yudao-module-dcc -Dtest=*DccControlledFileSignatureEvidence*,*SignatureGovernanceRetention* test`

BDD: 恢复演练证明签名证据可恢复 -> Given 存在同一 backupId、样例 DCC 签名和 eDHR 归档 / When 运维在验证环境执行恢复演练 / Then 报告证明对象可读取且 SHA-256 与 evidenceHash 匹配。

- RED backend:
  - Add tests for hash mismatch, missing version id, report write failure, audit write failure.
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceRetention* test`
- GREEN backend:
  - Minimal implementation marks rehearsal failed unless object stat, version id, SHA-256, DCC evidenceHash, eDHR archive sha256, report and audit all pass.
- REGRESSION backend:
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceRetention* test`

#### E2E-F1: Retention Precheck Blocker

- test_case_id: `E2E-F1-BLOCKED-PRECHECK`
- setup:
  - Frontend available at `http://localhost:8081`.
  - Real test tenant system/ops account exists.
  - Test bucket intentionally lacks Object Lock or required permission, or environment variables are absent.
- steps:
  1. Login through the frontend with the real test tenant account.
  2. Navigate to `/signature-governance/retention-recovery` via real menu or route.
  3. Click retention precheck.
  4. Open blocker detail.
  5. Use final API/database check only to confirm no success receipt was written.
- expected_result:
  - Page shows `BLOCKED` with exact missing precondition and impact.
  - No ordinary bucket, backup path, empty receipt, or default-success receipt is created.
  - Playwright test passes because the blocker is observed, not because the case is skipped.
- evidence:
  - Playwright trace/screenshot of blocker.
  - API/database evidence showing no success receipt.
  - Execution log marker: `GREEN: npx playwright test ... --grep @blocked-precondition -> PASS`.

#### E2E-F1B: Full Recovery Rehearsal

- test_case_id: `E2E-F1-FULL-RECOVERY`
- setup:
  - Object Lock/Versioning/Default Retention test bucket is available.
  - Independent rehearsal runtime, backupId, restore permission, sample DCC signature ID and sample eDHR archive ID are available.
- steps:
  1. Login through the frontend with the real ops account.
  2. Navigate to retention recovery page.
  3. Run precheck and confirm all requirements pass.
  4. Start recovery rehearsal for the same backupId and selected DCC/eDHR samples.
  5. View or download the report.
  6. Use final API/database check to verify object version id, SHA-256, DCC evidenceHash, eDHR archive sha256, audit event and owner review status.
- expected_result:
  - Rehearsal succeeds only when all hash and report checks pass.
  - Any hash mismatch, missing version id, report write failure or audit failure marks rehearsal failed.
- evidence:
  - Playwright trace/screenshot/report artifact.
  - Final API/database verification output.
- blocked_result:
  - If any setup item is missing, E2E must assert `BLOCKED` with missing item and impact; do not run mock recovery.

### F2 Periodic Review

BDD: 质量人员创建周期审阅批次 -> Given owner、周期、规则和数据源齐备 / When 质量账号创建并汇聚批次 / Then 系统生成冻结快照和 `snapshotHash`。

- RED backend:
  - Add tests for missing owner, missing period, missing rule version, missing data source, missing review signature strategy.
  - Add tests proving collected records generate immutable snapshotHash.
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceReview* test`
  - Expected RED reason: batch/snapshot service does not exist or does not enforce blockers.
- GREEN backend:
  - Minimal implementation creates batch, collects projections, freezes snapshot and returns blocker for missing prerequisites.
- REGRESSION backend:
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceReview*,*DccElectronicSignatureAuthorization* test`

BDD: 审阅签字前存在开放整改 -> Given 批次存在 `OPEN` 或 `OVERDUE` 整改 / When 质量人员提交审阅签字 / Then 系统拒绝签字并列出阻塞项。

- RED backend:
  - Add tests for open remediation, overdue remediation, pending review remediation, approved exception, and final export from frozen snapshot.
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceReview* test`
- GREEN backend:
  - Minimal implementation rejects sign/close with explicit blocker until remediation states are closed or exception-approved.
- REGRESSION backend:
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceReview* test`

#### E2E-F2: Create and Collect Review Batch

- test_case_id: `E2E-F2-CREATE-COLLECT`
- setup:
  - Real test tenant quality account exists.
  - DCC/eDHR/Showroom/IntAuth sample records exist or missing-data blocker is expected.
  - Review owner, period, rule version and data source permissions exist or expected blocker is configured.
- steps:
  1. Login through the frontend with the quality account.
  2. Navigate to `/signature-governance/periodic-review`.
  3. Create a review batch with owner, period, scope, rule version and due date.
  4. Trigger collection.
  5. Open the batch detail page.
  6. Use final API/database check to verify snapshotHash and frozen snapshot rows.
- expected_result:
  - Batch reaches collected/reviewing state with frozen snapshotHash when prerequisites exist.
  - Missing owner/rule/data source/signature strategy returns `BLOCKED` with exact impact.
- evidence:
  - Playwright trace/screenshot of batch detail and snapshotHash.
  - Final API/database snapshot evidence.

#### E2E-F2B: Remediation Blocks Signature

- test_case_id: `E2E-F2-REMEDIATION-SIGN-BLOCK`
- setup:
  - Real review batch exists with at least one abnormal item, or a real source record produces `HISTORICAL_UNBOUND`, hash mismatch, authorization exception or policy exception.
  - Review signature strategy exists for full GREEN; otherwise blocker is expected.
- steps:
  1. Open batch detail.
  2. Create remediation for an abnormal item.
  3. Attempt review signature while remediation is `OPEN` or `OVERDUE`.
  4. Upload close evidence and submit for review.
  5. Reviewer closes remediation or approves exception.
  6. Attempt signature and close batch.
  7. Export final review package.
- expected_result:
  - Signature and close are rejected while open/overdue/pending remediation exists.
  - Final close/export succeeds only after required remediation or exception approval and confirmed signature strategy.
- evidence:
  - Playwright trace/screenshot of signature blocker, remediation closure and export.
  - Final API/database evidence for remediation status, signature, export hash and audit events.
- blocked_result:
  - If review signature strategy is missing, E2E asserts final signing is `BLOCKED`; earlier create/collect/remediation paths may still be GREEN.

### F3 CSV / Quality Package

BDD: CSV 包缺质量批准时发布失败 -> Given 工程测试通过但 owner、培训、模板、变更单或 QA 批准缺失 / When reviewer 执行 release gate / Then 结论为 `BLOCKED`。

- RED backend:
  - Add tests for missing quality owner, template, SOP, training, changeControlId, QA approval and recovery evidence.
  - Add test that engineering test pass does not auto-approve QA status.
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceCsv* test`
  - Expected RED reason: CSV package/gate service does not exist or returns default success.
- GREEN backend:
  - Minimal implementation returns package status and release gate `BLOCKED` with missing prerequisites.
- REGRESSION backend:
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceCsv*,*SignatureGovernanceRetention* test`

BDD: CSV 包批准进入发布门禁 -> Given URS/FRS/IQ/OQ/PQ、追溯矩阵、SOP、培训、变更控制均批准 / When release reviewer 执行门禁 / Then 质量包状态可作为 GO 证据之一。

- RED backend:
  - Add tests for trace matrix references and approved QA package state.
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceCsv* test`
- GREEN backend:
  - Minimal implementation links requirements, design, tests, evidence, owner, blockers and qualityApprovalRef.
- REGRESSION backend:
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceCsv* test`

#### E2E-F3: CSV Package Blocked Gate

- test_case_id: `E2E-F3-BLOCKED-GATE`
- setup:
  - Real release reviewer account exists.
  - Test release or release candidate exists.
  - At least one quality prerequisite is intentionally missing, or real missing condition exists.
- steps:
  1. Login through the frontend with release reviewer account.
  2. Navigate to `/signature-governance/csv-package`.
  3. Open the target release/package.
  4. Inspect URS, FRS, risk, IQ/OQ/PQ, trace matrix, SOP, training, change control, QA approval and evidence index.
  5. Trigger or view release gate.
  6. Use final API/database check to confirm gate status and missing prerequisites.
- expected_result:
  - Release gate shows `BLOCKED` with exact missing quality prerequisites.
  - Engineering tests shown as evidence do not change QA approval status.
  - No frontend/API path can convert missing QA approval into GO.
- evidence:
  - Playwright trace/screenshot of CSV package and gate blocker.
  - Final API/database gate status evidence.

#### E2E-F3B: CSV Package Full Approval

- test_case_id: `E2E-F3-FULL-APPROVAL`
- setup:
  - QA owner, formal templates, training evidence, changeControlId, QA approval and recovery evidence exist in test tenant.
  - Release reviewer account has permission.
- steps:
  1. Login as release reviewer.
  2. Open CSV package page.
  3. Review trace matrix and each quality document status.
  4. Open release approval/gate state.
  5. Use final API/database check to verify qualityApprovalRef, changeControlId, training evidence, IQ/OQ/PQ evidenceRef and release gate state.
- expected_result:
  - Gate can be GO only when all quality prerequisites are present and approved.
  - Trace matrix maps requirements to design, tests, evidence, owner, blocker and approval references.
- evidence:
  - Playwright trace/screenshot of trace matrix and GO state.
  - Final API/database evidence.
- blocked_result:
  - If any quality material is missing, E2E asserts `BLOCKED`; do not create fake QA approval.

### F4 Cross-Module Policy

BDD: 策略动作未注册必须阻断 -> Given 模块提交未知 actionCode / When 用户在真实签名路径提交 / Then 请求 fail fast，业务状态不推进并写失败审计。

- RED backend:
  - Add tests for missing policy source, missing adapter, unregistered action, unreachable password verification source, missing HMAC config.
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernancePolicy* test`
  - Expected RED reason: policy service/adapter registry does not exist or silently allows default action.
- GREEN backend:
  - Minimal implementation rejects missing policy/action/adapter with typed error and failure audit.
- REGRESSION backend:
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernancePolicy*,*DccSignatureVerification*,*DccElectronicSignatureAuthorization* test`

BDD: 跨模块策略源约束签名动作 -> Given 统一策略版本已激活且模块 adapter 已注册 / When DCC/eDHR/Showroom/IntAuth 发起签名动作 / Then 动作含义、授权、失败行为和证据字段按策略执行。

- RED backend:
  - Add tests proving DCC adapter preserves HMAC payload order, evidenceHash, authorization audit and lock behavior.
  - Add tests proving eDHR projection preserves field audit hashes.
  - Add tests proving Showroom release signature binds release_id, manifest_hash and source snapshot hash.
  - Add tests proving IntAuth cannot replace production DCC/eDHR source while authority blocker remains.
- GREEN backend:
  - Minimal implementation exposes adapter/projection and enforces no production switch without explicit approval.
- REGRESSION backend:
  - Command: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernancePolicy* test`

BDD: 历史不可验证签名保持风险标识 -> Given 历史签名缺源文件 hash / When 汇聚审阅或统一 projection / Then 系统保留风险标识，不改写为 `VALID`。

- RED backend:
  - Add tests for `HISTORICAL_UNBOUND`, `LEGACY_VERIFIED_BY_SOURCE`, exception-approved status and forbidden rewrite to `VALID`.
- GREEN backend:
  - Minimal implementation preserves risk status and requires review/exception approval.

#### E2E-F4: Registered Action Projection

- test_case_id: `E2E-F4-REGISTERED-ACTION-PROJECTION`
- setup:
  - Real test tenant account can execute DCC/eDHR/Showroom signature paths.
  - Registered action dictionary and adapter are active for test tenant.
  - IntAuth test endpoint is available for read-only projection or explicit test-tenant trial, if needed.
- steps:
  1. Login through the frontend.
  2. Execute a real DCC, eDHR or Showroom signature path using an existing business entry.
  3. Navigate to `/signature-governance/policy`.
  4. Open policy action/projection detail for the signature.
  5. Use final API/database check to verify action, meaning, adapter, policyVersion, evidence projection and source module signature result.
- expected_result:
  - Governance projection is visible and source module signature remains valid.
  - Original DCC/eDHR/Showroom behavior is not silently changed.
- evidence:
  - Playwright trace/screenshot of source signature and policy projection.
  - Final API/database evidence from source module and governance projection.

#### E2E-F4B: Missing Policy or Adapter Fail-Fast

- test_case_id: `E2E-F4-FAIL-FAST`
- setup:
  - Real frontend path exists for a test action with missing policy source, disabled adapter or unregistered action.
  - Test tenant data can be used without changing production data.
- steps:
  1. Login through the frontend.
  2. Attempt the real signature action with missing/disabled policy condition.
  3. Observe error in source module or governance policy page.
  4. Use final API/database check to confirm business state did not advance and failure audit exists.
- expected_result:
  - Request fails fast with exact missing precondition and impact.
  - No default policy, alternate source, fallback verifier, mock signature or state advancement occurs.
- evidence:
  - Playwright trace/screenshot of fail-fast message.
  - Final API/database evidence for unchanged business state and failure audit.
- blocked_result:
  - If real test tenant, signature password/challenge or sample source record is missing, E2E asserts `BLOCKED` through the UI.

## System Regression Gate

The independent tester must run or explicitly block the following:

| Area | Command | Pass Criteria |
| --- | --- | --- |
| Governance backend | `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernance* test` | All implemented focused tests pass; blocker tests fail fast with typed errors. |
| DCC signature regression | `mvn -pl yudao-module-dcc -Dtest=*DccControlledFileSignatureEvidence*,*DccSignatureVerification*,*DccElectronicSignatureAuthorization* test` | Existing evidence hash, HMAC, authorization and lock behavior unchanged. |
| Frontend typecheck | 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check` | New API clients and views typecheck. |
| E2E syntax | 在前端 worktree 逐条运行：`node --check tests/e2e/signature-governance-retention-recovery.e2e.js`、`node --check tests/e2e/signature-governance-periodic-review.e2e.js`、`node --check tests/e2e/signature-governance-csv-package.e2e.js`、`node --check tests/e2e/signature-governance-policy.e2e.js` | E2E files are syntactically valid. |
| Governance E2E | 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-*.e2e.js` | Each function has real GREEN or verifiable `BLOCKED`; no skip/mock success. |

## Blocked E2E Evidence Requirements

An E2E `BLOCKED` result is acceptable only when all items below are true:

- The test logs in through the real frontend or reaches the real page route after authenticated setup.
- The UI shows `BLOCKED`, missing precondition and impact.
- The test asserts no success state or business advancement was written.
- The evidence names the missing prerequisite and required resolution.
- The execution log does not label the full feature GREEN.

## No-Fallback Assertions

Every feature must include at least one negative test asserting:

- No ordinary bucket or ordinary backup replaces Object Lock/WORM.
- No live snapshot query replaces frozen periodic review snapshot.
- No engineering test result auto-approves QA status.
- No default policy, alternate strategy source, fallback verifier or mock signature replaces the configured strategy.
- No historical unbound signature is rewritten to new `VALID`.
- No exception is swallowed into default success.

## Decomposition Test Self-Check

- F1/F2/F3/F4 each has backend RED/GREEN/REGRESSION, frontend static validation and Playwright E2E.
- Every feature point has at least one E2E test case with setup, steps, expected_result and evidence.
- Missing real prerequisites produce verifiable E2E `BLOCKED`, not skip.
- Commands include backend Maven, frontend `node --check`, E2E and `npm run ts:check`.
- Full GREEN is explicitly gated by real environment, data, account and approval prerequisites.
