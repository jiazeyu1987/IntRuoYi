# Test Plan: Route A Jimu Visual Fidelity Round 6

## Scope

本测试计划覆盖 Round 6 真实前端清除、真实 `A 直接 .doc` 生成、源 Word 优先对比、按差异触发的严格 TDD、主 agent review、最终回归与收尾门禁。测试证据必须写入任务执行记录或任务 evidence；Round 5 证据只能作为背景，不能作为本轮通过证据。

所有生产行为变化必须先记录 BDD 场景，再执行 `RED -> GREEN -> REGRESSION`。缺少源 Word、测试租户、前端入口、服务依赖、Jimu 数据、数据库、Redis 或 Playwright 能力时必须 fail fast。禁止 fallback、mock 成功、默认成功值、静默 skip、旧数据复用和 API-only 替代真实点击。

## Test Cases

### TC-R6-001

- test_case_id: `TC-R6-001`
- mapped_task_ids: `["R6-DIAG-00"]`
- mapped_acceptance_ids: `["AC-04", "AC-11", "AC-13"]`
- environment_or_setup:
  - Backend workspace: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro`
  - Frontend workspace: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\yudao-ui-admin-vue3`
  - Source Word: `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc`
  - Expected task ports from `task.md`: frontend `8109`, backend `48109`
- steps:
  - Verify the source Word exists, is readable, and can be parsed by the real source extraction path.
  - Verify login and server access docs are available and identify the test tenant.
  - Verify MySQL, Redis, Jimu dependencies, backend health, frontend runtime, and Playwright browser automation.
  - Verify the destructive clear action will target only the test tenant generated Jimu reports.
- expected_result: All prerequisites are available and recorded. Any missing or unhealthy prerequisite produces a blocker with exact impact; no skip or fallback counts as pass.
- evidence: Execution-log entries with command outputs or summarized health checks, source parse proof, runtime ports, and tenant safety confirmation.

### TC-R6-002

- test_case_id: `TC-R6-002`
- mapped_task_ids: `["R6-DIAG-01"]`
- mapped_acceptance_ids: `["AC-01", "AC-02", "AC-03", "AC-11"]`
- environment_or_setup:
  - Playwright operates the real frontend, not direct API calls.
  - Use the test tenant from project login docs.
  - Backend and frontend services must be healthy from `TC-R6-001`.
- steps:
  - Login through the real frontend.
  - Navigate to the Jimu report page containing the Route A controls.
  - Click the visible clear button and confirm the dialog; record the actual button text and `DELETE /mes/pro/batch-record-report/delete-all`.
  - After clear succeeds, click the visible `A 直接 .doc` button; record the actual button text and `POST /mes/pro/batch-record-report/recognize-fixed?routeKey=A`.
  - Verify `importedCount=15` and page or final query shows 15 Route A reports generated after the clear time.
- expected_result: Real UI clear and real UI generation pass, latest 15 reports are traceable by metadata, and no browser console/page errors hide a failure.
- evidence: Playwright summary, network request/response summary, deletion count, clear time, imported count, latest report metadata, screenshots only as supplemental evidence.

### TC-R6-003

- test_case_id: `TC-R6-003`
- mapped_task_ids: `["R6-DIAG-02"]`
- mapped_acceptance_ids: `["AC-04", "AC-11"]`
- environment_or_setup:
  - Source Word is the authority.
  - The source extractor/parser must use real `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc`.
- steps:
  - Run the real source structure extraction for the Word document.
  - Confirm source tables, rows, columns, widths, heights, merges, headers, footers, summary, and line-clearance structures are extracted.
  - Fail the test if the source file is missing, unreadable, parser throws, or a test is skipped due to missing source file.
- expected_result: Source structure extraction succeeds and produces a complete comparison baseline. Source parse failure blocks the task.
- evidence: Source extraction output path, parser command/result, extracted table count, and no-skip confirmation.

