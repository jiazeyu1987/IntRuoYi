# Backend API Evidence: 工单详情 ERP 同步 BOM

## Scope

- Added Kingdee BOM query client and `yudao.erp.kingdee.bom.query-limit`.
- Added `POST /mes/pro/work-order/{id}/sync-erp-bom`.
- Added fail-fast guards for invalid work-order status, downstream usage, multiple approved BOM versions, missing local MES items, and recursive local product-BOM risk.

## Changed Interfaces

- New backend endpoint: `POST /mes/pro/work-order/{id}/sync-erp-bom`
- New response fields:
  - `workOrderId`
  - `erpBomVersion`
  - `syncedBomCount`

## Verification

- `mvn --% -pl yudao-module-erp -Dtest=ErpKingdeeBomClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -pl yudao-module-mes -Dtest=MesKingdeeWorkOrderBomSyncServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- Live UI request reached the endpoint and returned the expected fail-fast missing-item error for unmapped ERP child material codes.
- Live mapped candidate success:
  - work order: `903544 / KDMO-309319-4244774834`
  - ERP BOM version: `A003.017.15.001.2001_V1.0`
  - BOM rows before sync: `0`
  - BOM rows after sync: `3`
- Live repaired sampled-work-order success:
  - work order: `903245`
  - repaired local master data:
    - ERP product `A002.09.001.000021`
    - ERP product `A002.11.001.000012`
    - MES item `A002.09.001.000021`
    - MES item `A002.11.001.000012`
  - ERP BOM version: `YXN.037.011.1002_V1.1`
  - BOM rows before sync: `0`
  - BOM rows after sync: `27`

## Remaining Blocker

- No backend code blocker remains in the verified path. Future live sync failures should now be limited to real主数据缺失或真实 ERP 数据异常。
