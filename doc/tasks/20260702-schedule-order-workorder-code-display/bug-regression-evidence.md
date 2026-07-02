# Bug Regression Evidence: 排产工单列表工单编号显示修复

## Bug Summary And Expected Behavior

- Bug: 排产工单列表的“工单编码”列只读取分页响应 `erpWorkOrderCode`，历史排产记录该冗余字段为空时，列表显示 `--`。
- Expected: 后端分页响应基于有效 `workOrderId` 从关联生产工单补齐 `erpWorkOrderCode`，前端列表显示真实工单编号。

## Reproduction Command Or Path

- `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderControllerTest#getScheduleOrderPage_backfillsWorkOrderCodeFromLinkedWorkOrderWhenScheduleCodeMissing test`
- 用户路径：进入 `/mes/pro/schedule-order` 排产工单列表查看“工单编码”列。

## Root Cause

- 排产工单列表前端按分页响应 `erpWorkOrderCode` 渲染“工单编码”，但后端响应组装只复制排产工单表的冗余字段；历史排产记录该字段为空时，即使 `workOrderId` 有效，也不会从关联生产工单补齐编号。

## Regression Test Added Or Updated

- `yudao-module-mes/src/test/java/cn/iocoder/yudao/module/mes/controller/admin/pro/scheduleorder/MesProScheduleOrderControllerTest.java`

## RED Command And Expected Failure

- `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderControllerTest#getScheduleOrderPage_backfillsWorkOrderCodeFromLinkedWorkOrderWhenScheduleCodeMissing test` -> FAIL, expected reason: 历史排产记录 `erpWorkOrderCode` 为空时响应没有从关联生产工单补齐工单编码。

RED: `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderControllerTest#getScheduleOrderPage_backfillsWorkOrderCodeFromLinkedWorkOrderWhenScheduleCodeMissing test` -> FAIL, expected reason: 历史排产记录 `erpWorkOrderCode` 为空时响应没有从关联生产工单补齐工单编码。

## GREEN Command And Passing Result

- `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderControllerTest#getScheduleOrderPage_backfillsWorkOrderCodeFromLinkedWorkOrderWhenScheduleCodeMissing test` -> PASS, Tests run: 1, Failures: 0, Errors: 0, Skipped: 0。

GREEN: `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderControllerTest#getScheduleOrderPage_backfillsWorkOrderCodeFromLinkedWorkOrderWhenScheduleCodeMissing test` -> PASS, Tests run: 1, Failures: 0, Errors: 0, Skipped: 0。

## Verification

- `node tests/e2e/mes-schedule-order-workorder-link-static.spec.js` -> PASS。
- `node tests/e2e/mes-schedule-order-freeze-visibility-static.spec.js` -> PASS。
- `node tests/e2e/mes-pro-schedule-order-pool-static.spec.js` -> PASS。
- 验证结论：排产工单分页接口补齐历史记录缺失的 `erpWorkOrderCode`，列表“工单编码”列恢复真实编号显示，且不影响冻结态样式和工单池静态契约。

## Risk And Regression Scope

- 范围限定在排产工单分页/详情响应组装；不修改排产工单持久化结构、不修改前端兜底、不修改冻结/解冻/查询流程。

## Blockers And Follow-Up Actions

- 暂无。