### TC-R6-004

- test_case_id: `TC-R6-004`
- mapped_task_ids: `["R6-DIAG-02"]`
- mapped_acceptance_ids: `["AC-03", "AC-05", "AC-06", "AC-07", "AC-08", "AC-11"]`
- environment_or_setup:
  - Latest Jimu JSON and metadata must come from `TC-R6-002` generation.
  - Source structure comes from `TC-R6-003`.
- steps:
  - Export the latest 15 Route A Jimu JSON objects and metadata.
  - Prove all exported objects are newer than the clear action.
  - Compare each source/Jimu table on page header, page footer, pagination rhythm, header hierarchy, detail block structure, column-width ratio, row/block height, row/column merges, blank cells/slash placeholders, summary and line-clearance areas.
  - Classify each dimension as PASS, difference, blocker, or main-agent-approved non-round scope.
- expected_result: All ten dimensions are compared for all 15 reports. Any stale object, missing dimension, or unclassified difference blocks completion.
- evidence: Jimu export, comparison JSON/Markdown summary, table-by-table dimension matrix, generation metadata.

### TC-R6-005

- test_case_id: `TC-R6-005`
- mapped_task_ids: `["R6-GATE-01"]`
- mapped_acceptance_ids: `["AC-06", "AC-10", "AC-11", "AC-15"]`
- environment_or_setup:
  - Requires completed comparison from `TC-R6-004`.
  - Main agent is reviewer/supervisor.
- steps:
  - Review every difference and classify it as shared-rule fix candidate, blocker, or approved non-round scope.
  - If no actionable source-first difference exists, record the no-code path and proceed to regression/final verification.
  - If implementation is needed, create one child-agent task per optimization direction with mutually exclusive write scope.
  - Reject any proposed fix that depends on report title, process name, table number, source table index, record number, or version.
- expected_result: Implementation is driven only by actual latest differences; no code task is pre-assumed.
- evidence: Diff triage notes, child task assignments, or no-code decision in execution log.

### TC-R6-006

- test_case_id: `TC-R6-006`
- mapped_task_ids: `["R6-IMPL-PARSER"]`
- mapped_acceptance_ids: `["AC-04", "AC-06", "AC-09", "AC-10", "AC-12"]`
- environment_or_setup:
  - Run only if `R6-GATE-01` assigns an actual parser difference.
  - Child agent write scope is parser production code and parser tests only.
- steps:
  - Record BDD for the parser behavior.
  - Add or update a parser test that fails for the actual difference; run RED and record the expected failure reason.
  - Implement the minimal shared parser rule.
  - Run GREEN parser tests and affected regression tests.
  - Scan changed parser code for prohibited content-specific literals or branches.
- expected_result: Parser difference is fixed by a shared rule with RED/GREEN evidence, or blocked with exact reason.
- evidence: BDD/RED/GREEN markers, parser test output, hardcoding scan result, main-agent review result.

### TC-R6-007

- test_case_id: `TC-R6-007`
- mapped_task_ids: `["R6-IMPL-LAYOUT"]`
- mapped_acceptance_ids: `["AC-05", "AC-06", "AC-07", "AC-08", "AC-09", "AC-10", "AC-12"]`
- environment_or_setup:
  - Run only if `R6-GATE-01` assigns an actual layout calibration difference.
  - Child agent write scope is layout calibrator production code and layout tests only.
- steps:
  - Record BDD for the layout invariant.
  - Write a failing RED test for the actual width, height, page type, row type, or layout-solving difference.
  - Implement the minimal shared layout rule.
  - Run GREEN layout tests and affected JSON/report regression tests.
  - Scan for report-specific hardcoding and fallback logic.
- expected_result: Layout difference closes without touching unrelated domains or introducing content-specific branches.
- evidence: BDD/RED/GREEN markers, Maven test output, hardcoding scan, main-agent review.

### TC-R6-008

