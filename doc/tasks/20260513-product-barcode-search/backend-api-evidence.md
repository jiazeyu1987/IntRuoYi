# Backend API Evidence: ERP product barcode search

## Scope

- Add barcode query support to the ERP product page backend contract.
- Keep the existing product page endpoint, permission, and pagination behavior unchanged.

## Contract

- Endpoint: `GET /admin-api/erp/product/page`
- New request parameter: `barCode`
- Matching mode: `likeIfPresent` against `erp_product.bar_code`

## Validation

- RED command:
  `mvn -pl yudao-module-erp -am "-Dtest=ErpProductMapperTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- GREEN command:
  `mvn -pl yudao-module-erp -am "-Dtest=ErpProductMapperTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- Live verification:
  Playwright-triggered `GET /admin-api/erp/product/page?pageNo=1&pageSize=10&barCode=YXN.037.011.1004`

BDD: Product page supports barcode search -> Given ERP products exist with known barcodes, When the caller queries the product page with a barcode text, Then the page result includes only products whose barcode matches that text.

RED: `mvn -pl yudao-module-erp -am "-Dtest=ErpProductMapperTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, `ErpProductPageReqVO` had no `setBarCode(String)`, so the product page query contract could not express barcode search.

GREEN: `mvn -pl yudao-module-erp -am "-Dtest=ErpProductMapperTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, the mapper applies the `barCode` filter and returns only matching ERP product rows.

## Verification

- Targeted mapper regression passed.
- Real browser request returned `{"code":0,"data":{"total":1,"list":[{"barCode":"YXN.037.011.1004","name":"PTCA球囊扩张导管"}]}}`.
- H2 test bootstrap now includes a minimal `erp_product` table in `src/test/resources/sql/create_tables.sql` so the mapper regression can execute.

## Blockers

- None.
