# Request Analysis

## User Goal

本轮目标是继续优化电子批记录 Route A Jimu 报表相对源 Word `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 的视觉保真度。完成口径必须以源文档优先，而不是以上一轮指标、旧 Jimu 数据、截图印象或 Automation memory 作为替代证据。

本轮必须通过真实前端先点击 `清除电子批记录报表`，再点击 `A 直接 .doc` 重新生成最新 Jimu 报表。未完成这两个真实前端动作并取得最新生成结果前，任何代码、测试或文档都不能声明本轮视觉保真优化完成。

允许优化的方向只能是通用规则层，例如 DOC 解析、页型识别、行类型识别、版式求解、Jimu JSON 构建、视觉渲染或样式规则。不得按报表标题、工序名、表编号、源表序号、记录编号或版本号硬编码。

## Current System

- 后端 workspace：`D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro`。
- 前端 workspace：`D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\yudao-ui-admin-vue3`。
- 当前分支：前后端均为 `codex/20260527-automation-2-ebr-visual-fidelity-round6`。
- 后端仓库状态：当前任务目录 `doc/tasks/20260527-automation-2-ebr-visual-fidelity-round6/` 为未跟踪新增内容；规划 agent 只允许写本文件和 `prd.md`。
- 前端仓库状态：当前检查时无未提交改动。
- 当前任务 `task.md` 状态：`planning`，M2 等待 planner/decomposer 子 agent 产出规划文档，后续 M3-M7 仍需真实清除、生成、对比、实现、review 和回归。
- 上一轮 `20260526-automation-2-ebr-visual-fidelity-round5/task.md` 状态：`completed`。
- 上一轮 `execution-log.md` 记录：Round 5 真实前端清除并生成 15 份 Route A Jimu 报表，随后完成源列宽、源页头、源网格分页、显式源行高和勾选框规则修复；`MesProBatchRecordReportJsonBuilderTest` 61 项回归通过，`yudao-server` 打包通过，源 Word 与最新 Jimu 指标级对比 rows/cols/width/height/merges 等为一致。
- 上一轮结论只能作为背景基线，不能替代本轮清除、生成和对比。Round 6 必须重新生成最新 Jimu 数据并重新比较。
- 源 Word 文件检查结果：`D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 存在。
- Automation memory 检查结果：当前 shell 未解析到 `$CODEX_HOME`，`C:\Users\BJB110\.codex\automations\automation-2\memory.md` 不存在，项目 `.codex\automations\automation-2\memory.md` 也不存在。影响是无法读取 Automation 持久 memory 中可能存在的上下文、历史偏好或未落盘观察；但这不是伪造结论、复用旧结论或跳过真实验证的理由。本轮权威输入只能来自用户目标、当前任务文档、上一轮已落盘任务证据、源 Word、真实前端重新生成结果和本轮测试证据。

已定位的主要实现与验证面：

- 前端真实入口在 `yudao-ui-admin-vue3/src/views/report/jmreport/index.vue`：`六路识别` 页签包含 `清空电子批记录报表` 按钮和 `A 直接 .doc` 按钮。用户目标和任务文档中的 `清除电子批记录报表` 指同一 `/delete-all` 清除动作；E2E 应记录实际可见按钮文案与对应请求。
- 前端 API 在 `yudao-ui-admin-vue3/src/api/mes/pro/batchrecordreport/index.ts`：清除走 `DELETE /mes/pro/batch-record-report/delete-all`，固定路线生成走 `POST /mes/pro/batch-record-report/recognize-fixed?routeKey=A`。
- 后端控制器在 `MesProBatchRecordReportController`：暴露 `/delete-all` 和 `/recognize-fixed`。
- 后端服务在 `MesProBatchRecordReportServiceImpl`：`recognizeFixedRoute` 读取固定样本路径，要求固定路线生成 15 份报表；`deleteAllGeneratedReports` 删除 Jimu 电子批记录目录下报表。
- 源 DOC 解析在 `MesProBatchRecordDocParser`。
- 版式校准在 `MesProBatchRecordReportLayoutCalibrator`。
- Jimu JSON 构建在 `MesProBatchRecordReportJsonBuilder`，涉及列宽、行高、分页、合并、页头页脚、可见文本和样式等关键逻辑。
- 已有后端测试集中在 `MesProBatchRecordDocParserTest`、`MesProBatchRecordReportLayoutCalibratorTest`、`MesProBatchRecordReportShapeRulesTest`、`MesProBatchRecordReportJsonBuilderTest`、`MesProBatchRecordReportServiceImplDbTest` 和控制器测试。

## Constraints

- 规划 agent 本轮只允许修改：
  - `doc/tasks/20260527-automation-2-ebr-visual-fidelity-round6/request-analysis.md`
  - `doc/tasks/20260527-automation-2-ebr-visual-fidelity-round6/prd.md`
- 禁止修改 `task-state.json`、`dev-plan.md`、`test-plan.md`、production code、`execution-log.md`、`test-report.md` 或任何其他文件。
- 本轮实现必须采用 BDD + 严格 TDD：先写 Given/When/Then 场景，再写会失败的测试，随后最小实现，最后回归验证。
- 真实 E2E 必须使用 Playwright 操作真实前端用户路径；API 只能作为最终校验辅助，不能代替必需的前端点击路径。
- 不得引入 fallback、mock 成功、静默跳过、旧数据复用或默认成功值。
- 缺少源 Word、测试租户、前端入口、后端服务、MySQL/Redis/Jimu 依赖、浏览器自动化能力或必要测试数据时必须 fail fast 并记录 blocker 和影响。
- 不得修改正式环境或芋道源码租户数据；开发调试和修复只能使用测试租户，最终验证按项目登录文档执行。
- 若涉及前端页面、组件、表格、筛选区或操作区修改，必须遵循 `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`；本轮除非真实前端入口无法完成目标，否则不应扩大到前端视觉重构。
- 主 agent 负责 review、决定保留哪些子 agent 修改、执行合入与提交；planner 只输出规划文档。

