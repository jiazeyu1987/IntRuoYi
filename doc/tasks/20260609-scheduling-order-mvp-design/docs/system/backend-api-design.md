# 排产工单池 MVP 后端 API 设计

## Purpose and Scope

本设计定义排产工单池 MVP 的后端模块、接口、错误模型、事务和幂等规则。核心边界是：生产工单承接 ERP 同步，排产工单承接排产员决策和排程计算，外部 MES Excel 报工导入后必须确认归属，夜间重排只保护已经归属的报工任务。

## Evidence Reviewed

- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/workorder/MesProWorkOrderDO.java`
- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/workorder/sync/MesKingdeeProductionOrderSyncServiceImpl.java`
- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/task/MesProTaskDO.java`
- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/feedback/MesProFeedbackDO.java`
- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/feedback/MesProFeedbackImportRecordDO.java`
- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/feedback/importer/ThirdPartyFeedbackImportServiceImpl.java`
- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/enums/pro/MesProFeedbackStatusEnum.java`
- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/task/MesProAutoScheduleController.java`
- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/task/auto/MesProAutoScheduleServiceImpl.java`
- `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/task/MesProTaskScheduleExtDO.java`

## Modules

新增后端包建议为 `cn.iocoder.yudao.module.mes.*.pro.scheduleorder`：

- `MesProScheduleOrderDO`
- `MesProScheduleOrderMapper`
- `MesProScheduleOrderService`
- `MesProScheduleOrderServiceImpl`
- `MesProScheduleOrderController`
- `MesProScheduleOrderRespVO`
- `MesProScheduleOrderPageReqVO`
- `MesProScheduleOrderCreateReqVO`
- `MesProScheduleOrderUpdateReqVO`
- `MesProScheduleOrderDiffRespVO`

ERP 同步服务需要从“已有工单跳过”调整为“按 ERP 工单编码幂等新增或更新生产工单”，但不得直接覆盖排产工单，只能生成差异提示。

自动排程服务需要新增排产工单输入路径，同时保留现有生产工单路径，后续前端从排产工单池进入排程时只传排产工单 ID。

现有第三方报工 Excel 导入服务会按 Excel 中的任务编码自动解析任务、创建报工并提交审批。该行为与用户确认的真实流程不一致，后续实现必须调整为：导入后生成待归属记录，由班组长确认排产工单和工序后，再创建或更新正式报工与排产工单进度。

## API Contracts

### GET `/mes/pro/schedule-order/page`

权限：`mes:pro-schedule-order:query`

返回排产工单分页，字段包含排产工单编码、来源生产工单、ERP 工单编码、产品、规格、排产数量、生产工单数量、需求日期、承诺交期、优先级、排产状态、风险状态、差异状态、路线快照、产能状态。

### GET `/mes/pro/schedule-order/source-work-order/page`

权限：`mes:pro-schedule-order:query`

返回可转排产的生产工单分页。只返回未完成、未冻结、未存在有效排产工单的生产工单；已完成、已冻结或已存在有效排产工单的记录可通过筛选查看但不可选择。

### POST `/mes/pro/schedule-order/create-from-work-order`

权限：`mes:pro-schedule-order:create`

请求字段：

- `workOrderId`
- `promiseDate`
- `priority`
- `remark`

后端生成排产工单，排产数量固定等于生产工单数量，不接受前端传入数量。

### PUT `/mes/pro/schedule-order/update-planning-fields`

权限：`mes:pro-schedule-order:update`

允许更新承诺交期、优先级、排产备注、是否参与本次排产。不得更新排产数量。

### PUT `/mes/pro/schedule-order/refresh-from-work-order`

权限：`mes:pro-schedule-order:update`

排产员手动处理 ERP 差异时调用。后端从当前生产工单刷新产品、规格、数量、需求日期、状态等快照；如果来源生产工单数量变化，则排产工单数量同步为生产工单数量并重新标记需要重排。

### POST `/mes/pro/schedule-order/resolve-diff`

权限：`mes:pro-schedule-order:update`

记录差异处理结果：手动刷新、保留当前排产、排除本次排产。该接口不允许静默忽略差异。

### POST `/mes/pro/schedule-order/auto-schedule/preview`

权限：`mes:pro-schedule-order:schedule`

请求排产工单 ID 列表，返回现有自动排程预览结构，并补充排产工单维度的风险提示。

### POST `/mes/pro/schedule-order/auto-schedule/apply`

权限：`mes:pro-schedule-order:schedule`

按排产工单应用排程。应用时必须保护已经报工的任务，已经报工的任务不移动、不删除、不覆盖。

### POST `/mes/pro/feedback/import-third-party-xlsx`

权限：`mes:pro-feedback:create`

复用现有第三方报工 Excel 导入入口，但返回语义需要调整。导入成功只表示 Excel 行已解析并进入待归属，不表示报工已归属或已提交审批。

返回字段建议包含：

- `sheetCount`
- `importedCount`
- `pendingAttributionCount`
- `errorCount`
- `importBatchId`

### GET `/mes/pro/feedback-attribution/page`

权限：`mes:pro-feedback:query`

分页返回待归属、已归属、归属异常报工记录。字段包含来源文件、工作表、行号、报工人、报工时间、产品、产品型号/规格、工艺流程、工序、数量、推荐排产工单、归属状态、归属人和归属时间。

### GET `/mes/pro/feedback-attribution/candidates`

权限：`mes:pro-feedback:query`

按导入行返回候选排产工单和候选工序。候选必须包含产品型号/规格、产品编码、排产工单编号、工艺流程、工序、剩余可报数量。候选只能用于推荐，不能自动确认；同一工艺流程同一工序存在多个产品型号候选时必须返回多条候选并要求人工选择。

### POST `/mes/pro/feedback-attribution/assign`

权限：`mes:pro-feedback:update`

请求字段：

- `importRecordId`
- `scheduleOrderId`
- `routeProcessId`
- `processId`
- `feedbackQuantity`
- `remark`

确认导入行归属到排产工单工序。后端校验排产工单未完成、工序在排产启用范围内、数量不超过剩余可报范围，并记录归属审计。

### POST `/mes/pro/feedback-attribution/unassign`

权限：`mes:pro-feedback:update`

撤销错误归属。必须保留原归属审计和撤销原因，撤销后该记录回到待归属或归属异常状态。

## Error Model

- `SCHEDULE_ORDER_PROMISE_DATE_REQUIRED`：承诺交期缺失。
- `SCHEDULE_ORDER_DUPLICATED_WORK_ORDER`：同一生产工单已存在有效排产工单。
- `SCHEDULE_ORDER_WORK_ORDER_FINISHED`：来源生产工单已完成。
- `SCHEDULE_ORDER_WORK_ORDER_FROZEN`：来源生产工单已冻结。
- `SCHEDULE_ORDER_QUANTITY_MISMATCH`：排产工单数量与来源生产工单数量不一致。
- `SCHEDULE_ORDER_ROUTE_MISSING`：产品缺有效工艺路线。
- `SCHEDULE_ORDER_CAPACITY_MISSING`：路线工序缺设备或人工产能。
- `SCHEDULE_ORDER_DIFF_UNRESOLVED`：ERP 差异未处理。
- `SCHEDULE_ORDER_REPORTED_TASK_PROTECTED`：重排试图移动或覆盖已报工任务。
- `FEEDBACK_ATTRIBUTION_REQUIRED`：导入报工未确认归属。
- `FEEDBACK_ATTRIBUTION_CANDIDATE_NOT_FOUND`：找不到可归属的排产工单工序。
- `FEEDBACK_ATTRIBUTION_AMBIGUOUS_PRODUCT_MODEL`：同工艺流程同工序存在多个产品型号候选，需要人工选择。
- `FEEDBACK_ATTRIBUTION_SCHEDULE_ORDER_FINISHED`：选择的排产工单已完成或不可归属。
- `FEEDBACK_ATTRIBUTION_PROCESS_DISABLED`：选择的工序未在排产工序启用范围内。
- `FEEDBACK_ATTRIBUTION_QUANTITY_EXCEEDED`：归属数量超过排产工单工序剩余可报数量。

## Transactions and Idempotency

- ERP 同步以 ERP 工单编码作为唯一键，生产工单同步成功后才能推进同步水位。
- ERP 同步失败不得创建“成功”记录，不得触发后续重排。
- 生成排产工单时以 `tenant_id + work_order_id + effective_status` 做唯一约束，事务内锁定来源生产工单并再次校验。
- 排产数量由后端从生产工单数量写入，禁止信任前端数量。
- 排产工单刷新来源生产工单时记录差异处理轨迹。
- 夜间重排先识别已有非草稿报工的任务，再只替换未报工任务。
- 外部 MES Excel 导入和报工归属必须拆成两个事务边界：导入只保存待归属记录，归属确认才创建或绑定正式报工并更新排产工单进度。
- 未归属导入记录不得作为夜间重排的已报工保护依据。
- 工艺流程和工序不能作为唯一归属键；同一工艺流程同一工序可能关联不同产品型号，归属确认必须以排产工单 ID 和工序 ID 为准。
- 应用排程失败时不得删除原任务后返回成功，必须整体回滚并暴露失败原因。

## Open Questions

- 金蝶 ERP 当前日期往前一年期间过滤字段和最后更新时间字段需要与接口字段确认。
- 夜间 2 点 ERP 同步与夜间重排建议顺序为先同步 ERP，再生成差异，再对可重排排产工单执行重排；最终执行时间需要配置落地。
- 未报工任务夜间重排结果是否自动覆盖原计划，需要产品确认。
- 外部 MES Excel 的任务编码是否稳定可信；如果不可信，后端只能把它作为候选线索，必须由班组长确认归属。
- 外部 MES Excel 的产品型号/规格字段是否稳定可信；如果不可信，后端候选必须使用本系统排产工单的产品型号/规格。
- 超报是否允许由特定权限确认，还是必须阻止。

## Design Blockers

- 新表、唯一约束、权限 SQL 和菜单 SQL 未实现。
- ERP 同步目前存在已同步记录跳过逻辑，后续实现必须改为幂等更新。
- 自动排程当前主要以生产工单 ID 输入，后续需要新增排产工单入口并补齐已报工任务保护测试。
- 现有第三方报工导入服务会自动创建并提交报工，后续实现必须先改为待归属流程，否则排产工单进度会被错误更新。
