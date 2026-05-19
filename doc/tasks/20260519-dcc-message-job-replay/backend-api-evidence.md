# Backend API Evidence: DCC 历史消息任务补发工具

## Scope

- `yudao-module-dcc/src/main/java/**/service/file/**`
- `yudao-module-dcc/src/main/java/**/controller/admin/file/**`
- `yudao-module-dcc/src/test/java/**/service/file/**`
- `yudao-module-dcc/src/test/java/**/controller/admin/file/**`

## API Contract And Data Contract

- Replay tool targets persisted DCC rows in `dcc_controlled_file_message_job`.
- Replay tool must only accept DCC jobs in `PENDING` or `FAILED`.
- Replay tool must reconstruct real notify template parameters from job business context:
  - `DISTRIBUTION`
  - `TRAINING`
  - `OBSOLETE`
- New replay endpoint:
  - `POST /dcc/controlled-files/message-jobs/replay`
  - body: `DccControlledFileMessageJobReplayReqVO`
  - result: replayed job count
- No schema change is planned.

## Auth, Permissions, Validation, And Error Behavior

- Replay entry is restricted to the existing DCC operational permission `dcc:controlled-file:stamp:retry`.
- Missing job, unsupported status, unsupported business type, or downstream notify send failure must fail fast.
- No fallback, silent skip, or partial fake success may be introduced.

## Required Config, Services, Fixtures, And Migrations

- DCC notify templates from the prior task must already exist:
  - `dcc_distribution`
  - `dcc_training`
  - `dcc_obsolete`
- System notify send API must be available from `yudao-module-system`.
- No migration is expected for this task.

## BDD Scenarios

- 管理员按消息任务编号补发历史 DCC 站内信
- 不支持的状态或不存在的任务必须失败
- 历史补发必须复用统一 DCC 消息发送路径

## RED Command And Expected Failure

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccControlledFileMessageReplayServiceTest,DccControlledFileTaskActionApiTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileMessageOutboxTest,DccControlledFileObsoleteServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Expected RED reason:
  - replay endpoint / replay service contract did not yet exist
  - historical message jobs could not be re-dispatched from persisted context
  - existing finalization/outbox/obsolete tests failed until the shared delivery path was wired consistently

## GREEN Command And Passing Result

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccControlledFileMessageReplayServiceTest,DccControlledFileTaskActionApiTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileMessageOutboxTest,DccControlledFileObsoleteServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
- PASS:
  - 20 targeted DCC tests passed
  - replay endpoint delegates to replay service
  - replay service re-sends `PENDING/FAILED` jobs and updates them to `SENT`
  - missing jobs and `SENT` jobs fail explicitly
  - finalization/outbox/obsolete flows still use the same shared delivery behavior after the refactor

## Contract Or Integration Verification

- Shared `DccControlledFileMessageDeliveryService` now owns:
  - after-commit send for newly created DCC jobs
  - immediate replay for persisted historical jobs
  - unified `SENT / FAILED` status write-back
- Replay currently supports persisted DCC jobs for:
  - `DISTRIBUTION`
  - `TRAINING`
  - `OBSOLETE`

## Observability Touchpoints

- `dcc_controlled_file_message_job.status`
- `dcc_controlled_file_message_job.error_message`
- `dcc_controlled_file_message_job.sent_at`
- replay endpoint response and exception path
- shared delivery path invocation from finalization/outbox/obsolete tests

## Blockers And Downstream Skill Needs

- No code blocker remains.
- Operational note: this tool currently replays explicitly supplied message job ids. If the user later wants “按状态批量补发”的后台入口，需要在本工具基础上追加批量筛选契约。

## BDD:

- 管理员按消息任务编号补发历史 DCC 站内信
- 不支持的状态或不存在的任务必须失败
- 历史补发必须复用统一 DCC 消息发送路径

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccControlledFileMessageReplayServiceTest,DccControlledFileTaskActionApiTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileMessageOutboxTest,DccControlledFileObsoleteServiceTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL
- Failure evidence:
  - replay endpoint / replay service contract did not yet exist
  - persisted DCC message jobs had no replay path
  - shared delivery path was not yet wired consistently into replay-capable tests

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccControlledFileMessageReplayServiceTest,DccControlledFileTaskActionApiTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileMessageOutboxTest,DccControlledFileObsoleteServiceTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- Passing evidence:
  - replay endpoint delegates correctly
  - replay service replays `PENDING/FAILED` jobs and marks success as `SENT`
  - `SENT` jobs and missing ids fail explicitly
  - finalization/outbox/obsolete regressions remained green after shared-delivery refactor
