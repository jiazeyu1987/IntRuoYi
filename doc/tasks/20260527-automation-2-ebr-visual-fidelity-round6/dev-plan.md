# Development Plan: Route A Jimu Visual Fidelity Round 6

## Scope and Authority

本计划依据已批准的 `request-analysis.md`、`prd.md`、本轮 `task.md`，并仅把 Round 5 `task.md` 与 `execution-log.md` 作为背景基线。Round 5 的 rows、cols、width、height、merges 一致结论不得替代 Round 6 的真实清除、真实生成和源优先对比。

主 agent 是 reviewer/supervisor：负责真实环境编排、拆分子任务、审核通用性、决定保留哪些子 agent 修改、执行最终回归、清理和提交。子 agent 只能处理一个单一优化方向；任何代码任务必须拥有互斥 `write_scope`，不得跨 parser、layout、shape rules、JSON builder、service/gateway、frontend 多域同时改动。若一个差异跨域，主 agent 必须继续拆分后再派发。

执行顺序必须先诊断后实现：先完成真实前端清除与 `A 直接 .doc` 生成，再执行源 Word vs 最新 Jimu 十项维度对比；只有对比产生真实差异并能归因到共享规则时，才创建对应实现任务。不得预设本轮一定需要改代码。若真实清除/生成、源 Word 读取或源结构解析失败，必须 fail fast，记录 blocker 和影响，不得继续伪造完成结论。

禁止项：硬编码报表标题、工序名、表编号、源表序号、记录编号或版本号；禁止 fallback、兼容降级、mock 成功、旧数据复用、静默 skip；禁止用 API-only 验证替代真实前端点击路径。

## Task Graph

```mermaid
flowchart TD
  T00["R6-DIAG-00\nFail-fast prerequisites"] --> T01["R6-DIAG-01\nReal UI clear and Route A generation"]
  T01 --> T02["R6-DIAG-02\nSource-first extraction and ten-dimension comparison"]
  T02 --> T03["R6-GATE-01\nMain-agent diff triage"]
  T03 -->|actual parser diff| P["R6-IMPL-PARSER"]
  T03 -->|actual layout diff| L["R6-IMPL-LAYOUT"]
  T03 -->|actual shape-rule diff| S["R6-IMPL-SHAPE"]
  T03 -->|actual JSON/render diff| J["R6-IMPL-JSON"]
  T03 -->|actual persistence/metadata diff| G["R6-IMPL-SERVICE-GATEWAY"]
  T03 -->|real frontend path is broken| F["R6-IMPL-FRONTEND"]
  T03 -->|no actionable source-first diff| R["R6-REGRESSION-01"]
  P --> V["R6-REVIEW-01"]
  L --> V
  S --> V
  J --> V
  G --> V
  F --> V
  V --> R
  R --> E["R6-VERIFY-01\nFinal real UI regeneration and source comparison"]
  E --> C["R6-CLOSEOUT-01"]
```

## Tasks

### R6-DIAG-00

