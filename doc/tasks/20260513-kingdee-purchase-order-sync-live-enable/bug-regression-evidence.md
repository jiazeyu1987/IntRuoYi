# Bug Regression Evidence: Enable live Kingdee purchase-order sync

## Bug Summary And Expected Behavior

- Summary: the existing `同步金蝶` purchase-order action failed in the local IntRuoyi environment and could not complete a real Kingdee import.
- Expected behavior: clicking `同步金蝶` should load real Kingdee K3Cloud purchase orders into the local ERP purchase-order list, auto-provisioning the required local ERP master data when the local ERP tables are initially empty.

## Reproduction Path

- Frontend user path: log in to `http://localhost:8081`, open `ERP 系统 / 采购管理 / 采购订单`, click `同步金蝶`.
- API path: `POST http://localhost:48081/admin-api/erp/purchase-order/sync-kingdee` with tenant `1` and a valid admin bearer token.

## Root Cause

- The local backend did not have runtime `yudao.erp.kingdee.*` configuration, so the sync failed fast on missing `yudao.erp.kingdee.base-url`.
- The real K3Cloud base URL in the shared IntPP `.env` is host-style (`http://172.30.30.8`) and required `/K3Cloud` normalization in the Java client.
- The local ERP master-data tables (`erp_supplier`, `erp_product_unit`, `erp_product_category`, `erp_product`) were empty, but the original sync implementation only supported static supplier/product ID mappings and could not create the required local records.
- The real K3Cloud username contains Chinese characters, so the local startup path needed a UTF-8-safe bridge from the shared `.env` into the backend process.

## Regression Test Added Or Updated

- Updated `ErpKingdeePurchaseOrderClientImplTest` to prove host-style base URLs are normalized to `/K3Cloud/...`.
- Updated `ErpKingdeePurchaseOrderSyncServiceImplTest` to cover auto-provisioning of missing supplier/product/unit/category records and fail-fast behavior when material detail is unavailable.
- Added `verify_local_kingdee_config.py` to verify the local profile bridges the required Kingdee runtime settings.

## RED:

- `python doc\tasks\20260513-kingdee-purchase-order-sync-live-enable\verify_local_kingdee_config.py` -> FAIL, missing local profile import/bridge for the shared IntPP `.env`.
- `mvn -pl yudao-module-erp -am "-Dtest=ErpKingdeePurchaseOrderSyncServiceImplTest,ErpKingdeePurchaseOrderClientImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, new supplier sync mapping and material-detail support did not exist yet.

## GREEN:

- `python doc\tasks\20260513-kingdee-purchase-order-sync-live-enable\verify_local_kingdee_config.py` -> PASS.
- `mvn -pl yudao-module-erp -am "-Dtest=ErpKingdeePurchaseOrderSyncServiceImplTest,ErpKingdeePurchaseOrderClientImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS.
- Real sync API verification -> PASS, the first live run created 297 local purchase orders from Kingdee.
- Real sync API regression verification -> PASS, the second live run completed in about 4.5 seconds with `createdCount=0` and `skippedCount=297`.
- Playwright frontend verification -> PASS, the real purchase-order page showed the `同步金蝶` button and a stable 297-row synced list.

## Verification

- Local config bridge verification passed.
- Targeted backend regression tests passed.
- Real API and Playwright user-path verification passed.

## Risk And Regression Scope

- Scope: backend Kingdee purchase-order sync configuration, K3Cloud client request building, supplier sync mapping persistence, and ERP supplier/product/unit/category auto-provisioning.
- Risk: the first sync against a fresh ERP database can still take noticeable time because it creates local master data and purchase orders from real Kingdee data.
- Risk: local startup now depends on the shared `D:\ProjectPackage\Int\IntPP\backend\.env` being present with valid Kingdee credentials.

## Blockers And Follow-up

- No blocker remains for the local sync button path.
- Follow-up: if the team wants shorter first-run latency on very large historical windows, move the initial sync to a background job or narrow the configured query window by business decision rather than by implicit fallback.
