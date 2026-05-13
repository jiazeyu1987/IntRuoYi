# Backend API Evidence: IntPP-style schedule calendar v1

## Scope

- Add `/mes/pro/schedule-calendar/*` backend APIs for rules, simulation, month view, and day detail.
- Reuse existing MES task, holiday, plan shift, workstation, production line, workshop, process, item, and issue data.
- Fail fast on invalid date input, empty current schedule, missing referenced master data, and missing line/date capacity.

## Contract

- `GET /mes/pro/schedule-calendar/rules`
  - response: `skipStatutoryHolidays`, `weekendRestMode`, `dateShiftModeByDate`, `simulationCurrentDate`
- `PUT /mes/pro/schedule-calendar/rules`
  - request: `skipStatutoryHolidays`, `weekendRestMode`, `dateShiftModeByDate`
- `POST /mes/pro/schedule-calendar/simulation/advance-day`
- `POST /mes/pro/schedule-calendar/simulation/advance-days`
  - request: `days`
- `POST /mes/pro/schedule-calendar/simulation/reset`
- `GET /mes/pro/schedule-calendar/month`
  - response: `month`, `simulationCurrentDate`, `currentScheduleStatus`, `days[]`
- `GET /mes/pro/schedule-calendar/day-detail`
  - response: `date`, `simulationCurrentDate`, `holiday`, `dateShiftMode`, `dayShiftTaskCount`, `nightShiftTaskCount`, `workshops[]`, `materialShortageSummary`

## Validation

- Invalid month/date format raises explicit schedule-calendar error codes, including invalid real dates such as `2026-02-31`.
- Missing current formal tasks globally raises `PRO_SCHEDULE_CALENDAR_CURRENT_SCHEDULE_REQUIRED`.
- Empty requested slices inside an otherwise existing current schedule now return empty month/day data instead of throwing.
- Missing workstation, work order, workshop, production line, process, item, issue material, line calendar plan, or line/date capacity raises explicit fail-fast errors instead of returning partial data.
- Task occupancy expands across every covered calendar date from `startTime` until `endTime`, so overnight tasks appear on later occupied days.
- Material shortage detail resolves work-order/material labels from current issue records.

BDD: Save schedule calendar rules -> Given the production schedule calendar is enabled, When an operator updates holiday skip, weekend mode, or date-level shift overrides, Then the backend persists the singleton rules and returns the updated state.

BDD: Advance simulation date -> Given the current simulation date exists, When an operator advances one day or thirty days, Then the backend updates the stored simulation date and returns the new date.

BDD: Read month schedule calendar -> Given current formal production tasks exist, When the frontend requests one month of schedule calendar data, Then the backend returns per-day summaries derived from current tasks plus calendar rules.

BDD: Read selected-day detail -> Given a selected schedule date has current tasks, When the frontend requests the selected-day detail, Then the backend returns workshop/line/task/material detail for that day.

RED: `mvn -f yudao-module-mes\pom.xml "-Dtest=MesProScheduleCalendarServiceImplTest" test` -> FAIL, `getDayDetail_shouldAggregateWorkshopLineAndMaterialIssues` raised `MD_ITEM_NOT_EXISTS` because the first fail-fast check compared map size instead of required keys.

GREEN: `mvn -f yudao-module-mes\pom.xml "-Dtest=MesProScheduleCalendarServiceImplTest" test` -> PASS

## Verification

- `mvn -f yudao-module-mes\pom.xml "-Dtest=MesProScheduleCalendarServiceImplTest" test` -> PASS
- Backend package rebuilt and local server restarted on `http://localhost:48080`
- Real frontend browser flow reached `/mes/pro/task/calendar`, saved rules, previewed auto schedule, applied current schedule, and rendered day-detail tasks successfully against this backend
- SQL patch applied to local `ruoyi-vue-pro` MySQL

## Blockers

- The current schedule issue model still does not persist a non-blocking shortage stream for successful published schedules, so the day-detail shortage list is expected to be empty on a clean successful apply path.
