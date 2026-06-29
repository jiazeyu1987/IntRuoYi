BDD: 测试服缺少车间主任历史角色时仍可升级 -> Given tenant 1 已存在排产员目标用户与智能排产菜单基线但缺少车间主任角色 When 执行角色范围迁移 SQL Then SQL 应补齐正式车间主任角色并继续收敛菜单权限，而不是直接因缺角色失败。
BDD: 角色分配迁移复用角色范围迁移结果 -> Given 角色范围迁移已确保排产员/车间主任/班组长角色存在 When 执行账号角色分配 SQL Then zhaojie 绑定排产员，guliya/wuxiaolei/zhangjiayi 绑定车间主任，并保持幂等。
BDD: 发布链路只接受已提交修复 -> Given 测试服 publish-test 真实执行 required SQL When 重新构建并部署同一 releaseTag 闭环 Then required SQL 不再因缺少 mes_workshop_director 历史基线而阻塞。
GREEN: previous-task-check -> PASS，最近相关后端任务 `20260629-mes-smart-scheduling-role-scope-check` 已 COMPLETED，本次以独立发布兼容修复继续处理。
GREEN: experience-preflight -> PASS，已读取 `D:\ProjectPackage\Int\IntRuoyi\docs\powershell-memory.md`、`D:\ProjectPackage\Int\IntRuoyi\docs\release-backup-restore.md`、`D:\ProjectPackage\Int\IntRuoyi\docs\server-access.md`；确认本轮服务器动作仅限测试服 `172.30.30.58` 的只读 SQL 核验，复杂远端 SQL 采用 UTF-8 感知运行时执行，避免 PowerShell 5.1 here-string/中文转义误伤。
GREEN: publish-blocker-readonly-check -> PASS，维护仓真实发布 `release-20260629-1815-committed-head-v4` 的 `publish-test` 已在测试服 required SQL `20260629_mes_smart_scheduling_role_scope.sql` 失败，错误为 `Missing enabled MES workshop director role in tenant 1`。
GREEN: readonly-test-role-baseline -> PASS，测试服 `172.30.30.58` / `ruoyi-vue-pro` 真实回查确认：
- `tenant_id=1` 当前存在 `910216 / 排产员 / 排产员`
- `tenant_id=1` 当前不存在 `车间主任`，也不存在 `code=mes_workshop_director`
- `tenant_id=1` 当前不存在 `班组长`，也不存在 `code=mes_team_leader`
- 目标账号 `zhaojie / guliya / wuxiaolei / zhangjiayi` 均真实存在且启用
结论：测试服阻塞来自历史角色基线缺口，而不是账号缺失、菜单基线缺失或发布脚本未执行到该 SQL。
RED: `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_mes_smart_scheduling_role_scope_sql.py -q` -> FAIL，新增“缺少车间主任历史角色时自动补齐”契约断言前，现有 SQL 仍保留 `Missing enabled MES workshop director role in tenant 1` fail-fast 语义，无法覆盖测试服真实升级路径。
GREEN: role-scope-release-compat-fix -> PASS，已将 `20260629_mes_smart_scheduling_role_scope.sql` 调整为：在 `tenant_id=1` 缺少 `车间主任 / mes_workshop_director` 时自动插入正式角色 `910238 / mes_workshop_director / 车间主任`，再继续后续角色菜单收敛；保留排产员缺失时的 fail-fast。
GREEN: `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_mes_smart_scheduling_role_scope_sql.py -q` -> PASS，7 passed。
GREEN: `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_mes_smart_scheduling_role_scope_related_tabs_sql.py -q` -> PASS，3 passed。
GREEN: `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_mes_smart_scheduling_role_assignment_sql.py -q` -> PASS，3 passed。
