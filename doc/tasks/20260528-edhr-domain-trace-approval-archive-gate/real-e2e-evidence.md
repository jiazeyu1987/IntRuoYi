# 前端真实 E2E 子 agent 证据：eDHR 审批追踪关闭闭环

- 生成时间：2026-05-27T21:18:51.836Z
- 前端 worktree：D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3
- 前端启动入口：`http://localhost:8081`（本 worktree `.env.local` 的 `VITE_PORT=8081`；启动命令 `pnpm dev`）
- 真实 E2E 复跑命令：`pnpm e2e:edhr:approval-tracking`
- 静态语法检查命令：`pnpm e2e:edhr:approval-tracking:check`
- 产物目录：`test-results/edhr-approval-tracking/`（截图、trace、result.json 均不提交）
- 当前状态：PASS
- SUBMITTED 负向输入模式：draft-submit

## BDD

- BDD: Fresh eDHR 草稿创建 -> Given 真实测试租户工单/任务上下文, When 执行人从生产报工入口新增并打开 eDHR, Then open-or-create 必须返回 created=true 且记录 executionId/executionCode。
- BDD: DRAFT 禁止归档 -> Given 草稿 eDHR 执行记录, When 执行人通过真实 UI 查看详情, Then 页面不暴露可执行归档动作且不发起归档接口。
- BDD: SUBMITTED 禁止归档 -> Given 已提交待审批记录或可提交草稿二选一输入, When 用户通过真实 UI 查看待审批详情, Then 页面提示审批关闭后才可归档且不发起归档接口。
- BDD: FIELD_CHANGE 字段审计 -> Given 审批通过流程 fresh 草稿存在可编辑字段, When 执行人修改字段、填写原因并输入 FIELD_CHANGE 签名密码, Then 保存、verify-chain 和详情均返回/展示 VALID FIELD_CHANGE 证据。
- BDD: 提交后进入审批 -> Given 可提交草稿和执行人签名密码, When 执行人通过真实 UI 提交, Then 记录进入待审批状态并在审批列表可查询。
- BDD: 审批通过关闭 -> Given 脚本提交出的真实 BPM 待办和业务可见执行编号, When 审批人从审批列表真实 UI 点击通过并输入签名密码, Then 记录进入已关闭状态。
- BDD: 审批驳回留痕 -> Given 脚本提交出的真实 BPM 待办和业务可见执行编号, When 审批人从审批列表真实 UI 点击驳回并输入签名密码和驳回原因, Then 记录进入已驳回状态并保留原因。
- BDD: 关闭后可归档 -> Given 刚通过审批关闭的真实执行记录, When 授权用户通过真实 UI 输入封存密码生成归档, Then 前端发起归档接口并展示 sha256、signatureHash、approvalSnapshotId 和 approvalSnapshotHash 证据。
- BDD: 受控归档下载 -> Given 刚生成的 SEALED 归档, When 用户通过真实 UI 点击下载归档, Then 浏览器必须从 `/mes/pro/batch-record-execution-archive/download` 获取非空下载文件，保存产物并重算 SHA-256，且 downloadedSha256 必须等于归档响应 sha256。
- BDD: 追踪与签名查询 -> Given 本轮通过与驳回流程已产生 BPM、人员、时间和原因事件, When 用户通过真实追踪/签名页查询, Then 页面展示 BPM 任务、人员、时间、原因和签名含义。

## GREEN

