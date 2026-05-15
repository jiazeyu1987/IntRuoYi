# Execution Log: MES Item Sync Live Resync Verification

BDD: Live MES sync should converge toward the ERP product list -> Given the backend code now sources MES sync from `erp_product` / When we rebuild, restart, and execute the live sync / Then the running `mes_md_item` table should be refreshed from the ERP product list and we can measure the resulting `PTCA球囊` counts

INFO: Live runtime verification task started after the MES sync source implementation task was completed.
INFO: `mvn -pl yudao-server -am -DskipTests package` -> PASS after releasing the running backend jar lock.
INFO: `D:\ProjectPackage\Int\IntRuoyi\restart-ruoyi.bat` -> PASS and brought the local runtime back up on the shared ports.
INFO: `POST /admin-api/mes/md/item/sync-kingdee` reached the new backend successfully but failed with MySQL `Data too long for column 'specification'`.
INFO: live schema check confirmed `mes_md_item.specification` = `varchar(255)`.
INFO: live ERP data check confirmed 9 ERP product `standard` values are longer than 255 characters, with current max length = 297.
INFO: because the sync transaction failed, live PTCA counts remained unchanged: ERP exact `PTCA球囊` = 22, MES exact `PTCA球囊` = 8, MES enabled exact `PTCA球囊` = 5.
