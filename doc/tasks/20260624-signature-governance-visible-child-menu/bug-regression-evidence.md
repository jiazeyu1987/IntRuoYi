# Bug Regression Evidence

## Bug Summary And Expected Behavior

电子签名一级菜单下未显示子页签。期望登录后在左侧 `电子签名` 下能看到 8 个业务子菜单，同时旧 DCC/eDHR 签名入口不恢复为独立菜单。

## Reproduction Command Or Path

- 复现路径：登录本机 `http://localhost:8081`，使用 `测试租户/aoteman/111111`，展开左侧 `电子签名`。
- RED 命令待记录：`pytest script/tests/test_unified_electronic_signature_menu_sql.py`

## Root Cause

统一电子签名迁移只创建了一级菜单 `900218 电子签名`，随后把旧 `6815`、`900026` 改成 `type=3` 权限项并挂到一级菜单下，没有创建 `type=2` 可见子菜单；角色也只被授予一级菜单，左侧菜单因此没有可展开的子页签。

## Regression Test Added Or Updated

更新 `script/tests/test_unified_electronic_signature_menu_sql.py`，要求菜单 SQL 声明 8 个可见子菜单、旧签名入口作为对应子菜单下的权限项、`signature-governance:*` 权限归属到业务子菜单、角色授权迁移到子菜单。

## RED Command And Expected Failure

- `RED: python -m pytest script\tests\test_unified_electronic_signature_menu_sql.py -> FAIL, 当前 SQL 缺少 @unified_signature_child_menu_id、8 个可见子菜单、旧权限项挂到子菜单、角色子菜单绑定迁移。`
- `RED: mysql-menu-verification -> FAIL, 权限项迁移 UPDATE 未排除 type=2 子菜单，导致部分子菜单 parent_id 被更新为自身。`

## GREEN Command And Passing Result

- `GREEN: python -m pytest script\tests\test_unified_electronic_signature_menu_sql.py -> PASS, 5 passed，菜单 SQL 契约已要求 8 个可见子菜单和角色绑定迁移。`
- `GREEN: local-menu-migration-reapply -> PASS, 修复后迁移可二次应用，并将 900410-900417 全部挂回 900218。`
- `GREEN: mysql-menu-verification -> PASS, 真实库 child_count=8、self_parent_count=0；测试租户角色 111 与 910211 均绑定 8 个电子签名子菜单。`
- `GREEN: real-playwright-e2e -> PASS, 使用 http://localhost:8081 和 测试租户/aoteman/111111 登录，打开 /signature-governance/overview 后页面可见 8 个电子签名子菜单；最近电子签名相关接口均返回 200。`

## Verification

- `pytest script/tests/test_unified_electronic_signature_menu_sql.py`：通过，5 passed。
- 本机 MySQL 迁移验证：通过，`900410-900417` 均挂在 `900218` 下，`self_parent_count=0`。
- 真实 Playwright E2E：通过，测试租户 `aoteman` 登录后可见 8 个电子签名子菜单，相关接口返回 200。

## Risk And Regression Scope

- 风险范围：动态菜单、角色菜单绑定、电子签名入口可见性。
- 非目标：不修改签名记录、授权、留存、复核、CSV、策略等业务 API 请求/响应结构。

## Blockers And Follow-Up Actions

暂无。
