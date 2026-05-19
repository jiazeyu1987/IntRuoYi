# Execution Log: DCC 审核批准待办改站内信

- 2026-05-19: Created backend task package `20260519-dcc-review-approve-notify-to-inbox`.
- BDD: DCC 审核人收到站内信待办 -> Given 流程定义为 `dcc-controlled-file-approval` 且任务被分配给审核人 / When BPM 触发任务分配通知 / Then 系统必须给审核人发送真实站内信，而不是短信。
- BDD: DCC 批准人收到站内信待办 -> Given 流程定义为 `dcc-controlled-file-approval` 且任务被分配给批准人 / When BPM 触发任务分配通知 / Then 系统必须给批准人发送真实站内信，而不是短信。
- BDD: 非 DCC BPM 流程保持原通知方式 -> Given 任务分配来自非 DCC 流程定义 / When BPM 触发任务分配通知 / Then 系统必须继续保持原短信通知路径，不得被这次 DCC 改造意外切换。
- RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-bpm -am -Dtest=BpmTaskConvertTest,BpmMessageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL before the fix, BPM task-assigned DTO had no process definition key, `BpmMessageServiceImpl` only called `SmsSendApi`, and there was no DCC review/approve inbox template.
- GREEN: `python -m pytest D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\tests\test_dcc_notify_sql_scripts.py -q` -> PASS, DCC notify seed now includes `dcc_task_assigned`.
- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-bpm -am -Dtest=BpmTaskConvertTest,BpmMessageServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, DCC task assignment now routes to station messages while non-DCC task assignment still uses SMS.
- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -am -Dtest=DccNotifyTemplateSeedTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, DCC seed verification recognizes the new review/approve task-assigned template.
