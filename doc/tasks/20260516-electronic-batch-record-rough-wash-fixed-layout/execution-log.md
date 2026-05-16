# Execution Log: 电子批记录粗洗工序固定版式校准

BDD: 粗洗工序页按目标截图完整显示 -> Given 用户上传真实 DOC 并生成粗洗工序生产记录 When 系统输出 Jimu 报表结构 Then 报表应包含文档页眉、粗洗标题、批号/规格/依据区、生产前检查、粗洗操作及自检、生产批量汇总、生产后清场和生效日期。

BDD: 粗洗明细区使用固定真实报表结构 -> Given 粗洗工序生产记录包含清洗参数表 When 系统校准布局 Then 明细区应使用多级表头、固定 5 行明细、稳定列宽、灰底表头和纵向左侧分区标题。

BDD: 粗洗页保持矩形与单页预算 -> Given 粗洗页存在复杂合并单元格和大量空白格 When 生成最终 JSON Then 表格应补齐为矩形，列宽总和接近目标截图版心，行高总和应落在单页显示预算内。

RED: mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportJsonBuilderTest -Dsurefire.failIfNoSpecifiedTests=false test -> FAIL, MesProBatchRecordParsedTable lacks fixed columnWidths support required by the rough-wash fixed layout.

GREEN: mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportJsonBuilderTest -Dsurefire.failIfNoSpecifiedTests=false test -> PASS, 16 tests.

GREEN: mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordDocParserTest,MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportJsonBuilderTest,MesProBatchRecordReportStyleEnhancerTest,MesProBatchRecordJimuReportGatewayImplTest -Dsurefire.failIfNoSpecifiedTests=false test -> PASS, 22 tests.

GREEN: mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package -> PASS.

CLOSEOUT PREVIEW: python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260516-electronic-batch-record-rough-wash-fixed-layout --mode preview -> ready, delete none, blocked none.
