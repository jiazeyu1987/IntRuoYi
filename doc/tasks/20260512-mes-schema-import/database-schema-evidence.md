# Database Schema Evidence: MES schema import

## Data Change Goal

Create missing MES table structures in the local MySQL `ruoyi-vue-pro` database so enabled MES APIs can execute real queries.

## Database Engine And Tooling

- Engine: MySQL in Docker container `int-ruoyi-mysql`.
- Database: `ruoyi-vue-pro`.
- Migration tool: MySQL client executed through Docker.

## Data Safety

- Additive table creation only.
- No `DROP`, `TRUNCATE`, destructive update, silent data coercion, mock success, or fallback behavior.

## Schema Changes

- Added `sql/mysql/20260512_mes_schema.sql`.
- Created missing MySQL table structures with `CREATE TABLE IF NOT EXISTS`:
  - `mes_md_item`
  - `mes_md_item_type`
  - `mes_pro_work_order`
  - `mes_pro_feedback`
  - `mes_dv_machinery`
  - `mes_pro_andon_record`
  - `mes_dv_repair`
- Each table includes `deleted` and `tenant_id` columns required by the current MyBatis logic-delete and tenant filters.

## BDD Scenarios

- BDD: MES item APIs have required schema -> Given the MES module is enabled and the admin UI opens material item pages, When `/admin-api/mes/md/item/page` or `/admin-api/mes/md/item-type/simple-list` queries MySQL, Then the required MES item tables must exist and the API must return a normal business response instead of a system exception.
- BDD: MES home statistics APIs have required schema -> Given the MES module is enabled and the admin UI opens the MES home page, When summary, work-order status, and production trend endpoints query MySQL, Then the required MES production, device, and maintenance tables must exist and the API must return a normal business response instead of a system exception.

## Rollback Or Recovery

Rollback is manual and blocked unless explicitly requested, because dropping newly created MES tables may destroy user-entered MES data after the fix. Recovery strategy is to keep the generated migration SQL and take a DB backup before any future destructive rollback.

## Evidence

- RED: MySQL `information_schema.tables` check returned no rows for required MES item and home statistics tables.
- RED: Backend logs show SQLSyntaxErrorException for missing MES tables when real frontend paths invoke MES APIs.
- GREEN: `cmd /c "docker exec -i int-ruoyi-mysql mysql -uroot -p123456 ruoyi-vue-pro < sql\mysql\20260512_mes_schema.sql"` imported the additive schema successfully.
- GREEN: MySQL `information_schema.tables` returned all seven required tables after migration.
- GREEN: MySQL `information_schema.columns` confirmed every required table has `tenant_id`.
- GREEN: Mapper-equivalent SQL for the affected pages executed successfully.
- GREEN: Authenticated API verification returned `code=0` for all affected endpoints.

## Migration Verification

- `mes_dv_machinery`: 17 columns.
- `mes_dv_repair`: 21 columns.
- `mes_md_item`: 19 columns.
- `mes_md_item_type`: 14 columns.
- `mes_pro_andon_record`: 18 columns.
- `mes_pro_feedback`: 31 columns.
- `mes_pro_work_order`: 26 columns.

## Blockers

None for the MES schema repair.
