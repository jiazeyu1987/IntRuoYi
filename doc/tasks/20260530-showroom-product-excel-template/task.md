# 任务：展厅产品 Excel 模板对齐（后端）

## 任务目标

让展厅产品管理的导入模板与导出 Excel 表头、字段顺序、工作表命名对齐参考文件 `D:\ProjectPackage\Int\IntRuoyi\resource\产品资料修改版-补充产品资料.xlsx`，并保持导入解析失败快报错，不使用降级字段或模拟成功。

## 前置任务检查

- `20260530-runtime-control-promote-release-selector` 状态为 `Completed`，不阻塞本次任务。

## 里程碑

- [x] M1：建立任务文档并确认前置任务完成。
- [x] M2：解析参考 workbook 与现有 `ShowroomProductExcelVO` / 导入扩展字段契约差异。
- [x] M3：先补后端 RED 测试，锁定模板表头、导出表头和导入解析字段。
- [x] M4：最小实现后端 Excel VO、模板下载、导出与导入解析调整。
- [x] M5：运行后端目标验证，记录结果并提交本任务改动。

## BDD 场景

- BDD: 后端导入模板匹配参考 workbook -> Given 展厅产品管理需要下载导入模板 / When 请求产品导入模板接口 / Then 返回 workbook 的工作表名、表头顺序和参考 workbook 一致。
- BDD: 后端导出产品匹配参考 workbook -> Given 管理员导出展厅产品 / When 后端生成 Excel / Then 导出 workbook 的工作表名、表头顺序和参考 workbook 一致。
- BDD: 后端按参考 workbook 导入产品 -> Given 管理员上传参考 workbook 结构的产品资料 / When 后端解析导入文件 / Then 支持所有参考表头映射到产品字段，缺少必填表头时快速失败并报告缺失项。

## 预期验证

- `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`

## 完成工作

- 将产品导入模板与导出 workbook 文件名统一为 `产品资料修改版-补充产品资料.xlsx`。
- 将 `ShowroomProductExcelVO` 表头顺序固定为参考 workbook 的 16 列：`展品编码`、`产品名-中文`、`产品名-英文`、`展柜名称`、`持证公司`、`在售/在研`、`BU`、`在售国家`、`适应症`、`型号规格`、`注册证信息`、`产品`、`卖点文案`、`产品图`、`奖项`、`原材料表单`。
- 导出时将历史存储在 `core_selling_points` 中的首行作为 `在售国家`，后续内容作为 `卖点文案`，`产品` 与中文产品名保持一致，`产品图` 保持文本列空值。
- 导入时优先识别参考 workbook 的 `产品` 与 `卖点文案` 列，同时保留现有必填校验和缺失表头快速失败行为。

## 验证结果

- RED：`mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#getProductImportTemplateShouldExposeTextOnlyExcelContract+exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns" "-Dsurefire.failIfNoSpecifiedTests=false" test` 失败，原因是旧模板/导出表头只有 13 列，缺少 `产品`、`卖点文案`、`产品图`。
- GREEN：同一目标测试通过，锁定导入模板与导出表头。
- REGRESSION：`mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` 通过，11 个用例全部通过。

## 当前状态

Completed.
