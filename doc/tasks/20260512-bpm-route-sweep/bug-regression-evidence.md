# Bug Regression Evidence: BPM route sweep

## Bug Summary

The workflow menu route sweep exposed a real frontend warning on `/bpm/task/my`: `DictTag` received an undefined `value` prop while rendering the process status column.

## Expected Behavior

Each workflow/BPM child page should load through the real frontend without unhandled route, console, or initialization-request failures.

## Reproduction

- RED: real Playwright navigation to `/bpm/task/my` produced a browser warning: `Invalid prop: type check failed for prop "value". Expected String | Number | Boolean | Array, got Undefined` at `<DictTag>`.
- RED: the warning originated from the workflow route sweep across the 14 visible BPM child routes.

## Root Cause

`yudao-ui-admin-vue3/src/views/bpm/processInstance/index.vue` always rendered `<dict-tag :value="scope.row.status" />` for the non-running status branch. Some process-instance rows can reach the page without `status`, which triggered Vue prop validation even though the page otherwise loaded.

## Regression Test

Real Playwright navigation across every visible workflow/BPM child route discovered during this task:

- `/bpm/manager/model`
- `/bpm/manager/form`
- `/bpm/manager/category`
- `/bpm/manager/user-group`
- `/bpm/manager/process-listener`
- `/bpm/manager/process-expression`
- `/bpm/manager/process-instance/manager`
- `/bpm/manager/process-tasnk`
- `/bpm/task/create`
- `/bpm/task/my`
- `/bpm/task/todo`
- `/bpm/task/done`
- `/bpm/task/copy`
- `/bpm/oa/leave`

## GREEN

- GREEN: real Playwright navigation to `/bpm/task/my` after the fix -> `Warnings: 0`, `Errors: 0`.
- GREEN: full 14-route Playwright sweep after the fix -> every route returned `warningCount=0`, `errorCount=0`, and `adminIssueCount=0`.

## Verification

- `npx --yes --package @playwright/cli playwright-cli` sessions using the saved admin storage state reached all 14 visible BPM child routes successfully.
- Backend log checks during the final sweep showed BPM requests completing without new BPM SQL or system exceptions.

## Risk And Regression Scope

Risk is limited to the status cell rendering in `BpmProcessInstanceMy`. No route path, API contract, permission, or fallback behavior changed.

## Blockers And Follow-Up

No blocker remains for the workflow/BPM child-route sweep in this local environment.
