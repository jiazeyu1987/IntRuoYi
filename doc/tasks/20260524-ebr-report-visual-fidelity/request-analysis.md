# Request Analysis

## Artifact Contract

- Task id: `20260524-ebr-report-visual-fidelity`.
- Planner output scope is limited to this file and `doc/tasks/20260524-ebr-report-visual-fidelity/prd.md`.
- This planning artifact records repository evidence, user goal, constraints, unknowns, risks, validation surface, and blocking prerequisites.
- This artifact does not authorize production code changes, test changes, runtime data changes, or edits to `task.md` / `execution-log.md`.
- Any future implementation must fail fast on missing prerequisites and must not use fallback, mock success, silent downgrade, or direct API calls as a replacement for the required real frontend path.

## User Goal

用户目标是继续推进“电子批记录报表视觉保真优化”：先通过真实前端路径清除电子批记录报表，再点击 `A 直接 .doc` 重新生成 Jimu 报表，并以源 Word 文档 `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 为最高优先级对比对象，提升布局、分页节奏、列宽、行高、块结构、页头页脚、留白、跨行跨列关系的视觉保真度。

本轮 planner 只负责规划文档，不修改产品代码，不运行替代式生成，不伪造清空/生成/对比结果。

## Current System

- 当前后端 worktree：`D:\ProjectPackage\Int\IntRuoyi\worktrees\automation-2-ebr-visual-fidelity-20260524-review\ruoyi-vue-pro`。
- 当前前端 worktree：`D:\ProjectPackage\Int\IntRuoyi\worktrees\automation-2-ebr-visual-fidelity-20260524-review\yudao-ui-admin-vue3`。
- 前后端当前分支均为 `task/automation-2-ebr-visual-fidelity-20260524-review`。
- 当前任务目录已存在 `task.md` 与 `execution-log.md`；`task.md` 状态为进行中，M1 已完成，M2/M3 仍待真实清空、重新生成和源 Word 对比。
- 源 Word 文档已确认存在：`D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc`，文件大小 `905800` 字节。
- 后端固定样本文档常量指向同一源 Word：`MesProBatchRecordReportConstants.FIXED_SAMPLE_PATH`。
- 后端真实接口面包括：
  - `DELETE /mes/pro/batch-record-report/delete-all`
  - `POST /mes/pro/batch-record-report/recognize-fixed?routeKey=A`
  - `GET /mes/pro/batch-record-report/page`
  - `GET /mes/pro/batch-record-report/designer-path`
- Route A 识别器 `MesProBatchRecordRouteARecognizer` 当前直接使用 `MesProBatchRecordDocParser.parse(bytes)` 解析 `.doc` 二进制表格。
- `MesProBatchRecordReportServiceImpl` 当前对固定路线生成结果要求为 `15` 张报表，并按租户范围化 `FIXED_DOC` 样本键保存/更新 Jimu 报表。
- 前端真实入口位于 sibling frontend worktree 的 `src/views/report/jmreport/index.vue`，页面包含 `报表设计器` 与 `六路识别` 标签页，以及 `A 直接 .doc`、`刷新`、`清空电子批记录报表` 按钮。
- 前端 API wrapper 位于 `src/api/mes/pro/batchrecordreport/index.ts`，对应调用上述后端接口。
- 历史任务 `doc/tasks/20260522-electronic-batch-record-report-visual-fidelity-optimization` 记录了多轮共享分页/版式优化；最近未完成的视觉差异集中在打印态中存在源 Word 不一致的 synthetic continuation header、页级留白与导出口径风险。

## Evidence Reviewed

- `rg` 搜索了 `artifact-contract`、电子批记录、Jimu 报表、Route A、源模板、任务目录与相关测试文件。
- 读取了当前任务 `task.md` 与 `execution-log.md`，确认本轮 BDD 已记录但 RED/GREEN 尚未开始。
- 读取了后端控制器、服务接口、服务实现、Route A 识别器、DOC 解析器、JSON builder、layout calibrator、style enhancer、固定样本常量与路线 key。
- 读取了前端 `report/jmreport/index.vue` 与 batch record report API wrapper，确认真实按钮和接口路径。
- 读取了历史视觉保真任务关键执行日志，确认真实 `清空 -> A 直接 .doc` 曾返回 `delete-all 15/15` 与 `createdCount=15`，但最终仍因打印态差异和导出/编译阻塞未闭环。

## Constraints

- 只能修改本任务的 `request-analysis.md` 与 `prd.md`。
- 后续实现必须先写 BDD，再 RED，再 GREEN，再回归验证；证据应按任务约定记录到 `execution-log.md`，但本 planner 不修改该文件。
- 源 Word 优先：所有视觉差异判断以 `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 为准。
- 真实前端路径优先：必须从 `http://localhost:8081` 的真实页面进入 `报表管理 -> 报表设计器 -> 六路识别`，先点击 `清空电子批记录报表`，再点击 `A 直接 .doc`。
- API 只能用于最终校验或辅助取证，不能替代真实前端点击。
- 不得新增 fallback、mock 成功、静默跳过、兼容 shim、默认成功值或异常吞噬。
- 不得按报表标题、工序名、表编号、固定模板内容词写生效条件；可接受的修复方向必须是共享规则层，例如 DOC 解析、页型/行型识别、版式求解、Jimu JSON 构建、样式规则、打印/导出契约。
- 测试不得修改芋道源码租户数据，只能使用独立测试租户和真实数据。
- 中文文档读写必须显式 UTF-8。

