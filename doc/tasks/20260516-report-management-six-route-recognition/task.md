# Task: Report Management Six-Route Recognition Backend

## Goal

Add six backend recognition routes under the existing batch-record-report
surface so the global report-management page can trigger six isolated
recognition strategies against the fixed pilot `.doc` sample and generate
route-separated report sets with a target count of 15 business templates.

## Scope

- Check the latest backend task and explicitly block it before switching scope.
- Create this task package before production code changes.
- Keep the existing batch-record-report APIs working for the current flows.
- Add route-specific recognition orchestration for routes `A-F`.
- Read the pilot sample from the fixed backend-local path instead of frontend upload.
- Persist route-isolated generated report metadata so different routes never overwrite one another.
- Fail fast when a route prerequisite or confidence gate is not met; no silent fallback.
- Add focused backend tests for each route and for route isolation behavior.

## Previous Task Check

- Previous backend task: `doc/tasks/20260516-pro-workorder-freeze-page-order/task.md`
- Status before this task: blocked due to explicit user reprioritization.
- Impact: the old work-order ordering task remains paused and does not block
  this report-management recognition feature.

## Milestones

- [x] M1: Block the unfinished previous backend task and create this task package.
- [x] M2: Record BDD scenarios and RED verification for the missing six-route backend surface.
- [x] M3: Implement shared route orchestration, route-isolated persistence, and the six route parsers.
- [x] M4: Run focused backend verification, update evidence, and mark the task completed.
- [x] M5: Commit only the backend files produced by this task.

## Expected Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordRouteAParserTest,MesProBatchRecordRouteBParserTest,MesProBatchRecordRouteCParserTest,MesProBatchRecordRouteDParserTest,MesProBatchRecordRouteEParserTest,MesProBatchRecordRouteFParserTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Current Status

Completed for implementation and focused backend verification. The
`batch-record-report` module now supports:

- `LEGACY` route isolation for the existing upload-based flows
- fixed-sample route dispatch for `A-F`
- route-isolated metadata persistence and page filtering
- six dedicated recognizers:
  - route A direct `.doc`
  - route B Word COM object model
  - route C `.doc -> .docx` normalization
  - route D `doc -> PDF -> reflow docx`
  - route E template rasterization plus image recognizer
  - route F Word-to-Excel intermediate round trip

## Final Verification Result

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -DskipTests compile` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordRouteBRecognizerTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportControllerTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordRouteARecognizerTest,MesProBatchRecordRouteBRecognizerTest,MesProBatchRecordRouteCRecognizerTest,MesProBatchRecordRouteDRecognizerTest,MesProBatchRecordRouteERecognizerTest,MesProBatchRecordRouteFRecognizerTest,MesProBatchRecordReportControllerTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS

## Blocker And Impact

- Blocker: no additional backend-only commit was created in this turn.
- Impact: the backend code and focused verification for this task are already
  present in the current branch HEAD, while the remaining dirty backend files in
  the workspace belong to unrelated parallel tasks and were intentionally left
  out of this task's closeout scope.
