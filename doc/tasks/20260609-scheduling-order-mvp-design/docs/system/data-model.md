# 排产工单池 MVP 数据模型

## Purpose and Scope

本设计定义排产工单池 MVP 的核心数据结构、关系、状态和完整性规则。目标是让 ERP 生产订单、MES 生产工单、排产工单、排程任务和报工之间的职责清晰，避免生产工单被排产逻辑直接修改。

## Evidence Reviewed

- `mes_pro_work_order`
- `mes_pro_task`
- `mes_pro_task_schedule_ext`
- `mes_pro_feedback`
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

## Relationships

- 一张生产工单只能存在一张有效排产工单。
- 一张排产工单只来源于一张生产工单。
- 排产工单引用产品和工艺路线，并保存进入排产时的路线、排产配置、启用工序和产能快照。
- 排程任务继续关联生产工单、路线和工序；建议新增扩展关联排产工单。
- 报工继续关联任务和生产工单；夜间重排通过任务报工存在性保护任务。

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

## Migration Notes

- 新建 `mes_pro_schedule_order` 表。
- 建议为 `tenant_id + work_order_id + deleted + active_flag` 增加唯一约束，保证同一生产工单只有一张有效排产工单。
- 建议为 `code` 增加租户内唯一约束。
- 如新增 `mes_pro_task_schedule_ext.schedule_order_id`，需为历史任务提供可为空迁移，不得臆造历史排产工单。
- 菜单、权限和字典需随迁移脚本一起提交。

## Data Integrity Rules

- ERP 同步生产工单唯一键是 ERP 工单编码。
- 排产工单数量必须等于来源生产工单数量。
- 排产工单不允许拆分。
- 承诺交期只能在排产工单维护，不能要求 ERP 提供。
- 生产工单变更不得自动覆盖排产工单，必须生成差异。
- 缺路线、缺产能、缺承诺交期不得进入正式排产。
- 已经报工的任务不得被夜间重排移动、删除或覆盖。
- 测试和 E2E 只能修改测试租户数据，芋道源码/admin 只允许验证。

## Open Questions

- 排产工单编码最终是否采用 `SCH-YYYYMMDD-0001`，或需要包含产品/车间信息。
- 是否必须本期新增 `mes_pro_task_schedule_ext.schedule_order_id`，还是先通过生产工单唯一有效排产工单反查。
- 未报工任务重排是否自动覆盖原计划。

## Design Blockers

- 没有排产工单表和唯一约束前，不能保证不拆分和不重复。
- 没有真实测试租户排产数据前，不能完成真实 E2E。
- 金蝶 ERP 同步字段未最终确认前，ERP 水位字段和期间过滤只能作为设计待确认项。
