# 20260702-edhr-jingxi-table-structure Verification Report

## 验证时间

- 2026-07-03 03:03:19 +08:00

## 验证结论

- 后端 Word 解析 / 校准 / JSON 构建链路：PASS。
- 真实 DOC 锚点结构一致性：PASS，测试加载 `C:\Users\BJB110\Desktop\2\2\RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc` 并以 `精洗工序生产记录` Word 原表为 expected，与识别链路 actual 逐格 diff。
- 相关后端回归：PASS，已记录 81 tests / 0 failures。
- 前端真实页面导入/预览 E2E：NOT VERIFIED。当前 worktree FE/BE 运行态未登记且未启动，默认监听端口不能证明属于 ``edhr_table_jingxi``，不能作为页面验收证据。

## 需求覆盖审计

| 需求 | 当前证据 | 结论 |
| --- | --- | --- |
| 加载真实 DOC | ``MesProBatchRecordJingxiTableStructureVerificationTest`` 断言文件存在并读取真实 DOC | PASS |
| 从 Word 原表抽取 ground truth | 测试通过 HWPF ``TableIterator`` 定位包含 ``精洗工序生产记录`` 的 Word 表并抽取 shape | PASS |
| 从识别链路抽取 actual | 测试经 ``MesProBatchRecordRouteARecognizer -> calibrator -> JsonBuilder`` 生成 JSON 后抽取同名 segment | PASS |
| ``rowCount`` / ``colCount`` | ``diff(expected, actual)`` 比对 ``rowCount`` 与 ``columnCount`` | PASS |
| 每行 ``cell count`` | ``diff`` 对每行 ``expectedRow.size()`` 与 ``actualRow.size()`` 比对 | PASS |
| ``rowIndex`` / ``colIndex`` / ``rowSpan`` / ``colSpan`` | ``diff`` 逐格比对 ``columnIndex``、``rowSpan``、``colSpan``，行号由 ``rowIndex`` 定位 | PASS |
| 列宽比例和表格宽度 | ``diff`` 比对 ``columnWidths`` 归一化比例与 ``tableWidth`` 标量比例 | PASS |
| 行高比例 | ``diff`` 比对 ``rowHeights`` 标量比例 | PASS |
| 右侧多余空列 | ``findOverflowCells`` 与 ``hasRightSidePhantomBlankColumn`` 断言无溢出/空白尾列 | PASS |
| 错位合并单元格 | 逐格位置与合并跨度 diff 为 0 才能通过 | PASS |
| 不做单表生产特判 | 生产改动位于通用 parser / calibrator / JSON builder / shape rules；测试中使用锚点标题仅用于验收定位 | PASS |
| 页面真实导入预览 | 未完成：运行态归属未满足 worktree E2E 门禁 | NOT VERIFIED |

## 已通过命令证据

- GREEN: ``mvn -pl yudao-module-mes '-Dtest=MesProBatchRecordJingxiTableStructureVerificationTest,MesProBatchRecordReportJsonBuilderTest#build_shouldPreferSourceRowHeightsForFixedRouteANonPagedProcessRows+build_routeAT13_shouldUseLandscapeA4ForFixedWideTemplate+build_shouldNotOverCompressFixedRouteADetectionPageIntoLargeBottomWhitespace+build_shouldFollowSourceHeightForLiveLikeMediumProcessPages+build_shouldPreferSourceRowHeightsForDenseRowsWithVisualBlanksAndShortWrappedCells' test`` -> PASS, 6 tests, 0 failures。
- REGRESSION: ``mvn -pl yudao-module-mes '-Dtest=MesProBatchRecordJingxiTableStructureVerificationTest,MesProBatchRecordReportJsonBuilderTest,MesProBatchRecordCodexCliImageParserTest' test`` -> PASS, 81 tests, 0 failures。

## 当前仓库状态

- Backend HEAD: `e8add8f26c 修复: 对齐批记录Word表格识别结构`
- Frontend HEAD: `4decbf980 任务: 融合eDHR工序证据链`
- Backend dirty status before this report rewrite: ` M doc/tasks/20260702-edhr-jingxi-table-structure/execution-log.md`
- Frontend dirty status: ``

## E2E 前置审计

- 官方登录预检脚本存在：True
- 前端 node_modules 存在：False
- 前端 Playwright 依赖存在：False
- 后端 `.runtime` 存在：False
- 前端 `.runtime` 存在：False
- 当前相关监听端口：port=48081,pid=78368,process=java,path=C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot\bin\java.exe | port=8081,pid=55400,process=node,path=D:\Programs\node.exe

## E2E 结论

当前不能把 ``http://localhost:8081`` / ``48081`` 作为本任务页面 E2E 证据，原因是端口正在监听但没有 ``edhr_table_jingxi`` worktree 的运行态登记和归属证明。下一步若继续完成目标，需要为当前 worktree 安装/确认前端依赖、启动并登记 FE/BE 运行态，然后先执行官方 ``login-preflight.mjs``，再跑真实页面导入/预览并截图。
