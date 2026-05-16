# Bug Regression Evidence

## Bug Summary And Expected Behavior

- Bug: after the final DCC approval task completed, the workflow layer still
  persisted `FINALIZING`, which could overwrite the later `ACTIVE` update from
  the finalization listener.
- Expected behavior: once the final approval task completes and BPM has no more
  running tasks, terminal state ownership belongs to the finalization listener,
  so the workflow layer must not write a stale `FINALIZING` status.

## Reproduction

- Real frontend path: upload DCC file -> approve all four stages -> detail page
  remained `发布处理中` with no preview button, even though `发布时间`,
  distribution rows, and training rows already existed.
- Backend unit reproduction:
  `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Root Cause

- `DccControlledFileWorkflowServiceImpl.syncStatusAfterApprove` wrote
  `FINALIZING` when the last task finished and BPM returned zero running tasks.
- The publish listener then performed finalization and attempted to write
  `ACTIVE`.
- In the real runtime, the workflow transaction's later commit could win the
  race and leave the record stuck in `FINALIZING` even though finalization side
  effects already existed.

## Regression Test Added

- `approveTask_genericApproveTaskKey_finalStageDoesNotPersistFinalizingStatus`
  in `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileWorkflowServiceImplTest.java`

This regression test asserts that:

- the final generic approval task still calls BPM approval
- the workflow layer does not persist a terminal `FINALIZING` status itself
- terminal state is left for the finalization listener to own

## Verification

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, the new regression observed `controlledFileMapper.updateById(...status=FINALIZING)`.

GREEN: same Maven command -> PASS.

GREEN: real frontend follow-up from `yudao-ui-admin-vue3` task `20260516-dcc-controlled-preview-stamp-real-e2e` -> PASS, controlled file `2054545668044042268` reached `现行` and exposed the preview entry again.

## Risk And Regression Scope

- The fix is limited to the final-stage status handoff in
  `DccControlledFileWorkflowServiceImpl`.
- Intermediate approval-stage status transitions remain unchanged.
- The finalization listener still owns the actual publish result and failure
  path.

## Blockers And Follow-up

- No blocker remains for the scoped backend fix.
- Follow-up: once the parallel preview-watermark-metadata task is settled,
  rerun the DCC preview E2E and backend task docs together to keep the status
  handoff and preview path in sync.
