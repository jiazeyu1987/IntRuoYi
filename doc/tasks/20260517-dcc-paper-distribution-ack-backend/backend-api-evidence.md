# Backend API Evidence

## Scope And Target

- Task:
  `doc/tasks/20260517-dcc-paper-distribution-ack-backend/`
- Owned backend area:
  `yudao-module-dcc`
- Target:
  add a minimal PAPER distribution acknowledge backend action.

## Requirement To Behavior Matrix

- BDD: paper distribution can be acknowledged.
- BDD: non-paper distribution cannot use the paper-ack action.
- BDD: category distribute permission is required.

## Contract

- Endpoint:
  `POST /dcc/controlled-files/{id}/paper-distributions/{distributionId}/acknowledge`
- Response:
  `CommonResult<Boolean>`
- The endpoint changes only the targeted PAPER row status.

## Validation

- Targeted test command:
  `mvn --% -pl yudao-module-dcc -Dtest=DccPaperDistributionAckServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Evidence validation command:
  `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260517-dcc-paper-distribution-ack-backend\backend-api-evidence.md`

## RED:

- `mvn --% -pl yudao-module-dcc -Dtest=DccPaperDistributionAckServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> FAIL, because the PAPER acknowledge service and error code did not exist.

## GREEN:

- `mvn --% -pl yudao-module-dcc -Dtest=DccPaperDistributionAckServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
  -> PASS, 4 tests green.

## Verification

- Changed backend files:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccPaperDistributionAckService.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccPaperDistributionAckServiceImpl.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/DccPaperDistributionController.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/DccControlledFileController.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/enums/ErrorCodeConstants.java`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccPaperDistributionAckServiceTest.java`

## Blockers

- none for code delivery
