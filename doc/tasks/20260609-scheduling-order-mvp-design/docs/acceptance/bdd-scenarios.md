# 排产工单池 MVP BDD 场景

## Purpose and Scope

本文件定义排产工单池 MVP 的可观察业务行为。场景覆盖 ERP 同步、生产工单转排产工单、排产数量约束、承诺交期、ERP 差异、排程入口、外部 MES Excel 报工归属、夜间重排和已报工任务保护。

## Evidence Reviewed

- `docs/system/frontend-design.md`
- `docs/system/backend-api-design.md`
- `docs/system/data-model.md`
- `doc/tasks/20260609-next-scheduling-requirements/docs/product/prd.md`
- `doc/tasks/20260609-next-scheduling-requirements/docs/product/acceptance-criteria.md`

## Feature Scenarios

### BDD: 生产工单生成唯一排产工单

Given ERP 已同步一张未完成生产工单，且该生产工单尚无有效排产工单
When 排产员在排产工单池选择该生产工单并填写承诺交期
Then 系统生成一张排产工单，排产数量等于生产工单数量，并记录来源生产工单和 ERP 工单编码。

### BDD: 排产工单承接排产决策

Given 生产工单数量、需求日期和状态来自 ERP
When 排产员维护排产工单承诺交期、优先级和备注
Then 系统只更新排产工单排产字段，不反写 ERP 来源字段。

### BDD: ERP 夜间同步只更新生产工单

Given 每天晚上 2 点触发 ERP 同步
When ERP 返回当前日期往前一年期间的生产订单
Then 系统按 ERP 工单编码幂等新增或更新生产工单，并对影响已有排产工单的变化生成差异提示。

### BDD: 排产工单进入排程预览

Given 排产工单存在承诺交期、有效路线和完整产能
When 排产员选择排产工单并进入排程预览
Then 系统按排产工单数量、承诺交期、优先级和资源快照返回排程预览。

### BDD: 夜间重排保护已报工任务

Given 已存在排程任务，且部分任务已有非草稿报工
When 夜间重排执行
Then 系统保持已报工任务不动，只对未报工任务执行重排。

### BDD: 外部 MES Excel 报工导入后待归属

Given 班组长从外部 MES 导出报工 Excel
When 班组长在本系统导入该 Excel
Then 系统生成待归属报工，并且不更新排产工单进度。

### BDD: 班组长确认报工归属

Given 系统存在待归属报工和未完成排产工单
When 班组长选择排产工单及该排产工单中的工序并确认归属
Then 系统更新对应排产工单工序进度，并记录来源 Excel 行、归属人和归属时间。

### BDD: 同工艺流程同工序多产品型号必须人工选择

Given 待归属报工只能按工艺流程和工序匹配候选
When 系统找到多个不同产品型号的候选排产工单
Then 系统展示产品型号/规格和排产工单编号，并要求班组长人工选择。

## Failure Scenarios

### BDD: 缺承诺交期拒绝生成

Given ERP 生产工单未生成排产工单
When 排产员未填写承诺交期就点击生成排产工单
Then 系统拒绝生成并提示承诺交期必填。

### BDD: 重复生产工单拒绝生成

Given 一张生产工单已存在有效排产工单
When 排产员再次选择该生产工单生成排产工单
Then 系统拒绝生成，并展示已有排产工单编号。

### BDD: 排产数量不一致拒绝保存

Given 排产工单来源生产工单数量为 100
When 前端或接口请求试图保存排产数量为 80
Then 系统拒绝保存并提示排产数量必须等于生产工单数量。

### BDD: 缺路线或缺产能拒绝排程

Given 排产工单缺有效路线或工序产能配置
When 排产员进入排程预览或应用排程
Then 系统拒绝进入正式排产，并提示缺失项和维护入口。

### BDD: 报工归属无候选保持异常

Given 外部 MES Excel 报工行无法匹配任何未完成排产工单工序
When 班组长打开该待归属报工
Then 系统标记归属异常并提示原因，不自动创建排产工单或自动归属。

## Boundary Scenarios

### BDD: ERP 状态只映射完成和未完成

Given ERP 返回多个业务状态
When 同步服务处理订单状态
Then MES 排产只使用已完成或未完成两类状态，其他 ERP 状态不参与排产判断。

### BDD: ERP 同步失败不推进水位

Given ERP 同步任务开始执行
When 同步过程中出现必填字段缺失或接口失败
Then 系统记录失败并不推进成功同步水位，也不触发依赖本轮同步的夜间重排。

### BDD: 有权限用户直接修改排产字段

Given 用户拥有排产工单更新权限
When 用户修改承诺交期、优先级或备注
Then 系统直接保存并记录操作日志，不进入审批流。

### BDD: 未归属报工不参与夜间重排保护

Given 外部 MES Excel 报工已导入但仍处于待归属状态
When 夜间重排执行
Then 系统不把该导入记录当作已报工任务保护依据，并在看板提示待归属。

## Open Questions

- 未报工任务重排结果是否自动覆盖原未报工计划。
- 夜间 ERP 同步和夜间重排的最终 cron 先后顺序。
- 外部 MES Excel 的任务编码是否可信；若不可信，只作为推荐候选线索。
- 外部 MES Excel 的产品型号/规格字段是否可信；候选展示必须以本系统排产工单产品型号/规格为准。

## Test Blockers

- 缺少真实测试租户生产工单、路线、产能和报工数据时，E2E 不能通过。
- 排产工单表和 API 未实现前，BDD 只能作为 RED 预期。
- 第三方报工导入仍自动提交时，报工归属相关 BDD 必须保持 RED。
