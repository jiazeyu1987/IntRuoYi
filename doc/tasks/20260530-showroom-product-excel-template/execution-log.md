# 执行记录：展厅产品 Excel 模板对齐（后端）

BDD: 后端导入模板匹配参考 workbook -> Given 展厅产品管理需要下载导入模板 / When 请求产品导入模板接口 / Then 返回 workbook 的工作表名、表头顺序和参考 workbook 一致。

BDD: 后端导出产品匹配参考 workbook -> Given 管理员导出展厅产品 / When 后端生成 Excel / Then 导出 workbook 的工作表名、表头顺序和参考 workbook 一致。

BDD: 后端按参考 workbook 导入产品 -> Given 管理员上传参考 workbook 结构的产品资料 / When 后端解析导入文件 / Then 支持所有参考表头映射到产品字段，缺少必填表头时快速失败并报告缺失项。

BDD: 后端导出 workbook 可再导入 -> Given 测试租户存在真实展柜和产品映射 / When 管理员导出产品 Excel 并再次上传 / Then 导出 workbook 的展柜名称、持证公司和必填列满足导入校验，失败数量为 0。

REFERENCE: `D:\ProjectPackage\Int\IntRuoyi\resource\产品资料修改版-补充产品资料.xlsx` -> Sheet `产品列表`，表头 `展品编码 | 产品名-中文 | 产品名-英文 | 展柜名称 | 持证公司 | 在售/在研 | BU | 在售国家 | 适应症 | 型号规格 | 注册证信息 | 产品 | 卖点文案 | 产品图 | 奖项 | 原材料表单`。

RED: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#getProductImportTemplateShouldExposeTextOnlyExcelContract+exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，旧实现导入模板和导出 workbook 仍为 13 列，缺少参考 workbook 中的 `产品`、`卖点文案`、`产品图`。

GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#getProductImportTemplateShouldExposeTextOnlyExcelContract+exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，目标表头与字段拆分用例通过。

GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，`Tests run: 11, Failures: 0, Errors: 0, Skipped: 0`。

GREEN: `python -X utf8 C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc/tasks/20260530-showroom-product-excel-template/backend-api-evidence.md` -> PASS，临时 evidence 文件按仓库任务副产物规则不纳入提交。

RED: `node doc\tasks\20260530-showroom-product-excel-template\scripts\showroom-product-excel-real-data.e2e.js` -> FAIL，测试租户真实导出 workbook 上传后出现 179 行失败，主要原因为导出未写入 `展柜名称`，另有 `product_049` 缺少 `持证公司`。

RED: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，旧导出包含未上展柜产品，期望 2 行实际 3 行。

GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，导出仅包含已上展柜产品并写入真实展柜名称。

GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，`Tests run: 11, Failures: 0, Errors: 0, Skipped: 0`。

GREEN: `mvn -pl yudao-server -am -DskipTests package` -> PASS，当前 worktree 后端 jar 构建成功。

GREEN: `SHOWROOM_PRODUCT_EXCEL_E2E_IMPORT_WORKBOOK=D:\ProjectPackage\Int\IntRuoyi\resource\产品资料修改版-补充产品资料.xlsx node doc\tasks\20260530-showroom-product-excel-template\scripts\showroom-product-excel-real-data.e2e.js` -> PASS，测试租户前端真实路径上传参考 workbook，`rows=160, failures=0`。

GREEN: `node doc\tasks\20260530-showroom-product-excel-template\scripts\showroom-product-excel-real-data.e2e.js` -> PASS，测试租户前端真实路径导出当前 workbook 后再导入，`rows=160, failures=0`；结果文件 `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260530-showroom-product-excel-template\output\playwright\showroom-product-excel-real-data\result.json`。
