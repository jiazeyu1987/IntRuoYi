# Product Requirements Document

## Goal

提升电子批记录 Route A Jimu 报表相对源 Word `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 的视觉保真度，并建立本轮可复验的完成证据。完成必须基于真实前端先清除、再 `A 直接 .doc` 重新生成的最新 Jimu 报表，以及源 Word 优先的十项维度对比。

本轮不得把上一轮 Round 5 结论、旧 Jimu 数据、截图印象或缺失的 Automation memory 当作完成证据。没有真实清除、真实生成和最新源优先对比前，系统不得声明本轮任务完成。

## Scope

- 通过真实前端进入 Jimu 报表页面，点击 `清除电子批记录报表` 对应的真实按钮并确认清除测试租户下电子批记录 Jimu 报表；当前前端实际文案为 `清空电子批记录报表`。
- 继续通过真实前端点击 `A 直接 doc` 对应的真实按钮，调用固定 Route A DOC 解析链路重新生成 15 份 Jimu 报表；当前前端实际文案为 `A 直接 .doc`。
- 以源 Word 为权威输入，提取并对比最新 Jimu 报表的结构与视觉指标。
- 对比必须覆盖页头、页脚、分页节奏、表头层级、明细块结构、列宽比例、行高与块高、跨行/跨列合并、空白列/空白格/斜线空格、汇总区和清场区十项维度。
- 对发现且可由系统规则解释的差异，后续实现只能在共享规则层修复，例如 DOC 解析、页型识别、行类型识别、版式求解、Jimu JSON 构建、视觉渲染或样式规则。
- 所有生产行为变化必须按 BDD + 严格 TDD 执行，并由主 agent review 后决定是否保留和合入。
- 本 planner 子任务只交付 `request-analysis.md` 与本 `prd.md`，不修改开发计划、测试计划、执行日志、测试报告或生产代码。

## Non-Goals

- 不修改源 Word 模板文件。
- 不用旧的 Round 5 生成数据替代本轮生成数据。
- 不以 Automation memory 作为结论来源；当前 memory 文件缺失只说明历史上下文不可读，不允许据此伪造或跳过验证。
- 不按报表标题、工序名、表编号、源表序号、记录编号或版本号新增硬编码。
- 不通过 mock、fallback、默认成功值、静默跳过或 API-only 路径假装真实前端验证通过。
- 不扩大到六路识别全部路线的视觉优化；其他路线只作为受影响回归面。
- 不做前端页面重设计，除非真实清除/生成路径本身无法完成任务。
- 不修改正式环境或芋道源码租户数据。

## User or System Scenarios

- BDD: 真实前端清除后重新生成 -> Given 测试租户可登录且电子批记录报表页可访问 / When 用户通过真实前端点击 `清除电子批记录报表` 对应按钮并确认后再点击 `A 直接 doc` 对应按钮 / Then 系统生成最新 15 份 Route A Jimu 报表，且结果不能来自旧数据或接口绕行。
- BDD: 源文档优先对比 -> Given 源 Word 和最新生成的 15 份 Jimu 报表 / When 系统提取并比较十项视觉维度 / Then 差异以源 Word 为准记录，截图或人工观察只作为补充。
- BDD: 通用规则修复 -> Given 某个差异可归因于共享解析、布局或渲染规则 / When 实现 agent 修改生产代码 / Then 必须先写失败测试，再做最小实现，并证明该规则不依赖具体报表标题、工序名或表编号。
- BDD: 缺少前置条件时失败 -> Given 源 Word、测试租户、服务依赖、Jimu 数据或 Playwright 路径任一不可用 / When 执行生成或对比 / Then 任务记录 blocker 和影响，不返回 mock 成功或跳过验证。
- BDD: 主 agent 审核合入 -> Given 子 agent 完成某项修复并提交测试证据 / When 主 agent review 通用性、风险、测试、真实生成和源优先对比结果 / Then 只有通过 review 的改动可以保留并进入合入流程。

## Functional Requirements

- FR-01：系统必须支持通过真实前端按钮清除测试租户电子批记录 Jimu 报表，并记录清除响应、时间和影响数量。
- FR-02：系统必须支持通过真实前端 `A 直接 .doc` 按钮重新生成 Route A 报表，生成结果必须为 15 份。
- FR-03：重新生成结果必须能证明是本轮最新数据，包括生成时间、routeKey、sourceTableIndex、reportId、reportCode、reportName 和 sourceFileName。
- FR-04：源 Word 提取结果必须作为权威对比对象；若源 Word 缺失、读取失败或解析失败，任务必须阻塞。
- FR-05：对比报告必须逐表覆盖十项维度，并清楚标记 PASS、差异、阻塞或经主 agent 批准的剩余风险。
- FR-06：任何视觉差异修复必须落在通用规则层，不能通过单报表、单工序、单表编号或单源序号分支达成。
- FR-07：任何生产代码变化必须包含对应测试变化，且执行日志需记录 `BDD`、`RED`、`GREEN` 和必要回归命令。
- FR-08：若前端入口、按钮、请求或确认流程被修改，必须补充前端测试或 Playwright 验证，并确保真实用户路径仍可完成清除和生成。
- FR-09：后端验证必须覆盖受影响的 DOC 解析、行类型/标题规则、版式校准、Jimu JSON 构建、服务或控制器测试。
- FR-10：完成前必须进行新增代码硬编码扫描和人工 review，确保没有新增报表标题、工序名、表编号、记录编号或版本号驱动的生产分支。
- FR-11：主 agent 必须审查子 agent 输出并只保留通过通用性、测试、风险和真实验证门禁的修改。
- FR-12：若发现无法由通用规则安全修复的差异，必须记录为 blocker 或经主 agent 明确批准的非本轮范围，不能静默忽略。

## Non-Functional Requirements

- 源文档优先：源 Word 是视觉保真判断的权威，Jimu 当前渲染、旧报表或截图不得覆盖源文档结论。
- 可复验：所有关键证据必须落盘到任务文档或任务 evidence，由命令、时间、对象 ID 和结果支撑。
- Fail fast：缺少依赖、数据、服务、源文件、登录能力或测试能力时立即阻塞，不允许 fallback。
- 可维护：修复应提升共享规则表达能力，避免局部补丁和一次性绕过。
- 租户安全：开发、清除和生成只使用测试租户；不得修改正式环境或芋道源码租户数据。
- 最小范围：只改为满足本轮视觉保真目标所需的代码、测试和文档，不做无关重构。
- 回归安全：不得破坏其他电子批记录报表链路、Jimu 预览/设计器路径、已有绑定关系或报表元数据查询。
- 编码安全：中文文档和代码按 UTF-8 读写，避免 Windows 默认编码造成乱码。

## Dependencies and Constraints

- 源文件依赖：`D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc`。
- 后端工作区：`D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\ruoyi-vue-pro`。
- 前端工作区：`D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-automation-2-ebr-visual-fidelity-round6\yudao-ui-admin-vue3`。
- 真实前端入口按项目基线优先使用 `http://localhost:8081`；若任务 worktree 使用其他端口，必须记录实际端口、代理目标和健康检查证据。
- 登录、服务器和环境访问必须按 `D:\ProjectPackage\Int\IntRuoyi\docs\login-access.md` 与 `D:\ProjectPackage\Int\IntRuoyi\docs\server-access.md` 执行。
- 前端清除按钮和 Route A 按钮位于 `src/views/report/jmreport/index.vue`。
- 前端 API 位于 `src/api/mes/pro/batchrecordreport/index.ts`。
- 后端入口位于 `MesProBatchRecordReportController` 和 `MesProBatchRecordReportServiceImpl`。
- 主要布局实现位于 `MesProBatchRecordDocParser`、`MesProBatchRecordReportLayoutCalibrator`、`MesProBatchRecordReportShapeRules`、`MesProBatchRecordReportJsonBuilder` 和 `MesProBatchRecordJimuReportGatewayImpl`。
- 主要测试面包括 `MesProBatchRecordDocParserTest`、`MesProBatchRecordReportLayoutCalibratorTest`、`MesProBatchRecordReportShapeRulesTest`、`MesProBatchRecordReportJsonBuilderTest`、`MesProBatchRecordReportServiceImplDbTest`、`MesProBatchRecordReportControllerTest`。
- 当前 Automation memory 文件缺失；不得基于未读取的 memory 推断事实。
- 本 planner 子任务禁止修改除 `request-analysis.md` 和 `prd.md` 之外的任何文件。