- task_id: `R6-DIAG-00`
- title: Fail-fast prerequisite and safety gate
- objective: Confirm the Round 6 worktree, source Word, test tenant, service dependencies, browser automation, and tenant safety are available before any clear/generate action.
- dependency_ids: `[]`
- affected_paths:
  - `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc`
  - `D:\ProjectPackage\Int\IntRuoyi\docs\login-access.md`
  - `D:\ProjectPackage\Int\IntRuoyi\docs\server-access.md`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\yudao-ui-admin-vue3`
- write_scope: No production code. Main agent may only record prerequisite evidence in task artifacts/logs during execution.
- acceptance_ids: `AC-04`, `AC-11`, `AC-13`
- validation_steps:
  - Verify the source Word exists and is readable; if parsing fails or source tests skip because the file is missing, stop.
  - Verify test tenant login details from project login docs; do not use production or the `芋道源码/admin` tenant for destructive clear/generate.
  - Verify MySQL, Redis, backend, frontend, Jimu dependencies, and Playwright capability; task defaults are frontend `8109` and backend `48109`, but record actual ports if changed.
  - Verify the clear action targets test tenant generated Jimu reports only.
- done_definition: All prerequisites are available and recorded, or the task is blocked with the exact missing precondition and impact. No fallback path is accepted.

### R6-DIAG-01

- task_id: `R6-DIAG-01`
- title: Real frontend clear and Route A generation
- objective: Use Playwright on the real frontend to click the visible clear button, confirm deletion, then click the visible `A 直接 .doc` Route A generation button and obtain the latest 15 Jimu reports.
- dependency_ids: `["R6-DIAG-00"]`
- affected_paths:
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\yudao-ui-admin-vue3\src\views\report\jmreport\index.vue`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\yudao-ui-admin-vue3\src\api\mes\pro\batchrecordreport\index.ts`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes`
- write_scope: No production code. Runtime evidence only; API calls may be used only as final confirmation after real clicks.
- acceptance_ids: `AC-01`, `AC-02`, `AC-03`, `AC-11`
- validation_steps:
  - Login to the test tenant through the real frontend.
  - Navigate to the Jimu report page and record the actual visible clear button text; current known text is `清空电子批记录报表`.
  - Click the clear button and confirmation dialog; capture `DELETE /mes/pro/batch-record-report/delete-all`, response, deletion count, and clear time.
  - Click the actual Route A button; current known text is `A 直接 .doc`; capture `POST /mes/pro/batch-record-report/recognize-fixed?routeKey=A`.
  - Confirm `importedCount=15` and record latest report metadata: routeKey, sourceTableIndex, reportId, reportCode, reportName, sourceFileName, generation time.
- done_definition: The latest 15 Route A Jimu reports are generated after the clear time through real frontend clicks. If login, buttons, confirmation, services, or generation fail, stop and report blocker.

### R6-DIAG-02

- task_id: `R6-DIAG-02`
- title: Source-first extraction and ten-dimension comparison
- objective: Parse the source Word and compare it with the latest generated Jimu JSON across all required visual-fidelity dimensions before deciding whether implementation work exists.
- dependency_ids: `["R6-DIAG-01"]`
- affected_paths:
  - `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\main\java\cn\iocoder\yudao\module\mes\service\pro\batchrecordreport`
  - Jimu latest Route A JSON and metadata exported from the test tenant database
- write_scope: No production code. Main agent may write comparison evidence under the task directory during execution.
- acceptance_ids: `AC-04`, `AC-05`, `AC-06`, `AC-07`, `AC-08`, `AC-11`
- validation_steps:
  - Extract source Word structure using the real parser or source-structure tool; missing file, unreadable file, or parser failure is a blocker.
  - Export latest Jimu JSON objects generated by `R6-DIAG-01`; prove they are later than the clear action.
  - Compare all 15 tables for page header, page footer, pagination rhythm, header hierarchy, detail block structure, column-width ratio, row/block height, row/column merges, blank cells/slash placeholders, summary and line-clearance areas.
  - Record PASS/difference/blocker for each table and dimension.
- done_definition: A source-priority comparison exists for the latest 15 reports. Any unparsed source, stale Jimu object, incomplete dimension, or skipped comparison blocks the task.

### R6-GATE-01

- task_id: `R6-GATE-01`
- title: Main-agent diff triage and child-task decomposition
- objective: Let the main agent classify actual source-first differences and instantiate only the required mutually exclusive child tasks.
- dependency_ids: `["R6-DIAG-02"]`
- affected_paths:
  - Task comparison evidence from `R6-DIAG-02`
  - Candidate backend and frontend implementation surfaces listed in `prd.md`
- write_scope: Planning and review notes only. No production code.
- acceptance_ids: `AC-06`, `AC-10`, `AC-11`, `AC-12`, `AC-14`, `AC-15`
- validation_steps:
  - For each difference, classify status as shared-rule fix candidate, blocker, or main-agent-approved non-round scope.
  - If no actionable source-first difference remains, skip implementation nodes and proceed to regression/verification with a documented no-code-change decision.
  - If a fix is needed, assign exactly one child agent per optimization direction with exclusive write scope.
  - Reject tasks that require hardcoded report title, process name, table number, source table index, record number, or version branching.
