# 任务：电子批记录报表视觉保真优化接续

## 任务目标

- 在新前后端 worktree 中接续 Automation `automation-2`。
- 通过真实前端路径先点击 `清除电子批记录报表`，再点击 `A 直接 doc` 重新生成 Jimu 报表。
- 以源 Word 文档 `D:\ProjectPackage\Int\IntRuoyi\resource\批记录模板.doc` 为准，继续提升布局、分页节奏、列宽、行高、块结构、页头页脚、留白、跨行跨列关系的视觉保真度。
- 所有修复必须优先落在共享规则层，不能按报表标题、工序名或表编号硬编码。

## 工作范围

- 后端批记录 DOC 解析、版式求解、Jimu JSON 构建、视觉样式规则与测试。
- 必要前端真实路径验证；除非入口本身损坏，否则不计划修改前端生产代码。
- 源 Word 与最新生成 Jimu 报表的结构化和可视化对比证据。

## 非目标

- 不为单张报表做特判修补。
- 不新增测试专用前端控件。
- 不用 mock、fallback、静默跳过或替换对比口径掩盖失败。
- 不修改正式租户数据或 live 审核矩阵。

## 前序任务检查

- 后端上一同主题任务：`doc/tasks/20260524-ebr-report-visual-fidelity/task.md`
- 状态：已完成。
- 前端上一同主题任务：`..\yudao-ui-admin-vue3\doc\tasks\20260524-ebr-report-visual-fidelity\task.md`
- 状态：已完成。
- 影响：不阻塞本任务启动。

## 里程碑

- [x] M1：新建 paired worktree，创建任务文档、BDD、PRD、开发计划与测试计划。
- [x] M2：完成真实清除与 `A 直接 doc` 重新生成，采集最新对比对象。
- [x] M3：覆盖页头、页脚、分页、表头层级、明细块、列宽、行高、跨行跨列、空白/斜线格、汇总区、清场区的差异清单。
- [x] M4：按可通用规则拆分子 agent 任务，执行 RED -> GREEN。
- [x] M5：主 agent review 子 agent 结果，仅保留通用、风险可控、测试完整的修改。
- [x] M6：合并后回归测试并重新真实生成对比。
- [x] M7：task-closeout-cleanup preview，提交当前任务直接相关文件。

## 预期验证

- 后端定向测试：`DocParser`、`ShapeRules`、`LayoutCalibrator`、`JsonBuilder` 及相邻回归。
- 前端验证：如未改前端，仅执行真实 Playwright 路径；如改前端，增加定向测试和 lint。
- 真实生成验证：清除后通过 `A 直接 doc` 重新生成，并对比源 Word。
- 所有 BDD、RED、GREEN 和真实验证结果记录到 `execution-log.md`。

## 当前状态

- 状态：功能验证完成，收尾预览已执行；自动清理/快进合并因外部 worktree 条件阻塞，当前任务改动将先在本任务分支提交。
- 已完成：真实前端清空/生成两轮；Round 0 差异清单；长重复设备矩阵分页通用规则 RED/GREEN；后端相邻回归；新后端真实生成验证；独立 reviewer 放行。
- 当前阻塞：task-closeout-cleanup apply/自动合并阻塞，原因是主后端 worktree 存在未清理改动且本任务分支不能直接 fast-forward 到 `int_main`；前端主分支 `master` 没有对应 checked-out worktree。该阻塞不影响本分支已完成的功能验证和提交，但影响自动快进合并与删除 worktree。
- 本轮保留方向：当连续重复设备参数矩阵足够长，且后续跟随汇总/清场结构化尾块时，在矩阵内部断页，避免尾块直接贴在超长矩阵之后。
