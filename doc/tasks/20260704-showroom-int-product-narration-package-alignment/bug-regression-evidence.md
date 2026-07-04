# Bug Regression Evidence：INT 产品 zip 导入后语音未对上

## Bug Summary

正式服导入展厅产品 zip 后，产品数据包含 `INT-*`，但产品语音弹窗显示未生成/未记录。已确认问题包内产品语音只指向 `product_049`，没有对应 `INT-*` 产品语音；现有导入未阻断这种错配。

## Expected Behavior

- `INT-*` 产品 zip 导入/导出必须保证产品数据与中英文产品语音按产品编码一一对应。
- 缺失或错配必须显式失败，不能静默导入成“产品有数据、语音未生成”的状态。

## Reproduction

- Reproduced with regression tests that build a zip containing `INT-12` product data with no PRODUCT narration rows and a zip containing only `INT-12` product data but PRODUCT narration rows for `product_049`.

## Root Cause

- 当前 zip 导入只对已存在的讲解音频行应用 manifest 资产，但没有从产品列表反向校验每个 `INT-*` 是否具备 ZH/EN PRODUCT 语音。
- 当前 zip 导出会跳过没有已发布讲解稿的语言行，导致可以产出产品完整但产品语音不完整的资源包。

## Regression Test

- Added `ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldFailWhenIntProductNarrationIncomplete`.
- Added `ShowroomProductExcelImportExportIntegrationTest#importProductResourcePackageShouldRejectIntProductWithoutNarrationAssets`.
- Added `ShowroomProductExcelImportExportIntegrationTest#importProductResourcePackageShouldRejectProductNarrationCodeOutsideProductList`.

## Verification

- RED: `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldFailWhenIntProductNarrationIncomplete+importProductResourcePackageShouldRejectIntProductWithoutNarrationAssets+importProductResourcePackageShouldRejectProductNarrationCodeOutsideProductList" test` -> FAIL, expected reason: zip package contract did not reject missing/mismatched INT product narration.
- GREEN: same command -> PASS, 3 tests.
- Regression: `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest" test` -> PASS, 46 tests.

## Risk

- 收紧后，缺少任一 `INT-*` 产品中英文语音的资源包无法导入/导出；这是用户确认的失败阻断策略。

## Blockers

- 暂无。
