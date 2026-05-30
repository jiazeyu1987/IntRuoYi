# 任务：展厅产品 Excel 模板对齐（后端）

## 任务目标

让展厅产品管理的导入模板与导出 Excel 表头、字段顺序、工作表命名对齐参考文件 `D:\ProjectPackage\Int\IntRuoyi\resource\产品资料修改版-补充产品资料.xlsx`，并在测试租户使用真实产品数据完成导入、导出、再导入验证；导入解析保持失败快报错，不使用降级字段或模拟成功。

## 前置任务检查

- `20260530-runtime-control-promote-release-selector` 状态为 `Completed`，不阻塞本次任务。

## 里程碑

- [x] M1：建立任务文档并确认前置任务完成。
- [x] M2：解析参考 workbook 与现有 `ShowroomProductExcelVO` / 导入扩展字段契约差异。
- [x] M3：先补后端 RED 测试，锁定模板表头、导出表头和导入解析字段。
- [x] M4：最小实现后端 Excel VO、模板下载、导出与导入解析调整。
- [x] M5：运行后端目标验证，记录结果并提交本任务改动。
- [x] M6：补充导出真实展柜名称的回归测试，保证导出 workbook 可按导入契约回读。
- [x] M7：用测试租户真实数据完成参考 workbook 导入、导出 workbook 校验和导出后再导入闭环验证。

## BDD 场景

- BDD: 后端导入模板匹配参考 workbook -> Given 展厅产品管理需要下载导入模板 / When 请求产品导入模板接口 / Then 返回 workbook 的工作表名、表头顺序和参考 workbook 一致。
- BDD: 后端导出产品匹配参考 workbook -> Given 管理员导出展厅产品 / When 后端生成 Excel / Then 导出 workbook 的工作表名、表头顺序和参考 workbook 一致。
- BDD: 后端按参考 workbook 导入产品 -> Given 管理员上传参考 workbook 结构的产品资料 / When 后端解析导入文件 / Then 支持所有参考表头映射到产品字段，缺少必填表头时快速失败并报告缺失项。
- BDD: 后端导出 workbook 可再导入 -> Given 测试租户存在真实展柜和产品映射 / When 管理员导出产品 Excel 并再次上传 / Then 导出 workbook 的展柜名称、持证公司和必填列满足导入校验，失败数量为 0。

## 预期验证

- `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- `node doc\tasks\20260530-showroom-product-excel-template\scripts\showroom-product-excel-real-data.e2e.js`（前端 worktree，连接当前后端 18083 与当前前端 18081）

## 完成工作

- 将产品导入模板与导出 workbook 文件名统一为 `产品资料修改版-补充产品资料.xlsx`。
- 将 `ShowroomProductExcelVO` 表头顺序固定为参考 workbook 的 16 列：`展品编码`、`产品名-中文`、`产品名-英文`、`展柜名称`、`持证公司`、`在售/在研`、`BU`、`在售国家`、`适应症`、`型号规格`、`注册证信息`、`产品`、`卖点文案`、`产品图`、`奖项`、`原材料表单`。
- 导出时将历史存储在 `core_selling_points` 中的首行作为 `在售国家`，后续内容作为 `卖点文案`，`产品` 与中文产品名保持一致，`产品图` 保持文本列空值。
- 导出时按展柜产品映射写入真实 `展柜名称`，并仅导出已上展柜的产品，避免生成缺少展柜名称、无法再导入的 workbook。
- 导入时优先识别参考 workbook 的 `产品` 与 `卖点文案` 列，同时保留现有必填校验和缺失表头快速失败行为。

## 验证结果

- RED：`mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#getProductImportTemplateShouldExposeTextOnlyExcelContract+exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns" "-Dsurefire.failIfNoSpecifiedTests=false" test` 失败，原因是旧模板/导出表头只有 13 列，缺少 `产品`、`卖点文案`、`产品图`。
- GREEN：同一目标测试通过，锁定导入模板与导出表头。
- REGRESSION：`mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` 通过，11 个用例全部通过。
- RED：`mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest#exportProductExcelShouldIgnorePaginationAndExcludeMediaColumns" "-Dsurefire.failIfNoSpecifiedTests=false" test` 失败，原因是旧导出包含未上展柜产品，且导出的 `展柜名称` 为空，导出 workbook 无法按导入契约回读。
- GREEN：同一目标测试通过，导出只包含已上展柜产品并写入真实展柜名称。
- REGRESSION：`mvn -pl yudao-module-showroom -am "-Dtest=ShowroomProductExcelImportExportIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` 通过，11 个用例全部通过。
- GREEN：`mvn -pl yudao-server -am -DskipTests package` 通过，当前 worktree 后端 jar 重建成功并在 `http://127.0.0.1:18083/actuator/health` 返回 UP。
- GREEN：测试租户真实数据验证通过。先用用户给定参考 workbook 走前端导入，`rows=160, failures=0`；再从产品管理导出当前 workbook 并原样再导入，`rows=160, failures=0`，导出与模板均为 Sheet `产品列表`、16 个参考表头。

## 当前状态

Completed.