- GREEN: `pnpm e2e:edhr:approval-tracking` -> PASS, 真实 UI 闭环已完成。
- SUBMITTED 负向输入模式：draft-submit
- DRAFT 禁止归档负向证明 fresh DRAFT 创建 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\01-draft-flow-fresh-draft-created.png`, created executionId=38, executionCode=BRE202605280517518490038, workOrderCode=EDHR-MO-122-E2E-DRAFT-GATE05280525, taskCode=EDHR-TASK-122-E2E-DRAFT-GATE05280525
- DRAFT 禁止归档 UI 负向 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\02-draft-archive-blocked.png`
- SUBMITTED 禁止归档负向证明 fresh DRAFT 创建 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\03-submitted-flow-fresh-draft-created.png`, created executionId=39, executionCode=BRE202605280518004190039, workOrderCode=EDHR-MO-122-E2E-SUBMITTED-GATE05280525, taskCode=EDHR-TASK-122-E2E-SUBMITTED-GATE05280525
- submitted-flow-draft 提交后进入审批 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\04-submitted-flow-draft.png`
- SUBMITTED 禁止归档 UI 负向 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\05-submitted-archive-blocked.png`
- 审批通过流程 fresh DRAFT 创建 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\06-approve-flow-fresh-draft-created.png`, created executionId=40, executionCode=BRE202605280518101280040, workOrderCode=EDHR-MO-122-E2E-APPROVE-GATE05280525, taskCode=EDHR-TASK-122-E2E-APPROVE-GATE05280525
- approve-flow FIELD_CHANGE 字段审计保存 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\07-approve-flow-field-change-saved.png`, auditBatchId=2059746016845164546, fieldAuditRevision=1, fieldAuditHeadHash=c29e5d9cd39ca1710df182afe94b986fe1d9e28cd032f9b7dd72fd1ae5884c64, cellValuesHash=278fae392fb61ebe5d45b27bc30857b0bca89d1fc78b6285c107dc8bcad04672
- approve-flow FIELD_CHANGE verify-chain 与详情 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\08-approve-flow-field-change-verified.png`, auditBatchId=2059746016845164546, fieldAuditRevision=1, fieldAuditHeadHash=c29e5d9cd39ca1710df182afe94b986fe1d9e28cd032f9b7dd72fd1ae5884c64, cellValuesHash=278fae392fb61ebe5d45b27bc30857b0bca89d1fc78b6285c107dc8bcad04672
- approve-flow-draft 提交后进入审批 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\09-approve-flow-draft.png`
- 审批驳回流程 fresh DRAFT 创建 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\10-reject-flow-fresh-draft-created.png`, created executionId=41, executionCode=BRE202605280518220950041, workOrderCode=EDHR-MO-122-E2E-REJECT-GATE05280525, taskCode=EDHR-TASK-122-E2E-REJECT-GATE05280525
- reject-flow-draft 提交后进入审批 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\11-reject-flow-draft.png`
- 审批通过关闭 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\12-approve-closes-execution.png`
- 审批驳回留痕 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\13-reject-keeps-trace.png`
- 关闭后可归档 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\14-approved-archive-generated.png`, archive id=9, sha256=27a36dfd8b8fc30f78e02c1505ea90e26263ffdcbf596a2127d6b189c79f959f, signatureHash=6f727731ef136906a4aab4e8cbab35b9f4578a1899c460aa34b506342c112814, approvalSnapshotId=25, approvalSnapshotHash=fea8061edf67142bb558ef54c15fa341f7cc8986ce764079678f490b6ce6ac61
- 受控归档下载 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\15-approved-archive-downloaded.png`, archive id=9, sha256=27a36dfd8b8fc30f78e02c1505ea90e26263ffdcbf596a2127d6b189c79f959f, signatureHash=6f727731ef136906a4aab4e8cbab35b9f4578a1899c460aa34b506342c112814, approvalSnapshotId=25, approvalSnapshotHash=fea8061edf67142bb558ef54c15fa341f7cc8986ce764079678f490b6ce6ac61, downloadedSha256=27a36dfd8b8fc30f78e02c1505ea90e26263ffdcbf596a2127d6b189c79f959f, downloadedFilePath=D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\9-EDHR-BRE202605280518101280040-20260528051838.pdf
- 追踪与签名查询 -> PASS, screenshot: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\16-tracking-signature-evidence.png`
- Trace: `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260527-edhr-prod-doc-code-subagent-review\yudao-ui-admin-vue3\test-results\edhr-approval-tracking\trace.zip`