## Acceptance Criteria

- AC-01：真实前端清除完成。执行日志必须证明 Playwright 登录测试租户，进入电子批记录报表真实页面，点击 `清除电子批记录报表` 对应的真实按钮并确认，记录实际可见文案，`DELETE /mes/pro/batch-record-report/delete-all` 成功返回，且记录清除时间和删除数量。
- AC-02：真实前端 Route A 生成完成。在 AC-01 之后，执行日志必须证明同一真实前端路径点击 `A 直接 doc` 对应的真实按钮，记录实际可见文案，`POST /mes/pro/batch-record-report/recognize-fixed?routeKey=A` 成功返回，`importedCount=15`，页面或最终查询显示 15 份 Route A 报表。
- AC-03：最新对象可追溯。最新 15 份报表必须记录 routeKey、sourceTableIndex、reportId、reportCode、reportName、sourceFileName、lastImportTime 或等价生成时间，并证明这些对象晚于本轮清除动作。
- AC-04：源 Word 可解析。源 Word `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 必须存在并成功提取源结构；源文件缺失、解析失败或源相关测试被 skip 时不得计为通过。
- AC-05：十项维度全部对比。源 Word vs 最新 Jimu 对比必须逐表覆盖页头、页脚、分页节奏、表头层级、明细块结构、列宽比例、行高与块高、跨行/跨列合并、空白列/空白格/斜线空格、汇总区和清场区。
- AC-06：视觉保真差异闭环。对比发现的每个差异必须有处理结果：已通过通用规则修复并验证、明确阻塞及影响、或经主 agent 批准列为非本轮范围；未处理的源优先差异存在时不得声明完成。
- AC-07：结构指标不得回退。最新 15 份 Jimu 报表的行数、列数、源列宽向量、总宽、源显式行高、总高度、merge 数量和 merge 范围不得相对源 Word 出现未解释差异。
- AC-08：汇总、清场、页头页脚不得缺失。最新 15 份 Jimu 报表必须保留源 Word 的文档页头、固定页脚、生效日期、生产批量汇总区和生产后清场区，顺序、数量和关键合并关系与源 Word 一致。
- AC-09：BDD + 严格 TDD 证据完整。每项生产行为变更必须在 `execution-log.md` 中有对应 `BDD`、失败的 `RED`、通过的 `GREEN` 和回归验证命令；没有测试先行证据的生产改动不得合入。
- AC-10：通用规则门禁通过。新增或修改的生产代码不得包含按报表标题、工序名、表编号、源表序号、记录编号或版本号驱动的专用分支；必须有扫描结果和主 agent review 结论。
- AC-11：无 fallback 或 mock 成功。任何缺少服务、依赖、登录、源文件、数据库、Jimu 数据或浏览器能力的情况必须记录为 blocker；不得用 mock 数据、旧数据、默认成功响应、接口绕行或静默跳过替代真实验证。
- AC-12：后端回归通过。至少 `mvn --% -pl yudao-module-mes -Dtest=MesProBatchRecordReportJsonBuilderTest test` 必须通过；若修改影响 parser、layout、shape rules、service 或 controller，对应测试也必须通过。
- AC-13：后端打包通过。完成真实前端验证前，`mvn --% -pl yudao-server -am -DskipTests package` 必须通过，并记录实际运行后端健康检查。
- AC-14：前端回归按影响执行。若前端代码被修改，必须运行项目约定的前端测试、类型检查或构建命令，并通过 Playwright 确认清除和 `A 直接 doc` 路径仍可用。
- AC-15：主 agent review 放行。子 agent 修改只有在主 agent 审查通用性、测试证据、真实生成证据、源优先对比结果和改动范围后，才能视为可保留。
- AC-16：提交范围干净。最终提交只能包含本轮任务直接产生并通过验证的改动，不得包含无关用户改动、临时 evidence、旧任务残留或未批准文件。
