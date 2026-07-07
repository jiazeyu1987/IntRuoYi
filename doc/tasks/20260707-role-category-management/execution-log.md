# 权限角色分类管理执行日志

BDD: 分类文件夹展示 -> Given 管理员进入权限角色页 When 页面加载完成 Then 左侧显示展厅、批记录、排产、文控、SRM、菜单六个分类文件夹，右侧显示当前分类角色。

BDD: 按分类筛选角色 -> Given 权限角色分别属于展厅和批记录 When 管理员点击展厅分类 Then 列表只返回展厅分类角色且分页总数按该分类计算。

BDD: 角色分类必选 -> Given 管理员新增或编辑权限角色 When 未选择分类提交 Then 后端返回校验失败，前端表单阻止提交并提示分类不能为空。

BDD: 停用分类不可新选 -> Given 某角色分类已停用 When 管理员新建角色选择该分类 Then 后端拒绝保存并提示分类不可用。

BDD: 引用分类不可删除 -> Given 分类下仍存在角色 When 管理员删除该分类 Then 后端拒绝删除并提示分类已被角色引用。

BDD: 配置包分类契约 -> Given 角色配置包包含分类与角色 categoryCode When 导入目标环境 Then 先按 categoryCode 解析分类，缺失分类时 fail fast。

BDD: 历史角色自动归类 -> Given 迁移脚本处理已有 system_role When 角色 code/name/remark 无法命中归类规则 Then 迁移失败并输出未匹配角色清单。

RED: 待执行 -> FAIL, 现有代码缺少 RoleCategoryService、system_role.category_id、配置包 categoryCode 和前端分类树。

RED: .\mvnw.cmd -pl yudao-module-system '-Dtest=RoleCategoryServiceImplTest,RoleServiceImplTest,RoleConfigPackageServiceImplTest' test -> FAIL, 初始实现缺少角色分类服务、角色分类字段、配置包分类契约。

GREEN: .\mvnw.cmd -pl yudao-module-system '-Dtest=RoleCategoryServiceImplTest,RoleServiceImplTest,RoleConfigPackageServiceImplTest' test -> PASS, Tests run: 36, Failures: 0, Errors: 0, Skipped: 0。

GREEN: mvn.cmd -pl yudao-module-system "-Dtest=RoleCategoryServiceImplTest,RoleServiceImplTest,RoleConfigPackageServiceImplTest" test -> PASS, Tests run: 36, Failures: 0, Errors: 0, Skipped: 0。

GREEN: python -X utf8 -m pytest script/tests/test_system_role_category_management_sql.py -q -> PASS, 6 passed in 0.15s。

GREEN: node tests/e2e/system-role-category-static.spec.js -> PASS, system role category static contract。

GREEN: node tests/e2e/system-role-category-static.spec.js -> PASS, 已覆盖分类查询权限种子和迁移未匹配角色结果集输出。

GREEN: NODE_OPTIONS=--max-old-space-size=8192 pnpm.cmd ts:check -> PASS, 首次角色分类前端类型检查通过。

REGRESSION: NODE_OPTIONS=--max-old-space-size=8192 pnpm.cmd ts:check -> FAIL, 阻塞于既有文件 `src/views/mes/pro/edhr-batch/BatchRecordHistoryPage.vue(642,34)` 的 `closedAt` 类型缺失；该文件非本次角色分类改动范围。

GREEN: experience-preflight -> PASS, 本轮未执行服务器写入、真实 E2E、发布、数据库实库写入或 worktree 合并清理；仅进行本机源码、SQL、单元与静态验证。
