# Task: 粗洗工序视觉拟真二轮优化

## Goal

继续对 `粗洗工序生产记录` 的生成报表做图片级优化，让最新生成结果更接近
用户提供的目标图。本轮只收最影响相似度的视觉差异：

- `/pcs` 的红色强调
- 外框、分区线、普通网格线的粗细层级
- 灰底层级统一
- 顶部字段行比例
- 说明区与左侧竖排栏留白
- 备注行不得因左侧竖排合并导致越界到第 21 列
- 灰底应优先按标签单元格控制，不能把设备值、判断值等白底内容整行涂灰

## Scope

- 仅修改 `batchrecordreport` 相关的布局校准、报表 JSON 生成、样式增强和对应测试
- 不修改识别入口、接口契约、业务数据源和非粗洗模板业务行为
- 继续使用真实 `Route B` 重生为最终视觉验证路径

## Previous Task Check

- Previous task:
  `doc/tasks/20260516-electronic-batch-record-rough-wash-fixed-layout/task.md`
- Status before this follow-up: completed
- Impact: the previous round already restored the full page header and unchecked
  checklist row, so this round can focus on finer visual fidelity only

## Milestones

- [x] M1: 创建本轮任务包并记录上一轮完成状态
- [ ] M2: 为 `/pcs` 红色强调、线条粗细层级、灰底统一、合并不越界补 RED 用例
- [ ] M3: 实现最小视觉增强并确保不破坏现有单页布局
- [ ] M4: 重新打包、真实重生 Route B 粗洗页并抓取新截图
- [ ] M5: 更新任务证据并完成收口

## Expected Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportJsonBuilderTest,MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportStyleEnhancerTest -Dsurefire.failIfNoSpecifiedTests=false test`
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package`
- `POST http://127.0.0.1:48081/admin-api/mes/pro/batch-record-report/recognize-fixed?routeKey=B`
- latest screenshot artifact under:
  `doc/tasks/20260517-rough-wash-visual-fidelity-phase2/artifacts/`

## Current Status

Blocked by user priority change. The user redirected work to the DCC approval
matrix recovery before this round could enter M2, so the remaining visual
fidelity work is intentionally paused and must not be treated as completed.

## Blocker And Impact

- Blocker: user priority changed to the DCC approval-matrix recovery on
  2026-05-17 before this task entered RED/GREEN execution.
- Impact: the rough-wash visual-fidelity round remains unfinished; any later
  resume must continue from M2 instead of assuming this package is complete.
