# Task: 粗洗生产批量汇总行左侧留白修正

## Goal

继续按照用户提供的原 DOC 截图收紧 `粗洗工序生产记录` 报表形态。本轮聚焦一个可稳定验证的布局偏差：当前生成结果中 `生产批量汇总` 灰底标题从表格最左侧开始，而目标截图中该行应避开左侧竖排分区栏宽度，先保留一个窄空白格，再显示灰底 `生产批量汇总`，右侧继续保留多个白色填写格。

## Scope

- 仅修改粗洗固定布局中 `生产批量汇总` 行的单元格结构。
- 新增/更新布局回归测试，锁定左侧空白格、灰底标题跨度和右侧空白填写格结构。
- 不修改识别入口、业务数据源、接口契约或其他模板布局。
- 不引入 fallback、兼容分支或静默降级。

## Previous Task Check

- Previous task: `doc/tasks/20260517-rough-wash-visual-fidelity-phase3/task.md`
- Status before this task: completed
- Impact: phase3 已修正粗洗合并标题区居中；本轮继续修正下方汇总行的矩形结构。

## Milestones

- [x] M1: 创建任务记录并确认上一轮任务已完成。
- [x] M2: 写入 RED 测试复现 `生产批量汇总` 从最左侧起灰的问题。
- [x] M3: 最小修改粗洗固定布局，补齐左侧分区栏宽度空白格。
- [x] M4: 跑相关单测和打包验证。
- [x] M5: 真实 Route B 重生并截图检查。
- [x] M6: 执行 task-closeout-cleanup 预览、记录证据并提交。

## Expected Verification

- Focused RED/GREEN:
  `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest#calibrate_shouldKeepProductionBatchSummaryBehindRoughWashSideColumn -Dsurefire.failIfNoSpecifiedTests=false test`
- Related regression:
  `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportJsonBuilderTest,MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportStyleEnhancerTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Package:
  `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package`
- Runtime probe:
  `GET http://127.0.0.1:48081/v3/api-docs`
- Real route regeneration:
  `POST http://127.0.0.1:48081/admin-api/mes/pro/batch-record-report/recognize-fixed?routeKey=B`
- Screenshot artifact:
  `doc/tasks/20260517-rough-wash-visual-fidelity-phase4/artifacts/`

## Cleanup Keep

- `doc/tasks/20260517-rough-wash-visual-fidelity-phase4/bug-regression-evidence.md`
- `doc/tasks/20260517-rough-wash-visual-fidelity-phase4/artifacts/rough-wash-summary-left-blank-20260517-1200.png`

## Final Verification Result

- RED: focused layout test failed before the fix because row 17 had 7 cells and lacked the left side-column blank.
- GREEN: focused layout test passed after adding the leading visual blank and reducing the summary title span.
- GREEN: related regression passed, total 24 tests, 0 failures.
- GREEN: `yudao-server` package passed.
- GREEN: phase4 backend runtime on port `48081` returned HTTP 200 for `/v3/api-docs`.
- GREEN: real Route B regeneration updated 15 templates and preserved rough wash report ID `1b1185fc32694fe1b24d2e83fdffddf5`.
- GREEN: live screenshot captured at the artifact path.
- GREEN: bug-regression evidence validation passed.
- GREEN: task-closeout-cleanup preview completed with no delete, blocked, or warning entries.

## Current Status

Completed. The `生产批量汇总` row now starts with a left side-column visual blank, then the gray summary label, then the right-side blank cells, preserving the 20-column rectangle.
