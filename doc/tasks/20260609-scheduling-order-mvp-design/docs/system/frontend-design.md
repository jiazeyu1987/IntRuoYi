# 排产工单池 MVP 前端设计

## Purpose and Scope

本设计定义排产工单池 MVP 的前端入口、页面结构和交互边界。页面目标是让排产员从 ERP 同步来的生产工单中筛选订单，填写承诺交期，生成唯一排产工单，并把排产工单送入现有排程预览和排程日历链路。

本期不复制生产工单、工艺路线、资源大表、排程日历、生产任务和生产报工功能；只提供排产工单池页面、差异提示、风险入口和跳转。生产报工侧需复用现有第三方 Excel 导入入口，但导入后进入待归属确认，不直接更新排产工单进度。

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
- `yudao-ui-admin-vue3/src/views/mes/pro/feedback/ThirdPartyFeedbackImportForm.vue`
- `yudao-ui-admin-vue3/src/api/mes/pro/feedback/index.ts`

## Pages and Routes

- 新增页面：`src/views/mes/pro/schedule-order/index.vue`
- 新增 API：`src/api/mes/pro/scheduleOrder/index.ts`
- 生产报工补充页面或页签：`src/views/mes/pro/feedback/FeedbackAttributionList.vue`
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
- `FeedbackAttributionList`：展示外部 MES Excel 导入后的待归属报工，支持班组长选择排产工单和工序。
- `FeedbackAttributionDrawer`：显示原始 Excel 行信息、系统推荐候选、排产工单工序选择和归属确认；候选必须展示产品型号/规格、产品编码、排产工单编号、工艺流程和工序。

## State and Data Flow

1. 页面加载时请求排产工单分页和可转排产的生产工单分页。
2. 排产员选择生产工单并填写承诺交期。
3. 前端调用生成接口，后端校验生产工单唯一、未完成、未冻结、承诺交期必填、排产数量等于生产工单数量。
4. 生成成功后刷新排产工单池，不在前端自行拼装成功数据。
5. 排产员编辑承诺交期、优先级或排产备注后，后端返回最新排产工单快照。
6. 进入排程预览时，前端传排产工单 ID 列表；后端根据排产工单反查生产工单、路线和产能。
7. 预览成功后跳转现有排程日历或生产任务页面查看结果。
8. 班组长在生产报工页面导入外部 MES Excel 后，页面刷新待归属报工列表。
9. 班组长打开待归属报工，查看候选排产工单的产品型号/规格、产品编码、工艺流程和工序，选择未完成排产工单和排产工序。
10. 后端校验通过后返回已归属状态，排产工单进度和看板基于已归属报工刷新。

## Error States

- 缺承诺交期：禁止生成排产工单，提示“请填写承诺交期”。
- 重复生成：提示已有排产工单编号和状态，不提供拆分入口。
- 来源生产工单已完成：禁止生成或继续排产。
- 来源生产工单被冻结：禁止生成或进入排产。
- 缺工艺路线：展示阻塞标签并提供工艺路线入口。
- 缺设备或人工产能：展示阻塞标签并提供资源维护入口。
- ERP 差异未处理：展示差异入口，由排产员选择手动刷新排产工单或保留当前快照。
- 夜间重排涉及已报工任务：前端只展示保护结果，不提供移动已报工任务的操作入口。
- 报工未归属：显示待归属状态，不在排产工单进度中计入数量。
- 报工归属无候选：显示归属异常，提示缺排产工单、工序不匹配或排产工单已完成。
- 同工艺流程同工序多产品型号候选：候选列表必须突出产品型号/规格，禁止默认选中第一条。
- 报工归属超量：阻止确认，提示当前工序剩余可报数量和本次报工数量。

## Accessibility and Responsive Behavior

- 关键动作使用明确按钮文本：`生成排产工单`、`进入排程预览`、`查看差异`、`维护资源`。
- 表格风险字段使用文字加状态色，不只依赖颜色。
- 抽屉和弹窗关闭前保留未保存提示。
- 窄屏下筛选区折叠，排产工单表优先显示工单编码、产品、数量、承诺交期、状态和操作。

## Open Questions

- ERP “当前日期往前一年期间”的过滤字段由金蝶接口按哪个业务日期提供，需要在接口设计中确认。
- 夜间 ERP 同步与夜间重排的准确先后顺序需要固定为调度配置。
- 未报工任务夜间重排结果是否自动覆盖原未报工计划，还是先生成待确认预览，需要产品最终确认。
- 外部 MES Excel 中的任务编码是否可信；前端不能默认任务编码等于排产工单归属，只能作为候选推荐。
- 外部 MES Excel 是否稳定提供产品型号/规格；如不提供，前端必须展示本系统排产工单的产品型号/规格供班组长判断。

## Design Blockers

- 排产工单菜单和权限点需要写入菜单 SQL。
- 排产工单后端接口未实现前，前端页面不能接入真实数据。
- 缺测试租户真实生产工单、路线、产能和报工数据时，不能完成真实 E2E。
- 现有 `ThirdPartyFeedbackImportForm.vue` 文案和返回结果仍描述自动提交，后续实现必须调整为导入后待归属。
