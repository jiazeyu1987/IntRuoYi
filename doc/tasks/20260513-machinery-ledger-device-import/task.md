# Task: 对齐设备台账到球囊扩张导管工序最终版

## Goal

以 `D:\ocr2\resource\球囊扩张导管工序(1).xlsx` 的 `Sheet1` 为唯一事实来源，重建设备台账主表与设备-工序明细，确保设备主表与最终版唯一真实设备编码集合完全一致，不多不少。

## Milestones

- [x] M1: 确认最终版 Excel 结构与当前设备台账现状。
- [x] M2: 锁定唯一设备、占位符 `/`、产能反算与主表回填规则。
- [x] M3: 按严格 TDD 实现后端新明细表、同步逻辑与查询接口。
- [x] M4: 扩展前端详情页工序明细展示。
- [x] M5: 用最终版 Excel 执行真实同步并验证主表设备数等于 31、明细数等于 83。
- [ ] M6: 整理并提交当前任务改动。

## Locked Decisions

- 主表按唯一设备编码对齐。
- `/` 为占位符，忽略，不入主表、不入明细表。
- `10.5小时日产能` 按 `设备标准小时产能 = 10.5小时日产能 / 10.5 / 设备数量` 反算。
- 同一设备若存在多个不同工序或多个不同小时产能，主表 `processName` / `standardHourlyCapacity` 置空，完整信息仅保留在明细表。
- 默认车间固定为 `AUTO-WSHOP / AutoScheduleWorkshop`。
- 默认设备类型固定为 `DEFAULT-MACHINERY-TYPE / 默认设备类型`，不存在则自动创建。
- 默认设备状态固定为 `2`（生产中）。

## Current Status

已完成实现与真实同步验证，待整理并提交当前任务改动。

## Final Verification

- Excel `Sheet1` 共 87 行设备使用记录。
- 去掉占位符 `/` 后，有效设备使用行数为 83。
- 去掉占位符后，唯一真实设备编码数为 31。
- 真实同步接口验证通过：
  `POST /admin-api/mes/dv/machinery/sync-final-sheet`
  返回：
  `excelEffectiveRowCount=83`
  `ignoredPlaceholderRowCount=4`
  `machineryCount=31`
  `processDetailCount=83`
  `createdCount=31`
  `updatedCount=0`
  `deletedCount=40`
- 主表分页接口验证通过：
  `GET /admin-api/mes/dv/machinery/page?pageNo=1&pageSize=200`
  返回 `total = 31`
- 多工序设备接口抽样验证通过：
  `A03196`
  `name=激光焊接机`
  `processName=null`
  `standardHourlyCapacity=null`
  `设备工序明细数=8`
- 打包验证通过：
  `mvn -pl yudao-server -am "-Dmaven.test.skip=true" package`
