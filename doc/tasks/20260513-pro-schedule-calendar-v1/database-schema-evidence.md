# Database Schema Evidence: IntPP-style schedule calendar v1

## Data

- Added `mes_pro_schedule_calendar_rule` for tenant-scoped rule persistence.
- Added `mes_pro_schedule_calendar_simulation` for tenant-scoped simulation date persistence.
- Existing auto-schedule tables remain the source for current tasks, ext data, dependencies, issues, and capacity.

## Migration

- Extended `sql/mysql/mes-auto-schedule-first-loop.sql` with idempotent `CREATE TABLE IF NOT EXISTS` statements for the two new schedule-calendar tables.
- Added the same two schedule-calendar tables to the canonical MySQL bootstrap script `sql/mysql/ruoyi-vue-pro.sql`.
- Reapplied the SQL patch to local `int-ruoyi-mysql` against database `ruoyi-vue-pro`.

## Safety

- Migration is additive only; no destructive DDL or data rewrite was introduced.
- Existing legacy `mes/cal/*` tables and auto-schedule tables are unchanged except for reuse.

## Rollback

- Drop `mes_pro_schedule_calendar_rule` and `mes_pro_schedule_calendar_simulation` if the feature must be removed.
- Revert backend code that references `/mes/pro/schedule-calendar/*`.
- Because this migration is additive, rollback does not require restoring prior table state.

BDD: Create tenant-scoped schedule-calendar persistence -> Given the production schedule calendar feature is enabled, When the schema patch is applied, Then the database provides dedicated tables for current rules and simulation state without changing legacy calendar tables.

BDD: Reapply schedule-calendar schema safely -> Given the schedule-calendar schema may already exist, When the schema patch is reapplied, Then the migration remains idempotent and does not drop or overwrite existing data.

RED: `mvn -pl yudao-server -am -DskipTests package` -> FAIL, the running `yudao-server.jar` locked the target artifact and prevented Spring Boot repackage from renaming the old jar.

GREEN: `mvn -pl yudao-server -am -DskipTests package` -> PASS after stopping the running backend process

## Verification

- `Get-Content -Raw sql\mysql\mes-auto-schedule-first-loop.sql | docker exec -i int-ruoyi-mysql mysql -uroot -p123456 ruoyi-vue-pro` -> PASS
- `mvn -pl yudao-server -am -DskipTests package` -> PASS
- Local backend restarted successfully and listens on `48080`

## Blockers

- Non-MySQL canonical bootstrap scripts have not yet been extended with equivalent schedule-calendar table definitions.
