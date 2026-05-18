# Task: Schedule calendar shortage risk and daily material summary

## Goal

Update the MES auto-schedule backend and schedule-calendar day-detail aggregation so material shortage is preserved as warning risk instead of a blocking issue, and selected-day calendar detail returns per-material scheduled usage, remaining available quantity, shortage quantity, and affected work-order count based on first-operation start-date allocation.

## Scope

- Explicitly block the current same-repository backend task `doc/tasks/20260518-md-item-erp-bom-sync-button/task.md` before starting this work.
- Create this backend task package before production code changes.
- Preserve the already-paused route/work-order drill-down schedule-calendar changes that are currently uncommitted in the same files; do not revert or silently overwrite them.
- Record BDD scenarios and strict TDD evidence for shortage warning preview/apply behavior and selected-day material summary aggregation.
- Change material shortage issue severity from `BLOCKING` to `WARNING` while keeping other missing-prerequisite failures fail-fast.
- Keep shortage issue persistence after apply, but ensure `blockingIssueCount` ignores shortage warnings.
- Extend the day-detail response contract with `scheduledUsageQty`, `remainingAvailableQty`, and `affectedWorkOrderCount`.
- Recompute month/day shortage counts from first-operation daily material allocation instead of the current issue-date fallback behavior.

## Previous Task Check

- Previous backend task: `doc/tasks/20260518-md-item-erp-bom-sync-button/task.md`
- Status before this task: blocked by user priority switch.
- Impact: the paused ERP BOM sync backend task remains isolated and does not block this schedule-calendar backend slice.
- Existing paused related task: `doc/tasks/20260517T220502-schedule-calendar-detail-route-workorder-links/task.md`
- Related-task handling: keep its uncommitted file changes intact and layer this work on top without changing that paused task's scope.

## Milestones

- [x] M1: Block the previous same-repository backend task and create this task package first.
- [ ] M2: Record BDD scenarios and add RED verification for shortage-warning preview/apply behavior and daily material summary aggregation.
- [ ] M3: Implement the minimal backend severity, aggregation, contract, and test-support changes.
- [ ] M4: Run targeted backend verification and update evidence.
- [ ] M5: Preview closeout artifacts and prepare a task-scoped backend commit.

## Expected Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProAutoScheduleServiceImplTest,MesProScheduleCalendarServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc/tasks/20260518-schedule-calendar-shortage-risk-daily-material-summary/backend-api-evidence.md`
- `python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --workspace D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro --task-id 20260518-schedule-calendar-shortage-risk-daily-material-summary --mode preview`

## Current Status

Blocked on 2026-05-18 due user priority switch to DCC file-category requirement alignment. This task stops after task-package setup and must not mix its unfinished schedule-calendar edits into the DCC requirement fix.

## Final Verification Result

Pending.

## Blocker And Impact

- Blocker: user switched priority to the DCC file-category requirement alignment task on 2026-05-18.
- Impact: this schedule-calendar backend slice remains paused after task setup and should resume later from `M2` without mixing DCC file-category changes into the same commit.
