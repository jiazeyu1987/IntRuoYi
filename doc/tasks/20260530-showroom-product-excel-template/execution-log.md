# 执行记录：展厅产品 Excel 模板对齐（后端）

BDD: 当前参考 workbook 契约 -> Given 参考 workbook 为 Sheet `产品列表` / When 下载模板或导出 / Then 表头为当前 15 列，且不再导出旧 `产品` 列。

BDD: 产品编码识别同一产品 -> Given 导入行包含 `展品编码` / When 系统导入 / Then 按产品编码匹配已有产品并更新当前版本字段。

BDD: 中文名权威列 -> Given workbook 使用 `产品-中文` / When 导入 / Then 只以 `产品-中文` 写入中文名；旧 `产品` 列冲突时按行失败。

BDD: 卖点文案保留换行 -> Given `卖点文案` 包含多行文本 / When 导入再导出 / Then 文本换行保持，导出单元格启用自动换行。

BDD: 产品图覆盖封面并回嵌导出 -> Given `产品图` 列存在嵌入图片 / When 导入产品资料 / Then 图片替换 `cover_image`；无图片时保留当前封面；导出时内部或外部封面均嵌回 `产品图`。

RED: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，旧实现仍为旧表头，`产品-中文` 未作为权威列，`卖点文案` 换行与产品图回嵌未满足。

GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，`Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`。

RED: `node doc\tasks\20260530-showroom-product-excel-template\scripts\compare-reference-after-import.e2e.js` -> FAIL，测试租户真实导入后前端产品列表因 `产品-中文` 为空的行抛出 `nameCn` 不能为空，页面 loading 遮罩未退出。

GREEN: 前端列表允许空中文名后，真实 E2E 继续执行到导出。

RED: `node doc\tasks\20260530-showroom-product-excel-template\scripts\compare-reference-after-import.e2e.js` -> FAIL，导出响应为 JSON 错误，后端快速失败于外部封面 URL：`product_077` 的 `https://int-medical.com/...png` 不支持。

GREEN: 导出器支持 http(s) 外部封面后，`mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，`Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`。

GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest,ShowroomProductContentTest,ShowroomPersistentContentServiceTest,ShowroomFoundationContractTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，`Tests run: 37, Failures: 0, Errors: 0, Skipped: 0`。

GREEN: `mvn -pl yudao-server -am -DskipTests package` -> PASS，后端 jar 重建成功并已重启本 worktree 后端。

GREEN: `node doc\tasks\20260530-showroom-product-excel-template\scripts\compare-reference-after-import.e2e.js` -> PASS，测试租户真实导入 `160` 行、失败 `0`；导出后比对 `160/160` 行，15 列表头一致，产品编码顺序一致，文本字段差异 `0`，参考 71 行产品图全部保留，89 行为空图行保留已有封面。
