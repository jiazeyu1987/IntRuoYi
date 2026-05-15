# Task: MES Item Sync From ERP Product List

## Goal

Change the MES item sync source so the MES item page mirrors the local ERP product list instead of querying Kingdee material data directly.

## Scope

- Change only the MES item sync backend behavior and its targeted tests.
- Keep the existing MES sync endpoint shape unless the implementation requires a minimal contract note.
- Preserve MES local-table persistence and status synchronization behavior.
- Source MES sync rows from local `erp_product` plus ERP unit metadata.
- Record BDD, RED/GREEN evidence, backend evidence, and final verification.

## Previous Task Check

- Previous backend task: `doc/tasks/20260515-ptca-erp-mes-search-diff-analysis/task.md`
- Status before this task: completed.
- Impact: no blocker from the previous backend analysis task.

## Milestones

- [x] M1: Confirm previous task status and create this task directory before code changes.
- [x] M2: Record BDD scenarios and add a RED regression test for the wrong MES sync source.
- [x] M3: Implement the minimal backend change so MES sync reads ERP product data.
- [x] M4: Run targeted tests and evidence validators.
- [x] M5: Update final task status and create a scoped commit.

## Expected Verification

- `POST /mes/md/item/sync-kingdee` persists rows based on local ERP products, not direct Kingdee material fetches.
- MES enabled PTCA items can converge to the ERP product list after resync.
- Targeted tests prove the MES sync source and disable/update behavior.

## Current Status

Completed. The MES item sync source now reads the ERP product list, targeted regression tests passed, and evidence validation completed.

## Final Verification Result

- `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
- `python C:\Users\BJB110\.codex\skills\bug-regression-fix-loop\scripts\validate_bug_regression.py --evidence doc\tasks\20260515-mes-item-sync-from-erp-product-list\bug-regression-evidence.md` -> PASS
- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc\tasks\20260515-mes-item-sync-from-erp-product-list\backend-api-evidence.md` -> PASS