## Unknowns

- 当前 `http://localhost:8081` 是否已经指向本轮 sibling frontend worktree，后端运行态是否已经指向本轮 backend worktree 的最新构建。
- 测试租户当前是否仍能看到并进入 `报表管理 -> 报表设计器 -> 六路识别`；历史记录曾出现授权路由缺失导致的 `404` 风险。
- 本轮真实清空后 `A 直接 .doc` 是否仍生成 `15` 张 Route A 报表，以及最新 reportId、Jimu JSON、打印态 PDF 图像与源 Word 对比结果。
- 当前 `/jmreport/exportPdfStream` 的 `Font.getSize()` NPE 是否仍存在；若存在，是否仍需使用 viewer 的 `导出 -> PDF图像` 作为打印态主证据。
- 当前整包 `yudao-server` 编译是否仍被无关 DCC 编译错误阻塞；若阻塞，后续验证需显式记录受控替换或运行态限制，不能静默掩盖。
- 后续哪些差异属于共享规则可修复，哪些必须标记为剩余差异或产品/技术 blocker，需等本轮 fresh baseline 产生后判断。

## Risks

- 如果未先清空旧报表，后续对比可能混入旧 Jimu 报表，形成伪阳性。
- 如果绕过真实前端直接调 `recognize-fixed`，会违反 E2E 政策，也无法验证真实用户入口、权限、按钮、提示与 iframe 预览路径。
- 如果继续依赖连续长页截图，可能把分页语义和打印盒模型揉平；历史证据显示分页 PDF 图像更适合作为生成态页级对比口径。
- 如果只跑单元测试而不重新真实生成和源 Word 对比，会把规则测试通过误判成视觉保真完成。
- 如果后续实现按具体标题、工序名或表编号补丁化，会破坏通用规则目标，并且容易让其他 Route A 表格或其他路线回归。
- 当前前端部分 handler 存在空 `catch` 形态；后续验证不能把被吞掉的交互失败视为成功，必须从 Playwright、网络响应或页面状态捕获真实结果。
- 现有测试中存在 `Assumptions.assumeTrue(Files.exists(FIXED_SAMPLE))` 形式；本任务的源 Word 已是硬前置，缺失时应作为 blocker，而不是跳过后标绿。

## Validation Surface

- 源文档：`D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc`。
- 真实前端入口：`http://localhost:8081`。
- 真实用户路径：`报表管理 -> 报表设计器 -> 六路识别 -> 清空电子批记录报表 -> A 直接 .doc -> 打开生成报表`。
- 后端接口辅助校验：`delete-all`、`recognize-fixed?routeKey=A`、`page?routeKey=A`、`designer-path`、Jimu `show/view` 与 viewer 导出请求。
- 后端规则层：`MesProBatchRecordDocParser`、`MesProBatchRecordRouteARecognizer`、`MesProBatchRecordReportLayoutCalibrator`、`MesProBatchRecordReportJsonBuilder`、`MesProBatchRecordReportStyleEnhancer`、`MesProBatchRecordJimuReportGatewayImpl`。
- 定向测试面：`MesProBatchRecordDocParserTest`、`MesProBatchRecordRouteARecognizerTest`、`MesProBatchRecordReportLayoutCalibratorTest`、`MesProBatchRecordReportJsonBuilderTest`、`MesProBatchRecordReportShapeRulesTest`、`MesProBatchRecordReportServiceImplDbTest`、`MesProBatchRecordJimuReportGatewayImplTest`。
- 视觉对比维度：页头、页脚、分页节奏、表头层级、明细块结构、列宽比例、行高与块高、跨行/跨列合并、空白列/空白格/斜线空格、汇总区、清场区、打印页顶部/底部留白。

## Blocking Prerequisites

- 若源 Word 不存在或无法读取，阻塞真实生成和对比。
- 若测试租户无法进入 `报表管理 -> 报表设计器 -> 六路识别`，阻塞真实前端路径，不能用直接接口代替。
- 若本轮前后端运行态不能确认来自当前 worktree 分支，阻塞 fresh baseline 建立。
- 若清空接口不能真实删除电子批记录目录下旧报表，阻塞重新生成与对比。
- 若 `A 直接 .doc` 不能基于当前源 Word 生成最新 Route A 报表，阻塞后续视觉差异拆解。
- 若无法取得 Jimu 生成态 JSON、viewer/PDF 图像或等价可复核证据，阻塞视觉保真验收。
- 若后续实现子任务不能先产生 RED 失败测试，阻塞生产代码修改。
