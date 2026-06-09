# 排产工单池 MVP 数据模型

## Purpose and Scope

本设计定义排产工单池 MVP 的核心数据结构、关系、状态和完整性规则。目标是让 ERP 生产订单、MES 生产工单、排产工单、排程任务、外部 MES Excel 导入报工和正式报工之间的职责清晰，避免生产工单或排产工单被未确认数据直接修改。

## Evidence Reviewed

- `mes_pro_work_order`
- `mes_pro_task`
- `mes_pro_task_schedule_ext`
- `mes_pro_feedback`
- `mes_pro_feedback_import_record`
- `mes_pro_route`
- `mes_pro_route_process`
- `mes_dv_machinery_process`
- `mes_md_workstation_worker`
- 需求任务：`doc/tasks/20260609-next-scheduling-requirements`

## Entities

### `mes_pro_schedule_order`

建议字段：

- `id`
- `code`：排产工单编码，建议格式 `SCH-YYYYMMDD-0001`。
- `work_order_id`
- `work_order_code`
- `erp_work_order_code`
- `product_id`
- `product_code`
- `product_name`
- `specification`
- `unit_of_measure`
- `work_order_quantity`
- `scheduled_quantity`
- `request_date`
- `promise_date`
- `priority`
- `route_id`
- `route_code`
- `route_version`
- `schedule_config_version`
- `route_snapshot_json`
- `process_enable_snapshot_json`
- `capacity_snapshot_json`
- `schedule_status`
- `risk_status`
- `diff_status`
- `last_diff_time`
- `last_scheduled_time`
- `remark`
- `tenant_id`
- `creator`
- `create_time`
- `updater`
- `update_time`
- `deleted`

`scheduled_quantity` 必须等于 `work_order_quantity`，由后端写入。

### `mes_pro_schedule_order_diff`

可选但建议本期实现，用于记录生产工单变更对排产工单的影响。

建议字段：

- `id`
- `schedule_order_id`
- `work_order_id`
- `diff_type`
- `field_name`
- `old_value`
- `new_value`
- `resolve_status`
- `resolve_action`
- `resolve_user_id`
- `resolve_time`
- `tenant_id`
- `creator`
- `create_time`
- `updater`
- `update_time`
- `deleted`

### `mes_pro_task_schedule_ext`

后续建议补充 `schedule_order_id`，用于任务反查排产工单。MVP 如暂不加字段，则必须通过 `work_order_id` 反查唯一有效排产工单；如果反查不到唯一排产工单，排产工单入口应失败。

### `mes_pro_feedback_import_record`

现有表已用于第三方报工导入审计，后续建议扩展为报工归属载体。建议补充字段：

- `import_batch_id`
- `source_system`：固定记录外部 MES。
- `raw_work_order_code`
- `raw_task_code`
- `raw_item_code`
- `raw_product_model`
- `raw_specification`
- `raw_process_code`
- `raw_process_name`
- `raw_feedback_time`
- `raw_feedback_user_code`
- `raw_feedback_quantity`
- `attribution_status`：`PENDING`、`ASSIGNED`、`ERROR`、`CANCELLED`。
- `schedule_order_id`
- `route_process_id`
- `process_id`
- `feedback_id`
- `assigned_by`
- `assigned_time`
- `unassigned_by`
- `unassigned_time`
- `attribution_remark`

导入记录在确认归属前不得写入排产工单进度。产品型号/规格字段用于辅助班组长在同工艺流程同工序的多个候选排产工单之间判断归属。

## Relationships

- 一张生产工单只能存在一张有效排产工单。
- 一张排产工单只来源于一张生产工单。
- 排产工单引用产品和工艺路线，并保存进入排产时的路线、排产配置、启用工序和产能快照。
- 排程任务继续关联生产工单、路线和工序；建议新增扩展关联排产工单。
- 外部 MES Excel 导入行先关联导入记录；确认归属后关联排产工单、工序和正式报工。
- 正式报工继续关联任务和生产工单；夜间重排只通过已确认归属的正式报工保护任务。
- 候选归属关系必须展示排产工单产品型号/规格；工艺流程和工序相同不代表产品型号相同。