- done_definition: Every difference has an owner/status, and no implementation starts before this triage. The main agent remains the reviewer/supervisor.

### R6-IMPL-PARSER

- task_id: `R6-IMPL-PARSER`
- title: DOC parser shared-rule fix
- objective: Fix only an actual source extraction/parsing difference that is proven by `R6-DIAG-02`.
- dependency_ids: `["R6-GATE-01"]`
- affected_paths:
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\main\java\cn\iocoder\yudao\module\mes\service\pro\batchrecordreport\MesProBatchRecordDocParser.java`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\test`
- write_scope: Parser production code and parser-focused tests only. No layout, shape-rule, JSON builder, service/gateway, or frontend edits.
- acceptance_ids: `AC-04`, `AC-06`, `AC-09`, `AC-10`, `AC-12`
- validation_steps:
  - Write BDD and a failing RED parser test for the actual source parsing gap.
  - Implement the minimal shared parser rule.
  - Run the parser GREEN command and relevant regression tests; no skipped source-file test counts as pass.
  - Provide hardcoding scan evidence for this write scope.
- done_definition: Parser difference is fixed by a shared rule, tests pass, no prohibited hardcoding exists, and main agent review accepts the change.

### R6-IMPL-LAYOUT

- task_id: `R6-IMPL-LAYOUT`
- title: Layout calibration shared-rule fix
- objective: Fix only an actual page type, row type, width, height, or layout-solving difference assigned to the layout calibrator domain.
- dependency_ids: `["R6-GATE-01"]`
- affected_paths:
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\main\java\cn\iocoder\yudao\module\mes\service\pro\batchrecordreport\MesProBatchRecordReportLayoutCalibrator.java`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\test`
- write_scope: Layout calibrator production code and layout-focused tests only. No parser, shape-rule, JSON builder, service/gateway, or frontend edits.
- acceptance_ids: `AC-05`, `AC-06`, `AC-07`, `AC-08`, `AC-09`, `AC-10`, `AC-12`
- validation_steps:
  - Write RED tests that express the source-priority layout invariant for the actual difference.
  - Apply the minimal shared calibration rule.
  - Run layout GREEN and affected JSON/report regression tests.
  - Confirm no report-title, process-name, table-number, source-index, record-number, or version-specific branch was introduced.
- done_definition: The actual layout difference is closed or explicitly blocked, with tests and main-agent review.

### R6-IMPL-SHAPE

- task_id: `R6-IMPL-SHAPE`
- title: Shape and row-type shared-rule fix
- objective: Fix only an actual row classification, title recognition, checkbox, blank/slash placeholder, or structural shape difference assigned to shared shape rules.
- dependency_ids: `["R6-GATE-01"]`
- affected_paths:
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\main\java\cn\iocoder\yudao\module\mes\service\pro\batchrecordreport\MesProBatchRecordReportShapeRules.java`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\test`
- write_scope: Shape-rule production code and shape-rule tests only. No parser, layout, JSON builder, service/gateway, or frontend edits.
- acceptance_ids: `AC-05`, `AC-06`, `AC-08`, `AC-09`, `AC-10`, `AC-12`
- validation_steps:
  - Write RED tests for the actual observable row/shape classification gap.
  - Implement a shared structural rule, not a content-specific detector.
  - Run shape-rule GREEN and affected report regression tests.
  - Scan for prohibited content-specific literals and branches.
- done_definition: Shape difference is fixed or blocked with complete TDD evidence and accepted review.

### R6-IMPL-JSON

