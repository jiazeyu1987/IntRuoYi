# Backend API Evidence

## Contract

- Scope: `/mes/pro/batch-record-report/signature-cell-markers` 读写接口与 eDHR 复盘 `formViewModel.signatureCellMarkers`。
- API contract: `GET` 按 `reportId` 返回 `sheetLayoutJson + markers`；`PUT` 保存 `reportId + markers` 并返回保存后的配置。
- Data contract: marker 写入 Jimu 报表 JSON 单元格 `edhrSignature`，字段为 `enabled/actionType/label/displayFormat`。
- Validation: `actionType` 仅允许 `FORM_REVIEW/SUBMIT/APPROVE`；行列不存在时失败，不默认成功。
- Persistence: 不新增表，不回写历史执行快照；旧历史复盘只读读取当前模板 marker。
- BDD: 模板标记签名位后，历史批记录对应单元格显示签名人和签名时间。
- RED: Maven 目标测试首次失败，缺少签名位 VO 和接口契约。
- GREEN: `mvn -pl yudao-module-mes -am "-Dtest=MesProBatchRecordReportControllerTest,MesProEdhrBatchExecutionControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS。
- Integration: `mvn -pl yudao-server -am -DskipTests package` -> PASS；本机后端重启后 Playwright 真实页面验证通过。
- Observability: 接口错误不吞异常，按现有全局异常响应返回明确业务错误。

## Verification

- Target tests: `mvn -pl yudao-module-mes -am "-Dtest=MesProBatchRecordReportControllerTest,MesProEdhrBatchExecutionControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS。
- Package: `mvn -pl yudao-server -am -DskipTests package` -> PASS。
- E2E: Playwright 真实页面验证 -> PASS。

## Blockers

- Blockers: 无。
