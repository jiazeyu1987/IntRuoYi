# Execution Log: MES Item Sync From ERP Product List

BDD: MES item sync mirrors ERP product list -> Given ERP products already contain the authoritative local material list / When MES item sync runs / Then it should read `erp_product` and ERP units instead of querying Kingdee material rows directly / And missing MES rows should be created or disabled according to the ERP product list

RED: `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, the rewritten regression test could not compile against the old `MesKingdeeItemSyncServiceImpl` constructor because production code still depended on `ErpKingdeeMaterialClient` instead of ERP product services.
GREEN: `mvn -pl yudao-module-mes -am "-Dtest=MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