- task_id: `R6-IMPL-JSON`
- title: Jimu JSON builder and visual rendering shared-rule fix
- objective: Fix only an actual Jimu JSON construction, rendering metric, merge, page header/footer, column, row-height, blank-cell, summary, or line-clearance difference assigned to JSON builder rules.
- dependency_ids: `["R6-GATE-01"]`
- affected_paths:
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\main\java\cn\iocoder\yudao\module\mes\service\pro\batchrecordreport\MesProBatchRecordReportJsonBuilder.java`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\test`
- write_scope: JSON builder production code and JSON builder tests only. No parser, layout, shape-rule, service/gateway, or frontend edits unless the main agent creates a separate task.
- acceptance_ids: `AC-05`, `AC-06`, `AC-07`, `AC-08`, `AC-09`, `AC-10`, `AC-12`
- validation_steps:
  - Write RED tests reproducing the exact source-first Jimu metric difference.
  - Implement the minimal shared JSON/rendering rule.
  - Run targeted GREEN, `MesProBatchRecordReportJsonBuilderTest`, and any affected neighboring tests.
  - Run hardcoding scan for source-document content, table numbers, source indices, record numbers, and version strings.
- done_definition: The JSON difference is closed by a shared rule, regression passes, and main-agent review accepts the change.

### R6-IMPL-SERVICE-GATEWAY

