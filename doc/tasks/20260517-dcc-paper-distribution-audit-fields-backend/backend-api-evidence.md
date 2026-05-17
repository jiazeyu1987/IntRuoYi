# Backend API Evidence

## Scope And Target

- Task:
  `doc/tasks/20260517-dcc-paper-distribution-audit-fields-backend/`
- Owned backend area:
  `yudao-module-dcc`
- Target:
  persist and expose who/when acknowledged a PAPER distribution row.

## Requirement To Behavior Matrix

- BDD: paper acknowledge stores who and when.
- BDD: paper acknowledge response exposes audit fields.
- BDD: existing PAPER confirmation behavior remains intact.

## Contract

- Existing PAPER acknowledge endpoint:
  `POST /dcc/controlled-files/{id}/paper-distributions/{distributionId}/acknowledge`
- Detail response target:
  `DccControlledFileDistributionStatusRespVO`

## Validation

- Targeted test command:
  `mvn --% -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccPaperDistributionAckServiceTest,DccControlledFileQueryServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Evidence validation command:
  `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260517-dcc-paper-distribution-audit-fields-backend\backend-api-evidence.md`

## RED:

- Before this slice, PAPER acknowledge changed only row status and kept no
  explicit acknowledgment actor/time audit fields.

## GREEN:

- `mvn --% -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccPaperDistributionAckServiceTest,DccControlledFileQueryServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> PASS, 13 tests green.

## Verification

- Changed backend files:
  - `sql/mysql/20260513_dcc_base_schema.sql`
  - `sql/mysql/20260515_dcc_runtime_schema_repair.sql`
  - `yudao-module-dcc/src/test/resources/sql/create_tables.sql`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/dataobject/file/DccControlledFileDistributionDO.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileDistributionStatusRespVO.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccPaperDistributionAckServiceImpl.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceImpl.java`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/DccBaseSchemaTest.java`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccPaperDistributionAckServiceTest.java`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceTest.java`

## Blockers

- none for code delivery
