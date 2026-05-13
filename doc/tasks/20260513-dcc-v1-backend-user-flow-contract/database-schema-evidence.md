# Data

- `dcc_controlled_file` currently stores category, directory, file ids, title, version, status, requester, process fields, and final timestamps.
- The approved frontend design requires additional persisted upload metadata for effective date and submit remark.
- Browser-page behavior requires directory filtering to be represented in the page query path and mapper query.

## Migration

- Add new nullable columns to `dcc_controlled_file` for effective date and submit remark using the MySQL DCC base schema script.
- Extend menu seed rows in the same MySQL script for DCC user-flow entry points when missing.

## Safety

- The new columns are additive and nullable, so existing rows remain readable without destructive migration.
- Menu seed additions are idempotent `INSERT ... WHERE NOT EXISTS` changes.

## Rollback

- Rollback for this task is limited to reverting the new code and additive seed/script changes before applying them in a target environment.
- No destructive data transformation or backfill is included in this slice.

## BDD:

- 提交人上传受控文件时提交必需业务元数据
- 受控文件浏览页按目录过滤记录
- DCC 用户流菜单具备可访问入口

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest,DccBaseSchemaTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, schema and DO contract were missing `effective_date`, `remark`, and the `mine` plus `approval-tasks` seed paths.

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest,DccBaseSchemaTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `python C:\Users\BJB110\.codex\skills\database-schema-delivery\scripts\validate_database_schema.py --evidence doc/tasks/20260513-dcc-v1-backend-user-flow-contract/database-schema-evidence.md` -> PASS

## Verification

- Additive schema changes were applied to `sql/mysql/20260513_dcc_base_schema.sql`.
- `DccBaseSchemaTest` now verifies both:
  - every DCC DO column remains covered by the idempotent MySQL schema
  - user-flow menu seeds for `controlled-file/mine` and `controlled-file/approval-tasks` exist
- No destructive table operation, data deletion, or backfill was introduced.

## Blockers

- None at task start.
