BDD: 设备主表与最终版唯一设备集合精确对齐 -> Given 最终版 Excel Sheet1 中的真实设备编码集合 When 执行最终版同步 Then mes_dv_machinery 仅保留这些唯一设备编码且数量等于 31

BDD: 同一设备多工序通过明细表承载 -> Given 同一设备编码在 Excel 中对应多个工序或多个不同产能 When 执行最终版同步 Then 主表只保留唯一设备，完整工序与产能逐行保存到 mes_dv_machinery_process

BDD: 占位符设备不入库 -> Given Excel 行中的设备编码为 `/` When 执行最终版同步 Then 该行不进入设备主表和明细表

RED: mvn -pl yudao-module-mes -am "-Dtest=MesDvMachineryFinalSheetSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test -> FAIL，设备最终版同步服务、明细表与同步入口尚未实现

GREEN: mvn -pl yudao-module-mes -am "-Dtest=MesDvMachineryFinalSheetSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test -> PASS

GREEN: 本地 MySQL 结构调整 -> PASS，mes_dv_machinery_process 已创建，mes_dv_machinery.standard_hourly_capacity 已调整为 decimal(18,6)

GREEN: POST /admin-api/mes/dv/machinery/sync-final-sheet -> PASS，返回主表 31 条、明细 83 条、忽略占位 4 条

GREEN: GET /admin-api/mes/dv/machinery/page?code=A03196 -> PASS，A03196 主表 processName / standardHourlyCapacity 为空
