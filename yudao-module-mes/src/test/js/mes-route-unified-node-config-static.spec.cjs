const fs = require('fs')
const path = require('path')
const assert = require('assert')

const repoRoot = path.resolve(__dirname, '../../../../..')
const read = (relativePath) => fs.readFileSync(path.join(repoRoot, relativePath), 'utf8')

const routeList = read('yudao-ui-admin-vue3/src/views/mes/pro/route/index.vue')
const routeEditPage = read('yudao-ui-admin-vue3/src/views/mes/pro/route/RouteEditPage.vue')
const routeFormContent = read('yudao-ui-admin-vue3/src/views/mes/pro/route/RouteFormContent.vue')
const flowGraphDesigner = read('yudao-ui-admin-vue3/src/views/mes/pro/route/RouteFlowGraphDesigner.vue')
const flowConfigPanel = read('yudao-ui-admin-vue3/src/views/mes/pro/route/RouteFlowConfigPanel.vue')

assert.doesNotMatch(routeList, /label="排产配置"/, '路线列表不能再展示独立排产配置列。')
assert.doesNotMatch(routeList, /label="批记录配置"/, '路线列表不能再展示独立批记录配置列。')
assert.doesNotMatch(routeList, /scheduleRouteEnabled/, '路线列表列配置不能再包含 scheduleRouteEnabled。')
assert.doesNotMatch(routeList, /batchRouteEnabled/, '路线列表列配置不能再包含 batchRouteEnabled。')
assert.doesNotMatch(routeList, /['"]schedule-config['"]/, '路线列表不能再跳转到旧排产配置页签。')
assert.doesNotMatch(routeList, /['"]batch-record-config['"]/, '路线列表不能再跳转到旧批记录配置页签。')
assert.doesNotMatch(flowConfigPanel, /executionMode|SEQUENTIAL|PARALLEL|执行模式/, '节点属性前端不能再保存或展示旧批记录执行模式。')

assert.doesNotMatch(routeEditPage, /schedule-config|batch-record-config/, '编辑页旧 tab 参数必须统一落到 flow。')
assert.doesNotMatch(routeFormContent, /label="排产配置"|label="批记录配置"/, '编辑页不能再注册独立配置页签。')
assert.doesNotMatch(routeFormContent, /RouteFlowConfigPanel/, '独立配置面板不能再由编辑页页签挂载。')

assert.match(flowGraphDesigner, /data-flow-node-config="schedule"/, '关系图节点属性必须承载排产属性块。')
assert.match(flowGraphDesigner, /data-flow-node-config="batch-record"/, '关系图节点属性必须承载批记录属性块。')
assert.match(flowGraphDesigner, /config-type="SCHEDULE"[\s\S]*target-only/, '排产属性必须以选中节点为目标保存。')
assert.match(flowGraphDesigner, /config-type="BATCH"[\s\S]*target-only/, '批记录属性必须以选中节点为目标保存。')

assert.match(flowConfigPanel, /route-flow-config-panel--target/, '节点属性模式必须使用紧凑目标样式。')
assert.match(flowConfigPanel, /label="班次产能"/, '排产节点属性必须以班次产能作为唯一产能输入。')
assert.doesNotMatch(flowConfigPanel, /label="有限产能\(h\)"/, '前端不能再把有限产能展示成小时产能输入。')
assert.doesNotMatch(flowConfigPanel, /label="班次小时"/, '白班夜班和班次小时不属于路线节点配置入口。')
assert.doesNotMatch(flowConfigPanel, /SchedulerWorkbenchApi|getPolicySettings|defaultScheduleCapacityMode/, '排产规则和工作台默认值不应残留在路线节点配置前端。')
assert.doesNotMatch(flowConfigPanel, /formulaTime|FORMULA_SAMPLE_QUANTITY|1000产品制作时间/, '无限产能公式配置不应残留在前端节点属性。')
assert.doesNotMatch(flowConfigPanel, /<el-option label="无限" value="INFINITE_FORMULA"/, '前端暂不展示无限产能模式。')
assert.doesNotMatch(flowConfigPanel, /label="执行模式"/, '前端不再展示旧批记录执行模式。')
assert.doesNotMatch(flowConfigPanel, /placeholder="槽位"/, '前端不再展示批记录槽位。')
assert.doesNotMatch(flowConfigPanel, /placeholder="校验策略"/, '前端不再展示校验策略。')
for (const recordType of ['MAIN', 'LOSS_REPORT', 'PROCESS_INSPECTION', 'PARAMETER_RECORD']) {
  assert.match(
    flowConfigPanel,
    new RegExp(`formSlotType:\\s*['"]${recordType}['"]`),
    `节点属性必须提供 ${recordType} 记录类型绑定入口。`
  )
}
assert.match(flowConfigPanel, /:data-flow-record-type="binding\.formSlotType"/, '记录类型行必须向页面暴露稳定测试属性。')
assert.doesNotMatch(
  flowConfigPanel,
  /batchRecordReportId:\s*report\.batchRecordReportId,[\s\S]{0,260}recordCategory:/,
  '前端保存批记录节点属性不能再提交隐藏记录类型。'
)
assert.doesNotMatch(
  flowConfigPanel,
  /batchRecordReportId:\s*report\.batchRecordReportId,[\s\S]{0,260}validationProfile:/,
  '前端保存批记录节点属性不能再提交隐藏校验策略。'
)
assert.doesNotMatch(
  flowConfigPanel,
  /batchRecordReportId:\s*report\.batchRecordReportId,[\s\S]{0,260}formSlotType:/,
  '前端保存批记录节点属性不能用旧单表单写法提交隐藏槽位。'
)
assert.match(
  flowConfigPanel,
  /formSlotType:\s*binding\.formSlotType/,
  '前端应按记录类型绑定表单，内部仅把记录类型映射到后端兼容字段。'
)

console.log('mes-route-unified-node-config-static PASS')
