# 排产需求开发计划与 eDHR 影响分析执行日志

## BDD

- BDD: 排产工单成为排产唯一入口 -> Given ERP 同步的生产工单存在 When 排产员填写承诺交期并生成排产工单 Then 系统使用排产工单进入排程，并保证同一生产工单只有一张有效排产工单。
- BDD: eDHR 执行保护排产重排 -> Given 某生产任务已经打开 eDHR 执行或已有归属报工 When 夜间重排执行 Then 系统不得移动、删除或覆盖该任务及其执行快照。
- BDD: 外部 MES 报工先归属再入账 -> Given 班组长导入外部 MES Excel When 同工艺流程同工序存在多个产品型号候选 Then 系统要求选择排产工单和工序后才创建正式报工。

## Evidence

- READONLY: 检查 `doc/tasks/20260609-next-scheduling-requirements`，确认需求已覆盖 ERP 同步、排产工单、路线用途配置、资源产能、报工归属和夜间重排。
- READONLY: 检查 `doc/tasks/20260609-scheduling-order-mvp-design`，确认现有设计已提出排产工单表、差异表和报工归属接口。
- READONLY: 检查 `MesKingdeeProductionOrderSyncServiceImpl`，确认当前同步入口存在，但当前逻辑仍偏“已同步跳过”，需改为按 ERP 工单编码幂等更新。
- READONLY: 检查 `MesProAutoScheduleServiceImpl`、`MesProScheduleCalendarServiceImpl`，确认自动排程、重排、排程日历、问题和依赖能力可复用。
- READONLY: 检查路线资源、工作站、设备产能、维修代码，确认排产资源维护可复用，但需要日期维度资源快照。
- READONLY: 检查第三方报工导入，确认当前导入会自动创建并提交正式报工，与用户确认的待归属流程冲突。
- READONLY: 检查 eDHR 执行、签名、审批、归档和追踪，确认重排必须保护已有 eDHR 执行上下文。
- CHANGE: 新增变更评估 `docs/changes/20260609-scheduling-scope-change-edhr-impact.md`。
- CHANGE: 新增开发计划 `doc/tasks/20260609-scheduling-development-plan-edhr-impact/development-plan.md`。
- CHANGE: 新增测试计划 `doc/tasks/20260609-scheduling-development-plan-edhr-impact/test-plan.md`。

## Follow-up Evidence

- READONLY: 复查 `MesKingdeeProductionOrderSyncServiceImpl`，确认当前同步逻辑在已存在同步记录、同批次重复工单编码、系统已有工单时会跳过，不满足每晚按 ERP 工单编码幂等更新的最新需求。
- READONLY: 复查 `ThirdPartyFeedbackImportServiceImpl`，确认当前导入会解析任务后直接 `createFeedback` 并 `submitFeedback`，与“外部 MES Excel 导入后先待归属，由班组长选择排产工单和工序”的流程冲突。
- READONLY: 复查 `MesProAutoScheduleServiceImpl`，确认当前重排保护只覆盖已结束任务、显式锁定任务和手工任务，尚未识别 eDHR 执行上下文。
- READONLY: 复查 `MesProBatchRecordExecutionDO` 与 `MesProBatchRecordExecutionMapper`，确认 eDHR/批记录执行存在 `workOrderId/taskId/routeProcessId/batchCode/executionSnapshotJson` 上下文，可作为重排保护判断依据。
- READONLY: 复查 `MesProRouteProcessRespVO`、`MesProRouteResourceRespVO`、`MesMdWorkstationDO`、`MesDvMachineryProcessDO`，确认路线资源、设备产能、人工人数、单人小时产能和班次小时已有可复用字段。
- CHANGE: 按最新用户口径更新 `development-plan.md`，移除对 ERP 最后更新时间水位的依赖，改为每晚 2 点按最近一年生产订单滚动幂等同步。
- CHANGE: 按最新用户口径将“eDHR 已打开执行但未报工的任务”明确为夜间重排锁定边界。

## Verification

- GREEN: `python C:\Users\BJB110\.codex\skills\change-request-triage\scripts\validate_change_request.py --evidence docs\changes\20260609-scheduling-scope-change-edhr-impact.md` -> PASS。
- GREEN: `python -m json.tool doc\tasks\20260609-scheduling-development-plan-edhr-impact\task-state.json` -> PASS。
- GREEN: `rg --no-ignore -n "最近一年|工单编码|eDHR 已打开|外部 MES Excel|排产工单不允许拆分|排产数量必须等于生产工单数量" doc\tasks\20260609-scheduling-development-plan-edhr-impact docs\changes\20260609-scheduling-scope-change-edhr-impact.md` -> PASS。
- GREEN: `git diff --check -- doc\tasks\20260609-scheduling-development-plan-edhr-impact docs\changes\20260609-scheduling-scope-change-edhr-impact.md` -> PASS。
