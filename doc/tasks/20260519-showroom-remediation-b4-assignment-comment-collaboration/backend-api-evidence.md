# Backend API Evidence

Scope

- B4 assignment 与 product comment collaboration 后端链路。

Contract

- assignment: create / get / page / complete-and-submit
- product comment: create / page / reply / resolve
- notify linkage: `showroom_field_assignment.notify_message_id` 必须真实关联 `system_notify_message.id`

Validation

- 采用 BDD + 严格 TDD，先写失败测试，再做最小实现，最后执行指定 Maven 回归。

BDD:

- assignment create/get/page/complete-and-submit -> Given/When/Then 见 `execution-log.md`
- product comment create/page/reply/resolve -> Given/When/Then 见 `execution-log.md`
- notify linkage traceability -> Given/When/Then 见 `execution-log.md`

RED:

- `mvn -pl yudao-module-showroom '-Dtest=ShowroomAssignmentWorkflowTest,ShowroomDiscussionContentTest,ShowroomHttpApiIntegrationTest' '-Dsurefire.failIfNoSpecifiedTests=false' test` -> FAIL，`ShowroomApiRuntime` 与当前 admin controller 契约不一致。
- `mvn -pl yudao-module-showroom '-Dtest=ShowroomAssignmentWorkflowTest,ShowroomDiscussionContentTest,ShowroomHttpApiIntegrationTest' '-Dsurefire.failIfNoSpecifiedTests=false' test` -> FAIL，测试 notify template 缺少 `params` 导致真实通知校验失败。

GREEN:

- `mvn -pl yudao-module-showroom '-Dtest=ShowroomAssignmentWorkflowTest,ShowroomDiscussionContentTest,ShowroomHttpApiIntegrationTest' '-Dsurefire.failIfNoSpecifiedTests=false' test` -> PASS

Verification

- 目标命令：`mvn -pl yudao-module-showroom -Dtest=ShowroomAssignmentWorkflowTest,ShowroomDiscussionContentTest,ShowroomHttpApiIntegrationTest "-Dsurefire.failIfNoSpecifiedTests=false" test`
- 实际结果：PASS

Blockers

- 暂无；若发现 B3 契约与当前主干不一致，将按 task.md 记录精确 blocker。
