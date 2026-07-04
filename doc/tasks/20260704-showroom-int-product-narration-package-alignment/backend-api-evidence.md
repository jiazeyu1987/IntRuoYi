# Backend API Evidence：展厅 INT 产品资源包语音对齐

## Scope

- Endpoint: `/admin-api/showroom/product/export-excel`
- Endpoint: `/admin-api/showroom/product/import-excel`
- Module: `yudao-module-showroom`
- Handler scope: `ShowroomAdminController` zip import/export boundary and `ShowroomProductResourcePackage` package contract validation.

## API Contract

- 展厅产品 zip 资源包保持原路径和 schemaVersion。
- zip 中每个 `INT-*` 产品必须包含 `PRODUCT + 产品编码 + ZH/EN` 两条产品语音。
- zip 的 PRODUCT 语音目标编码必须存在于产品列表；`product_*`、`e2e*` 或其它不在产品列表中的产品语音必须失败。
- 不做旧编码到 `INT-*` 的自动映射，不复用旧产品语音掩盖缺失。

## Auth, Validation, and Error Behavior

- Auth and permissions remain unchanged: product import/export still uses existing product manage/export access checks.
- Export validation fails before zip writing when selected `INT-*` products lack ZH/EN product narration.
- Import validation fails after workbook/manifest parse and before product publish when package PRODUCT narration is missing or targets codes outside the product list.
- Error codes: `SHOWROOM_PRODUCT_RESOURCE_PACKAGE_NARRATION_MISSING` and `SHOWROOM_PRODUCT_RESOURCE_PACKAGE_NARRATION_TARGET_MISMATCH`.

## Config, Services, Fixtures, and Migrations

- No database migration or config change.
- Existing file service remains the source for exported narration audio bytes.
- Tests use existing H2 showroom fixtures and mocked file/narration services.

## BDD Scenarios

- `BDD: INT 产品 zip 导入缺少产品语音必须失败 -> Given zip 产品列表存在 INT-12 / When 讲解音频和 manifest 没有 INT-12 的中英文 PRODUCT 语音 / Then 导入失败并返回 INT-12 缺中文和英文语音。`
- `BDD: INT 产品 zip 导入混入旧产品语音必须失败 -> Given zip 产品列表只存在 INT-12 / When 讲解音频或 manifest 出现 product_049 的 PRODUCT 语音 / Then 导入失败并提示语音目标编码不在产品列表中。`
- `BDD: INT 产品 zip 导出缺少产品语音必须失败 -> Given 当前筛选导出的产品包含 INT-12 / When INT-12 缺中文或英文已发布语音 / Then 导出 zip 失败并列出缺失语言，不产出不完整资源包。`

## Verification

- RED: `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldFailWhenIntProductNarrationIncomplete+importProductResourcePackageShouldRejectIntProductWithoutNarrationAssets+importProductResourcePackageShouldRejectProductNarrationCodeOutsideProductList" test` -> FAIL, old behavior allowed INT product packages without aligned product narration.
- GREEN: same command -> PASS, 3 tests.
- Contract regression: `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest#importProductExcelShouldImportNarrationSheetAndKeywordSheet+exportProductExcelShouldIncludeKeywordSheetAndBilingualNarrationAudioSheet+exportProductExcelShouldFailWhenIntProductNarrationIncomplete+importProductResourcePackageShouldRejectIntProductWithoutNarrationAssets+importProductResourcePackageShouldRejectProductNarrationCodeOutsideProductList" test` -> PASS, 5 tests.
- Integration regression: `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest" test` -> PASS, 46 tests.

## Observability

- Existing explicit exception messages include error code, actual mismatched code, expected product codes, and missing language list.

## Blockers

- 暂无。
