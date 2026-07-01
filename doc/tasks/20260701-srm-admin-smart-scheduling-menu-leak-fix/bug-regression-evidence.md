# Bug Regression Evidence: 修复 SRM管理员 残留智能排产菜单授权

## Bug

- 现象：测试服用户 `wangmin2` 持有 `SRM管理员 / srm_admin` 角色时，登录后仍能看到 `智能排产` 页签。

## Expected

- `srm_admin` 角色只能拥有 SRM 菜单树，不应保留任何历史遗留的 MES 智能排产菜单授权。

## Reproduction

- 只读数据库回查：
  - `system_users.id=1526 / username=wangmin2 / tenant_id=1`
  - `system_user_role` 显示其绑定 `role_id=910240 / srm_admin`
  - `system_role_menu` 显示 `role_id=910240` 持有 `menu_id=900120 / 智能排产`
- 仓库内 RED 契约：
  - `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_visibility_sql.py D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_scope_cleanup_sql.py -q`

## Root Cause

- `20260629_srm_admin_role_visibility.sql` 固定依赖 `role_id=910240`，会把该历史角色直接更新为 `srm_admin`，存在角色 ID 复用污染风险。
- 同一 migration 只会补 SRM 菜单，不会回收该角色上已存在的非 SRM 菜单授权，因此测试服先前写入到 `910240` 上的 `智能排产 / 排产工单 / 报工` 菜单会继续保留。

## Regression Test Added Or Updated

- 更新：`D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_visibility_sql.py`
  - 新增断言：禁止固定复用 `910240`
  - 新增断言：必须动态解析 `srm_admin` 角色 ID
  - 新增断言：必须清理非 SRM 菜单授权
- 新增：`D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_scope_cleanup_sql.py`
  - 断言补偿 migration 存在且只软删除非 SRM 菜单

## RED:

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_visibility_sql.py D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_scope_cleanup_sql.py -q`
- Result: FAIL
- Expected reason:
  - 旧 `20260629_srm_admin_role_visibility.sql` 仍固定依赖 `910240`
  - 缺少补偿 migration `20260701_srm_admin_role_menu_scope_cleanup.sql`
  - 旧 SQL 没有清理非 SRM 菜单授权

## GREEN:

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_visibility_sql.py D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_scope_cleanup_sql.py -q`
- Result: PASS

## Risk And Regression Scope

- 本次仅调整 SRM 管理员角色 migration 合同与新增补偿 migration，不改前端渲染逻辑，不改后端权限接口结构。
- 影响范围集中在：
  - `srm_admin` 角色创建/恢复逻辑
  - `srm_admin` 的 `system_role_menu` 收口
  - `admin` 与 `srm_admin` 绑定逻辑
- 需要后续发布到测试服后，才能真正消除现场已存在的菜单泄漏现象。

## Verification

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_visibility_sql.py D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_scope_cleanup_sql.py -q` -> PASS
- 本次修复仅调整 SRM 管理员角色相关 SQL migration 合同与补偿 cleanup migration，不改前端菜单渲染逻辑和后端权限接口格式。

## Blockers

- 当前无代码阻塞。
- 后续若要关闭测试服现场问题，需要把包含本次 migration 的后端发布到测试服，并做只读复核：
  - `srm_admin` 不再持有 `900120/5580/5550`
  - `wangmin2` 登录后不再返回智能排产菜单
