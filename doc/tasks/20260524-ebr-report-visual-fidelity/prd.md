# PRD: 电子批记录报表视觉保真优化

## Artifact Contract

- Task id: `20260524-ebr-report-visual-fidelity`.
- PRD write scope is limited to `doc/tasks/20260524-ebr-report-visual-fidelity/prd.md`.
- Acceptance criteria use stable IDs `AC-01` and upward.
- This PRD defines observable behavior and verification gates only; it does not authorize code changes in this planner turn.
- Every future implementation slice must map to at least one acceptance ID and produce BDD, RED, GREEN, and regression evidence without fallback or mock success.

## Purpose And Scope

Define the requirements for improving the visual fidelity of electronic batch record Jimu reports regenerated from the fixed Route A Word source. The required user-visible workflow is:

`报表管理 -> 报表设计器 -> 六路识别 -> 清空电子批记录报表 -> A 直接 .doc -> 打开/导出最新生成报表 -> 对比源 Word`

The source of truth for visual comparison is `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc`. The first version of this task focuses on establishing a fresh real-generation baseline and then accepting only shared-rule improvements that can be tested and reviewed.

## Evidence Reviewed

- Current task files: `task.md` and `execution-log.md` under `doc/tasks/20260524-ebr-report-visual-fidelity/`.
- Backend endpoints in `MesProBatchRecordReportController`: import, fixed-route recognition, page query, designer path, edit path, single delete, delete-all.
- Backend Route A flow: `MesProBatchRecordReportServiceImpl.recognizeFixedRoute("A")` -> fixed Word bytes -> `MesProBatchRecordRouteARecognizer` -> `MesProBatchRecordDocParser` -> generated Jimu report save/update.
- Backend source document constant: `MesProBatchRecordReportConstants.FIXED_SAMPLE_PATH`.
- Frontend real entry: sibling worktree `src/views/report/jmreport/index.vue`, with `六路识别`, `清空电子批记录报表`, and `A 直接 .doc`.
- Frontend API wrapper: sibling worktree `src/api/mes/pro/batchrecordreport/index.ts`.
- Existing tests across DOC parsing, route recognition, layout calibration, JSON building, style enhancement, service DB behavior, and Jimu gateway behavior.
- Historical visual-fidelity task evidence showing prior accepted shared pagination/layout work and remaining print-state differences.

## Product Summary

质量人员、工艺/生产人员或管理员需要通过真实管理后台清空旧电子批记录报表，并用固定 Route A Word 源重新生成 Jimu 报表。系统必须让最新生成结果可追溯、可打开、可导出或截图取证，并能与源 Word 的真实页面结构进行对比。后续视觉修复必须在共享规则层收敛，不允许用某个标题、工序或表编号的特判来制造局部通过。

## Target Users

- 质量或工艺管理员：发起清空、Route A 重新生成、打开报表并判断是否接近源 Word。
- 开发主 agent：基于真实差异拆分共享规则修复，review 子 agent 输出。
- 独立 tester/reviewer：使用真实前端路径、真实测试租户与源 Word 对比证据验证验收项。

## First Version Scope

- 通过真实前端路径清空电子批记录目录下已有 Jimu 报表。
- 通过真实前端点击 `A 直接 .doc`，基于固定源 Word 重新生成最新 Route A Jimu 报表。
- 对最新生成结果建立 fresh baseline，记录清空结果、生成结果、reportId、Jimu JSON 或 viewer/PDF 图像证据。
- 以源 Word 为优先对比对象，形成覆盖页级和表格结构的差异清单。
- 将可修复差异分配到共享规则层：DOC 解析、页型/行型识别、版式求解、Jimu JSON 构建、样式增强、打印/导出契约。
- 后续每个实现 slice 必须先补 BDD 和 RED 测试，再最小实现，再 GREEN 和回归。
- 主 agent review 每个结果，只接受通用、风险可控、测试完整、未改变真实验证口径的修改。

## Non-Goals

- 不在本 planner 阶段修改产品代码、测试代码、脚本、配置、运行数据或其他任务文件。
- 不用接口直接调用代替真实前端点击清空和生成。
- 不用 mock 数据、历史截图、旧 Jimu 输出或连续长页截图替代本轮 fresh baseline。
- 不新增测试专用前端控件，不隐藏真实错误，不改变用户可见路径来让测试通过。
- 不按报表标题、工序名、表编号、固定内容词写特判逻辑。
- 不把 `/jmreport/exportPdfStream` 的失败静默降级为成功；若选择其他真实 viewer 导出口径，必须记录触发条件和证据来源。

