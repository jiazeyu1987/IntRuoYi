# Database Schema Evidence

## Scope

- Feature under test: DCC training progress/session persistence for the
  training closed loop.
- Schema artifacts:
  - `sql/mysql/20260513_dcc_base_schema.sql`
  - `sql/mysql/20260515_dcc_runtime_schema_repair.sql`
  - `sql/mysql/20260516_dcc_training_closed_loop_menu.sql`
  - `yudao-module-dcc/src/test/resources/sql/create_tables.sql`
  - `yudao-module-dcc/src/test/resources/sql/clean.sql`

## RED:

- `DccBaseSchemaTest` -> FAIL initially, because the schema baseline had no
  `dcc_controlled_file_training_progress`, no
  `dcc_controlled_file_training_view_session`, and no seeded
  `controlled-file/training-mine` menu path.

## GREEN:

- `DccBaseSchemaTest` -> PASS after adding both tables to runtime/test schema
  files and seeding the `training-mine` menu path.
- Local isolated runtime database `127.0.0.1:23306/ruoyi-vue-pro` -> PASS after
  manually applying the two `CREATE TABLE IF NOT EXISTS` statements plus menu
  insert/role-menu link for `6816`.

## Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccBaseSchemaTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- Manual runtime SQL apply via Python + PyMySQL -> PASS
- Verification facts:
  - `tableCount=2`
  - `menuCount=1`
  - `roleMenuCount=1`

## Risks / Rollback

- Existing runtime data is append-only for the new tables; no destructive
  backfill or delete was introduced.
- The new menu insert is idempotent and scoped to id/path `6816`.
