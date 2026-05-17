# Database Schema Evidence

## Scope And Target

- Task:
  `doc/tasks/20260516-dcc-distribution-medium-model/`
- Owned backend area:
  `yudao-module-dcc`
- Target:
  add a first-class distribution-medium field to DCC distribution rules and
  downstream distribution records.

## Requirement To Schema Matrix

- BDD: distribution rule schema keeps delivery medium -> Given the matrix
  distinguishes `PUBLIC_FOLDER` and `PAPER`, When DCC distribution rules are
  persisted, Then `dcc_file_category_distribution_rule` must store the delivery
  medium explicitly.
- BDD: published distribution snapshot keeps delivery medium -> Given a
  controlled file is published, When downstream distribution rows are created,
  Then `dcc_controlled_file_distribution` must store the same delivery medium.

- Requirement: category distribution rules must preserve delivery medium.
  Schema target: `dcc_file_category_distribution_rule`
- Requirement: published distribution records must preserve delivery medium.
  Schema target: `dcc_controlled_file_distribution`
- Requirement: runtime repair must remain idempotent and non-destructive.
  Schema target: `sql/mysql/20260515_dcc_runtime_schema_repair.sql`

## Migration

- Added `distribution_medium` to:
  - `dcc_file_category_distribution_rule`
  - `dcc_controlled_file_distribution`
- Base schema and test schema create the columns with default
  `PUBLIC_FOLDER`.
- Runtime repair adds the same columns idempotently and backfills blank values
  to `PUBLIC_FOLDER`.

## Safety

- No destructive table operations were introduced.
- Runtime repair uses `ensure_dcc_column` and in-place `UPDATE` statements only.
- Existing rules and distribution rows keep working because blank / legacy
  values are normalized to `PUBLIC_FOLDER`.

## Rollback

- If this slice must be reverted before production rollout, revert the
  application code plus the added schema columns in a dedicated migration.
- Because the new columns are additive and defaulted, rollback is low risk so
  long as no later feature starts depending on `PAPER` rows in production.

## RED:

- `mvn --% -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccCategoryDistributionRuleAdminServiceImplTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileQueryServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> FAIL initially, because the schema-backed model did not yet contain
  `distribution_medium` on `dcc_file_category_distribution_rule` and
  `dcc_controlled_file_distribution`, and the supporting enum / fields did not
  exist.

## GREEN:

- `mvn --% -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccCategoryDistributionRuleAdminServiceImplTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileQueryServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> PASS, including:
  - `DccBaseSchemaTest`
  - `DccCategoryDistributionRuleAdminServiceImplTest`
  - `DccControlledFileFinalizationServiceImplTest`
  - `DccControlledFileQueryServiceTest`

## Verification

- Updated schema files:
  - `sql/mysql/20260513_dcc_base_schema.sql`
  - `sql/mysql/20260515_dcc_runtime_schema_repair.sql`
  - `yudao-module-dcc/src/test/resources/sql/create_tables.sql`
- Updated persistence model:
  - `DccFileCategoryDistributionRuleDO`
  - `DccControlledFileDistributionDO`
- Validation command:
  - `python C:\Users\BJB110\.codex\skills\database-schema-delivery\scripts\validate_database_schema.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260516-dcc-distribution-medium-model\database-schema-evidence.md`

## Blockers

- none for code delivery
