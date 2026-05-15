# Bug Regression Evidence: Kingdee Material Sync Page Until Empty

## Bug Summary And Expected Behavior

- Bug summary: Kingdee `BD_MATERIAL` sync only consumed the first configured `5000` sorted rows, so PTCA materials in later pages never reached local ERP and MES sync results.
- Expected behavior: the material sync must keep paging the Kingdee API until it returns an empty page, so any material visible to the API can be synced.

## Reproduction Command

- `mvn -pl yudao-module-erp -Dtest=ErpKingdeeMaterialClientImplTest test`

## Root Cause

- `ErpKingdeeMaterialClientImpl.fetchMaterials` previously treated `yudao.erp.kingdee.product.query-limit` as a total-result ceiling instead of a per-page query size.
- Once the in-memory `remaining` counter reached zero, the client stopped even if the API had never returned an empty page.
- Repeated material rows across multiple use organizations consumed that fixed range faster and pushed PTCA codes beyond the synced window.

## Regression Test Added Or Updated

- Updated file: `yudao-module-erp/src/test/java/cn/iocoder/yudao/module/erp/service/purchase/sync/ErpKingdeeMaterialClientImplTest.java`
- Added test: `fetchMaterials_continuesPagingUntilEmptyPage`
- Updated existing test: `fetchMaterials_filtersApprovedRowsAndParsesFields` now expects the extra empty-page probe that terminates paging.

## RED Evidence

RED: `mvn -pl yudao-module-erp -Dtest=ErpKingdeeMaterialClientImplTest test` -> FAIL
- Expected reason: `fetchMaterials_continuesPagingUntilEmptyPage` asserted 2 materials but only 1 was returned, proving the old implementation stopped after the first page.

## GREEN Evidence

GREEN: `mvn -pl yudao-module-erp -Dtest=ErpKingdeeMaterialClientImplTest test` -> PASS
GREEN: `mvn -pl yudao-module-erp "-Dtest=ErpKingdeeMaterialClientImplTest,ErpKingdeeProductSyncServiceImplTest" test` -> PASS

## Verification

- Verified the dedicated material client regression test passes after the fix.
- Verified the ERP product sync service regression test still passes with the updated material client behavior.

## Risk And Regression Scope

- The fix changes only `ErpKingdeeMaterialClientImpl` pagination behavior.
- Login, filter conditions, sort order, and material field mapping were not changed.
- `product.query-limit` is now effectively used as the per-page request size, still capped by the client-side `PAGE_LIMIT` of `1000`.

## Blockers And Follow-Up Actions

- Blocker: none for the fix itself.
- Follow-up: if config UI text or operations docs describe `product.query-limit` as a total sync cap, that wording should be updated in a separate scoped task.
