# Backend API Evidence: Schedule Calendar follow-up hardening

## Scope

- Remove the cross-database reserved-word hazard from schedule-calendar simulation persistence.
- Make the current-schedule issue boundary explicit under the existing blocking shortage rule.
- Keep the existing published behavior: shortage still blocks automatic publish.

## Contract

- `GET /mes/pro/schedule-calendar/rules` must initialize and return tenant-scoped rule/simulation state without SQL errors.
- `POST /mes/pro/auto-schedule/apply` still throws on blocking shortages and still does not publish a schedule in that case.
- A successful clean `apply` does not create current `mes_pro_schedule_issue` rows because no non-blocking issue producer exists in the shipped rule set.

## Validation

- The simulation persistence column is now `simulation_date`, removing the `current_date` reserved-word dependency from runtime SQL.
- Clean successful apply behavior is explicit: no persisted schedule issues are created when the issue list is empty.
- The helper replay path still succeeds after the column rename and schema patch replay.

BDD: Reserved-word-safe rules initialization -> Given the schedule calendar rules endpoint initializes tenant-scoped simulation state, When the backend inserts the first simulation row, Then the SQL executes successfully without relying on a reserved column name.

BDD: Clean apply issue boundary -> Given the blocking shortage rule remains unchanged, When auto schedule apply succeeds with zero computed issues, Then no current schedule issue rows are persisted for that apply.

RED: `npx.cmd --yes --package @playwright/cli playwright-cli --session schedule-calendar run-code --filename D:\ProjectPackage\Int\IntRuoyi-worktrees\auto-schedule-first-loop\yudao-ui-admin-vue3\doc\tasks\20260513-pro-schedule-calendar-v1\scripts\exercise-schedule-calendar.mjs` -> FAIL, `GET /mes/pro/schedule-calendar/rules` returned `{"code":500,"msg":"系统异常"}` because MySQL rejected inserts against the reserved column name `current_date`.

GREEN: `mvn -f yudao-module-mes\pom.xml "-Dtest=MesProAutoScheduleServiceImplTest,MesProScheduleCalendarServiceImplTest" test` -> PASS

GREEN: `powershell -ExecutionPolicy Bypass -File D:\wt\intsched-be\script\shell\mes-auto-schedule-first-loop-demo.ps1 -Action ReplayAndExercise` -> PASS

GREEN: `Invoke-RestMethod GET http://127.0.0.1:48080/admin-api/mes/pro/schedule-calendar/rules` -> PASS, response returned `skipStatutoryHolidays`, `weekendRestMode`, `dateShiftModeByDate`, and `simulationCurrentDate` after the column rename.

## Verification

- Local helper patch replay renamed/created `mes_pro_schedule_calendar_simulation.simulation_date`
- `ReplayAndExercise` passed end to end after the rename
- Direct authenticated `/mes/pro/schedule-calendar/rules` call returned `code=0` after backend restart
- `MesProAutoScheduleServiceImplTest.apply_shouldCreateTaskAndSyncQuantityScheduled` now explicitly verifies `scheduleIssueMapper.insertBatch(...)` is never called on a clean successful apply

## Blockers

- Persisting non-blocking shortage detail after a successful publish would require a product change, because the current shipped rule set treats shortage as blocking and aborts publish before any such current schedule can exist.
- The remaining non-MySQL bootstrap updates are not committed yet because only PostgreSQL could be execution-validated locally; OpenGauss, Kingbase, Oracle, and SQL Server execution environments are missing.
