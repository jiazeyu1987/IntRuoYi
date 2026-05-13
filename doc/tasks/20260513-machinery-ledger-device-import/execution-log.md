BDD: 设备台账完整导入造影导管设备信息 -> Given 用户提供设备编码、车间现场设备名称、工序名称、设备标准小时产能 When 执行设备台账导入 Then 系统必须完整保存并在设备台账列表中可查询这些设备信息且不丢失任何业务字段

RED: mvn -pl yudao-module-mes -am "-Dtest=MesDvMachineryServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test -> FAIL, 设备台账后端模型尚未支持 processName / standardHourlyCapacity

GREEN: mvn -pl yudao-module-mes -am "-Dtest=MesDvMachineryServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test -> PASS

GREEN: 执行 sql/mysql/20260513_mes_dv_machinery_extend.sql -> PASS，mes_dv_machinery 新增 process_name / standard_hourly_capacity

GREEN: 统一默认车间确认 -> PASS，使用 AUTO-WSHOP / AutoScheduleWorkshop

GREEN: 默认设备类型补建 -> PASS，创建 DEFAULT-MACHINERY-TYPE / 默认设备类型

GREEN: POST /admin-api/mes/dv/machinery/import -> PASS，createCodes=40，failureCodes=0

GREEN: GET /admin-api/mes/dv/machinery/page?code=B09528 -> PASS，返回 自动上料磨削 / 造影导管磨削 / 180.0

GREEN: mvn -pl yudao-server -am "-Dmaven.test.skip=true" package -> PASS

GREEN: 下载导入模板并检查首行表头 -> PASS，工序名称 / 设备标准小时产能 为正常中文

GREEN: Playwright 打开设备台账并查看 B09528 详情 -> PASS，输入值包含 B09528 / 自动上料磨削 / 造影导管磨削 / 180.00