## Functional Requirements

- FR-01: 用户必须能通过真实前端测试租户进入 `报表管理 -> 报表设计器 -> 六路识别`。
- FR-02: 用户必须先点击 `清空电子批记录报表`，并看到清空接口的真实结果；清空失败时不得继续标记 fresh baseline 成功。
- FR-03: 用户必须再点击 `A 直接 .doc`，由后端固定 Route A 识别链路读取 `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 并生成最新 Jimu 报表。
- FR-04: 对当前固定源 Word，本轮生成结果必须记录 `importedCount`、`createdCount`、`updatedCount`、Route A 报表列表、reportId、reportCode、sourceFileName 和 lastImportTime。
- FR-05: 本轮对比对象必须绑定到 AC-03 生成的最新报表，不得使用旧 reportId、历史截图或旧导出文件作为最终基线。
- FR-06: 差异分析必须覆盖页头、页脚、分页节奏、表头层级、明细块结构、列宽比例、行高与块高、跨行/跨列、空白列/空白格/斜线空格、汇总区和清场区。
- FR-07: 每个可修复差异必须映射到共享规则层，并说明为什么该规则不依赖具体标题、工序名或表编号。
- FR-08: 每个实现 slice 必须先存在 BDD 场景和 RED 失败测试；缺少 RED 时不得修改生产代码。
- FR-09: 每个被接受的实现 slice 必须提供 GREEN 与受影响回归证据，并在合并后重新执行真实清空、Route A 生成和源 Word 对比。
- FR-10: 若真实前端、测试租户、源 Word、运行态、Jimu viewer、导出证据或测试依赖缺失，系统必须显式阻塞，不能 fallback、mock 或静默跳过。

## Business Rules

- BR-01: 源 Word 优先级高于历史截图、旧生成结果、人工猜测和测试便利口径。
- BR-02: `清空 -> A 直接 .doc` 是本任务 fresh baseline 的必经顺序。
- BR-03: API 校验只能辅助确认真实前端操作后的状态，不能替代真实前端操作。
- BR-04: 缺失源 Word、缺失前端入口、权限路由缺失、清空失败、生成失败、导出失败或测试无法产生 RED 都必须 fail fast。
- BR-05: 视觉修复必须优先沉淀为共享结构规则；不得扩大既有硬编码或新增标题/工序/表编号特判。
- BR-06: 测试必须使用真实数据和独立测试租户，不得修改芋道源码租户数据。
- BR-07: 任何生成结果必须可追溯到源文件名、路线 key、sourceTableIndex、reportId 和生成时间。

## States And Transitions

- `Ready To Verify`: 任务文档存在，源 Word 可读，前后端运行态待确认。
- `Frontend Entry Verified`: 测试租户可从真实前端进入 `六路识别`。
- `Reports Cleared`: 用户点击清空后，旧电子批记录 Jimu 报表被真实删除或删除结果被明确记录。
- `Route A Generated`: 用户点击 `A 直接 .doc` 后，后端基于固定源 Word 生成最新 Route A 报表。
- `Baseline Captured`: 最新 reportId、Jimu JSON、viewer/PDF 图像或等价证据已保存并绑定本轮对比。
- `Differences Classified`: 差异已按共享规则层分类，并标出可修复项、阻塞项和剩余项。
- `Implementation Slice Accepted`: 某个修复 slice 已通过 BDD/RED/GREEN/回归和主 agent review。
- `Regenerated And Compared`: 接受修改后再次真实清空、重新生成并对比源 Word。
- `Blocked`: 任一关键前置条件缺失或验证失败，任务停止并记录影响。

## Edge Cases

- 测试租户缺少 `report/jmreport` 授权路由或页面返回 `404`。
- 前端按钮点击后请求失败，但 UI handler 未暴露错误；验证必须从网络响应、页面状态或日志确认真实失败。
- `delete-all` 删除数量与页面列表/Jimu 目录状态不一致。
- `recognize-fixed?routeKey=A` 返回成功但未生成最新 Route A 列表，或沿用旧报表。
- 源 Word 解析结果不是当前固定样本预期数量，必须失败并报告源文档或解析差异。
- viewer 连续长页截图无法表达分页，需优先使用真实分页导出或等价页级证据。
- `/jmreport/exportPdfStream` 仍发生 NPE；该失败必须记录，不能被当作视觉验证通过。
- 后端整包编译被无关模块阻塞；若使用受控替换验证，必须记录原因、范围与风险。

## Acceptance Criteria

- AC-01: Given 测试租户登录真实前端 `http://localhost:8081`, When 用户进入 `报表管理 -> 报表设计器 -> 六路识别`, Then 页面必须显示真实 `六路识别` 入口和 `A 直接 .doc`、`清空电子批记录报表` 按钮；若返回 `404` 或缺少授权路由，则任务阻塞。
- AC-02: Given 已进入 `六路识别`, When 用户点击 `清空电子批记录报表` 并确认, Then 必须记录真实清空响应中的删除数量，并通过页面列表或后端 page 查询确认旧 Route A 报表不会被继续当作本轮基线。
- AC-03: Given AC-02 已完成, When 用户点击 `A 直接 .doc`, Then 系统必须基于 `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 生成最新 Route A Jimu 报表，并记录 `importedCount`、`createdCount`、`updatedCount` 与生成报表清单。
- AC-04: Given AC-03 生成成功, When 查询 Route A 报表列表, Then 每条记录必须包含可追溯的 `reportId`、`reportCode`、`reportName`、`sourceFileName`、`sourceTableIndex`、`lastImportTime`，且本轮对比只能引用这些最新记录。
- AC-05: Given 最新 Route A 报表已生成, When 建立视觉 baseline, Then 必须取得 Jimu JSON、viewer 截图、分页 PDF 图像或等价可复核证据，并将证据与 reportId 一一对应。
- AC-06: Given AC-05 baseline 可用, When 执行源 Word 对比, Then 差异清单必须覆盖页头、页脚、分页节奏、表头层级、明细块结构、列宽比例、行高与块高、跨行/跨列、空白格、汇总区和清场区。
- AC-07: Given 任一差异准备进入实现, When 子 agent 提交方案, Then 方案必须声明共享规则目标和影响文件，且不得以报表标题、工序名或表编号作为生效条件。
- AC-08: Given 子 agent 准备修改生产代码, When 执行 TDD, Then 必须先记录对应 BDD 场景并运行一个失败的 RED 测试；没有 RED 证据不得进入实现。
- AC-09: Given 某个实现 slice 已完成, When 主 agent review, Then 必须看到 GREEN 命令、受影响回归命令、代码范围说明和无硬编码结论，否则该 slice 不得接受。
- AC-10: Given 一个或多个 slice 已被接受, When 合并后验证, Then 必须再次通过真实前端执行 `清空电子批记录报表 -> A 直接 .doc`，并重新执行源 Word 优先对比。
- AC-11: Given 任一关键前置条件缺失, When 任务尝试继续推进, Then 必须停在 `Blocked`，写明缺失项和影响，不能使用 fallback、mock 成功、接口替代前端路径或静默跳过。
- AC-12: Given 需要最终收口, When closeout 前检查, Then 任务必须列出保留修改、验证命令、真实生成结果、源 Word 对比结论、剩余差异和未解决 blocker。

## Open Questions

- 当前测试租户是否已经恢复 `报表管理 -> 报表设计器 -> 六路识别` 的授权路由。
- 当前本地 `8081` 前端与后端运行态是否均来自本轮同名 worktree 分支。
- 本轮 fresh Route A 生成后的最新打印态差异是否仍集中在历史记录中的 synthetic continuation header，还是已有新的主要差异。
- 本轮最终打印态主证据应继续使用 `导出 -> PDF图像`，还是 `/jmreport/exportPdfStream` 已恢复可用。

## Product Blockers

- 测试租户无法进入真实 `六路识别` 页面会阻塞所有后续实现与验收。
- 源 Word 缺失或不可读会阻塞 Route A 真实生成与源文优先对比。
- 无法确认运行态来自当前 worktree 会阻塞 fresh baseline 可信度。
- 清空失败或生成失败会阻塞视觉对比和规则拆分。
- 无法取得 Jimu JSON、viewer/PDF 图像或等价页级证据会阻塞视觉保真验收。
- 缺少可失败 RED 测试会阻塞任何生产代码修改。
