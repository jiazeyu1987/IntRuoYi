# 执行日志：发布当前系统到测试服务器并覆盖测试数据

BDD: full test publish overwrites remote runtime -> Given 用户要求将当前本地系统连同数据一起发布到测试服务器 When 执行 `publish-int-ruoyi-to-test` 默认模式 Then 测试服务器的前后端运行镜像、MySQL `ruoyi-vue-pro` 数据库和 MinIO `yudao` 桶内容都必须被当前本地系统覆盖

BDD: test runtime stays healthy after overwrite publish -> Given 测试服务器数据和镜像会被当前本地系统覆盖 When 发布完成 Then `172.30.30.58:48081/actuator/health` 必须返回健康状态且 `172.30.30.58:8081/` 必须可访问

GREEN: cmd /c D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\deploy\show-int-ruoyi-test-status.bat -> PASS, 发布前测试环境运行目录存在，`intruoyi-frontend`、`intruoyi-backend`、`intruoyi-mysql`、`intruoyi-redis` 均在运行，前后端 HTTP 检查为 `200`

BLOCKED: 用户切换到更高优先级的数据核对问题 -> FAIL, 需先确认当前后端数据源以及 `芋道源码` 租户下展厅产品信息是否真实缺失，因此本任务暂停在发布前预检阶段，未执行测试服务器全量覆盖发布
