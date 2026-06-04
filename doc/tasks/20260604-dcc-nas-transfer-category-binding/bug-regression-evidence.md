# Bug Regression Evidence: DCC NAS 转移类别目录绑定后端提示

## Bug Summary And Expected Behavior

NAS 转移选择 `其他(906104)` 时，因本机活动目录绑定丢失而返回英文内部异常。预期本机 `906104 / 其他` 恢复正式活动目录绑定；其他未绑定类别仍 fail fast，并返回中文业务提示“当前 DCC 模板类别未绑定受控目录，请先在 DCC 文件类别维护目录绑定”。

## Reproduction Command Or Path

- `mvn -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest test`
- 本机只读 SQL 查询 `dcc_file_category`、`dcc_file_directory`、`dcc_category_directory_binding`

## Root Cause

`DccControlledFileNasTransferServiceImpl.requireSelectedCategoryContext` 在同步请求和快照后台路径中直接拼接英文 `IllegalStateException`。同时本机 `906104 / 其他` 的历史绑定 `906254 -> 906306 / 1. QMS documents` 已变为 `deleted=1`，导致用户选择默认模板类别时真实触发未绑定前置失败。

## Regression Test Added Or Updated

- `DccControlledFileNasTransferServiceTest.transfer_rejectsSelectedCategoryWithoutDirectoryBinding`
- `DccControlledFileNasTransferServiceTest.processWaitingTasks_failsTaskWhenSelectedCategoryBindingMissing`

## RED Evidence

RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest test` -> FAIL，两个测试仍收到英文信息。
RED: read-only SQL -> FAIL，`906104 / 其他` 没有活动绑定，历史绑定 `906254` 和目录 `906306` 均为 `deleted=1`。

## GREEN Evidence

GREEN: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest test` -> PASS，15 tests passed。
GREEN: `source /tmp/apply-local-other-qms-binding.sql` -> PASS，创建活动目录 `906357 / 1. QMS documents` 和活动绑定 `906255`。
GREEN: post-fix read-only SQL -> PASS，`906104 / 其他` 的活动绑定数为 `1`。

## Verification

- `mvn -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest test`

## Risk And Regression Scope

范围限于 DCC NAS 转移类别绑定失败信息，以及本机 tenant `1` 的 `906104 / 其他` 目录绑定恢复。不放宽目录绑定前置条件。

## Blockers And Follow-Up Actions

- 暂无。
