# Task: DCC file categories sync from IntAuth

## Goal

Make DCC file category data come from IntAuth file categories so the DCC category list, upload selector, route configuration, and related pages can see the IntAuth-defined categories without introducing fallback data sources or silent downgrade.

## Scope

- Backend only.
- DCC category list synchronization and IntAuth internal-contract consumption.
- Preserve existing DCC local governance data such as directory binding, permissions, distribution rules, training rules, and routes.
- Do not change database schema unless a hard blocker is found.
- Do not change frontend code unless backend verification proves it is still required.

## Previous Task Check

- Previous backend task: `doc/tasks/20260513-dcc-v1-backend-workflow-id-generation-fix/task.md`
- Status before this task: completed.
- Impact: no open backend blocker from the previous DCC backend task prevents starting this sync task.

## Milestones

- [x] M1: Check the previous backend task status before new work.
- [x] M2: Create this task document, execution log, and backend evidence file before production code changes.
- [x] M3: Record BDD scenarios and RED verification for IntAuth-driven category sync.
- [x] M4: Implement the minimal IntAuth client and DCC sync behavior.
- [x] M5: Run targeted GREEN verification and record evidence.
- [x] M6: Reassess whether any frontend changes are still required after backend verification.

## Expected Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryAdminServiceImplTest,DccIntAuthFileCategoryClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Current Status

Completed for the backend delivery scope. The DCC backend now synchronizes file categories from IntAuth before returning `/dcc/file-categories`, preserves same-name local governance records, disables mapped categories that disappear from the IntAuth active list, and keeps the frontend contract unchanged so no frontend code change is required for this slice.

## Blocker And Impact

- Blocker: the current shell environment still does not expose `INTERNAL_SERVICE_TOKEN`, so live cross-service runtime verification against a running IntAuth instance was not executed from this thread.
- Impact: unit-level backend verification passed, but actual runtime sync still depends on wiring the shared internal-service token before server startup.
