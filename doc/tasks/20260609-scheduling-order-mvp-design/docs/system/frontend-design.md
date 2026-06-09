# 排产工单池 MVP 前端设计

## Purpose and Scope

本设计定义排产工单池 MVP 的前端入口、页面结构和交互边界。页面目标是让排产员从 ERP 同步来的生产工单中筛选订单，填写承诺交期，生成唯一排产工单，并把排产工单送入现有排程预览和排程日历链路。

本期不复制生产工单、工艺路线、资源大表、排程日历、生产任务和生产报工功能；只提供排产工单池页面、差异提示、风险入口和跳转。

## Evidence Reviewed

- `doc/tasks/20260609-next-scheduling-requirements/docs/product/prd.md`
- `doc/tasks/20260609-next-scheduling-requirements/docs/product/user-flows.md`
- `doc/tasks/20260609-next-scheduling-requirements/docs/product/acceptance-criteria.md`
- `yudao-ui-admin-vue3/src/api/mes/pro/workorder/index.ts`
- `yudao-ui-admin-vue3/src/api/mes/pro/task/autoSchedule/index.ts`
- `yudao-ui-admin-vue3/src/api/mes/pro/scheduleCalendar/index.ts`
- `yudao-ui-admin-vue3/src/views/mes/pro/task`
- `yudao-ui-admin-vue3/src/views/mes/pro/route`
- `yudao-ui-admin-vue3/src/views/mes/pro/schedule-calendar`
- `yudao-ui-admin-vue3/src/views/mes/pro/feedback`

## Pages and Routes

- 新增页面：`src/views/mes/pro/schedule-order/index.vue`
- 新增 API：`src/api/mes/pro/scheduleOrder/index.ts`
- 建议路由路径：`/mes/pro/schedule-order`
- 建议菜单名称：`排产工单池`
- 建议菜单位置：`MES系统` 下，靠近 `排产员工作台`、`生产工单`、`排程日历`、`生产任务`。

页面分为三块：

- 筛选区：日期范围、产品、规格、ERP 工单编码、生产工单状态、排产状态、路线状态、产能状态、差异状态。
- 来源生产工单区：展示可转排产的生产工单，支持勾选、填写承诺交期、生成排产工单。
- 排产工单区：展示已生成排产工单，支持编辑承诺交期、优先级、排产备注、查看差异、进入排程预览。

## Components

- `ScheduleOrderFilter`：统一承接筛选条件，避免页面上出现多个口径不同的过滤区。
- `SourceWorkOrderSelector`：展示 ERP 同步生产工单，允许选择未完成且未生成有效排产工单的订单。
- `ScheduleOrderTable`：展示排产工单池，排产数量只读，来源生产工单数量同步展示。
- `ScheduleOrderEditDrawer`：维护承诺交期、优先级、排产备注、是否进入本次排产；不提供修改排产数量输入框。
- `ScheduleOrderDiffPanel`：展示 ERP 生产工单变更与排产工单当前快照差异。
- `ScheduleOrderRiskTags`：展示缺路线、缺产能、缺承诺交期、ERP 差异、已完成来源等风险。
- `ScheduleOrderActions`：提供进入工艺路线、资源维护、排程预览、排程日历、生产任务和生产报工的导航。

## State and Data Flow

1. 页面加载时请求排产工单分页和可转排产的生产工单分页。
2. 排产员选择生产工单并填写承诺交期。
3. 前端调用生成接口，后端校验生产工单唯一、未完成、未冻结、承诺交期必填、排产数量等于生产工单数量。
4. 生成成功后刷新排产工单池，不在前端自行拼装成功数据。
5. 排产员编辑承诺交期、优先级或排产备注后，后端返回最新排产工单快照。
6. 进入排程预览时，前端传排产工单 ID 列表；后端根据排产工单反查生产工单、路线和产能。
7. 预览成功后跳转现有排程日历或生产任务页面查看结果。

## Error States

- 缺承诺交期：禁止生成排产工单，提示“请填写承诺交期”。
- 重复生成：提示已有排产工单编号和状态，不提供拆分入口。
- 来源生产工单已完成：禁止生成或继续排产。
- 来源生产工单被冻结：禁止生成或进入排产。
- 缺工艺路线：展示阻塞标签并提供工艺路线入口。
- 缺设备或人工产能：展示阻塞标签并提供资源维护入口。
- ERP 差异未处理：展示差异入口，由排产员选择手动刷新排产工单或保留当前快照。
- 夜间重排涉及已报工任务：前端只展示保护结果，不提供移动已报工任务的操作入口。

## Accessibility and Responsive Behavior

- 关键动作使用明确按钮文本：`生成排产工单`、`进入排程预览`、`查看差异`、`维护资源`。
- 表格风险字段使用文字加状态色，不只依赖颜色。
- 抽屉和弹窗关闭前保留未保存提示。
- 窄屏下筛选区折叠，排产工单表优先显示工单编码、产品、数量、承诺交期、状态和操作。

## Open Questions

- ERP “当前日期往前一年期间”的过滤字段由金蝶接口按哪个业务日期提供，需要在接口设计中确认。
- 夜间 ERP 同步与夜间重排的准确先后顺序需要固定为调度配置。
- 未报工任务夜间重排结果是否自动覆盖原未报工计划，还是先生成待确认预览，需要产品最终确认。

## Design Blockers

- 排产工单菜单和权限点需要写入菜单 SQL。
- 排产工单后端接口未实现前，前端页面不能接入真实数据。
- 缺测试租户真实生产工单、路线、产能和报工数据时，不能完成真实 E2E。
