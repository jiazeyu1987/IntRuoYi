# Database Schema Evidence: Move production schedule calendar under scheduling management

## Data

- Added `system_menu.id = 5262` under `排班管理`
- Added `system_role_menu.id = 900009` mapping local admin role `1 -> 5262`

## Migration

- Updated canonical MySQL seed `sql/mysql/ruoyi-vue-pro.sql`
- Applied the same menu and role-menu rows to the local MySQL runtime database

## Safety

- Change is additive only
- Existing `生产排产` menu remains unchanged

## Rollback

- Delete `system_role_menu.menu_id = 5262`
- Delete `system_menu.id = 5262`

BDD: Single scheduling calendar entry in scheduling management -> Given the system already has scheduling management and the production schedule calendar page, When menu data is loaded, Then `生产排程日历` appears under `排班管理` as the explicit entry for schedule-calendar operations.

RED: previous menu state
- FAIL, `排班管理` had no `生产排程日历` menu row.

GREEN: local MySQL verification
- PASS, `system_menu.id = 5262` and `system_role_menu.id = 900009` now exist.

## Verification

- `SELECT id,name,parent_id,path,component,component_name FROM system_menu WHERE id = 5262` -> PASS
- `SELECT id,role_id,menu_id FROM system_role_menu WHERE id = 900009` -> PASS
- authenticated `GET /admin-api/system/auth/get-permission-info` contains `生产排程日历` -> PASS

## Blockers

- None on backend menu data for the local MySQL runtime.