## State Models

### 排产工单状态

- `PENDING`：待排产。
- `SCHEDULED`：已生成排程。
- `BLOCKED`：缺承诺交期、缺路线、缺产能、ERP 差异等原因阻塞。
- `FINISHED`：来源生产工单已完成或排产工单已完成。

### 差异状态

- `NONE`：无差异。
- `PENDING`：ERP 同步后发现生产工单变化，等待排产员处理。
- `RESOLVED_REFRESHED`：已按生产工单刷新。
- `RESOLVED_KEPT`：已确认保留当前排产。
- `EXCLUDED`：排除本次排产。

### 风险状态

- `OK`
- `MISSING_PROMISE_DATE`
- `MISSING_ROUTE`
- `MISSING_CAPACITY`
- `ERP_DIFF`
- `SOURCE_FINISHED`
- `SOURCE_FROZEN`

### 报工归属状态

- `PENDING`：已导入，等待班组长选择排产工单和工序。
- `ASSIGNED`：已确认归属，已关联排产工单工序和正式报工。
- `ERROR`：无法找到候选、工序不匹配、排产工单已完成或数量超限。
- `CANCELLED`：错误导入或撤销归属后作废。

## Migration Notes

- 新建 `mes_pro_schedule_order` 表。
- 建议为 `tenant_id + work_order_id + deleted + active_flag` 增加唯一约束，保证同一生产工单只有一张有效排产工单。
- 建议为 `code` 增加租户内唯一约束。
- 如新增 `mes_pro_task_schedule_ext.schedule_order_id`，需为历史任务提供可为空迁移，不得臆造历史排产工单。
- 扩展 `mes_pro_feedback_import_record` 时必须保留已有来源文件指纹、工作表、行号和重复导入校验能力。
- 如果正式报工表增加归属来源字段，历史报工字段可为空，不得把历史报工批量伪造为已归属。
- 菜单、权限和字典需随迁移脚本一起提交。

## Data Integrity Rules

- ERP 同步生产工单唯一键是 ERP 工单编码。
- 排产工单数量必须等于来源生产工单数量。
- 排产工单不允许拆分。
- 承诺交期只能在排产工单维护，不能要求 ERP 提供。
- 生产工单变更不得自动覆盖排产工单，必须生成差异。
- 缺路线、缺产能、缺承诺交期不得进入正式排产。
- 外部 MES Excel 导入成功不等于报工归属成功；待归属导入记录不得更新排产工单进度。
- 报工归属不得仅依赖工艺流程和工序；确认写入必须使用班组长选择的排产工单 ID、排产工序 ID 和产品型号/规格上下文。
- 已归属报工必须能追溯到来源 Excel 文件、工作表、行号、归属人和归属时间。
- 已经确认归属的报工任务不得被夜间重排移动、删除或覆盖。
- 未归属报工不得作为夜间重排保护依据。
- 测试和 E2E 只能修改测试租户数据，芋道源码/admin 只允许验证。

## Open Questions

- 排产工单编码最终是否采用 `SCH-YYYYMMDD-0001`，或需要包含产品/车间信息。
- 是否必须本期新增 `mes_pro_task_schedule_ext.schedule_order_id`，还是先通过生产工单唯一有效排产工单反查。
- 未报工任务重排是否自动覆盖原计划。
- 报工归属撤销后是否同步撤销正式报工，或保留正式报工但标记归属失效。
- 超报是否允许特权确认。

## Design Blockers

- 没有排产工单表和唯一约束前，不能保证不拆分和不重复。
- 没有真实测试租户排产数据前，不能完成真实 E2E。
- 金蝶 ERP 同步字段未最终确认前，ERP 水位字段和期间过滤只能作为设计待确认项。
- 现有第三方报工导入逻辑会自动创建并提交报工，未改成待归属前不能作为排产进度来源。
