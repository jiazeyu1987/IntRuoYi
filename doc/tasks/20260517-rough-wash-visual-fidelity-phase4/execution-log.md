# Execution Log: 粗洗生产批量汇总行左侧留白修正

## BDD

BDD: 生产批量汇总行必须避开左侧竖排分区栏 -> Given 粗洗工序生产记录已进入 `生产批量汇总` 行, When 固定布局生成该行单元格, Then 第一个单元格必须是 1 列宽的视觉空白格, 第二个单元格才是灰底居中的 `生产批量汇总`, 右侧仍保留 6 个白色视觉空白格用于填写。

## RED

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest#calibrate_shouldKeepProductionBatchSummaryBehindRoughWashSideColumn -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, expected the rough-wash production batch summary row to have 8 cells, but current layout produced 7 cells, meaning the left side-column blank was missing.

## GREEN

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest#calibrate_shouldKeepProductionBatchSummaryBehindRoughWashSideColumn -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, 1 test, 0 failures.

REGRESSION: related regression initially failed because the older rough-wash structure test still expected `生产批量汇总` at row 17 cell 0. That assertion was updated to row 17 cell 1 so it matches the new required left blank cell.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportJsonBuilderTest,MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportStyleEnhancerTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, 24 tests, 0 failures.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package` -> PASS.

GREEN: backend runtime restarted with `output/runtime/backend-rough-wash-visual-phase4-20260517-1156.jar`; `GET http://127.0.0.1:48081/v3/api-docs` -> HTTP 200.

GREEN: `POST http://127.0.0.1:48081/admin-api/mes/pro/batch-record-report/recognize-fixed?routeKey=B` -> PASS, `importedCount=15`, `createdCount=0`, `updatedCount=15`, rough wash `reportId=1b1185fc32694fe1b24d2e83fdffddf5`.

GREEN: Playwright captured the live rough-wash report screenshot -> `doc/tasks/20260517-rough-wash-visual-fidelity-phase4/artifacts/rough-wash-summary-left-blank-20260517-1200.png`, crop `{ "x": 0, "y": 40, "width": 1040, "height": 806 }`.

## Closeout

- Bug regression evidence validation: PASS.
- task-closeout-cleanup preview: PASS, kept task markdown, execution log, bug evidence, and screenshot artifact; `delete=<none>`, `blocked=<none>`, `warnings=<none>`.
