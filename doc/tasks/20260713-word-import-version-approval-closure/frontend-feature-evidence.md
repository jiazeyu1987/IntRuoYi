# Frontend Feature Evidence

## Feature goal and non-goals

- Goal: 在 eDHR 版本治理页补充升版审批入口，让审核人可查看、通过、驳回待审批记录版本。
- Non-goals: 不改 Word 导入解析算法，不新增临时测试入口，不改数据库 schema。

## Requirements and acceptance ids

- Acceptance:
- A1: 页面展示待审升版版本列表。
- A2: 非提交人可在页面通过待审版本。
- A3: 非提交人可在页面驳回待审版本。
- A4: 页面错误必须通过 toast/alert 暴露，不静默吞掉。
- A5: 审批中心只暴露待办、已办、我发起的、抄送我的 4 个可见视图；签名待处理、候选签名和升版审批都并入待办，不再作为独立视图或菜单入口。

## UI entry points, routes, components, and owned files

- Entry: `eDHR版本治理` 页面。
- Owned files:
  - `src/api/mes/pro/batchrecordreport/index.ts`
  - `src/views/mes/pro/edhr-version-governance/VersionGovernancePage.vue`
  - `tests/e2e/batch-record-version-approval-closure-static.spec.js`
  - `src/api/approval-center/index.ts`
  - `src/views/approval-center/index.vue`
  - `src/views/Profile/components/ProfileWorkbench.vue`
  - `tests/e2e/approval-center-phase4-static.spec.mjs`
  - `tests/e2e/approval-center-signature-pending-standard-list-static.spec.js`

## API contracts and data states

- 待审列表调用 `BatchRecordReportApi.getPendingBatchRecordVersionApprovals()`，读取 `PENDING_APPROVAL` 版本。
- 审核动作调用 `BatchRecordReportApi.reviewBatchRecordVersionApproval(versionId, approvalResult, rejectReason)`。
- 页面说明明确：审核人是具备版本审批权限且不是提交人的账号；审核入口是 eDHR 版本治理页的“升版审批”区块。

## BDD scenarios

- 见 `execution-log.md`。
- BDD: pending version review list -> Given 审核人打开 eDHR 版本治理页 When 页面加载待审列表 Then 展示待审版本、提交人和提交时间。
- BDD: approver approves pending version -> Given 非提交人具备审批权限 When 点击通过并确认 Then 调用人工审核接口并刷新待审列表。
- BDD: approver rejects pending version -> Given 非提交人具备审批权限 When 点击驳回 Then 必须输入驳回原因并调用审核接口。
- BDD: submitter cannot self approve -> Given 后端拒绝提交人自审 When 页面收到错误 Then 用 alert/toast 暴露失败。
- BDD: all pending approval work appears in todo -> Given 当前账号存在候选签名、普通待审或升版审批任务 When 打开审批中心 Then 这些任务都通过待办列表承载，前端不再声明或跳转 `SIGNATURE_PENDING` 视图。

## RED/GREEN evidence

- RED: 旧 HEAD 静态合同复核失败，前端 API 缺 `getPendingBatchRecordVersionApprovals`，版本治理页缺“升版审批”入口。
- GREEN: `node tests\e2e\batch-record-version-approval-closure-static.spec.js` -> PASS。
- GREEN: `node tests\e2e\batch-record-word-import-dialog-ui-static.spec.js` -> PASS。
- GREEN: `node tests\e2e\approval-center-phase4-static.spec.mjs && node tests\e2e\approval-center-standard-list-template-static.spec.js && node tests\e2e\batch-record-version-approval-closure-static.spec.js` -> PASS。

## Responsive, accessibility, loading, empty, error, and permission checks

- Loading：列表刷新和单行审核均有 loading 状态。
- Error：待审列表和审核失败写入 `pendingApprovalError` 并显示 `el-alert`，同时错误不静默吞掉。
- Permission：通过/驳回按钮受 `mes:pro-batch-record-template:version-approve` 控制。
- Empty：无待审记录时保留空表格状态，不伪造成功记录。

## E2E or component verification path

- Verification:
- 静态契约验证覆盖正式 API、页面入口、刷新、通过、驳回、驳回原因输入和权限点。
- 审批中心静态契约验证覆盖 4 个可见视图、`SIGNATURE_PENDING` 不再作为前端 API 类型、个人工作台不再跳转独立签名待处理视图。
- 本轮未执行新的写入型真实 E2E；原完整 admin 审批 E2E 仍受“缺少非 admin 提交账号”阻塞。

## Blockers and follow-up skills

- 前端静态合同无阻塞；原完整 admin 审批 E2E 仍需可登录非 admin 提交账号。
