# Backend API Evidence: DCC 站内信真实发送打通

## Scope

- `yudao-module-dcc/src/main/java/**/service/file/**`
- `yudao-module-dcc/src/test/java/**/service/file/**`
- `sql/mysql/20260513_dcc_notify_template_seed.sql`

## API Contract And Data Contract

- DCC finalization currently creates local `dcc_controlled_file_message_job` rows for `dcc_distribution` and `dcc_training`.
- This task must extend that flow so DCC actually calls the system notify send API and persists final `SENT / FAILED` state on the same job rows.
- No database schema change is planned; existing columns `status`, `error_message`, and `sent_at` are sufficient.
- Updated seed file: `sql/mysql/20260513_dcc_notify_template_seed.sql`
  - added `dcc_distribution`
  - added `dcc_training`
  - added `dcc_obsolete`

## Auth, Permissions, Validation, And Error Behavior

- DCC notify delivery must continue to respect existing DCC permission gates before finalization.
- Missing notify template, missing recipient, or downstream notify send failure must fail fast.
- No fallback, mock-success, or silent retry branch may be introduced.

## Required Config, Services, Fixtures, And Migrations

- DCC runtime notify templates must exist for:
  - `dcc_distribution`
  - `dcc_training`
  - `dcc_obsolete`
- System notify send API must be available from `yudao-module-system`.
- Existing MySQL seed file `sql/mysql/20260513_dcc_notify_template_seed.sql` will be updated instead of adding a new schema migration.

## BDD Scenarios

- 公盘下发审批完成后真实发送站内信
- 培训任务创建后真实发送站内信
- 模板缺失或发送失败必须失败并留痕

## BDD:

- 公盘下发审批完成后真实发送站内信
- 培训任务创建后真实发送站内信
- 模板缺失或发送失败必须失败并留痕

## RED Command And Expected Failure

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccNotifyTemplateSeedTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileObsoleteServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Expected RED reason:
  - distribution/training/obsolete jobs stayed at `PENDING`
  - `messageJobMapper.updateById(...)` was never called
  - DCC never called `NotifyMessageSendApi.sendSingleMessageToAdmin(...)`
  - notify seed file missed `dcc_distribution` / `dcc_training` / `dcc_obsolete`

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccNotifyTemplateSeedTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileObsoleteServiceTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL
- Failure evidence:
  - distribution/training/obsolete jobs stayed at `PENDING`
  - `messageJobMapper.updateById(...)` was never called
  - DCC never called `NotifyMessageSendApi.sendSingleMessageToAdmin(...)`
  - notify seed file missed `dcc_distribution` / `dcc_training` / `dcc_obsolete`

## GREEN Command And Passing Result

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccControlledFileFinalizationServiceImplTest,DccControlledFileMessageOutboxTest,DccControlledFilePublicationFlowTest,DccNotifyTemplateSeedTest,DccControlledFileObsoleteServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
- PASS:
  - 15 targeted DCC tests passed
  - distribution/training/obsolete notify paths called the real system notify send API in unit tests
  - message jobs transitioned from `PENDING` to `SENT`
  - seed file exposed all required DCC notify templates

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccControlledFileFinalizationServiceImplTest,DccControlledFileMessageOutboxTest,DccControlledFilePublicationFlowTest,DccNotifyTemplateSeedTest,DccControlledFileObsoleteServiceTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- Passing evidence:
  - 15 targeted DCC tests passed
  - distribution/training/obsolete notify paths called the real system notify send API in unit tests
  - message jobs transitioned from `PENDING` to `SENT`
  - seed file exposed all required DCC notify templates

## Contract Or Integration Verification

- DCC `PUBLIC_FOLDER` distribution now:
  - inserts `dcc_controlled_file_message_job`
  - dispatches `NotifyMessageSendApi.sendSingleMessageToAdmin(...)`
  - updates the same job row to `SENT` and writes `sent_at`
- DCC training assignment now follows the same send-and-update path.
- DCC obsolete notification now follows the same send-and-update path.
- Paper distribution remains unchanged and still does not create digital recipient notifications.

## Observability Touchpoints

- `dcc_controlled_file_message_job.status`
- `dcc_controlled_file_message_job.error_message`
- `dcc_controlled_file_message_job.sent_at`
- system notify message creation through the notify send API
- transactional after-commit dispatch path for finalization and obsolete flows

## Blockers And Downstream Skill Needs

- No code blocker remains.
- Operational note: this slice sends newly created DCC message jobs. Historical already-persisted `PENDING` rows are not replayed by this change and would need a separate replay task if legacy backlog delivery is required.
