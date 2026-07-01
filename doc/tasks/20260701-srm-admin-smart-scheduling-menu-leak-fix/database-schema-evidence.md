# Database Schema Evidence: 修复 SRM管理员 残留智能排产菜单授权

## Data

- 目标：收口 `srm_admin` 角色菜单范围，避免历史角色 ID 复用导致非 SRM 菜单泄漏。
- 受影响实体：
  - `system_role`
  - `system_role_menu`
  - `system_user_role`
  - `system_menu`

## Migration

- Engine: MySQL 8.0
- Migration delivery: repository SQL migrations under `ruoyi-vue-pro/sql/mysql`

## Schema Or Migration Changes

- 更新 `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql\20260629_srm_admin_role_visibility.sql`
  - 改为动态解析 `srm_admin` 角色 ID
  - 不再固定依赖 `role_id=910240`
  - 增加对 `srm_admin` 非 SRM 菜单授权的软删除收口
- 新增 `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\sql\mysql\20260701_srm_admin_role_menu_scope_cleanup.sql`
  - 作为补偿 migration，针对已落地环境再次收口 `srm_admin` 菜单范围

## Safety

- 未引入硬删除；`system_role_menu` 的范围回收使用软删除 `deleted=b'1'`。
- 未直接改写业务数据，只调整角色、角色菜单和用户角色授权关系。
- 旧环境若已有 `srm_admin` 正确绑定，migration 通过动态解析与 `NOT EXISTS` 保持幂等。

## Rollback

- 若发布后发现 SRM 菜单范围异常，可基于发布前数据库备份恢复 `system_role/system_role_menu/system_user_role` 相关授权数据。
- 由于本次为 data migration，回滚优先走标准环境备份/恢复流程，而不是手工拼接反向 SQL。

## BDD:

- `BDD: srm_admin 角色只能拥有 SRM 菜单树 -> Given 数据库中已存在 srm_admin 角色且角色上挂有历史非 SRM 菜单 / When 执行 SRM 管理员菜单收口 migration / Then 角色仅保留 SRM 菜单树授权，非 SRM 菜单授权被正式回收。`
- `BDD: 历史 role_id=910240 被其他角色占用时不应被改写成 srm_admin -> Given tenant 1 中 role_id=910240 已被非 SRM 历史角色占用且尚不存在 code=srm_admin 的角色 / When 执行 SRM 管理员 migration / Then 系统必须为 srm_admin 分配独立安全角色记录，而不是直接把 910240 改名复用。`
- `BDD: admin 继续通过 srm_admin 角色获得 SRM 菜单 -> Given tenant 1 存在启用 admin 用户 / When 执行修正后的 SRM 管理员 migration / Then admin 仍会绑定 srm_admin 角色并且仅获得 SRM 菜单树。`

## RED:

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_visibility_sql.py D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_scope_cleanup_sql.py -q`
- Result: FAIL
- Expected reason:
  - 旧 SRM 管理员 migration 固定使用 `910240`
  - 缺少补偿 cleanup migration
  - 无法证明非 SRM 菜单范围被收口

## GREEN:

- `python -X utf8 -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_visibility_sql.py D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_srm_admin_role_scope_cleanup_sql.py -q`
- Result: PASS

## Verification

- 契约测试确认：
  - `20260629_srm_admin_role_visibility.sql` 已不再固定使用 `910240`
  - migration 会动态解析 `srm_admin` 角色 ID，并显式处理空值
  - migration 会软删除 `srm_admin` 非 SRM 菜单
  - `20260701_srm_admin_role_menu_scope_cleanup.sql` 存在且幂等

## Blockers

- 当前无代码阻塞。
- 真正清除测试服现场数据仍需后续发布执行。