## Unknowns

- Round 6 真实清除并重新生成后的最新 Jimu 报表是否仍与源 Word 指标级一致，尚未验证。
- Round 5 后 `int_main` 或相关工作区是否引入了影响电子批记录报表的其他变更，需由后续实现 agent 在 RED/GREEN 前重新确认。
- 本轮是否会发现指标级一致之外的视觉差异，例如字体度量、浏览器打印分页、Jimu 渲染边界、控件内边距或打印介质差异，需以最新生成对象和源 Word 对比确认。
- 当前任务实际运行端口、后端健康状态、数据库和 Redis 容器状态尚未由本 planner 启动验证；后续真实验证必须记录实际端口和服务健康结果。
- 若现有测试使用源文件缺失时跳过的机制，后续实现不能把 skip 当作 PASS；源文件缺失必须作为 blocker。
- 现有 `MesProBatchRecordReportLayoutCalibrator` 中仍可见与具体文档内容或工序相关的校准常量，后续若触及该区域必须由主 agent 审查是否违反本轮“新增或继续扩大硬编码”的门禁。

## Risks

- 若未先清除再生成，可能对比到旧 Jimu 报表，从而得到假阳性结论。
- 若只复用 Round 5 的 `PASS` 或已清理的临时 evidence，而不重新生成，本轮完成结论无效。
- Automation memory 缺失会降低对历史非落盘上下文的可见性；风险控制方式是只引用可检查的任务文档、代码、源 Word、实时生成数据和测试输出。
- 真实前端路径可能因登录表单、租户选择、端口、后端代理或确认弹窗变化而失败；失败必须暴露为 blocker 或测试失败，不能改走接口伪造成功。
- 清除操作如果误用正式租户或错误环境，会删除不该删除的 Jimu 报表；必须按登录文档使用测试租户并记录租户与环境。
- Jimu JSON 结构与 Word 源结构可能存在无法一一表达的渲染差异；这种差异需要明确记录为剩余风险或 blocker，不能静默忽略。
- 为追求单个表格视觉一致而加入报表标题、工序名、表编号或源表序号分支，会破坏通用规则目标并应被 review 拒绝。
- 只跑单点测试可能遗漏 DOC 解析、版式校准、JSON 构建、Jimu 持久化和真实前端之间的集成回归。

## Validation Surface

本轮源 Word 优先对比必须覆盖以下十项维度，并在最新生成的 15 份 Route A Jimu 报表上记录结果：

1. 页头：文档标题、记录编号、版本、固定页头范围、首屏页头节奏。
2. 页脚：生效日期、固定页脚范围、页脚位置与重复策略。
3. 分页节奏：源网格续页、重复页头、分页空白、打印页高节奏。
4. 表头层级：文档级表头、工序标题、二级/三级列头、勾选状态。
5. 明细块结构：生产前检查、生产操作、自检、重复设备矩阵、明细数据区等块的顺序和完整性。
6. 列宽比例：源列宽向量、总宽、`area.width`、`dataRectWidth`、每列 `cols[i].width`。
7. 行高与块高：源显式行高、估算行高、段落/多行文本高度、块总高度。
8. 跨行/跨列合并：源 merge 范围、Jimu merge 数量与坐标、跨页合并处理。
9. 空白列/空白格/斜线空格：视觉空白、可填写空格、尾部 padding 列、`/` 占位、控件密度。
10. 汇总区和清场区：生产批量汇总、生产后清场记录、相对顺序、行列合并、页脚前位置。

验证层级应包括：

- 单元/组件测试：DOC 解析、共享标题/行类型规则、版式校准、Jimu JSON 构建、Jimu gateway 或服务层行为。
- 静态审查：扫描新增生产代码中是否出现报表标题、工序名、表编号、源表序号、记录编号或版本号驱动的专用分支。
- 后端回归：至少覆盖 `MesProBatchRecordReportJsonBuilderTest`，并按影响范围补充 parser、layout calibrator、shape rules、service/controller 测试。
- 打包验证：后端 `yudao-server` 打包通过后才可进行真实前端生成验证。
- 真实前端验证：Playwright 操作登录、进入 Jimu 报表页、点击清除、确认、点击 `A 直接 .doc`，再通过页面和 API/数据库导出确认最新 15 份报表。
- 源优先对比：从源 Word 提取结构指标，与最新 Jimu JSON 逐表对比十项维度；截图或人工视觉检查只能作为补充，不得替代源结构对比。

## Blocking Prerequisites

- 源 Word `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 必须存在且可被解析；若缺失或解析失败，本轮不能继续生成视觉保真结论。
- 必须有可用测试租户账号、正确登录入口和前端路由；若无法通过真实前端点击清除和生成，不能声明完成。
- 后端服务、前端服务、MySQL、Redis、Jimu 报表依赖必须健康；任一缺失都应记录 blocker 和影响。
- 必须能安全清除测试租户下电子批记录 Jimu 报表；若清除会影响正式数据或非测试租户，必须停止。
- 必须能导出或读取最新 Jimu JSON 与元数据，包括生成时间、reportId、reportCode、sourceTableIndex、routeKey 和 sourceFileName；否则不能完成源优先对比。
- 必须有可运行的后端测试与打包命令；若依赖缺失导致测试跳过或无法运行，不能计为 GREEN。
- 必须由主 agent 完成通用性 review 和合入决策；子 agent 或 planner 不能单独宣布生产修改可合入。
