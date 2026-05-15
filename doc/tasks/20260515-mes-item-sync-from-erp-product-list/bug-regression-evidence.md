# Bug Regression Evidence: MES Item Sync From ERP Product List

## Bug Summary And Expected Behavior

- Bug summary: MES item sync populated `mes_md_item` from direct Kingdee material queries, so MES search results diverged from the local ERP product list that the business treats as authoritative.
- Expected behavior: MES item sync should mirror the local ERP product list and ERP unit metadata, so MES PTCA counts converge to the ERP product list after resync.

## Reproduction Command

- `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`

## Root Cause

- `MesKingdeeItemSyncServiceImpl` depended on `ErpKingdeeMaterialClient` and `ErpKingdeeConfigService`, so it queried Kingdee directly instead of reading `erp_product`.
- The old logic also disabled rows absent from the latest Kingdee material result, which diverged from the local ERP product pool.

## Regression Test Added Or Updated

- Updated file: `yudao-module-mes/src/test/java/cn/iocoder/yudao/module/mes/service/md/item/sync/MesKingdeeItemSyncServiceImplTest.java`
- Regression cases:
  - `syncItems_usesErpProductsAndDisablesOnlyManagedRows`
  - `syncItems_skipsUnchangedRowsFromErpProducts`

## RED Evidence

RED: `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL
- Expected reason: the regression test was rewritten against an ERP-product-sourced constructor, but production code still depended on `ErpKingdeeMaterialClient`, proving the sync source was still wrong.

## GREEN Evidence

GREEN: `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS

## Verification

- Verified that MES sync now consumes ERP product rows and ERP product unit metadata in the targeted service tests.
- Verified that only sync-managed `KINGDEE_PRODUCT` rows are disabled when absent from the ERP source set.

## Risk And Regression Scope

- The change is limited to `MesKingdeeItemSyncServiceImpl` and its targeted unit tests.
- The endpoint path remains `/mes/md/item/sync-kingdee`, but its source is now the local ERP product list.
- Runtime data will not change until the backend is restarted with the new code and MES sync is executed again.

## Blockers And Follow-Up Actions

- Blocker: none for code verification.
- Follow-up: restart the local backend and trigger MES item sync so the live `mes_md_item` table converges to `erp_product`.
