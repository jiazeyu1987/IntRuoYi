# Execution Log

## BDD Scenarios

BDD: 工作台班时变更应影响手动重排计划完成日期 -> Given 排产工作台修改班时 / When 对相关排产工单执行手动重排 / Then 重排应使用最新可用产能并回写 `plannedEndTime`。

## Read-Only Evidence

- READONLY: `docs/powershell-memory.md` -> PASS，已确认 Windows PowerShell 与中文 UTF-8 读写门禁。
- READONLY: `docs/experience-index.md` -> PASS，命中 PowerShell 门禁；本次未命中真实 E2E、服务器、发布、备份、恢复或 worktree 高风险门禁。
- READONLY: `yudao-ui-admin-vue3/src/views/mes/pro/scheduleorder/index.vue` -> PASS，排产工单列表“计划完成”列绑定 `row.plannedEndTime`。
- READONLY: `yudao-ui-admin-vue3/src/views/mes/pro/scheduleorder/index.vue` -> PASS，手动重排请求传入 `scheduleOrderIds`、`startTime`、`capacityMode`、`preserveManualLockedTasks`，应用时调用 `ProTaskAutoScheduleApi.replanApply` 后刷新列表。
- READONLY: `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/schedule/MesProAutoScheduleServiceImpl.java` -> PASS，`replanApply` 复用 `applyInternal`，`syncScheduleOrderPlanFields` 会根据最终步骤最大 `endTime` 回写排产工单 `plannedEndTime`。
- READONLY: `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/schedulerworkbench/MesProSchedulerWorkbenchServiceImpl.java` -> PASS，工作台 `saveShiftHoursSetting` 只调用 `workstationMapper.updateAllShiftHours(shiftHours)`。
- READONLY: `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/mysql/md/workstation/MesMdWorkstationMapper.java` -> PASS，`updateAllShiftHours` 只更新 `MesMdWorkstationDO::getShiftHours`。
- READONLY: `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/schedule/MesProAutoScheduleServiceImpl.java` -> PASS，自动排产/重排加载产能时读取 `planShiftService.getPlanShiftListByPlanId`、`capacityPlanMapper.selectListByLineIdsAndDate`，再构建 `shiftWindowsByLineId`。
- READONLY: `ruoyi-vue-pro/yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/service/pro/schedule/MesProScheduleCalendarServiceImpl.java` -> PASS，计划产能覆盖由排程日历班次 `startTime/endTime` 计算 `capacityMinutes`，且已有日期班次产能存在时跳过生成，不会因工作站 `shiftHours` 改动自动重算。

## Root Cause

- 根因不是 `plannedEndTime` 回写缺失；源码中手动重排会回写排产工单计划开始和计划完成。
- 根因是班时配置入口和重排产能入口数据源不一致：
  - 工作台“班时”保存到工作站 `shiftHours`。
  - 手动重排使用排程日历班次 `MesCalPlanShiftDO.startTime/endTime` 和产能计划 `MesProCapacityPlanDO.capacityMinutes`。
  - 已生成的日期班次产能存在时，`generateCapacityPlans` 会以 `EXISTING_CAPACITY` 跳过，不根据工作站班时刷新。
- 因此更换工作台班时后，如果未同步更新排程日历班次窗口或重建对应日期产能计划，手动重排仍使用旧的班次分钟数，最终任务时间不变，排产工单 `plannedEndTime` 也不变。

## Verification

- VERIFICATION: 源码链路检查 -> PASS，已完成只读根因定位。
- RED: `mvn.cmd -pl yudao-module-mes "-Dtest=MesProSchedulerWorkbenchServiceImplTest#saveShiftHoursSetting_shouldUpdateAllWorkstationsAndReturnUnifiedSetting" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，新增接口方法后 `MesProScheduleCalendarServiceImpl` 尚未实现 `refreshPlanCapacityForShiftHours(BigDecimal)`，编译失败。
- GREEN: `mvn.cmd -pl yudao-module-mes "-Dtest=MesProSchedulerWorkbenchServiceImplTest#saveShiftHoursSetting_shouldUpdateAllWorkstationsAndReturnUnifiedSetting,MesProScheduleCalendarServiceImplTest#refreshPlanCapacityForShiftHours_shouldUpdatePrimaryShiftWindowAndFutureCapacityPlans" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，Tests run: 2, Failures: 0, Errors: 0, Skipped: 0。

## Completed Fix

- 工作台 `saveShiftHoursSetting` 增加事务，并在更新工作站 `shiftHours` 后调用排程日历刷新。
- 排程日历刷新从当前模拟日期起，将班时换算为分钟，更新启用产线首个排班班次的 `endTime`，并精确刷新对应产线/班次的已启用未来产能计划 `capacityMinutes`。
- 缺少启用产线、排班计划或班次配置时明确报错，不静默跳过或降级。

## Final Verification

- VERIFICATION: 目标 Maven 单测 -> PASS，工作台保存班时会联动排程日历刷新；10.50 小时被同步为一班 `08:00-18:30` 和 630 分钟产能计划。
- LIMITATION: 未执行真实 E2E、数据库写入或服务器操作；本次验证范围为本地后端单元回归。
