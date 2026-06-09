# 排产工单池 MVP 配置、安全与部署设计

## Purpose and Scope

本设计定义排产工单池 MVP 的配置项、权限、安全边界、部署顺序和观测要求。目标是保证 ERP 同步、排产工单生成、外部 MES Excel 报工归属、夜间重排和已报工任务保护可审计、可失败、可定位。

## Evidence Reviewed

- `doc/tasks/20260609-next-scheduling-requirements`
- `MesKingdeeProductionOrderSyncServiceImpl`
- `MesProAutoScheduleController`
- `MesProAutoScheduleServiceImpl`
- `ThirdPartyFeedbackImportServiceImpl`
- `docs/server-access.md`
- `docs/login-access.md`
- `docs/release-backup-restore.md`

## Configuration

建议配置项：

- `mes.schedule-order.erp-sync-cron=0 0 2 * * ?`
- `mes.schedule-order.erp-sync-lookback-days=365`
- `mes.schedule-order.nightly-replan-enabled=true`
- `mes.schedule-order.nightly-replan-cron`
- `mes.schedule-order.reported-task-protection-enabled=true`
- `mes.schedule-order.code-prefix=SCH`

夜间调度建议顺序：

1. ERP 同步生产工单。
2. 生成或刷新生产工单与排产工单差异。
3. 对允许重排的排产工单执行夜间重排。
4. 生成看板提示和阻塞问题。

如果 ERP 同步失败，必须停止本轮依赖该同步结果的后续自动重排，不能用旧数据静默继续。

## Secrets

- ERP 接口凭证继续走现有配置，不在排产工单模块新增明文密钥。
- 日志不得输出 ERP 密钥、数据库密码或用户密码。
- 排产任务日志可输出 ERP 工单编码、MES 工单编码、排产工单编码和失败原因。

## Permissions

建议权限点：

- `mes:pro-schedule-order:query`
- `mes:pro-schedule-order:create`
- `mes:pro-schedule-order:update`
- `mes:pro-schedule-order:delete`
- `mes:pro-schedule-order:schedule`
- `mes:pro-schedule-order:diff`
- `mes:pro-feedback-attribution:query`
- `mes:pro-feedback-attribution:update`

排产相关信息允许有权限用户直接修改，不走审批；因此权限粒度必须可配置，修改动作必须保留操作日志。

## Security Controls

- 所有查询和写入必须按 `tenant_id` 隔离。
- 前端不得传入或修改排产数量。
- 后端不得通过 mock、默认成功或静默忽略方式掩盖缺 ERP 字段、缺路线、缺产能、缺承诺交期。
- 处理 ERP 差异必须记录操作人、操作时间和处理动作。
- 外部 MES Excel 导入后必须记录来源文件、工作表、行号和导入人；确认归属时必须记录归属人、归属时间、排产工单和工序。
- 未归属报工不得更新排产工单进度，不得作为夜间重排保护依据。
- 夜间重排必须在写入前检测已报工任务，发现要覆盖已报工任务时失败并记录阻塞。
- E2E 和调试不得修改芋道源码/admin 租户数据。

## Deployment

建议发布顺序：

1. 发布数据库迁移：排产工单表、差异表、权限、菜单、字典。
2. 发布后端：排产工单 API、ERP 同步幂等更新、报工导入待归属、报工归属确认、排程入口、已归属报工任务保护。
3. 发布前端：排产工单池菜单和页面。
4. 配置夜间同步和重排开关，先在测试租户验证。
5. 使用真实测试租户数据做 E2E。
6. 验证通过后再考虑正式环境发布。

## Observability

需要记录以下日志或统计：

- ERP 同步开始、结束、成功数量、更新数量、失败数量、水位推进情况。
- 排产工单生成数量、重复拒绝数量、缺交期数量、缺路线数量、缺产能数量。
- 差异生成数量、处理数量、未处理数量。
- 外部 MES Excel 导入批次数、导入行数、待归属数量、归属成功数量、归属异常数量。
- 夜间重排输入排产工单数量、已保护任务数量、重排任务数量、失败原因。
- 已报工任务保护触发时记录排产工单、生产工单、任务和报工编号。

## Open Questions

- 夜间重排 cron 具体时间需与 ERP 晚上 2 点同步错开。
- 运维是否需要单独的手动补偿按钮，用于 ERP 同步失败后的人工重跑。
- 排产工单修改是否需要增加独立业务审计页，还是复用系统操作日志。

## Design Blockers

- 未确认 ERP 最后更新时间字段和同步失败重试策略前，不能实现最终同步水位。
- 未配置权限和菜单前，排产员无法通过真实前端路径进入。
- 未有测试租户真实数据前，不能完成上线前 E2E。
