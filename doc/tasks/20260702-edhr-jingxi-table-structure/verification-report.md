# 20260702-edhr-jingxi-table-structure Verification Report

## 验证时间

- 2026-07-03 03:03:19 +08:00

## 验证结论

- 后端 Word 解析 / 校准 / JSON 构建链路：PASS。
- 真实 DOC 锚点结构一致性：PASS，测试加载 `C:\Users\BJB110\Desktop\2\2\RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc` 并以 `精洗工序生产记录` Word 原表为 expected，与识别链路 actual 逐格 diff。
- 相关后端回归：PASS，已记录 81 tests / 0 failures。
- 前端真实页面导入/预览 E2E：PASS。当前 worktree FE 8143 / BE 48143 运行态已启动，真实上传锚点 DOC 后生成 EDHR-JINGXI-E2E-20260703035210，页面预览 精洗工序生产记录 为 19 列且右侧可疑窄空白单元格为 0。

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
| 页面真实导入预览 | Playwright 登录测试租户，在 worktree FE 8143 / BE 48143 上传真实 DOC，生成 EDHR-JINGXI-E2E-20260703035210 并预览同名表；DOM 结构无右侧可疑窄空白单元格，截图已产出 | PASS |

## 已通过命令证据

- FINAL GREEN: `script/tests/test-worktree-port-map.ps1` -> PASS。
- FINAL GREEN: `show-int-ruoyi-local-status.ps1 -WorktreeName edhr_table_jingxi -Json` -> PASS, FE 8143 / BE 48143 / OnlyOffice 均 HTTP 200。
- FINAL GREEN: mvn -pl yudao-module-mes '-Dtest=MesProBatchRecordJingxiTableStructureVerificationTest,MesProBatchRecordReportJsonBuilderTest#build_shouldPreferSourceRowHeightsForFixedRouteANonPagedProcessRows+build_routeAT13_shouldUseLandscapeA4ForFixedWideTemplate+build_shouldNotOverCompressFixedRouteADetectionPageIntoLargeBottomWhitespace+build_shouldFollowSourceHeightForLiveLikeMediumProcessPages+build_shouldPreferSourceRowHeightsForDenseRowsWithVisualBlanksAndShortWrappedCells' test -> PASS, 6 tests, 0 failures, finished 2026-07-03T03:57:57+08:00。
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

## 页面 E2E 证据

- 运行态归属：edhr_table_jingxi worktree FE 8143 / BE 48143，HTTP 200。
- RED / 存量模板：已有批记录 EDHR-TABLE-VERIFY-20260630-1 仍为 26 列，右侧 20 个可疑窄空白单元格，证明旧存量数据未自动刷新。
- GREEN / 当前链路：真实上传锚点 DOC 后生成 EDHR-JINGXI-E2E-20260703035210，精洗工序生产记录 页面预览 19 列，右侧 0 个可疑窄空白单元格。
- 截图：doc/tasks/20260702-edhr-jingxi-table-structure/artifacts/edhr-jingxi-template-preview-upload-e2e.png。
- 报告：doc/tasks/20260702-edhr-jingxi-table-structure/artifacts/edhr-jingxi-template-preview-upload-e2e-report.json。

## E2E 结论

当前解析/生成/渲染链路已通过真实页面上传与预览验证。旧批记录 EDHR-TABLE-VERIFY-20260630-1 仍保留修复前生成的历史布局，不应作为当前生成链路失败证据；如需消除旧模板页面中的历史空列，需要单独执行数据重生成或迁移任务。