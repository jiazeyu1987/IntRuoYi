# Bug Regression Evidence：展厅产品导出讲解音频字段为空

## Bug Summary And Expected

- 用户反馈：展厅产品管理导出的 `讲解音频` Sheet 有讲解稿，但音频文件ID、音频地址、音频时长为空。
- 期望行为：导出工作簿应包含可回导的已发布讲解音频信息；如果同一产品当前版本存在未生成音频的最新草稿，不应覆盖已发布音频。
- Expected: `讲解音频` Sheet 每一条可导出的讲解记录都必须携带 `音频文件ID`、`音频地址`、`音频时长(秒)`。

## Reproduction

- `E2E: GET /admin-api/showroom/product/export-excel?pageNo=1&pageSize=10` 导出后读取 `讲解音频` Sheet。
- 复现文件：`D:\ProjectPackage\Int\IntRuoyi\output\playwright\showroom-product-export-e2e\direct-export-1782910235595.xlsx`
- 复现结果：`讲解音频` Sheet 有 420 行数据，但样例产品行的 `音频文件ID`、`音频地址`、`音频时长(秒)` 为空。

## Root Cause

- `ShowroomApiRuntime.narrationExcelRows(...)` 使用 `narrationService.latest(key, sourceRevisionId)` 取最新讲解版本。
- 真实数据中同一产品存在较新的 `DRAFT` 脚本文案版本，且该草稿尚未生成音频。
- 导出逻辑因此拿到了草稿脚本，导致音频元数据为空；正确合同应导出可回导的同源已发布音频版本。

## Regression Test

- 更新 `ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldIncludeKeywordSheetAndBilingualNarrationAudioSheet`。
- 测试 fixture 同时准备：
  - 同源已发布产品讲解音频；
  - 同源未生成音频的最新草稿；
  - 断言导出仍取已发布讲解音频，并校验 `音频文件ID`、`音频地址`、`音频时长(秒)` 非空。

## RED: Failing Regression

- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldIncludeKeywordSheetAndBilingualNarrationAudioSheet" test`
- 结果：`FAIL`
- 原因：导出仍读取最新草稿，音频字段为空。

## GREEN: Passing Regression

- 修复：`ShowroomApiRuntime.narrationExcelRows(...)` 从 `latest(...)` 改为 `latestPublished(...)`。
- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldIncludeKeywordSheetAndBilingualNarrationAudioSheet" test` -> `PASS`
- `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest" test` -> `PASS`，42 个用例通过。
- `E2E export inspect` -> `PASS`，`fixed-audio-export-1782911491344.xlsx` 的 `讲解音频` Sheet 92 行均包含音频文件ID、音频地址和音频时长。

## Verification

- Targeted regression verification: `PASS`
- Full product Excel import/export regression: `PASS`
- Runtime E2E export inspection: `PASS`

## Risk And Regression Scope

- 风险：导出不再包含未发布草稿讲解稿，只导出可回导的已发布音频合同。
- 影响范围：展厅产品管理 Excel 导出 `讲解音频` Sheet；导入逻辑不变。
- 回归范围：产品 Excel 导出、产品 Excel 导入、奖项导入导出、关键词中英文对照导入导出。

## Blockers And Follow-Up

- 当前无阻塞。
- 若业务后续要求导出草稿讲解文本，则需要新增单独草稿字段或单独草稿导出入口，不能复用可回导音频合同。
