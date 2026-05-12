# Backend API Evidence

## Scope

- Endpoint: `POST /admin-api/erp/purchase-order/sync-kingdee`
- Controller: `ErpPurchaseOrderController.syncKingdeePurchaseOrders()`
- Service: `ErpKingdeePurchaseOrderSyncService.syncPurchaseOrders()`
- Client: `ErpKingdeePurchaseOrderClient.fetchPurchaseOrders()`

## Contract

- Request body: none.
- Response body: `CommonResult<ErpKingdeePurchaseOrderSyncRespVO>`.
- Response fields: `createdCount`, `skippedCount`, `createdPurchaseOrderIds`, `skippedSourceFids`.
- Permission: `erp:purchase-order:sync-kingdee`.
- Source form: Kingdee `PUR_PurchaseOrder`.
- Idempotency key: Kingdee `FormId + FID`.

## Auth And Validation

- Authorization uses `@PreAuthorize("@ss.hasPermission('erp:purchase-order:sync-kingdee')")`.
- Missing Kingdee base URL, account id, username, password, or purchase organization config fails fast with business error.
- Missing supplier/material mappings fails before creating a local purchase order.
- Duplicate source `FormId + FID` is skipped rather than duplicated.

## Required Config

- `yudao.erp.kingdee.base-url`
- `yudao.erp.kingdee.acct-id`
- `yudao.erp.kingdee.username`
- `yudao.erp.kingdee.password`
- `yudao.erp.kingdee.lcid`
- `yudao.erp.kingdee.purchase-order.purchase-org-number`
- `yudao.erp.kingdee.purchase-order.query-days`
- `yudao.erp.kingdee.purchase-order.query-limit`
- `yudao.erp.kingdee.purchase-order.supplier-mappings`
- `yudao.erp.kingdee.purchase-order.material-mappings`

## BDD

- BDD: Sync new Kingdee purchase order -> Given a configured Kingdee source returns a purchase order and all mappings exist, When synchronization is triggered, Then IntRuoyi creates one purchase order and records the source mapping.
- BDD: Skip already synchronized purchase order -> Given a sync record already exists, When synchronization runs again, Then IntRuoyi does not create a duplicate purchase order.
- BDD: Fail fast on missing Kingdee configuration -> Given required Kingdee configuration is missing, When synchronization is requested, Then the backend fails before contacting Kingdee or creating a purchase order.
- BDD: Downstream mapping failure -> Given Kingdee returns an unmapped supplier or material number, When synchronization runs, Then the backend fails before creating a local purchase order.

## RED

- RED: `mvn "-Dtest=ErpKingdeePurchaseOrderSyncServiceImplTest,ErpKingdeePurchaseOrderClientImplTest,ErpKingdeePurchaseOrderSyncRecordMapperTest" test` -> FAIL, expected reason: backend sync service, Kingdee client, sync record DO, and sync record mapper were missing.

## GREEN

- GREEN: `mvn -pl yudao-module-erp -am "-Dtest=ErpKingdeePurchaseOrderSyncServiceImplTest,ErpKingdeePurchaseOrderClientImplTest,ErpKingdeePurchaseOrderSyncRecordMapperTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 7 tests run, 0 failures, 0 errors.
- GREEN: `mvn -pl yudao-server -am "-Dmaven.test.skip=true" "-Dspring-boot.repackage.skip=true" package` -> PASS, reactor build success through `yudao-server`.

## Verification

- Service success creates one IntRuoyi purchase order and one source sync record.
- Service idempotency skips an already-recorded source `FormId + FID`.
- Service configuration validation fails before client calls when required Kingdee config is missing.
- Service mapping validation fails before local order creation when a material mapping is missing.
- Client verification confirms login and query use the configured endpoint and no alternate endpoint fallback.

## Observability

- Failures surface as business exceptions with Kingdee-specific error codes.
- Sync result reports created and skipped counts to the caller.

## Blockers

- Real Kingdee K3Cloud endpoint, account id, username, password, LCID, purchase organization number, and master-data mappings must be provided before live verification.
