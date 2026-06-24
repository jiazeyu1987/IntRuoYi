# Database Schema Evidence

## Data Change Goal And Affected Entities

通过菜单迁移修复 `system_menu` / `system_role_menu` 中电子签名子菜单缺失的问题。创建 8 个统一电子签名可见子菜单，并迁移角色菜单关系。

## Database Engine And Migration Tool

- 数据库：MySQL。
- 迁移方式：仓库 SQL 脚本 `sql/mysql/20260624_unified_electronic_signature_menu.sql`。

## Schema, Migration, Fixture, Seed, Index, Or Constraint Changes

- 修改 `sql/mysql/20260624_unified_electronic_signature_menu.sql`。
- 新增统一电子签名可见子菜单 `900410-900417`，路径为 `overview`、`file-signatures`、`batch-signatures`、`authorizations`、`retention`、`periodic-review`、`csv-package`、`policy`。
- 将旧菜单 `6815`、`900026` 转为对应子菜单下的 `type=3` 权限项。
- 将 `signature-governance:*` 权限项迁移到 `统一策略`、`长期留存`、`周期复核`、`CSV质量包` 子菜单下。
- 将已拥有 `900218` 的角色同步授权到 8 个子菜单。

## Data Safety Analysis

- 不删除业务数据。
- 不恢复旧签名入口为独立菜单。
- 旧权限码保留，避免后端鉴权和角色授权丢失。
- 角色菜单关系使用幂等插入，不重复创建。

## Rollback Or Recovery Plan

如需回滚，可删除本次新增的电子签名子菜单角色绑定和子菜单记录，并恢复旧迁移版本；旧业务 API 与业务数据不受影响。

## BDD Scenarios

- `BDD: 电子签名显示可见子菜单 -> Given 用户拥有电子签名菜单权限 / When 登录后台并展开左侧电子签名 / Then 电子签名下显示 总览、文件签名记录、批记录签名记录、用户授权、长期留存、周期复核、CSV质量包、统一策略。`
- `BDD: 旧签名入口不恢复为独立菜单 -> Given 已执行统一电子签名菜单迁移 / When 查询旧 DCC 与 eDHR 菜单 / Then 6815 和 900026 不作为独立可见菜单，只作为统一菜单下的权限项保留原权限码。`
- `BDD: 子菜单角色授权随统一菜单迁移 -> Given 角色已拥有统一电子签名菜单 / When 迁移执行完成 / Then 角色同时拥有 8 个电子签名子菜单，登录后可在左侧看到子页签。`

## RED Command And Expected Failure

- `RED: python -m pytest script\tests\test_unified_electronic_signature_menu_sql.py -> FAIL, 当前 SQL 缺少 @unified_signature_child_menu_id、8 个可见子菜单、旧权限项挂到子菜单、角色子菜单绑定迁移。`
- `RED: mysql-menu-verification -> FAIL, 权限项迁移 UPDATE 未排除 type=2 子菜单，导致部分子菜单 parent_id 被更新为自身。`
- `RED: local-menu-migration-reapply -> FAIL, 二次应用时冲突检查把已存在但 parent_id 错误的目标子菜单当成不可恢复冲突，需允许目标子菜单自修复 parent_id。`

## GREEN Command And Passing Result

- `GREEN: python -m pytest script\tests\test_unified_electronic_signature_menu_sql.py -> PASS, 5 passed，菜单 SQL 契约已要求 8 个可见子菜单和角色绑定迁移。`
- `GREEN: local-menu-migration-reapply -> PASS, 修复后迁移可二次应用，并将 900410-900417 全部挂回 900218。`
- `GREEN: mysql-menu-verification -> PASS, 真实库 child_count=8、self_parent_count=0；测试租户角色 111 与 910211 均绑定 8 个电子签名子菜单。`

## Migration Verification

- 本机 MySQL：`docker exec int-ruoyi-mysql mysql --default-character-set=utf8mb4 -uroot -p123456 ruoyi-vue-pro`。
- 结果：`system_menu` 中 `900410-900417` 均为 `type=2`、`parent_id=900218`、`visible=b'1'`；`6815` 挂到 `900411`，`900026` 挂到 `900412`；`900210-900217` 挂到对应治理子菜单。
- 结果：`child_count=8`、`self_parent_count=0`；测试租户 `tenant_id=122` 的角色 `111` 与 `910211` 均绑定 8 个子菜单。

## Blockers

暂无。
