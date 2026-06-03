# 缺陷回归证据：NAS 转移所选类别目录绑定校验

## Bug Summary

DCC NAS 转移选择一个启用但未绑定目录的文件类别时，旧实现仍会创建并执行转移任务。任务进入文件提交阶段后，受控文件工作流逐条返回 `File category is not bound to a directory`，导致大量文件项失败且根因暴露过晚。

## Expected Behavior

NAS 转移必须在创建任务和执行等待任务前校验所选类别的活动目录绑定。缺少绑定时直接阻断，不读取 NAS 文件、不上传原件、不创建 DCC 文件；绑定存在但不覆盖目标 DCC 目录时，文件项应在 `category` 阶段失败。

## Reproduction Command

`mvn --% -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest#transfer_rejectsSelectedCategoryWithoutDirectoryBinding+processWaitingTasks_failsTaskWhenSelectedCategoryBindingMissing -Dsurefire.failIfNoSpecifiedTests=false test`

## Root Cause

上一轮 NAS 转移修复把导入文件统一归入用户选择的类别，但 `DccControlledFileNasTransferServiceImpl` 只校验该类别存在且启用。`DccControlledFileWorkflowServiceImpl.prepareSubmitContext(...)` 仍要求类别目录绑定存在并覆盖提交目录，因此缺绑定配置会延迟到每个文件 submit 阶段才失败。

## Regression Test

- `transfer_rejectsSelectedCategoryWithoutDirectoryBinding`
- `processWaitingTasks_failsTaskWhenSelectedCategoryBindingMissing`
- `processWaitingTasks_failsFileBeforeReadWhenSelectedCategoryBindingDoesNotCoverDirectory`

## RED

RED: `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest#transfer_rejectsSelectedCategoryWithoutDirectoryBinding+processWaitingTasks_failsTaskWhenSelectedCategoryBindingMissing -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL，旧实现未提前阻断缺目录绑定类别。

## GREEN

GREEN: `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest#transfer_rejectsSelectedCategoryWithoutDirectoryBinding+processWaitingTasks_failsTaskWhenSelectedCategoryBindingMissing -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，2 tests.

## Verification

GREEN: `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，15 tests.

## Regression Scope

GREEN: `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest,DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，82 tests.

## Risk

已有未绑定类别的 NAS 转移请求会比旧实现更早失败。这是预期的 fail-fast 行为；实际迁移前需要先在 DCC 文件类别管理中为所选类别配置能覆盖目标目录的绑定。

## Blockers

none
