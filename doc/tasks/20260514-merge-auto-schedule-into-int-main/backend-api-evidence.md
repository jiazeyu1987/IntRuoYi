# Backend API Evidence: Merge auto-schedule branch into int_main backend

## Scope

- Cherry-pick the committed backend auto-schedule and production schedule calendar
  history from `feature/auto-schedule-first-loop` onto `int_main`
- Leave unrelated untracked DCC and batch-record worktree files out of scope

## Contract

- `int_main` backend should contain the committed auto-schedule controllers,
  schedule-calendar controllers, services, SQL patches, and menu seed changes
  from the feature branch

## Validation

- The backend auto-schedule and schedule-calendar commit chain is present on
  `int_main`
- Targeted MES module verification is currently blocked by existing `int_main`
  compile issues unrelated to the auto-schedule merge

BDD: Merge backend auto-schedule history -> Given the feature branch contains the committed auto-schedule and production schedule calendar backend work, When it is merged into `int_main`, Then the merged backend should contain that history and any verification blocker must be explicit.

GREEN: cherry-pick sequence
- PASS, the committed backend auto-schedule and schedule-calendar history was applied onto `int_main` through the menu-entry commit.

RED: `mvn --% -f pom.xml -pl yudao-module-mes -Dtest=MesProAutoScheduleServiceImplTest,MesProScheduleCalendarServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- FAIL, compilation is blocked by existing `int_main` MES module problems outside the auto-schedule merge scope, including pre-existing calendar / DV symbols and unrelated batch-record worktree drift.

## Verification

- `int_main` backend history now includes the committed auto-schedule and schedule-calendar feature commits
- The verification blocker is explicit and reproducible

## Blockers

- `int_main` backend cannot currently pass the targeted MES test command until the pre-existing non-auto-schedule compile problems in the worktree are cleaned up.