- test_case_id: `TC-R6-008`
- mapped_task_ids: `["R6-IMPL-SHAPE"]`
- mapped_acceptance_ids: `["AC-05", "AC-06", "AC-08", "AC-09", "AC-10", "AC-12"]`
- environment_or_setup:
  - Run only if `R6-GATE-01` assigns an actual shape or row-type difference.
  - Child agent write scope is shape-rule production code and shape-rule tests only.
- steps:
  - Record BDD for the observable row/shape behavior.
  - Write RED test for row classification, title recognition, checkbox state, blank/slash placeholder, or structural shape difference.
  - Implement a shared structural rule.
  - Run GREEN shape-rule tests and affected report tests.
  - Scan for content-specific detectors.
- expected_result: Shape-rule difference is fixed or blocked with strict TDD evidence.
- evidence: BDD/RED/GREEN markers, test output, scan output, review conclusion.

### TC-R6-009

- test_case_id: `TC-R6-009`
- mapped_task_ids: `["R6-IMPL-JSON"]`
- mapped_acceptance_ids: `["AC-05", "AC-06", "AC-07", "AC-08", "AC-09", "AC-10", "AC-12"]`
- environment_or_setup:
  - Run only if `R6-GATE-01` assigns an actual Jimu JSON/rendering difference.
  - Child agent write scope is `MesProBatchRecordReportJsonBuilder` and JSON builder tests only.
- steps:
  - Record BDD for the source-priority Jimu JSON behavior.
  - Add a RED test reproducing the exact row, column, width, height, merge, header/footer, blank-cell, summary, or line-clearance difference.
  - Implement the minimal shared JSON builder rule.
  - Run targeted GREEN and full `MesProBatchRecordReportJsonBuilderTest`.
  - Scan changed code for source-document literals, table-index branches, record/version branches, fallback, or silent downgrade.
- expected_result: JSON/rendering difference closes under a shared rule and full JSON builder regression passes.
- evidence: BDD/RED/GREEN markers, full JSON builder test output, scan result, review conclusion.

### TC-R6-010

- test_case_id: `TC-R6-010`
- mapped_task_ids: `["R6-IMPL-SERVICE-GATEWAY"]`
- mapped_acceptance_ids: `["AC-01", "AC-02", "AC-03", "AC-09", "AC-10", "AC-11", "AC-12"]`
- environment_or_setup:
  - Run only if `R6-GATE-01` assigns an actual delete/generate/persistence/metadata behavior gap.
  - Child agent write scope is service/gateway/controller code and tests only.
- steps:
  - Record BDD for the service or metadata behavior.
  - Add RED test for generation count, deletion behavior, metadata traceability, Jimu persistence, or stale-object prevention.
  - Implement the minimal fail-fast service/gateway change.
  - Run GREEN service/gateway/controller tests.
  - Confirm exceptions are not swallowed and no mock/default success is returned.
- expected_result: Service/gateway behavior is correct, traceable, and fail-fast.
- evidence: BDD/RED/GREEN markers, test output, exception/fail-fast review, main-agent review.

### TC-R6-011

- test_case_id: `TC-R6-011`
- mapped_task_ids: `["R6-IMPL-FRONTEND"]`
- mapped_acceptance_ids: `["AC-01", "AC-02", "AC-08", "AC-09", "AC-11", "AC-14"]`
- environment_or_setup:
  - Run only if the real frontend path is broken or the frontend is modified.
  - UI changes must follow `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`.
- steps:
  - Record BDD for the real user path failure.
  - Create RED frontend test or Playwright evidence showing the failure.
  - Implement the smallest real-path repair without adding test-only controls.
  - Run the relevant frontend test/type/build command.
  - Re-run Playwright clear and `A 直接 .doc` generation through visible controls.
- expected_result: Real user path works through the frontend; API-only verification is not accepted.
- evidence: RED/GREEN frontend or Playwright output, build/typecheck output if applicable, visible-control screenshots as supplemental evidence, review result.

