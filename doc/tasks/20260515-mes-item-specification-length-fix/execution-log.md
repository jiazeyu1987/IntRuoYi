# Execution Log: MES Item Specification Length Fix

BDD: MES item sync accepts long ERP specifications -> Given some ERP product `standard` values are longer than the current MES `specification` column / When MES sync imports ERP products into `mes_md_item` / Then the insert should succeed without truncation and the sync transaction should complete

RED: live `POST /admin-api/mes/md/item/sync-kingdee` before schema change -> FAIL, MySQL returned `Data too long for column 'specification'`, and `SHOW CREATE TABLE mes_md_item` confirmed `specification varchar(255)`.
GREEN: direct local `ALTER TABLE mes_md_item MODIFY COLUMN specification varchar(512) DEFAULT NULL` -> PASS
GREEN: live `POST /admin-api/mes/md/item/sync-kingdee` after schema change -> PASS, response counts were `createdCount=12841`, `updatedCount=417`, `disabledCount=0`, `skippedCount=3048`.
GREEN: live post-sync count check -> PASS, ERP exact `PTCA球囊` = 22 and MES exact `PTCA球囊` = 22, both enabled counts = 22.
