# Database Schema Evidence

## Data Change Goal

Persist Kingdee purchase order source mappings so manual synchronization is idempotent and auditable.

## Database Engine And Migration Tool

- Engine: MySQL for runtime; H2-compatible schema fixture for unit/integration tests.
- Migration delivery: additive SQL script under `sql/mysql/20260512_erp_kingdee_purchase_order_sync.sql`.

## Schema

- Table: `erp_kingdee_purchase_order_sync_record`.
- Key fields: `source_form_id`, `source_fid`, `source_bill_no`, `purchase_order_id`, `sync_status`, `failure_message`, `raw_payload`.
- Constraint: unique key on `(source_form_id, source_fid)`.
- Permission seed: menu permission `erp:purchase-order:sync-kingdee`.

## Data Safety

- Additive table and additive permission only.
- No existing ERP purchase order data is changed by the migration itself.
- No destructive column changes, coercion, or data backfill.

## BDD

- BDD: Persist idempotency constraint -> Given the sync-record table exists, When two records use the same source `FormId + FID`, Then the database rejects the duplicate source key.

## RED

- RED: `mvn "-Dtest=ErpKingdeePurchaseOrderSyncServiceImplTest,ErpKingdeePurchaseOrderClientImplTest,ErpKingdeePurchaseOrderSyncRecordMapperTest" test` -> FAIL, expected reason: `ErpKingdeePurchaseOrderSyncRecordDO` and `ErpKingdeePurchaseOrderSyncRecordMapper` were missing.

## GREEN

- GREEN: `mvn -pl yudao-module-erp -am "-Dtest=ErpKingdeePurchaseOrderSyncServiceImplTest,ErpKingdeePurchaseOrderClientImplTest,ErpKingdeePurchaseOrderSyncRecordMapperTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, mapper test verified lookup by source key and duplicate source-key rejection.

## Migration Verification

- `ErpKingdeePurchaseOrderSyncRecordMapperTest` verified `selectBySourceKey`.
- `ErpKingdeePurchaseOrderSyncRecordMapperTest` verified the unique constraint rejects duplicate `source_form_id + source_fid`.

## Rollback

- Remove the additive menu row with permission `erp:purchase-order:sync-kingdee`.
- Drop `erp_kingdee_purchase_order_sync_record` only after confirming no downstream sync audit requirement depends on it.
- Do not delete created ERP purchase orders automatically during rollback; reconcile them by business source records first.

## Blockers

- Production migration execution has not been run in this workspace.
