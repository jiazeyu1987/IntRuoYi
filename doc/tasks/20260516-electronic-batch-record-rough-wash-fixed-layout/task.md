# Task: 电子批记录粗洗工序固定版式校准

## Goal

根据用户提供的真实图片，继续优化 `粗洗工序生产记录` 的生成报表，让系统
截图更接近原始 DOC 页面。本轮重点处理：

- 保持粗洗页不再回退到带全局总表头的页面结构
- 避免可填写空白破坏整体截图构图
- 将 `生效日期` 从“表格里的最后一行”进一步收紧为“更像原图页脚”的样式

## Scope

- 仅修改 `batchrecordreport` 相关的布局校准、报表 JSON 生成和对应测试
- 不修改识别入口、接口契约、业务数据源和非粗洗模板业务行为
- 先补失败测试，再做最小实现，再跑真实截图复核

## Previous Task Check

- Previous task: `doc/tasks/20260516-batch-record-single-page-layout-constraints/task.md`
- Status before this follow-up: completed for shared single-page constraints
- Impact: the shared compression and fillability rules were already available,
  so this round could focus on rough-wash-specific visual fidelity

## Milestones

- [x] M1: 复核真实粗洗截图与当前生成截图的差异，并确认继续沿用本任务包
- [x] M2: 增加 `生效日期` 页脚样式的 RED 回归测试
- [x] M3: 实现粗洗页脚无边框视觉约束并保留既有单页布局
- [x] M4: 重新打包、真实重生 Route B 粗洗页并抓取新截图
- [x] M5: 更新任务证据并完成本轮收口

## Expected Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportJsonBuilderTest -Dsurefire.failIfNoSpecifiedTests=false test`
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package`
- `POST /admin-api/mes/pro/batch-record-report/recognize-fixed?routeKey=B`
- 真实截图产物：
  `doc/tasks/20260516-electronic-batch-record-rough-wash-fixed-layout/artifacts/rough-wash-B-live-20260517-0138.png`

## Current Status

Completed. The rough-wash page now keeps its process-specific header, preserves
the fixed multi-level table structure, and renders `生效日期` as a left-aligned
footer-like element instead of a boxed table row.

## Blocker And Impact

- Blocker: the repository-specific `verify_tdd_compliance.py` admission script
  referenced by the local instructions is not present under either
  `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro` or `D:\ProjectPackage\RagInt`.
- Impact: focused RED/GREEN evidence, package verification, runtime restart,
  real regeneration, and real screenshot validation all passed, but the extra
  repo-level TDD gate command could not be executed in this environment.

## Final Verification Result

- Focused backend tests -> PASS, `16` tests passed across the rough-wash
  layout-calibrator and JSON-builder suites.
- Server packaging -> PASS, `mvn ... -Dmaven.test.skip=true package` rebuilt
  `yudao-server.jar`.
- Runtime restart -> PASS, backend switched to
  `D:\ProjectPackage\Int\IntRuoyi\output\runtime\backend-rough-wash-tune-20260517-013625.jar`,
  and `GET http://127.0.0.1:48081/v3/api-docs` returned HTTP `200`.
- Real rough-wash regeneration -> PASS, `POST /admin-api/mes/pro/batch-record-report/recognize-fixed?routeKey=B`
  returned `importedCount=15`, `updatedCount=15`.
- Real screenshot validation -> PASS, the new live screenshot at
  `doc/tasks/20260516-electronic-batch-record-rough-wash-fixed-layout/artifacts/rough-wash-B-live-20260517-0138.png`
  shows the extra global header removed and the effective-date footer moved to a
  left-aligned, page-foot style position that more closely matches the source
  image.

- Focused rough-wash visual follow-up tests -> PASS, `19` tests passed across
  JSON builder, layout calibrator, and style enhancer coverage after restoring
  the `☑非关键/特殊工序` state and strengthening title/header shading.
- Latest real screenshot validation -> PASS, the newer live screenshot at
  `doc/tasks/20260516-electronic-batch-record-rough-wash-fixed-layout/artifacts/rough-wash-B-live-20260517-0221.png`
  now keeps the rough-wash title bar shaded, restores the checked
  `非关键/特殊工序` marker, and brings the header-row contrast closer to the
  source DOC page.

## Cleanup Keep

- doc/tasks/20260516-electronic-batch-record-rough-wash-fixed-layout/artifacts/rough-wash-B-live-20260517-0138.png
- doc/tasks/20260516-electronic-batch-record-rough-wash-fixed-layout/artifacts/rough-wash-B-live-20260517-0221.png
