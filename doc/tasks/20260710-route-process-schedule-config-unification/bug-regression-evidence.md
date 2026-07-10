# Bug Regression Evidence

## Bug Summary

The scheduler workbench grouped and updated rows by base `processId`, and displayed the process code/name stored in historical WIP snapshots. When a current route process was reassigned to another base process, the workbench still showed the historical process. Product-specific duplicate configs also made night-shift saves ambiguous.

## Expected Behavior

- One row per `routeVersionId + routeProcessId` across products.
- Current route-process definition supplies the displayed base process code and name.
- Same base process remains separate when it belongs to different routes.
- One canonical active generic config supplies capacity, night shift, and calendar settings.

## Reproduction

- RED: route-process grouping test failed because the old implementation merged by `processId`.
- RED: current route-process definition test expected “当前路线工序” but received “历史工序”.
- Real isolated data showed active WIP snapshots retaining old process references while the current route process pointed to the current process master.

## Root Cause

- The product dimension remained active in route schedule configuration.
- Workbench identity and save requests lacked route-version and route-process keys.
- Display fields came from historical WIP snapshots instead of the current route process and process master.
- Night-shift repair used stale snapshot configuration IDs instead of the canonical route-process config.

## Regression Test

- GREEN: `MesProScheduleOrderServiceImplTest` 43 tests passed.
- GREEN: combined route schedule config, route copy, and schedule-order regression set passed 65 tests.
- GREEN: real Playwright loaded 44 current route-process rows, verified multi-product aggregation, switched/restored night shift, and confirmed “球囊扩张导管” has no “全检导丝”.
- BLOCKER: real data has no same-base-process-across-two-routes WIP fixture; that scenario passes backend BDD but cannot be exercised through the current test-tenant UI data.
- Risk: route-level aggregation, canonical config migration, current process resolution, and active WIP synchronization.

## Verification

- Targeted backend regressions, migration contracts, production builds, and available real UI scenarios were executed.
- The real UI settings operation restored the original night-shift state after verification.

## Blockers

- The test tenant lacks a same-base-process-across-two-routes WIP fixture.
- The full MES suite retains baseline failures reproduced at the task base commit.
