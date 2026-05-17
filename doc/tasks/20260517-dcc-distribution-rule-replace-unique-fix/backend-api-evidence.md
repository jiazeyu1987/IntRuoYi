# Backend API Evidence

## Scope And Target

- Task:
  `doc/tasks/20260517-dcc-distribution-rule-replace-unique-fix/`
- Owned backend area:
  `yudao-module-dcc`
- Target:
  make category distribution-rule save behave as true replace semantics without
  duplicate-key failure.

## Requirement To Behavior Matrix

- BDD: repeated save replaces the same department rule instead of failing.
- BDD: replace semantics leave only the newly submitted rows active.

## Contract

- Endpoint:
  `PUT /dcc/file-categories/{id}/distribution-rules`
- The request and response contract stay unchanged.
- The fix only changes replace semantics under the hood.

## Validation

- Targeted test command:
  `mvn --% -pl yudao-module-dcc -Dtest=DccCategoryDistributionRuleAdminServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Evidence validation command:
  `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260517-dcc-distribution-rule-replace-unique-fix\backend-api-evidence.md`

## RED:

- `mvn --% -pl yudao-module-dcc -Dtest=DccCategoryDistributionRuleAdminServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> FAIL, after the test schema mirrored the real unique constraint, repeated
  save of the same `category + department` produced a duplicate-key error.

## GREEN:

- `mvn --% -pl yudao-module-dcc -Dtest=DccCategoryDistributionRuleAdminServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> PASS, repeated save now succeeds and returns exactly one row with the
  updated `distributionMedium`.

## Verification

- Changed backend files:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/mysql/category/DccFileCategoryDistributionRuleMapper.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccCategoryDistributionRuleAdminServiceImpl.java`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/category/DccCategoryDistributionRuleAdminServiceImplTest.java`
  - `yudao-module-dcc/src/test/resources/sql/create_tables.sql`

## Blockers

- none for code delivery
