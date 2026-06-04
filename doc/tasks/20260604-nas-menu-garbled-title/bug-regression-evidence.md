# Bug Regression Evidence：NAS 菜单标题乱码

## Bug

本机后台左侧菜单显示 `NAS??`，运行库 `system_menu` 中 NAS 菜单及其权限菜单标题已被写成问号字节。

## Expected

动态菜单标题必须来自后端标准菜单数据，显示为 `NAS 管理`、`NAS 配置查询`、`NAS 配置保存`、`NAS 连接测试`，不得在前端通过兜底文案遮盖损坏数据。

## Reproduction

- Command: `docker exec -e MYSQL_PWD=123456 int-ruoyi-mysql mysql -uroot -D ruoyi-vue-pro --default-character-set=utf8mb4 --batch --raw --skip-column-names -e "SELECT id, name, HEX(name), permission FROM system_menu WHERE id IN (5900,5901,5902,5903) ORDER BY id;"`
- Result: `5900 NAS?? 4E41533F3F`，`5901-5903 NAS???? 4E41533F3F3F3F`。

## Root Cause

运行库菜单标题已经发生有损写入；同时本机重启脚本的必需 MySQL 迁移列表没有包含 NAS 菜单 SQL 标题探针，已有菜单行即使标题漂移也不会自动重跑标准 UTF-8 菜单 SQL。

## RED

RED: `python -m pytest script/tests/test_system_nas_menu_sql.py script/tests/test_restart_int_ruoyi_local_schema.py -q` -> FAIL，`20260520_system_nas_management_menu.sql` 不含 `NAS 管理`，`restart-int-ruoyi-local.ps1` 不含 `20260520_system_nas_management_menu.sql` 迁移探针。

## GREEN

GREEN: `python -m pytest script/tests/test_system_nas_menu_sql.py script/tests/test_restart_int_ruoyi_local_schema.py -q` -> PASS，4 tests。

GREEN: 本机 MySQL `system_menu.id IN (5900,5901,5902,5903)` -> PASS，已恢复为 `NAS 管理`、`NAS 配置查询`、`NAS 配置保存`、`NAS 连接测试`。

GREEN: Playwright + 本机 Chrome 只读登录 `http://localhost:8081/system/nas` -> PASS，左侧菜单显示 `NAS 管理`，页面未出现 `NAS??`。

## Regression

- `git diff --check` -> PASS，仅 CRLF 工作区提示，无 whitespace error。
- `clear-frontend-copy` 针对 `yudao-ui-admin-vue3/src/views/system/nas` -> `garbled_text: 0`。

## Verification

- GREEN: bug regression evidence validator -> PASS after this evidence file includes required `RED:` / `GREEN:` / `Verification` markers.

## Risk

仅修复 `system_menu` 中 NAS 菜单标题和本机重启脚本迁移探针，不修改 NAS 文件、权限恢复、发布包、租户业务数据或前端兜底逻辑。

## Blockers and Follow-up

- Blockers: none.
- Follow-up: none for this defect.
