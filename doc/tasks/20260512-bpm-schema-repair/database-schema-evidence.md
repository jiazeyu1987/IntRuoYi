# Database Schema Evidence: BPM schema repair

## Data Change Goal and Affected Entities

Create the missing MySQL BPM base tables required by `yudao-module-bpm` so real BPM admin workflows can query `bpm_*` entities without triggering the global missing-schema handler.

Affected entities are the BPM data objects under `yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/dal/dataobject`, including `bpm_category`, `bpm_form`, `bpm_oa_leave`, `bpm_process_definition_info`, `bpm_process_expression`, `bpm_process_instance_copy`, `bpm_process_listener`, and `bpm_user_group`.

## Database Engine and Migration Tool

- Engine: MySQL.
- Running backend process override observed on 2026-05-12: `jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro`.
- Migration delivery: additive SQL script under `sql/mysql/`.
- Migration executor: Docker MySQL client and task-local `MysqlSchemaRunner.java` with MySQL Connector/J.

## Schema, Migration, Fixture, Seed, Index, or Constraint Changes

- Added `sql/mysql/20260512_bpm_base_schema.sql`.
- Added task-local tooling:
  - `doc/tasks/20260512-bpm-schema-repair/scripts/bpm-schema-lib.cjs`
  - `doc/tasks/20260512-bpm-schema-repair/scripts/generate-bpm-base-schema.cjs`
  - `doc/tasks/20260512-bpm-schema-repair/scripts/validate-bpm-schema.cjs`
  - `doc/tasks/20260512-bpm-schema-repair/scripts/MysqlSchemaRunner.java`
- The schema creates 8 BPM base tables derived from `yudao-module-bpm` DO `@TableName` declarations and fields.
- Every generated table includes the runtime-required base columns `create_time`, `update_time`, `creator`, `updater`, `deleted`, and `tenant_id`.

## Data Safety Analysis

- Only `CREATE TABLE IF NOT EXISTS` statements are allowed.
- No destructive SQL (`DROP TABLE`, `TRUNCATE TABLE`, `DELETE FROM bpm_*`) is allowed.
- No mock or default-success seed data will be inserted to hide schema problems.

## Rollback or Recovery Plan

No automatic rollback will be added. For a disposable local environment, take a database backup first and manually remove only tables created by this repair if rollback is explicitly requested later.

## BDD Scenarios

- BDD: BPM model page has required schema -> Given `yudao-module-bpm` is enabled and an authenticated admin opens the BPM model page, When `/admin-api/bpm/model/list` and `/admin-api/bpm/category/simple-list` query MySQL, Then the required `bpm_*` tables must exist and the UI must not receive the schema-not-imported response.
- BDD: BPM task pages have required schema -> Given BPM management pages are enabled and an authenticated admin opens BPM task pages, When `/admin-api/bpm/task/manager-page` and related BPM APIs query MySQL, Then the required `bpm_*` tables must exist and the APIs must return business responses instead of missing-table failures.

## RED Command and Expected Failure

- RED: `node doc/tasks/20260512-bpm-schema-repair/scripts/validate-bpm-schema.cjs` -> FAIL, because `sql/mysql/20260512_bpm_base_schema.sql` does not exist yet.
- RED: `docker exec int-ruoyi-mysql mysql -uroot -p123456 -D ruoyi-vue-pro -N -e "SHOW TABLES LIKE 'bpm_%';"` -> FAIL, because the live MySQL database used by the backend has no `bpm_*` tables.
- RED: Real Playwright navigation to `/bpm/manager/model` -> FAIL, because `/admin-api/bpm/category/simple-list` returns the BPM schema-not-imported response.
- `node doc/tasks/20260512-bpm-schema-repair/scripts/validate-bpm-schema.cjs` -> FAIL, because `sql/mysql/20260512_bpm_base_schema.sql` does not exist yet.
- `docker exec int-ruoyi-mysql mysql -uroot -p123456 -D ruoyi-vue-pro -N -e "SHOW TABLES LIKE 'bpm_%';"` -> FAIL, because the live MySQL database used by the backend has no `bpm_*` tables.
- Real Playwright navigation to `/bpm/manager/model` -> FAIL, because `/admin-api/bpm/category/simple-list` returns the BPM schema-not-imported response.

## GREEN Command and Passing Result

- GREEN: `node doc/tasks/20260512-bpm-schema-repair/scripts/generate-bpm-base-schema.cjs` -> PASS, generated `sql/mysql/20260512_bpm_base_schema.sql` with 8 BPM tables.
- GREEN: `node doc/tasks/20260512-bpm-schema-repair/scripts/validate-bpm-schema.cjs` -> PASS, schema file covers all BPM DO tables and required base columns.
- GREEN: `java -cp "C:\Users\BJB110\.m2\repository\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar" doc\tasks\20260512-bpm-schema-repair\scripts\MysqlSchemaRunner.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\mysql\20260512_bpm_base_schema.sql` -> PASS, applied and verified 8 BPM tables.
- GREEN: `docker exec int-ruoyi-mysql mysql -uroot -p123456 -D ruoyi-vue-pro -e "SELECT table_name FROM information_schema.tables WHERE table_schema = 'ruoyi-vue-pro' AND table_name LIKE 'bpm_%' ORDER BY table_name;"` -> PASS, all BPM base tables exist in the live database.
- `node doc/tasks/20260512-bpm-schema-repair/scripts/generate-bpm-base-schema.cjs` -> PASS, generated `sql/mysql/20260512_bpm_base_schema.sql` with 8 BPM tables.
- `node doc/tasks/20260512-bpm-schema-repair/scripts/validate-bpm-schema.cjs` -> PASS, schema file covers all BPM DO tables and required base columns.
- `java -cp "C:\Users\BJB110\.m2\repository\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar" doc\tasks\20260512-bpm-schema-repair\scripts\MysqlSchemaRunner.java "jdbc:mysql://127.0.0.1:23306/ruoyi-vue-pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true&rewriteBatchedStatements=true" root 123456 sql\mysql\20260512_bpm_base_schema.sql` -> PASS, applied and verified 8 BPM tables.
- `docker exec int-ruoyi-mysql mysql -uroot -p123456 -D ruoyi-vue-pro -e "SELECT table_name FROM information_schema.tables WHERE table_schema = 'ruoyi-vue-pro' AND table_name LIKE 'bpm_%' ORDER BY table_name;"` -> PASS, all BPM base tables exist in the live database.

## Migration Verification

- Real Playwright login and navigation to `/bpm/manager/model` after schema import -> `/admin-api/bpm/category/simple-list` returned `code=0`.
- Real Playwright navigation to `/bpm/manager/process-tasnk` after schema import -> `/admin-api/bpm/task/manager-page` returned `code=0`.
- Backend runtime continued serving on `http://localhost:48081` without restart, proving the failure was data-schema related rather than module wiring related.

## Blockers

None for the schema repair itself. Final isolated commit is still pending.
