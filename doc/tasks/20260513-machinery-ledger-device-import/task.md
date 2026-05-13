# Task: 设备台账导入造影导管设备信息

## Goal

将用户提供的 40 条造影导管设备信息导入到 MES 设备台账，并正式扩展设备台账以支持 `工序名称` 和 `设备标准小时产能`。

## Scope

- 扩展后端设备台账实体、请求/响应模型、Excel 导入模型。
- 扩展 MySQL 基线脚本与本地库表结构。
- 扩展设备台账前端列表、详情/编辑表单和 API 类型。
- 使用统一默认主数据完成真实导入并验证结果。

## Milestones

- [x] M1: 检查并记录当前任务文档。
- [x] M2: 确认现有设备台账模型与导入能力缺口。
- [x] M3: 按严格 TDD 添加并通过后端针对性测试。
- [x] M4: 完成数据库结构扩展。
- [x] M5: 完成前后端字段扩展。
- [x] M6: 创建统一默认设备类型并执行真实导入。
- [ ] M7: 按仓库整理并提交当前任务改动。

## Default Values Used

- 统一默认车间：`AUTO-WSHOP / AutoScheduleWorkshop`
  来源：系统现有唯一车间主数据
- 统一默认设备类型：`DEFAULT-MACHINERY-TYPE / 默认设备类型`
  原因：系统中原本没有任何设备类型主数据，无法从现有数据直接选取
- 统一默认设备状态：`2`
  含义：生产中

## Current Status

已完成实现与验证，待整理并提交当前任务改动。

## Final Verification

- 后端单测通过：
  `mvn -pl yudao-module-mes -am "-Dtest=MesDvMachineryServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- 后端打包通过：
  `mvn -pl yudao-server -am "-Dmaven.test.skip=true" package`
- 本地库结构已更新：
  `mes_dv_machinery` 新增 `process_name`、`standard_hourly_capacity`
- 模板表头修复通过：
  下载模板首行已为
  `设备编码 / 设备名称 / 品牌 / 规格型号 / 设备类型编码 / 所属车间编码 / 工序名称 / 设备标准小时产能 / 设备状态 / 备注`
- 真实导入通过：
  创建设备台账记录 40 条，分页接口返回 `total = 40`
- 接口抽样验证通过：
  `B09528` 返回
  `name=自动上料磨削`
  `machineryTypeName=默认设备类型`
  `workshopName=AutoScheduleWorkshop`
  `processName=造影导管磨削`
  `standardHourlyCapacity=180.0`
  `status=2`
- Playwright 前端验证通过：
  在 `http://localhost:8081/mes/dv/machinery` 搜索并打开 `B09528` 详情，表单输入值中可见
  `B09528 / 自动上料磨削 / 造影导管磨削 / 180.00`
