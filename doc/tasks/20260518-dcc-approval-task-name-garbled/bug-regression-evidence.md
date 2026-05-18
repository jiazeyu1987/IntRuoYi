# Bug Regression Evidence: DCC 审批任务名称乱码修复

## Bug Summary And Expected Behavior

- Bug summary: the live DCC approval-task list currently displays `????` in the `DCC 审批任务` column because BPM task names and the current runtime BPMN bytes are already corrupted.
- Expected behavior: DCC approval tasks should render readable Chinese names, and the active DCC BPM model / deployment should preserve the same readable Chinese stage names for future tasks.

## Reproduction Command Or Path

- Regression command:
  - `python doc/tasks/20260518-dcc-approval-task-name-garbled/scripts/check_dcc_approval_task_names.py`
- Real user path:
  - `http://localhost:8081`
  - DCC -> `审批任务`

## Root Cause

- The current active DCC todo tasks in `ACT_RU_TASK` are already stored with literal question-mark names such as `????` and `??`.
- The latest deployed DCC BPMN resource for process definition version `3` also stores the affected user-task names as question marks.
- The backing Flowable model editor source is corrupted in the same way, so future deployments would continue to emit broken names unless the model bytes are repaired first.

## Regression Test Added Or Updated

- Added `doc/tasks/20260518-dcc-approval-task-name-garbled/scripts/check_dcc_approval_task_names.py` to fail when active DCC tasks, historic DCC tasks, historic user-task activities, the Flowable model source, or the latest deployed BPMN XML still contain garbled task names.

## RED Command And Expected Failure

- RED: `python doc/tasks/20260518-dcc-approval-task-name-garbled/scripts/check_dcc_approval_task_names.py` -> FAIL, expected because all five checked DCC runtime/model layers still contained question-mark task names before the repair.

## GREEN Command And Passing Result

- GREEN: `python doc/tasks/20260518-dcc-approval-task-name-garbled/scripts/check_dcc_approval_task_names.py` -> PASS, after applying `sql/mysql/20260518_dcc_approval_task_name_fix.sql` and restarting the local runtime, all checked DCC task-name layers became readable.

## Verification

- `http://127.0.0.1:48081/v3/api-docs` -> `200`
- `http://127.0.0.1:8081` -> `200`
- Live runtime task sample now shows readable Chinese values such as `文控审核` and `文控批准`.

## Risk And Regression Scope

- Scope: DCC `dcc-controlled-file-approval` runtime task names, historic task names, Flowable model editor source, and latest deployed BPMN bytes.
- Risk: medium, limited to DCC BPM runtime metadata and display text; business routing and approval logic must remain unchanged.

## Blockers

- None currently.
