# 排产工单池 MVP TDD 计划

## Purpose and Scope

本文件定义排产工单池 MVP 的严格 TDD 路径。实现时必须先补测试并观察 RED，再最小实现到 GREEN，最后做回归检查。

## Evidence Reviewed

- `docs/acceptance/bdd-scenarios.md`
- `docs/system/backend-api-design.md`
- `docs/system/frontend-design.md`
- `MesKingdeeProductionOrderSyncServiceImplTest`
- `MesProAutoScheduleServiceImpl`
- `MesProFeedbackDO`

## TDD Sequence

1. 排产工单数据模型与唯一约束测试。
2. 生产工单转排产工单服务测试。
3. ERP 同步按工单编码幂等更新生产工单测试。
4. ERP 差异生成与手动处理测试。
5. 排产工单进入排程预览和应用测试。
6. 外部 MES Excel 报工导入待归属测试。
7. 班组长确认报工归属测试。
8. 同工艺流程同工序多产品型号候选必须人工选择测试。
9. 已归属报工任务夜间重排保护测试。
10. 前端 API 契约、页面静态契约和导航测试。
11. 真实 Playwright E2E。

## RED Commands

- `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderServiceImplTest test`
- `mvn -pl yudao-module-mes -Dtest=MesKingdeeProductionOrderSyncServiceImplTest test`
- `mvn -pl yudao-module-mes -Dtest=MesProAutoScheduleServiceImplTest test`
- `mvn -pl yudao-module-mes -Dtest=ThirdPartyFeedbackImportServiceImplTest test`
- `mvn -pl yudao-module-mes -Dtest=MesProFeedbackAttributionServiceImplTest test`
- `pnpm test:unit src/views/mes/pro/schedule-order`
- `pnpm test:unit src/views/mes/pro/feedback`
- `pnpm type:check`

## Expected Failures

- `MesProScheduleOrderServiceImplTest`：排产工单服务、表和唯一约束尚未实现。
- `MesKingdeeProductionOrderSyncServiceImplTest`：当前同步逻辑未完成按 ERP 工单编码幂等更新和差异生成。
- `MesProAutoScheduleServiceImplTest`：当前自动排程入口未按排产工单 ID 输入，且已报工任务保护不足。
- `ThirdPartyFeedbackImportServiceImplTest`：当前第三方导入会自动创建并提交报工，未实现导入后待归属。
- `MesProFeedbackAttributionServiceImplTest`：报工归属服务尚未实现。
- 前端单测：`schedule-order` 页面和 API 模块尚不存在。

## GREEN Commands

- `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderServiceImplTest test`
- `mvn -pl yudao-module-mes -Dtest=MesKingdeeProductionOrderSyncServiceImplTest test`
- `mvn -pl yudao-module-mes -Dtest=MesProAutoScheduleServiceImplTest test`
- `mvn -pl yudao-module-mes -Dtest=ThirdPartyFeedbackImportServiceImplTest test`
- `mvn -pl yudao-module-mes -Dtest=MesProFeedbackAttributionServiceImplTest test`
- `mvn -pl yudao-module-mes test`
- `pnpm type:check`
- `pnpm test:unit src/views/mes/pro/schedule-order`
- `pnpm test:unit src/views/mes/pro/feedback`

## Refactor Checks

- 不得把排产数量输入留给前端。
- 不得让 ERP 同步直接覆盖排产工单。
- 不得用默认产能或 mock 成功绕过缺产能。
- 不得让外部 MES Excel 导入后直接更新排产工单进度。
- 不得把未归属导入记录当作已报工任务保护依据。
- 不得仅凭工艺流程和工序自动归属到某个排产工单。
- 不得把已报工任务从重排保护中移除。
- 不得修改芋道源码/admin 租户数据作为测试前置。

## Evidence Log Template

- `BDD: <场景名> -> Given/When/Then`
- `RED: <命令> -> FAIL, <预期失败原因>`
- `GREEN: <命令> -> PASS`
- `REGRESSION: <命令> -> PASS`
- `E2E: <真实路径> -> PASS/FAIL, <证据>`

## Test Blockers

- 当前没有排产工单实现，所有相关服务测试应先 RED。
- 缺真实测试租户数据时，Playwright E2E 必须失败并报告缺失前置条件。
- 若本地前端或后端无法启动，不能用接口 mock 或静态页面替代 E2E。
