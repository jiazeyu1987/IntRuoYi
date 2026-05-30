# 执行记录：展厅产品 Excel 模板对齐（后端）

BDD: 后端导入模板匹配参考 workbook -> Given 展厅产品管理需要下载导入模板 / When 请求产品导入模板接口 / Then 返回 workbook 的工作表名、表头顺序和参考 workbook 一致。

BDD: 后端导出产品匹配参考 workbook -> Given 管理员导出展厅产品 / When 后端生成 Excel / Then 导出 workbook 的工作表名、表头顺序和参考 workbook 一致。

BDD: 后端按参考 workbook 导入产品 -> Given 管理员上传参考 workbook 结构的产品资料 / When 后端解析导入文件 / Then 支持所有参考表头映射到产品字段，缺少必填表头时快速失败并报告缺失项。

REFERENCE: `D:\ProjectPackage\Int\IntRuoyi\resource\产品资料修改版-补充产品资料.xlsx` -> Sheet `产品列表`，表头 `展品编码 | 产品名-中文 | 产品名-英文 | 展柜名称 | 持证公司 | 在售/在研 | BU | 在售国家 | 适应症 | 型号规格 | 注册证信息 | 产品 | 卖点文案 | 产品图 | 奖项 | 原材料表单`。

RED: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#getProductImportTemplateShouldExposeTextOnlyExcelContract+exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，旧实现导入模板和导出 workbook 仍为 13 列，缺少参考 workbook 中的 `产品`、`卖点文案`、`产品图`。

GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#getProductImportTemplateShouldExposeTextOnlyExcelContract+exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，目标表头与字段拆分用例通过。

GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，`Tests run: 11, Failures: 0, Errors: 0, Skipped: 0`。

GREEN: `python -X utf8 C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc/tasks/20260530-showroom-product-excel-template/backend-api-evidence.md` -> PASS，临时 evidence 文件按仓库任务副产物规则不纳入提交。
