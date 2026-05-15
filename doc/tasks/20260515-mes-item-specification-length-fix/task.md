# Task: MES Item Specification Length Fix

## Goal

Remove the live schema blocker that prevents MES item sync from importing ERP product specifications longer than 255 characters.

## Scope

- Update the MySQL schema definition for `mes_md_item.specification`.
- Add a tracked migration script for the live local database.
- Apply the migration to the running local MySQL used by the backend.
- Rerun the MES sync endpoint and recheck PTCA counts.
- Record database evidence and final verification.

## Previous Task Check

- Previous backend task: `doc/tasks/20260515-mes-item-sync-live-resync/task.md`
- Status before this task: blocked by `mes_md_item.specification` length limit.
- Impact: this task exists specifically to remove that blocker and resume the live resync verification.

## Milestones

- [x] M1: Confirm previous task blocker and create this schema-fix task directory.
- [x] M2: Record RED evidence for the current schema limit and sync failure.
- [x] M3: Implement the minimal schema change and tracked migration file.
- [x] M4: Apply the schema fix locally, rerun MES sync, and verify counts.
- [x] M5: Update final status and prepare a scoped commit.

## Expected Verification

- `mes_md_item.specification` can store the longest current ERP product specification.
- Live `POST /admin-api/mes/md/item/sync-kingdee` succeeds after the schema fix.
- Live MES PTCA counts can be rechecked after sync.

## Current Status

Completed. The schema was widened to `varchar(512)`, the live MES sync completed successfully, and MES PTCA counts now match ERP.

## Final Verification Result

- Live schema before fix: `mes_md_item.specification = varchar(255)` -> FAIL for sync
- Live schema after fix: `mes_md_item.specification = varchar(512)` -> PASS
- Live sync: `POST /admin-api/mes/md/item/sync-kingdee` -> PASS
- Live counts after sync:
  - ERP exact `PTCA球囊` = `22`
  - ERP exact `PTCA球囊` enabled = `22`
  - MES exact `PTCA球囊` = `22`
  - MES exact `PTCA球囊` enabled = `22`
