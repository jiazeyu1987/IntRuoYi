# Task: DCC approval positions sync from IntAuth

## Goal

Make DCC approval position data come from IntAuth quality-system positions so the DCC position list and related pages can see the IntAuth-defined positions without introducing fallback data sources or silent downgrade.

## Scope

- Backend only.
- DCC approval position synchronization and IntAuth internal-contract consumption.
- Preserve existing DCC local assignment data for positions that can be matched to IntAuth positions.
- Do not change database schema unless a hard blocker is found.
- Do not change frontend code unless backend verification proves it is still required.

## Previous Task Check

- Previous backend task: `doc/tasks/20260514-dcc-file-category-intauth-sync/task.md`
- Status before this task: completed.
- Impact: no open backend blocker from the previous DCC backend task prevents starting this sync task.

## Milestones

- [x] M1: Check the previous backend task status before new work.
- [x] M2: Create this task document, execution log, and backend evidence file before production code changes.
- [x] M3: Record BDD scenarios and RED verification for IntAuth-driven position sync.
- [x] M4: Implement the minimal IntAuth client and DCC sync behavior for positions.
- [x] M5: Run targeted GREEN verification and record evidence.
- [x] M6: Reassess whether any frontend changes are still required after backend verification.

## Expected Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccApprovalPositionAdminServiceImplTest,DccIntAuthPositionClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Current Status

Completed for the backend delivery scope. The DCC backend now synchronizes approval positions from IntAuth before returning `/dcc/approval-positions`, preserves same-name local position IDs so DCC assignment bindings remain intact, disables mapped positions removed from IntAuth, and hides unmapped local seed rows from the returned list so the frontend sees IntAuth-sourced positions without any frontend contract change.

## Blocker And Impact

- Blocker: the current shell environment still does not expose `INTERNAL_SERVICE_TOKEN`, so live cross-service runtime verification against a running IntAuth instance was not executed from this thread.
- Impact: unit-level backend verification passed, but actual runtime synchronization still depends on wiring the shared internal-service token before server startup.
