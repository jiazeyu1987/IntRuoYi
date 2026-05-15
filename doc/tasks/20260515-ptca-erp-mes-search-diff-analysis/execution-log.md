# Execution Log: PTCA ERP MES Search Difference Analysis

BDD: ERP page and MES page should explain different PTCA search results -> Given the user sees different `PTCA球囊` result counts on two pages / When we trace the Kingdee import path, local tables, and page filters / Then we can state exactly whether the mismatch is caused by separate sync targets, separate filtering, or stale local data

INFO: Analysis task started after confirming the previous repo task was completed.
INFO: ERP page request fields were confirmed as `name`, `barCode`, `categoryId`, `createTime`; there is no status filter in `ErpProductPageReqVO`.
INFO: MES page request fields were confirmed as `code`, `name`, `itemTypeId`, `status`, `createTime`; the screenshot shows `status = 开启`.
INFO: ERP product sync and MES item sync both call `ErpKingdeeMaterialClient.fetchMaterials(...)`, but they persist into different local tables and use different update/disable rules.
INFO: ERP `erp_product` is a mixed pool. Besides dedicated product sync, stock sync, purchase-order sync, and sale-order sync can also auto-create missing products, and manual rows can coexist.
INFO: MES `mes_md_item` sync writes all Kingdee materials into fixed item type `KINGDEE_PRODUCT` and disables existing rows that are absent from the latest sync result.
INFO: Live local database verification on `127.0.0.1:23306/ruoyi-vue-pro` matched the screenshot:
INFO: exact `PTCA球囊` rows in ERP = 22
INFO: exact `PTCA球囊` rows in MES = 8
INFO: exact `PTCA球囊` rows in MES with `status = 0` = 5
INFO: MES disabled `PTCA球囊` codes = `YXN.037.011.1002`, `YXN.037.011.1007`, `YXN.037.011.1008`
INFO: ERP-only exact `PTCA球囊` codes not present in MES at all = `A001.05.102.443`, `A001.05.102.555`, `YXN.037.001.1002`, `YXN.037.001.1004`, `YXN.037.001.1005`, `YXN.037.001.1007`, `YXN.037.001.1010`, `YXN.037.011.1004`, `YXN.037.011.1005`, `YXN.037.011.1009`, `YXN.037.011.1010`, `YXN.037.011.1011`, `YXN.037.011.1016`, `YXN.037.011.1017`
INFO: The newest MES PTCA rows were created on `2026-05-13 23:47:28`, which predates the `2026-05-15` Kingdee material pagination fix, so the current MES table has not been resynced since that fix.
