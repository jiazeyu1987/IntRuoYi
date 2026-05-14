# Database Schema Evidence: Schedule Calendar follow-up hardening

## Data

- Canonical MySQL bootstrap now includes the runtime tables and field additions required by shipped auto-schedule + schedule-calendar behavior:
  - `mes_md_production_line`
  - `mes_pro_capacity_plan`
  - `mes_pro_capacity_actual`
  - `mes_pro_task_schedule_ext`
  - `mes_pro_task_dependency`
  - `mes_pro_schedule_issue`
  - `mes_pro_schedule_calendar_rule`
  - `mes_pro_schedule_calendar_simulation`
  - `mes_md_workstation.production_line_id`
- `mes_pro_schedule_calendar_simulation` now uses `simulation_date` instead of `current_date`.

## Migration

- Updated `sql/mysql/mes-auto-schedule-first-loop.sql` to rename `current_date` to `simulation_date` when upgrading an existing local schema.
- Updated canonical `sql/mysql/ruoyi-vue-pro.sql` so a fresh MySQL bootstrap contains the runtime tables required by the shipped feature.

## Safety

- Changes are additive plus one safe rename for the schedule-calendar simulation column.
- The helper patch keeps the rename idempotent by checking both old and new column names before issuing `ALTER TABLE`.

## Rollback

- Revert the MySQL helper patch and canonical MySQL bootstrap script changes.
- If needed in a local database, rename `simulation_date` back to `current_date` and drop the newly added runtime tables.
- Because this follow-up still does not touch non-MySQL bootstrap scripts, rollback scope stays limited to MySQL assets and local MySQL state.

BDD: Canonical MySQL parity -> Given the shipped feature already depends on production line, capacity, task extension, dependency, issue, and schedule-calendar tables, When a fresh MySQL environment is initialized from canonical bootstrap SQL, Then those runtime tables exist without requiring the helper patch first.

BDD: Safe local simulation-column rename -> Given an existing local MySQL database may already contain `mes_pro_schedule_calendar_simulation.current_date`, When the helper patch is replayed, Then the schema is upgraded in place to `simulation_date` without dropping the table.

RED: `rg -n "mes_md_production_line|mes_pro_capacity_plan|mes_pro_task_schedule_ext|mes_pro_schedule_issue" D:\wt\intsched-be\sql\mysql\ruoyi-vue-pro.sql` -> FAIL, canonical MySQL bootstrap did not contain the runtime tables required by the shipped feature.

GREEN: `Get-Content -Raw sql\mysql\mes-auto-schedule-first-loop.sql | docker exec -i int-ruoyi-mysql mysql -uroot -p123456 ruoyi-vue-pro` -> PASS

GREEN: `docker exec int-ruoyi-mysql mysql -N -uroot -p123456 ruoyi-vue-pro -e "SHOW COLUMNS FROM mes_pro_schedule_calendar_simulation LIKE 'simulation_date'; SHOW COLUMNS FROM mes_pro_schedule_calendar_simulation LIKE 'current_date';"` -> PASS, only `simulation_date` remains

GREEN: isolated PostgreSQL tail execution -> PASS, after creating a temporary PostgreSQL database plus a minimal `mes_md_workstation`, the appended block from `sql/postgresql/ruoyi-vue-pro.sql` executed successfully from the new `production_line_id` alter through all new MES schedule tables and sequences.

## Verification

- Local MySQL schema now exposes `simulation_date`
- Canonical MySQL bootstrap contains the shipped runtime tables required by the feature
- Module tests and replay flow still pass after the schema rename
- The appended PostgreSQL parity block is execution-valid in isolation

## Blockers

- OpenGauss / Kingbase / Oracle / SQL Server execution environments are not available locally, so those canonical script updates are currently static-only and therefore not yet committed.
