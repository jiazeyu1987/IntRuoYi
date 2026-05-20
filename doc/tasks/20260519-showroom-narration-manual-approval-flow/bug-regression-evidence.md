# Bug Regression Evidence: 修复展厅讲解提交链路自动推进发布

## Bug

`/showroom/narration/submit` 在一次请求内自动连续执行提交、主管审批、高昕审批和发布，导致讲解版本一点击提交就直接进入 `PUBLISHED` 并 live 生效。

## Expected

讲解版本必须经过人工提交、人工审批、人工确认发布后才生效；提交动作本身只能推进到待主管审批，`APPROVED` 也必须保持“待发布”语义。

## Reproduction

- 在讲解工作台准备一个已生成讲解稿与音频的讲解版本。
- 调用 `/showroom/narration/submit`。
- 观察返回状态与 live 读取结果。

## Root Cause

`ShowroomApiRuntime.submitNarration(...)` 直接把 `narrationService.submit(...)`、`supervisorApprove(...)`、`gaoxinApprove(...)`、`publish(...)` 串在了同一次请求里，前端“提交发布”按钮也只命中这条单接口自动链路。

## Regression Test

- 后端回归：`ShowroomHttpApiIntegrationTest.narrationSubmitShouldStayPendingUntilManualApprovalsAndPublish`
- 前端脚本回归：`scripts/showroom-admin-workflow-workbenches.test.mjs`
- 前端 API/路由契约回归：`scripts/showroom-admin-frontend.test.mjs`

RED: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomHttpApiIntegrationTest#narrationSubmitShouldStayPendingUntilManualApprovalsAndPublish" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, 断言期望 `PENDING_SUPERVISOR_REVIEW`，实际得到 `PUBLISHED`。

GREEN: `node --test scripts/showroom-admin-workflow-workbenches.test.mjs scripts/showroom-admin-frontend.test.mjs` -> PASS, 前端工作台与 API 契约已改为人工审批后生效语义。

## Verification

- 已将后端接口拆分为 `submit / supervisor-approve / gaoxin-approve / publish` 四步。
- 已将前端按钮从“提交发布”改为按状态显示“提交审批 / 主管审批通过 / 高昕审批通过 / 确认发布”。
- 已将 `APPROVED` 状态文案调整为“已批准待发布”，且不再标记为已生效成功态。

## Blockers

- `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomHttpApiIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` 当前会先在 `ShowroomPersistentContentService.java` 触发与本任务无关的编译错误：现有工作区里的内容持久化层与 `Showroom*DO` 契约不一致，导致 getter/setter/builder 方法大量缺失。
- 影响：本次任务暂时无法在当前工作区完成 showroom 后端 GREEN 与提交，需要先恢复这批现有未提交内容层改动的可编译状态。
