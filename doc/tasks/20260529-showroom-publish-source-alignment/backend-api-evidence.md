# Backend API Evidence

## Scope

Showroom product Excel import behavior in `ShowroomApiRuntime.importProductExcel`, hall-product mapping persistence through `ShowroomPersistentContentService.replaceHallProductMappings`, and release package verification through `ShowroomReleaseWebsiteIndexAssemblyTest`.

## Contract

Endpoint or handler scope: the existing admin product Excel import path that delegates to `ShowroomApiRuntime.importProductExcel`.

Data contract:
- `展柜名称` in the imported sheet is now required and must exactly match one existing showroom hall name.
- If two halls share the same normalized name, import fails fast with `SHOWROOM_PRODUCT_IMPORT_HALL_AMBIGUOUS`.
- If a row references a missing hall name, that row fails with `SHOWROOM_PRODUCT_IMPORT_HALL_NOT_FOUND`.
- If a product appears more than once for the same imported hall, import fails with `SHOWROOM_PRODUCT_IMPORT_DUPLICATE_HALL_PRODUCT`.
- When every row succeeds, each hall present in the imported sheet has its product mappings replaced by exactly the imported rows for that hall, preserving row order as display order.
- When any row has an import failure, hall mapping replacement is not executed.

Auth, permission, route shape, response shape, migrations, and deployment configuration were not changed. The release package continues to fail fast if mapped products are missing required live release assets or narrations.

## Validation

BDD: Deleted product mapping is absent from release -> Given a showroom hall no longer has an active mapping to `product_002`, When manual publish materializes `website-index`, Then `product_002` must be absent from that release package.

BDD: Current published product rename is exported -> Given `product_001` current published revision name is `三通旋塞`, When manual publish materializes `website-index`, Then the product card must expose `三通旋塞`.

BDD: Public Website readback remains mandatory -> Given release materialization succeeds, When Website public scoped current cannot return the same JSON release, Then manual publish must fail instead of reporting success.

RED: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#importProductExcelShouldReplaceHallMappingsFromReplacementProductList" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, old behavior kept both `product_001` and `product_002` in the hall mapping after importing a replacement sheet containing only `product_001`.

GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#importProductExcelShouldReplaceHallMappingsFromReplacementProductList" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS.

GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest,ShowroomReleaseWebsiteIndexAssemblyTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 9 tests.

## Verification

- Import regression verifies successful Excel import without `product_002` replaces the hall mapping with only `product_001`.
- Import regression verifies `product_001` current revision name becomes `三通旋塞`.
- Release regression verifies a real `publishRelease` materializes `website-index` with one product card: `product_001` and `三通旋塞`.
- Release regression verifies the materialized `website-index` JSON does not contain `product_002`.
- Existing public Website readback guard from the previous publish fix remains the deployment/loading gate; this task did not remove or weaken it.

## Blockers

No code blocker remains for the source alignment fix. The 172.30.30.58 Website public path was previously observed returning `index.html` for the scoped release API path; the prior scoped proxy/readback fix must be deployed there before remote manual publish can truthfully report success against that public Website path.
