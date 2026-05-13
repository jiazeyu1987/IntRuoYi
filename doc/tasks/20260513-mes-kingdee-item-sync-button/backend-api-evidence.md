# Backend API Evidence: MES item master Kingdee sync

## Scope

- Add a dedicated MES item master sync endpoint backed by direct Kingdee material reads.
- Mirror Kingdee materials into `mes_md_item` with create/update/disable behavior.

## Contract

- Endpoint: `POST /admin-api/mes/md/item/sync-kingdee`
- Response fields: `createdCount`, `updatedCount`, `disabledCount`, `skippedCount`
- Data source: `ErpKingdeeMaterialClient.fetchMaterials(...)`

## Validation

- RED command:
  `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- GREEN command:
  `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- Live packaging:
  `mvn -pl yudao-server -am "-Dmaven.test.skip=true" package`

BDD: MES item sync creates and updates mirrored product rows -> Given Kingdee returns material master rows, When MES item sync runs, Then MES product items are created or updated by material code and shared fields mirror Kingdee.

BDD: MES item sync disables missing local rows -> Given a MES item exists whose code is absent from the current Kingdee material list, When MES item sync runs, Then the MES item is disabled and retained.

BDD: MES item sync preserves MES-specific fields -> Given a MES item already has local inventory-control settings, When Kingdee sync updates that item, Then MES-specific fields remain unchanged while shared fields are refreshed.

RED: `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, `MesKingdeeItemSyncServiceImpl` did not exist yet.

GREEN: `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, the sync service now covers create, update, disable, and unchanged-row skip behavior.

## Verification

- First real browser-triggered sync response:
  `{"code":0,"data":{"createdCount":2735,"updatedCount":0,"disabledCount":731,"skippedCount":1}}`
- Second real browser-triggered sync response:
  `{"code":0,"data":{"createdCount":0,"updatedCount":0,"disabledCount":0,"skippedCount":3467}}`
- The endpoint returned HTTP `200` both times through the real admin page.

## Blockers

- None.