### TC-R6-012

- test_case_id: `TC-R6-012`
- mapped_task_ids: `["R6-REVIEW-01"]`
- mapped_acceptance_ids: `["AC-06", "AC-09", "AC-10", "AC-11", "AC-15", "AC-16"]`
- environment_or_setup:
  - Run after any instantiated implementation task returns.
  - Main agent performs independent review.
- steps:
  - Verify each production code change has matching BDD, RED, GREEN, and regression evidence.
  - Verify each child agent stayed within its exclusive write scope.
  - Run `rg` scans on changed production files for prohibited source-specific terms, report-title/process/table branches, record/version branches, source-table-index branches, fallback, mock success, default success, and swallowed exceptions.
  - Reject or send back any change that violates scope, testing, or no-fallback rules.
- expected_result: Only shared-rule, TDD-backed, no-fallback changes remain.
- evidence: Review notes, scan command/result, accepted/rejected file list, rerun test evidence as needed.

### TC-R6-013

- test_case_id: `TC-R6-013`
- mapped_task_ids: `["R6-REGRESSION-01"]`
- mapped_acceptance_ids: `["AC-12", "AC-13", "AC-14"]`
- environment_or_setup:
  - Backend workspace uses PowerShell 5.1-safe commands.
  - Run after review, or after no-code triage if no implementation was needed.
- steps:
  - Always run `mvn --% -pl yudao-module-mes -Dtest=MesProBatchRecordReportJsonBuilderTest test`.
  - Run affected parser, layout, shape rules, service, controller, or gateway tests based on actual touched scope.
  - Run `mvn --% -pl yudao-server -am -DskipTests package`.
  - If frontend changed, run project-appropriate frontend test/type/build command.
- expected_result: Required regression and package gates pass without skipped required source tests.
- evidence: Maven and frontend command outputs summarized in execution log, surefire result counts, package result.

### TC-R6-014

- test_case_id: `TC-R6-014`
- mapped_task_ids: `["R6-VERIFY-01"]`
- mapped_acceptance_ids: `["AC-01", "AC-02", "AC-03", "AC-04", "AC-05", "AC-06", "AC-07", "AC-08", "AC-11", "AC-13", "AC-14", "AC-15"]`
- environment_or_setup:
  - Backend package from `TC-R6-013` is running and healthy.
  - Frontend runtime points to the task backend.
  - Use the test tenant only.
- steps:
  - Start or verify backend health and frontend runtime on recorded ports.
  - Use Playwright to repeat real login, clear, confirm, and `A 直接 .doc` generation.
  - Verify deletion count, imported count `15`, latest page/query total `15`, and report metadata after final generation.
  - Re-run source Word extraction and source vs latest Jimu ten-dimension comparison.
  - Confirm every difference is fixed, blocked, or main-agent-approved non-round scope; unresolved source-priority differences fail the test.
- expected_result: Final runtime produces latest 15 Route A reports through real clicks, and source-first comparison is complete with no unhandled difference.
- evidence: Final Playwright summary, backend health, generation metadata, latest Jimu export, source extraction output, final comparison summary, review signoff.

### TC-R6-015

- test_case_id: `TC-R6-015`
- mapped_task_ids: `["R6-CLOSEOUT-01"]`
- mapped_acceptance_ids: `["AC-16"]`
- environment_or_setup:
  - Run only after `TC-R6-014` passes.
  - Worktree may contain unrelated changes; they must not be committed.
- steps:
  - Run task-closeout-cleanup preview and review preserved/deleted paths.
  - Run `git status --short` and identify files directly produced by Round 6.
  - Stage only approved current-task files and accepted production/test changes.
  - Commit only after verification evidence is complete.
- expected_result: Cleanup preview is safe and final commit scope is limited to verified Round 6 work.
- evidence: Cleanup preview output, scoped git status, staged file list, commit hash/message.
