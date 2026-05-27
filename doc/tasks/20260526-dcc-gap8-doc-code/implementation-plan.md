# Implementation Plan

## Scope

本计划只描述文档门禁通过后的代码开发顺序。当前尚未修改生产代码。

## Development Order

1. Foundation RED tests
   - 先写所有切片的最小失败测试骨架，确认当前系统确实暴露对应差距。
   - 同步准备数据库 migration、测试库 schema、前端契约测试文件。

2. R01/R02 low-coupling slice
   - 后端：DCC 源文件白名单、图纸 PDF 实体校验、system/admin 密码 VO 旧规则清理。
   - 前端：上传页 accept/提示/校验、注册/找回/个人改密/用户创建/重置密码统一规则。
   - 风险较低，可先完成并回归。

3. R05 withdraw post-actions
   - 后端：`WITHDRAWN` 删除流程、重新提交、来源/目标关联字段、权限与状态校验。
   - 前端：详情页、我的申请页、上传页预填。
   - 必须证明旧 BPM 历史和当前有效版本不被破坏。

4. R11 paper distribution records
   - 后端：纸质发放记录读取契约、发放登记接收人、回收字段聚合。
   - 前端：纸质发放弹窗、记录表格、CSV 导出、打印表头。
   - 必须证明纸质 recipient 不进入电子签收/加签路径。

5. R07 external review workflow
   - 后端：外来评审扩展表、VO、校验、独立 BPM 定义键、评审结论与输出物。
   - 前端：外来评审字段、评审任务表单、详情页结果。
   - 缺 BPM 定义时必须 fail fast。

6. R09/R10 workflow and distribution-plan slice
   - 后端：`TRAINING_RECORD_UPLOAD` 节点、申请人提交接口、第四节点校验调整、单文件分发计划。
   - 前端：申请人培训记录待办、第四节点电子发放接收人选择。
   - 该切片与 R07 都触碰流程，避免并行修改同一 workflow 核心文件。

7. R12 DCC print template
   - 后端：模板配置表、模板校验、DOCX 渲染、HTML 打印、权限和租户隔离。
   - 前端：模板配置入口、上传校验、详情页导出/打印 API 切换。
   - 不改 BPM 通用 `get-print-data` 响应结构。

8. Full regression and E2E
   - Maven 目标测试、前端类型/构建、Playwright 真实路径 E2E 全部通过后，才允许提交和后续合并。

## Worker Ownership Rules

- 不同 worker 只在明确不重叠写入范围时并行。
- 涉及 `DccControlledFileWorkflowServiceImpl`、BPM 流程定义、DCC 详情页核心审批区域的切片必须串行。
- 每个 worker 必须在自己的最终回复中列出变更文件、RED/GREEN/REGRESSION 证据和未覆盖风险。
- reviewer 只在测试证据齐全、无越界改动、无 silent fallback 时放行。

## Integration Gate

- 后端 worktree 与前端 worktree 必须保持同名分支 `task/20260526-dcc-gap8-doc-code`。
- 每个切片完成后更新 `execution-log.md`。
- 全部切片完成后运行 task-closeout-cleanup 预览，再按项目策略提交。
