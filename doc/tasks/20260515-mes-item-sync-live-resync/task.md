# Task: MES Item Sync Live Resync Verification

## Goal

Build and restart the local backend with the new MES sync source, execute the live MES item sync, and verify the resulting `PTCA球囊` counts in the running local database.

## Scope

- Reuse the completed MES sync source change from `doc/tasks/20260515-mes-item-sync-from-erp-product-list/`.
- Build the backend artifacts needed for the local runtime.
- Restart the local backend/frontend runtime with the shared restart script.
- Trigger the live MES sync endpoint.
- Query the live local database and record the resulting PTCA counts.

## Previous Task Check

- Previous backend task: `doc/tasks/20260515-mes-item-sync-from-erp-product-list/task.md`
- Status before this task: completed.
- Impact: no blocker from the previous implementation task.

## Milestones

- [x] M1: Confirm previous task status and create this live-verification task document.
- [x] M2: Build and restart the local runtime with the latest MES sync code.
- [x] M3: Execute the live MES sync against the running backend.
- [x] M4: Query the live database for PTCA counts and compare ERP vs MES.
- [x] M5: Update final status with verification evidence.

## Expected Verification

- The running backend uses the new MES sync source implementation.
- Live MES sync completes successfully.
- The live `mes_md_item` PTCA count can be reported after the sync.

## Current Status

Completed. The original live resync blocker was removed by the follow-up schema fix task, and the rerun now completes successfully.

## Final Verification Result

- Backend rebuild: `mvn -pl yudao-server -am -DskipTests package` -> PASS
- Local restart: `D:\ProjectPackage\Int\IntRuoyi\restart-ruoyi.bat` -> PASS
- Initial live MES sync API call: `POST /admin-api/mes/md/item/sync-kingdee` -> FAIL
  - initial error: `Data too long for column 'specification'`
- Follow-up schema fix task widened `mes_md_item.specification` to `varchar(512)` and reran the sync -> PASS
- Final live count check after successful sync:
  - ERP exact `PTCA球囊` count = `22`
  - ERP exact `PTCA球囊` enabled count = `22`
  - MES exact `PTCA球囊` count = `22`
  - MES exact `PTCA球囊` enabled count = `22`
