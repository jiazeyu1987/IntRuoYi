# Bug Regression Evidence: 粗洗生产批量汇总行左侧留白

## Bug

`粗洗工序生产记录` 的 `生产批量汇总` 行在生成报表中从最左侧开始显示灰底标题，覆盖了目标截图中应保留的左侧竖排分区栏宽度空白格。视觉结果会让该行比原 DOC 更“顶左”，破坏表格分区层级。

## Expected

该行必须保持 20 列矩形结构：第 1 个单元格是 1 列宽视觉空白格，第 2 个单元格是灰底居中的 `生产批量汇总`，右侧保留 6 个白色视觉空白格。

## Reproduction

Focused reproduction command:

```powershell
mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest#calibrate_shouldKeepProductionBatchSummaryBehindRoughWashSideColumn -Dsurefire.failIfNoSpecifiedTests=false test
```

Before the fix, the test failed because row 17 contained 7 cells instead of the expected 8 cells.

## Root Cause

`MesProBatchRecordReportLayoutCalibrator.calibrateRoughWashFixedLayout` built the production batch summary row as `roughCell(0, "生产批量汇总", colSpan=14)` followed by 6 visual blank cells. Because there was no leading blank cell, JMReport placed the gray summary title from column 0.

## RED:

`mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest#calibrate_shouldKeepProductionBatchSummaryBehindRoughWashSideColumn -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, expected 8 cells but got 7.

## GREEN:

`mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest#calibrate_shouldKeepProductionBatchSummaryBehindRoughWashSideColumn -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, 1 test, 0 failures.

## Verification

- Related regression passed: 24 tests, 0 failures across `MesProBatchRecordReportJsonBuilderTest`, `MesProBatchRecordReportLayoutCalibratorTest`, and `MesProBatchRecordReportStyleEnhancerTest`.
- `yudao-server` package passed with `-Dmaven.test.skip=true` for packaging only.
- Local backend runtime `output/runtime/backend-rough-wash-visual-phase4-20260517-1156.jar` started on port `48081`; `/v3/api-docs` returned HTTP 200.
- Real Route B regeneration passed with `importedCount=15`, `createdCount=0`, `updatedCount=15`.
- Live screenshot artifact: `doc/tasks/20260517-rough-wash-visual-fidelity-phase4/artifacts/rough-wash-summary-left-blank-20260517-1200.png`.

## Blockers

None.
