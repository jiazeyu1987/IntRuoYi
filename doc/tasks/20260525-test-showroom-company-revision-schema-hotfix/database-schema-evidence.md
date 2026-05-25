# Database Schema Evidence：测试服展厅公司版本表缺列修复

## Data Model

- 表：`showroom_company_revision`
- 目标列：
  - `display_name_snapshot varchar(255) DEFAULT NULL`
  - `display_name_en_snapshot varchar(255) DEFAULT NULL`
  - `company_type_snapshot varchar(32) DEFAULT NULL`

## Affected Features

- 展厅公司版本中心、发布、公司信息读取、展厅相关后台页面。

## Database Engine

- MySQL in test server Docker runtime.

## Migration

- 使用既有迁移 `sql/showroom/20260523_showroom_version_center_schema.sql` 的最小 DDL 语义。
- 本任务只新增 nullable 列，不执行数据回填。

## Safety

- 只新增 nullable 列和缺失空表，不删除、不改名、不重建已有表或索引。
- 未执行 `sql/showroom/20260523_showroom_version_center_backfill.sql`，未写入或覆盖业务数据。
- 操作范围仅限测试服 `172.30.30.58` 的 `ruoyi-vue-pro` 数据库。

## BDD Scenarios

- BDD: 测试服展厅公司版本查询不再缺列 -> Given 测试服已部署引用 `display_name_snapshot` 的后端代码, When 查询或打开展厅公司版本相关页面, Then `showroom_company_revision` 应包含 3 个快照列，查询不再报 Unknown column。

## RED: Evidence

- 测试服只读查询：
  - `SELECT COUNT(*) AS target_columns_present FROM information_schema.columns ... column_name IN ('display_name_snapshot','display_name_en_snapshot','company_type_snapshot');`
  - 结果：`target_columns_present = 0`。
- 测试服直接查询：
  - `SELECT id, display_name_snapshot FROM showroom_company_revision WHERE deleted = b'0' LIMIT 1;`
  - 结果：`ERROR 1054 (42S22): Unknown column 'display_name_snapshot' in 'field list'`。
- 既有迁移来源：
  - `sql/showroom/20260523_showroom_version_center_schema.sql` 已包含 3 个目标列与 `showroom_version_bundle` 表结构。

## GREEN: Evidence

- 已执行最小 DDL：
  - `ALTER TABLE showroom_company_revision ADD COLUMN display_name_snapshot varchar(255) DEFAULT NULL AFTER honors_awards_en, ADD COLUMN display_name_en_snapshot varchar(255) DEFAULT NULL AFTER display_name_snapshot, ADD COLUMN company_type_snapshot varchar(32) DEFAULT NULL AFTER display_name_en_snapshot;`
  - `CREATE TABLE IF NOT EXISTS showroom_version_bundle (...)`，与既有 schema 迁移定义一致。
- 测试服 schema 复核：
  - `target_columns_present = 3`
  - `honors_awards_en text YES 19`
  - `display_name_snapshot varchar(255) YES 20`
  - `display_name_en_snapshot varchar(255) YES 21`
  - `company_type_snapshot varchar(32) YES 22`
  - `version_bundle_table_present = 1`
- 直接查询复核：
  - `SELECT id, display_name_snapshot, display_name_en_snapshot, company_type_snapshot FROM showroom_company_revision WHERE deleted = b'0' LIMIT 1;`
  - 结果：返回 `1 NULL NULL NULL`，不再报 `ERROR 1054`。
- API/前端复核：
  - `GET /admin-api/showroom/company/current` 在测试服真实租户账号下返回 `code=0`。
  - Playwright 登录测试服前端并进入 `/showroom/company`，页面与展厅接口响应均未出现 `Unknown column`。

## Verification

- `python -X utf8 C:\Users\BJB110\.codex\skills\database-schema-delivery\scripts\validate_database_schema.py --evidence doc/tasks/20260525-test-showroom-company-revision-schema-hotfix/database-schema-evidence.md`
- `python -X utf8 C:\Users\BJB110\.codex\skills\bug-regression-fix-loop\scripts\validate_bug_regression.py --evidence doc/tasks/20260525-test-showroom-company-revision-schema-hotfix/bug-regression-evidence.md`

## Rollback

- 仅在确认代码不再依赖这些列后，按列执行 `DROP COLUMN` 回滚。

## Blockers

- 本 schema 缺列修复无阻塞。
- 后续非本任务范围：版本中心 readable bundle 未执行 backfill，因此 `version-center/history/detail` 会返回 `SHOWROOM_VERSION_CENTER_NOT_READY` 或 `SHOWROOM_VERSION_BUNDLE_NOT_FOUND`。本任务按要求不执行 backfill，也不写入业务数据。
