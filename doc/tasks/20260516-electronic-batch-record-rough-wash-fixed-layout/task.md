# Task: 电子批记录粗洗工序固定版式校准

## Goal

根据用户提供的目标截图，修复 `粗洗工序生产记录` 导入后与原 DOC 图片布局差异较大的问题。目标是把粗洗工序页从通用缩放模式提升为固定报表版式：

- 页面宽度接近截图中的完整报表版心。
- 表头、批号行、检查记录、粗洗操作及自检、生产批量汇总、生产后清场记录和底部生效日期完整呈现。
- 左侧分区标题以纵向文字显示。
- 粗洗明细区使用固定多级表头、固定 5 行明细、固定列宽和行高。
- 表格保持矩形、灰底表头、统一对齐和单页显示约束。

## Scope

- 修改电子批记录粗洗类工序模板的布局校准与 JSON 生成支持。
- 不改变 DOC 解析数量，不改变导入接口，不改变非工序模板的业务行为。
- 先增加失败回归测试，再做最小实现。
- 只提交本轮与 `batchrecordreport` 固定版式直接相关的代码和测试。

## Previous Task Check

- Previous task: `doc/tasks/20260516-electronic-batch-record-shape-constraints-hardening/task.md`
- Status before this task: completed.
- Impact: 前序任务已提交 `c740800b7a`，本轮在其统一形态规则基础上继续针对粗洗工序页做专用版式。

## Milestones

- [x] M1: 创建当前任务文档与 BDD 场景。
- [x] M2: 增加粗洗工序固定版式 RED 回归测试。
- [x] M3: 实现粗洗固定版式、列宽、行高、纵向分区和样式约束。
- [x] M4: 运行聚焦回归与打包验证，记录阻塞。
- [x] M5: 预览清理并提交本轮改动。

## Expected Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportJsonBuilderTest,MesProBatchRecordReportStyleEnhancerTest -Dsurefire.failIfNoSpecifiedTests=false test`
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package`

## Current Status

Completed. 粗洗固定版式、固定列宽 JSON 输出、纵向分区与样式增强均已完成，测试与打包验证通过。

## Blocker And Impact

- Blocker: none at present.
- Impact: none at present.

## Verification Evidence

- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportJsonBuilderTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, 16 tests.
- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordDocParserTest,MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportJsonBuilderTest,MesProBatchRecordReportStyleEnhancerTest,MesProBatchRecordJimuReportGatewayImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, 22 tests.
- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package` -> PASS.
- CLOSEOUT PREVIEW: `python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260516-electronic-batch-record-rough-wash-fixed-layout --mode preview` -> ready, delete none, blocked none.
