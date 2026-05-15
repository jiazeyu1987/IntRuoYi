# Analysis Report: PTCA ERP MES Search Difference

## Summary

The two pages do not share one downstream data set.

- The ERP product page reads `erp_product`.
- The MES item page reads `mes_md_item`.
- MES does not read ERP-imported products from `erp_product`.
- Both pages can pull from Kingdee, but they do so through separate sync services and separate local tables.

## Import Path Differences

### ERP side

- Dedicated product sync:
  - `POST /erp/product/sync-kingdee`
  - service: `ErpKingdeeProductSyncServiceImpl`
  - source: `ErpKingdeeMaterialClient.fetchMaterials(...)`
  - target table: `erp_product`
- Additional ERP auto-create paths also exist:
  - stock sync: `ErpKingdeeStockSyncServiceImpl`
  - purchase-order sync: `ErpKingdeePurchaseOrderSyncServiceImpl`
  - sale-order sync: `ErpKingdeeSaleOrderSyncServiceImpl`
- Result: `erp_product` is a mixed pool of manual rows plus rows auto-created by multiple Kingdee-related flows.

### MES side

- Dedicated item sync:
  - `POST /mes/md/item/sync-kingdee`
  - service: `MesKingdeeItemSyncServiceImpl`
  - source: `ErpKingdeeMaterialClient.fetchMaterials(...)`
  - target table: `mes_md_item`
- All synced rows are assigned to fixed item type `KINGDEE_PRODUCT`.
- If a local MES item is absent from the latest sync result, MES disables it.

## Page Filter Differences

### ERP product page

- Request object: `ErpProductPageReqVO`
- Query fields: `name`, `barCode`, `categoryId`, `createTime`
- There is no page-level `status` filter in the backend request VO.

### MES item page

- Request object: `MesMdItemPageReqVO`
- Query fields: `code`, `name`, `itemTypeId`, `status`, `createTime`
- The screenshot shows `status = 开启`, so disabled items are filtered out on that page.

## Live Database Evidence

Verified against local running database: `127.0.0.1:23306 / ruoyi-vue-pro`

- Exact `PTCA球囊` rows in ERP: `22`
- Exact `PTCA球囊` rows in MES: `8`
- Exact `PTCA球囊` rows in MES with enabled status: `5`

### MES enabled exact-match rows

- `A001.02.081.6510`
- `A001.02.081.6509`
- `A001.02.081.6508`
- `A001.02.081.6501`
- `A001.02.054.501`

### MES exact-match rows hidden by the enabled filter

- `YXN.037.011.1002`
- `YXN.037.011.1007`
- `YXN.037.011.1008`

### ERP exact-match rows missing from MES entirely

- `A001.05.102.443`
- `A001.05.102.555`
- `YXN.037.001.1002`
- `YXN.037.001.1004`
- `YXN.037.001.1005`
- `YXN.037.001.1007`
- `YXN.037.001.1010`
- `YXN.037.011.1004`
- `YXN.037.011.1005`
- `YXN.037.011.1009`
- `YXN.037.011.1010`
- `YXN.037.011.1011`
- `YXN.037.011.1016`
- `YXN.037.011.1017`

## Why The Screenshot Shows 22 vs 5

It is caused by two differences at the same time:

1. ERP and MES are not looking at the same local table.
2. The MES page is filtering to enabled rows only.

More specifically:

- ERP currently has 22 exact `PTCA球囊` rows because `erp_product` contains a mixture of:
  - manual/local products
  - stock-sync-created products
  - other Kingdee-driven auto-created products
- MES currently shows only 5 because:
  - `mes_md_item` has only 8 exact `PTCA球囊` rows total
  - 3 of those 8 are disabled
  - the page is filtering by enabled status

## Most Likely Timeline Explanation

- The newest MES PTCA rows were created on `2026-05-13 23:47:28`.
- The Kingdee material pagination fix was completed on `2026-05-15`.
- That means the current MES table was not resynced after the pagination fix.

So the most likely operational explanation is:

- ERP accumulated a wider PTCA set from mixed historical paths.
- MES still reflects an older pre-fix Kingdee sync snapshot and also hides disabled rows through the status filter.

## Bottom Line

The mismatch is not one simple page filter bug.

It is mainly the combination of:

- separate ERP and MES local persistence tables
- different sync semantics
- ERP being a mixed-source product pool
- MES disabling rows absent from the last sync
- the MES page currently filtering to enabled rows