- task_id: `R6-IMPL-SERVICE-GATEWAY`
- title: Report service, gateway, or metadata fix
- objective: Fix only an actual generation count, traceability, Jimu persistence, metadata export, or delete/generate service behavior difference.
- dependency_ids: `["R6-GATE-01"]`
- affected_paths:
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\main\java\cn\iocoder\yudao\module\mes\service\pro\batchrecordreport\MesProBatchRecordReportServiceImpl.java`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\main\java\cn\iocoder\yudao\module\mes\service\pro\batchrecordreport\MesProBatchRecordJimuReportGatewayImpl.java`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\yudao-module-mes\yudao-module-mes-biz\src\test`
- write_scope: Service/gateway production code and service/controller/gateway tests only. No parser, layout, shape-rule, JSON builder, or frontend edits.
- acceptance_ids: `AC-01`, `AC-02`, `AC-03`, `AC-09`, `AC-10`, `AC-11`, `AC-12`
- validation_steps:
  - Write RED tests for the actual delete/generate/metadata behavior gap.
  - Implement the minimal service or gateway rule.
  - Run service, gateway, and controller GREEN tests.
  - Confirm no mock success, default success response, stale-object reuse, or silent exception swallowing.
- done_definition: Service behavior is correct, traceable, fail-fast, and accepted by main-agent review.

### R6-IMPL-FRONTEND

- task_id: `R6-IMPL-FRONTEND`
- title: Real frontend path repair
- objective: Fix the frontend only if the real clear/generate user path itself is broken or cannot expose required behavior.
- dependency_ids: `["R6-GATE-01"]`
- affected_paths:
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\yudao-ui-admin-vue3\src\views\report\jmreport\index.vue`
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\yudao-ui-admin-vue3\src\api\mes\pro\batchrecordreport\index.ts`
  - Frontend tests or Playwright scripts created for this task
- write_scope: Frontend Jimu report page/API wrapper and frontend tests only. No backend edits. Must follow `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md` for UI changes.
- acceptance_ids: `AC-01`, `AC-02`, `AC-08`, `AC-09`, `AC-11`, `AC-14`
- validation_steps:
  - Write RED frontend or Playwright evidence for the actual path failure.
  - Implement the smallest real-path repair without adding test-only controls or hiding failures.
  - Run frontend test/type/build command required by the change.
  - Re-run Playwright real clear and `A 直接 .doc` generation.
- done_definition: Real frontend clear/generate path works through visible user controls, not API-only, and main-agent review accepts the change.

### R6-REVIEW-01

- task_id: `R6-REVIEW-01`
- title: Main-agent implementation review gate
- objective: Independently review every child-agent output for scope, TDD evidence, no fallback, no hardcoding, and no overlap with other child tasks.
- dependency_ids: `["Any instantiated R6-IMPL-* task"]`
- affected_paths:
  - All files changed by instantiated child tasks
  - Task execution evidence
- write_scope: Review notes and minimal supervisor-owned corrections only when needed; otherwise keep or reject child changes. Do not merge overlapping child scopes without further decomposition.
- acceptance_ids: `AC-06`, `AC-09`, `AC-10`, `AC-11`, `AC-15`, `AC-16`
- validation_steps:
  - Confirm every production change has BDD, RED, GREEN, and regression evidence.
  - Run hardcoding scans on changed production files.
  - Confirm no child agent edited outside its write scope.
  - Reject changes that implement fallback, mock success, default success values, API-only validation, or content-specific branches.
- done_definition: Only reviewed, scoped, TDD-backed, shared-rule changes remain for regression.

### R6-REGRESSION-01

- task_id: `R6-REGRESSION-01`
- title: Backend/frontend regression and package gate
- objective: Run the required automated regression suite before final real frontend verification.
- dependency_ids: `["R6-GATE-01", "R6-REVIEW-01 if any R6-IMPL-* task is instantiated"]`
- affected_paths:
  - Backend modules and tests touched by accepted tasks
  - Frontend modules and tests if `R6-IMPL-FRONTEND` was instantiated
- write_scope: No production code unless a regression failure is triaged back into a new scoped implementation task.
- acceptance_ids: `AC-12`, `AC-13`, `AC-14`
- validation_steps:
  - Always run `mvn --% -pl yudao-module-mes -Dtest=MesProBatchRecordReportJsonBuilderTest test`.
  - Run parser, layout, shape rules, service, controller, or frontend commands when their domains were touched.
  - Run `mvn --% -pl yudao-server -am -DskipTests package`.
  - If frontend changed, run the project-appropriate test/type/build command and Playwright path check.
- done_definition: Required tests and package pass. Any missing dependency, skipped required source test, or failed command blocks final verification.

### R6-VERIFY-01

- task_id: `R6-VERIFY-01`
- title: Final real frontend regeneration and source comparison
- objective: After accepted changes and package/regression pass, rerun the mandatory real frontend clear/generate flow and source-first comparison on the final runtime.
- dependency_ids: `["R6-REGRESSION-01"]`
- affected_paths:
  - Real frontend route at task runtime
  - Backend runtime at task runtime
  - Latest Jimu Route A rows in the test tenant
  - Source Word structure
- write_scope: Runtime evidence and task reports only. No production code.
- acceptance_ids: `AC-01`, `AC-02`, `AC-03`, `AC-04`, `AC-05`, `AC-06`, `AC-07`, `AC-08`, `AC-11`, `AC-13`, `AC-14`, `AC-15`
- validation_steps:
  - Start or verify backend health after package and frontend runtime on the recorded task ports.
  - Use Playwright to login, click clear, confirm delete, click `A 直接 .doc`, and verify 15 generated reports.
  - Export latest metadata and Jimu JSON after final generation.
  - Re-run source Word extraction and ten-dimension comparison.
  - Record every remaining difference as fixed, blocker, or main-agent-approved non-round scope.
- done_definition: Final latest Route A Jimu reports are generated through real clicks, source-first comparison is complete, and no unhandled source-priority difference remains.

### R6-CLOSEOUT-01

- task_id: `R6-CLOSEOUT-01`
- title: Cleanup preview and scoped commit
- objective: Close the task only after verification passes, preserving required task records and committing only current-task changes.
- dependency_ids: `["R6-VERIFY-01"]`
- affected_paths:
  - `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro\doc\tasks\20260527-automation-2-ebr-visual-fidelity-round6`
  - Current-task production and test files accepted by main-agent review
- write_scope: Task closeout artifacts and Git staging/commit for current-task files only.
- acceptance_ids: `AC-16`
- validation_steps:
  - Run task-closeout-cleanup preview first and keep required task documents.
  - Review `git status` and stage only current-task changes.
  - Commit only after all verification gates pass.
  - Do not include unrelated user edits, temporary evidence not approved for retention, or old task remnants.
- done_definition: Cleanup preview is reviewed, verification result is recorded, and the scoped commit contains only approved Round 6 work.
