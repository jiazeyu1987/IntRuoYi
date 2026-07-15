# Verification Report

## Scope

- 后端：批记录版本待审查询、人工通过、人工驳回、提交人自审阻断、审批事件记录。
- 前端：eDHR 版本治理页升版审批入口、待审列表、刷新、通过、驳回、权限与错误展示。
- 导入弹窗：文件名/格式提示移除，重建产线候选不默认选中。

## Results

- PASS：旧 HEAD 静态 RED 复核确认旧代码缺后端待审/人工审核接口和前端升版审批入口。
- PASS：`node tests\e2e\batch-record-word-import-dialog-ui-static.spec.js`。
- PASS：`node tests\e2e\batch-record-version-approval-closure-static.spec.js`。
- PASS：`mvn.cmd -pl yudao-module-mes -am "-Dtest=MesProBatchRecordReportServiceImplDbTest#batchRecordVersionApproval_pendingListAndManualApproveCloseLoop,MesProBatchRecordReportServiceImplDbTest#batchRecordVersionApproval_manualRejectKeepsCurrentVersionAndRecordsReason" "-Dsurefire.failIfNoSpecifiedTests=false" test`，2 tests。
- PASS：后端和前端 evidence 校验通过。
- PASS：task-closeout-cleanup preview/apply 通过，未删除任何文件。
- PASS：针对“当前版本是 V2.0，确认弹窗显示 V1.0”的回归修复已验证：`node tests\e2e\batch-record-word-import-preflight-static.spec.js` 先 RED 后 GREEN；随后 `batch-record-word-import-dialog-ui-static.spec.js`、`batch-record-version-approval-closure-static.spec.js` 均通过。
- PASS：`mvn.cmd -pl yudao-module-mes -am "-Dtest=MesProBatchRecordReportControllerTest#preflightUploadedRoute_returnsBatchAndRouteVersionContract,MesProBatchRecordReportServiceImplDbTest#preflightUploadedRoute_returnsCurrentBatchRecordAndRouteVersionsWithProductOptions,MesProBatchRecordReportServiceImplDbTest#preflightUploadedRoute_returnsLatestGeneratedVersionWhenPendingVersionAlreadyExists" "-Dsurefire.failIfNoSpecifiedTests=false" test`，3 tests，确认 latest 字段透传和 V1.0/V2.0/V3.0 版本口径。
- PASS：审批中心“全部放到待办”合同已验证：`node tests\e2e\approval-center-phase4-static.spec.mjs`、`node tests\e2e\approval-center-standard-list-template-static.spec.js`、`node tests\e2e\batch-record-version-approval-closure-static.spec.js` 均通过。
- PASS：后端 provider 合同已验证：`mvn.cmd -pl yudao-module-bpm,yudao-module-dcc,yudao-module-mes,yudao-module-showroom -am "-Dtest=ApprovalModuleIntegrationGuardTest,DccApprovalTaskAdapterTest,MesProEdhrApprovalTaskAdapterTest,ShowroomApprovalTaskAdapterTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`，BUILD SUCCESS。

## E2E Boundary

- 2026-07-13 用户已明确授权覆盖默认禁写门禁，允许在本机 `芋道源码/admin` 执行写入型完整审批 E2E。
- RED：本机 `芋道源码/admin` 真实页面导入 `C:\Users\BJB110\Desktop\文档\批记录压力泵.doc` 后，没有形成 2.0 到 3.0 的审批。页面显示选择“升版导入 V3.0”，但后端返回 `versionId=75`、`versionNo=V2.0`、`versionStatus=PRECHECK_PASSED`、`sourceBatchRecordVersionId=67`；未触发 `/version-approval/submit`，待审列表为 0，审批中心 EDHR 待办为 0。
- 当前阻塞：完整审批 E2E 需要非 admin 提交账号，再由 admin 审核。现有可登录凭据只验证到 `admin/admin123`；`smokeappr1/111111` 与 `smokeappr1/admin123` 登录失败，`smokeerp1/smokeplan1/smokeappr1/smokeread1` 哈希均不匹配常用口令，且没有可直接审核的非 admin 待审版本。
- 待用户补充前置：授权创建/重置一个临时提交账号，或提供一个可登录且具备批记录模板导入权限的非 admin 账号。满足后继续执行真实 E2E：导入升版生成待审版本 -> 提交升版审批 -> admin 打开 eDHR 版本治理页 -> 审核通过 -> 校验 currentVersion 切到新版本且待审列表清空。
- 本轮“全部放到待办”改动未执行新的写入型真实 E2E；它只调整审批中心合同、菜单/视图入口和 provider 声明。
