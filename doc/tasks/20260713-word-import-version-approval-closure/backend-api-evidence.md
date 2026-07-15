# Backend API Evidence

## Endpoint, service, job, or handler scope

- Scope: 批记录版本升版审批待审列表和人工审核接口。
- Additional scope: 统一审批中心 provider 视图合同，所有待处理事项归入 `TODO`，不再把 `SIGNATURE_PENDING` 暴露为独立 provider 视图。

## API contract and data contract

- Contract:
- `GET /mes/pro/batch-record-report/version-approval/pending`：返回 `PENDING_APPROVAL` 批记录版本，字段包括定义、批记录名称、路线、当前版本、来源版本、待审版本、来源文件、提交人、提交时间和审批实例号。
- `POST /mes/pro/batch-record-report/version-approval/review`：参数 `versionId`、`approvalResult=APPROVED|REJECTED`、可选 `rejectReason`；通过后版本状态为 `APPROVED` 并切换定义 `currentVersionId`，驳回后版本状态为 `REJECTED` 且不切换当前版本。
- `GET /approval-center/modules`：DCC、eDHR、Showroom 等 provider 的 `supportedViewTypes` 不再返回 `SIGNATURE_PENDING`；候选签名、签字待处理和批记录升版审批由 `TODO` 查询返回。

## Auth, permissions, validation, and error behavior

- Validation:
- 权限：两个接口均使用 `mes:pro-batch-record-template:version-approve`。
- 校验：版本必须存在且状态为 `PENDING_APPROVAL`；`approvalResult` 只允许 `APPROVED` / `REJECTED`；提交人不能审核自己；并发 currentVersion 已变化时继续 fail fast。
- 错误处理：沿用现有 `ServiceException` 错误码，不吞异常、不返回默认成功。

## Required config, services, fixtures, and migrations

- 不修改数据库 schema；复用 `mes_pro_batch_record_version`、`mes_pro_batch_record_version_approval_event`、定义 currentVersion 字段和现有审批事务。
- 测试夹具在 `MesProBatchRecordReportServiceImplDbTest` 内构造版本定义、当前版本和待审版本。

## BDD scenarios

- 见 `execution-log.md`。
- BDD: pending version review list -> Given Word 升版导入已生成并提交待审版本 When 审核人查询待审列表 Then 返回待审版本、定义、版本号、提交人和提交时间。
- BDD: manual approve -> Given 待审版本由用户 A 提交 When 非提交人用户 B 通过 Then 状态变 APPROVED 且 currentVersion 切到该版本。
- BDD: manual reject -> Given 待审版本由用户 A 提交 When 非提交人用户 B 驳回 Then 状态变 REJECTED 且 currentVersion 保持旧版本。
- BDD: self approve blocked -> Given 待审版本由用户 A 提交 When 用户 A 审核 Then 后端拒绝且不改变状态。
- BDD: pending work is exposed only via todo -> Given provider 内部存在签名待处理或候选签名任务 When 统一审批中心查询模块声明和 `TODO` 列表 Then 模块声明不包含 `SIGNATURE_PENDING`，但 `TODO` 仍返回待处理任务。

## RED/GREEN evidence

- RED: 旧 HEAD 静态合同复核失败，后端控制器缺 `/version-approval/pending`，服务接口缺 `reviewBatchRecordVersionApproval`。
- GREEN: `mvn.cmd -pl yudao-module-mes -am "-Dtest=MesProBatchRecordReportServiceImplDbTest#batchRecordVersionApproval_pendingListAndManualApproveCloseLoop,MesProBatchRecordReportServiceImplDbTest#batchRecordVersionApproval_manualRejectKeepsCurrentVersionAndRecordsReason" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，2 tests。
- GREEN: `mvn.cmd -pl yudao-module-bpm,yudao-module-dcc,yudao-module-mes,yudao-module-showroom -am "-Dtest=ApprovalModuleIntegrationGuardTest,DccApprovalTaskAdapterTest,MesProEdhrApprovalTaskAdapterTest,ShowroomApprovalTaskAdapterTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，BUILD SUCCESS。

## Contract or integration verification

- Verification:
- `MesProBatchRecordReportController` 暴露待审查询和人工审核接口。
- `MesProBatchRecordVersionMapper#selectListByStatus` 只按 `PENDING_APPROVAL` 拉待审版本。
- `MesProBatchRecordReportServiceImpl#reviewBatchRecordVersionApproval` 复用统一审批处理，记录审批事件和驳回原因。
- `ApprovalTaskViewType` 不再保留 `SIGNATURE_PENDING`；DCC/eDHR/Showroom provider 声明只暴露正式可见视图，eDHR `TODO` 合并普通待办、候选签名和批记录升版审批。

## Observability touchpoints

- 审批结果落入 `mes_pro_batch_record_version_approval_event`，包含 version、approvalResult、actorUserId、processedAt 和 remark；页面失败通过 alert/toast 暴露。

## Blockers and downstream skill needs

- 后端静态/单元合同无阻塞；原完整 admin 审批 E2E 仍需可登录非 admin 提交账号。
