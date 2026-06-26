# Backend API Evidence：电子批记录按批记录名称删除

## Scope

- Endpoint: `DELETE /admin-api/mes/pro/batch-record-report/delete-by-batch-record-name`
- Service: `MesProBatchRecordReportService.deleteGeneratedReportsByBatchRecordName`
- Data: `mes_pro_batch_record_report.batch_record_name` 对应的 Jimu 报表与元数据。

## Contract

- Request: `batchRecordName` 必填。
- Response: `BatchRecordReportDeleteAllRespVO`
  - `deletedReportCount`
  - `deletedMetadataCount`
  - `skippedBoundReportCount`
- Error behavior:
  - 批记录名称为空：失败，复用批记录名称不能为空错误。
  - 已绑定工艺路线工序的报表：不删除，计入 `skippedBoundReportCount`。
  - Jimu 删除失败：事务回滚，不返回默认成功。

## BDD

- `BDD: 按批记录名称删除未绑定模板 -> Given 批记录名称下存在多份未绑定电子批记录报表 / When 调用按名称删除接口 / Then 删除对应 Jimu 报表与元数据，并返回删除数量。`
- `BDD: 已绑定模板保留 -> Given 批记录名称下同时存在已绑定和未绑定报表 / When 调用按名称删除接口 / Then 未绑定报表删除，已绑定报表保留并返回保留数量。`
- `BDD: 缺少批记录名称失败 -> Given 删除请求缺少批记录名称 / When 调用接口 / Then 后端失败并提示批记录名称不能为空。`

## Verification

- RED: `mvn -pl yudao-module-mes "-Dtest=MesProBatchRecordReportControllerTest,MesProBatchRecordReportServiceImplDbTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，测试编译失败，缺少按批记录名称删除的服务与控制器合同。
- GREEN: `mvn -pl yudao-module-mes "-Dtest=MesProBatchRecordReportControllerTest,MesProBatchRecordReportServiceImplDbTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，43 tests。

## Validation

- 前端静态合同：`node tests/e2e/electronic-batch-record-master-detail-layout-static.spec.js` -> PASS。
- 前端脚本回归：`node scripts/electronic-batch-record-jimu-list.test.mjs` -> PASS。
- 前端类型检查：`$env:NODE_OPTIONS='--max-old-space-size=8192'; pnpm ts:check` -> PASS。
- 后端 cleanup preview：`python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260626-electronic-batch-record-row-delete --mode preview --workspace D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro` -> PASS。

## Blockers

- 无。
