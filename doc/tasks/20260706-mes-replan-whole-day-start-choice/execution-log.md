# 执行日志：MES 手动重排今天/明天整天重排

## BDD
- BDD: 应用重排选择今天整天重排 -> Given 已选择可重排排产工单 / When 用户点击应用重排并选择从今天开始 / Then 系统从今天日期锚点重新检查、预览并应用，任务不再按当前剩余分钟切分。
- BDD: 应用重排选择明天整天重排 -> Given 已选择可重排排产工单 / When 用户点击应用重排并选择从明天开始 / Then 系统从明天日期锚点重新检查、预览并应用，生成任务不得早于明天可用班次。
- BDD: 应用前重算发现阻断 -> Given 用户选择今天或明天后排产前检查或预览存在阻断 / When 确认应用 / Then 系统停止写入并展示真实阻断错误。

## Evidence
- GREEN: experience-preflight -> PASS, 已读取 `docs/powershell-memory.md`、`docs/login-access.md`、`D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`，真实 E2E 前将先运行官方登录前置。
- BLOCKER: task-switch -> 因用户切换到“展厅导入导出合并产品主数据”新任务，本任务暂停在 RED 测试前；影响是该 MES 今天/明天整天重排需求尚未交付，后续恢复时必须继续 BDD/TDD。
