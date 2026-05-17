# Backend API Evidence

## Scope And Target

- Task:
  `doc/tasks/20260516-dcc-distribution-medium-model/`
- Owned backend area:
  `yudao-module-dcc`
- Target:
  preserve and use DCC distribution delivery medium in backend contracts and
  finalization flow.

## Requirement To Behavior Matrix

- BDD: rule save/read contract preserves distribution medium -> Given a DCC
  category distribution rule is created or updated, When the rule is saved and
  read back, Then the backend contract must preserve `distributionMedium`.
- BDD: finalization distinguishes public-folder from paper -> Given a
  controlled file is approved, When finalization creates downstream
  distribution rows, Then `PAPER` must not reuse the same digital-recipient
  branch as `PUBLIC_FOLDER`.

- Requirement: rule save/read contract preserves delivery medium.
- Requirement: finalization creates medium-aware downstream records.
- Requirement: existing public-folder behavior remains explicit, and paper
  distribution no longer shares the same digital-recipient branch.

## Contract

- Rule write contract:
  - `DccCategoryDistributionRuleSaveReqVO`
  - new field: `distributionMedium`
- Rule read contract:
  - `DccCategoryDistributionRuleRespVO`
  - new field: `distributionMedium`
- Controlled-file detail contract:
  - `DccControlledFileDistributionStatusRespVO`
  - new field: `distributionMedium`

## Validation

- Targeted test command:
  - `mvn --% -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccCategoryDistributionRuleAdminServiceImplTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileQueryServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Evidence validation command:
  - `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260516-dcc-distribution-medium-model\backend-api-evidence.md`

## RED:

- `mvn --% -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccCategoryDistributionRuleAdminServiceImplTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileQueryServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> FAIL initially, because backend rule save/read and finalization logic had
  no first-class distribution-medium support.

## GREEN:

- `mvn --% -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccCategoryDistributionRuleAdminServiceImplTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileQueryServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> PASS, proving:
  - rule save/read keeps `distributionMedium`
  - finalization snapshots `distributionMedium`
  - `PAPER` no longer shares the same digital-recipient branch as
    `PUBLIC_FOLDER`
  - controlled-file detail read-side returns `distributionMedium` in
    `distributionStatuses`

## Verification

- Updated backend contract / behavior files:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/enums/DccDistributionMediumEnum.java`
  - `.../controller/admin/category/vo/DccCategoryDistributionRuleSaveReqVO.java`
  - `.../controller/admin/category/vo/DccCategoryDistributionRuleRespVO.java`
  - `.../controller/admin/file/vo/DccControlledFileDistributionStatusRespVO.java`
  - `.../service/category/DccCategoryDistributionRuleAdminServiceImpl.java`
  - `.../service/file/DccControlledFileFinalizationServiceImpl.java`
  - `.../service/file/DccControlledFileQueryServiceImpl.java`
- Minimal compile unblock delivered:
  - `.../controller/admin/file/vo/DccControlledFileUploadNameOptionRespVO.java`

## Blockers

- none for code delivery
