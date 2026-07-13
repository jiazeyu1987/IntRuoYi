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

## E2E Boundary

- 芋道源码/admin 写入型完整审批 E2E 未执行；当前 AGENTS 门禁禁止修改芋道源码租户数据。
- 若要真实写入验证，范围应在测试租户完成：导入升版生成待审版本 -> 非提交人打开 eDHR 版本治理页 -> 通过/驳回 -> 校验 currentVersion 或旧版本保持不变。
