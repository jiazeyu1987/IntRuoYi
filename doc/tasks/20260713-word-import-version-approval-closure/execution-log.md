# Execution Log

BDD: pending version review list -> Given Word 升版导入已生成并提交 `PENDING_APPROVAL` 版本, When 审核人打开 eDHR 版本治理页, Then 页面展示该待审版本、定义、版本号、提交人和提交时间。
BDD: approver approves pending version -> Given 待审升版版本由用户 A 提交, When 非提交人用户 B 点击通过, Then 版本状态变为 `APPROVED`，批记录定义 currentVersion 切换到该版本，并记录审批事件。
BDD: approver rejects pending version -> Given 待审升版版本由用户 A 提交, When 非提交人用户 B 点击驳回, Then 版本状态变为 `REJECTED`，批记录定义 currentVersion 保持旧版本，并记录审批事件。
BDD: submitter cannot self approve -> Given 待审升版版本由用户 A 提交, When 用户 A 尝试通过或驳回, Then 后端明确拒绝，不改变版本状态和当前版本。
GREEN: experience-preflight -> PASS, 已读取 PowerShell、经验索引、前端统一样式、后端/前端交付技能；真实 E2E 前仍需单独读取登录门禁并跑登录预检。

RED: backend-head-contract -> FAIL, `node -e "git show HEAD:...MesProBatchRecordReportController.java / MesProBatchRecordReportService.java"` 断言旧 HEAD 必须包含 `/version-approval/pending` 与 `reviewBatchRecordVersionApproval`，实际失败：旧后端缺少待审升版列表和人工审核接口。
RED: frontend-head-contract -> FAIL, `node -e "git show HEAD:...batchrecordreport/index.ts / VersionGovernancePage.vue"` 断言旧 HEAD 必须包含 `getPendingBatchRecordVersionApprovals` 和“升版审批”，实际失败：旧前端缺少待审升版 API 与页面入口。
GREEN: `node tests\e2e\batch-record-word-import-dialog-ui-static.spec.js` -> PASS，Word 导入弹窗不再显示文件名/格式提示，预检后重建产线候选保持未选中。
GREEN: `node tests\e2e\batch-record-version-approval-closure-static.spec.js` -> PASS，版本治理页具备升版审批列表、刷新、通过、驳回、驳回原因输入和权限契约。
GREEN: `mvn.cmd -pl yudao-module-mes -am "-Dtest=MesProBatchRecordReportServiceImplDbTest#batchRecordVersionApproval_pendingListAndManualApproveCloseLoop,MesProBatchRecordReportServiceImplDbTest#batchRecordVersionApproval_manualRejectKeepsCurrentVersionAndRecordsReason" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，2 tests，覆盖待审列表、提交人自审阻断、人工通过切当前版本、人工驳回保留旧版本并记录原因。
INFO: admin-write-e2e-scope -> PASS, 按 AGENTS 门禁，芋道源码/admin 不执行写入型审批 E2E；完整写入链路应在测试租户执行，芋道源码仅做只读复验。
GREEN: evidence validation -> PASS, `validate_backend_api.py` 与 `validate_frontend_feature.py` 均通过。
GREEN: task-closeout-cleanup preview/apply -> PASS, 无删除项、无阻塞；保留 task、execution-log、verification-report、backend/frontend evidence。
