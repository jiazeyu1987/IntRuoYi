# Backend API Evidence: DCC 审核批准待办改站内信

## Scope

- `yudao-module-bpm/src/main/java/**/service/message/**`
- `yudao-module-bpm/src/main/java/**/service/task/**`
- `yudao-module-bpm/src/test/java/**/service/message/**`
- `yudao-module-bpm/src/test/java/**/service/task/**`
- `sql/mysql/20260513_dcc_notify_template_seed.sql`

## API Contract And Data Contract

- Current BPM task-assigned notifications use SMS template code `bpm_task_assigned`.
- This task adds a DCC-only station-message branch for task-assigned notifications when the process definition key is `dcc-controlled-file-approval`.
- Expected DCC task-assigned notify template will be added to the DCC notify seed.
- `BpmMessageSendWhenTaskCreatedReqDTO` now carries `processDefinitionKey`.

## Auth, Permissions, Validation, And Error Behavior

- Only DCC task-assigned notifications should change.
- Non-DCC BPM task notifications must preserve existing behavior.
- Missing DCC notify template or notify send failure must fail fast instead of silently falling back to SMS for DCC.

## Required Config, Services, Fixtures, And Migrations

- System notify send API must be available from `yudao-module-system`.
- DCC notify seed must include the DCC review/approve assigned-task station template `dcc_task_assigned`.
- No schema migration is expected.

## BDD Scenarios

- DCC 审核人收到站内信待办
- DCC 批准人收到站内信待办
- 非 DCC BPM 流程保持原通知方式

## RED Command And Expected Failure

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-bpm -am -Dtest=BpmTaskConvertTest,BpmMessageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Expected RED reason:
  - task-assigned message DTO lacked process-definition key context
  - BPM task assignment only called `SmsSendApi`
  - no DCC review/approve assigned-task station template existed

## GREEN Command And Passing Result

- `python -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_dcc_notify_sql_scripts.py -q`
- PASS:
  - DCC notify seed includes `dcc_task_assigned`
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-bpm -am -Dtest=BpmTaskConvertTest,BpmMessageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- PASS:
  - DCC task assignment uses `NotifyMessageSendApi`
  - non-DCC task assignment keeps `SmsSendApi`
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccNotifyTemplateSeedTest -Dsurefire.failIfNoSpecifiedTests=false test`
- PASS:
  - DCC seed verification recognizes `dcc_task_assigned`

## Contract Or Integration Verification

- `BpmTaskConvert` propagates `processDefinitionKey` into `BpmMessageSendWhenTaskCreatedReqDTO`.
- `BpmMessageServiceImpl.sendMessageWhenTaskAssigned(...)` now branches:
  - DCC process `dcc-controlled-file-approval` -> station message template `dcc_task_assigned`
  - all other BPM processes -> existing SMS template `bpm_task_assigned`
- DCC notify seed file `sql/mysql/20260513_dcc_notify_template_seed.sql` now includes `dcc_task_assigned`.

## Observability Touchpoints

- BPM task-assigned message branch selection
- DCC station-message template lookup
- system notify message creation through notify API

## Blockers And Downstream Skill Needs

- None currently.

## BDD:

- DCC 审核人收到站内信待办
- DCC 批准人收到站内信待办
- 非 DCC BPM 流程保持原通知方式

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-bpm -am -Dtest=BpmTaskConvertTest,BpmMessageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL
- Failure evidence:
  - task-assigned DTO lacked `processDefinitionKey`
  - BPM task assignment only called `SmsSendApi`
  - DCC review/approve assigned-task station template did not exist

## GREEN:

- `python -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_dcc_notify_sql_scripts.py -q` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-bpm -am -Dtest=BpmTaskConvertTest,BpmMessageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccNotifyTemplateSeedTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- Passing evidence:
  - DCC 审核/批准待办通知改走真实站内信
  - 非 DCC BPM 待办通知仍保持短信
  - DCC 通知种子包含 `dcc_task_assigned`
