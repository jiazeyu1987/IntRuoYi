# 缺陷回归证据：NAS 转移使用所选文件类别

## Bug Summary

用户在 DCC NAS 转移时选择文件类别“其他”，但转移完成后系统按 NAS 目录名自动创建 `1 PD 扫描件`、`2 GL 扫描件`、`3 RE 扫描件`、`3-1 RE 可编辑` 等文件类别。

## Expected Behavior

选择“其他”后，所有转入文件都应归入“其他”文件类别；NAS 目录只应作为 DCC 目录树存在，不应自动成为文件类别。

## Reproduction

- Read-only SQL evidence shows NAS transfer task `4` selected `template_category_id=906104` named `其他`.
- Read-only SQL evidence shows generated categories with `source=NAS_TRANSFER` and remarks `Created from NAS transfer task`.

## Root Cause

- 旧实现将用户选择的 `template_category_id` 解释为“模板类别”，不是最终类别。
- 文件导入前会按父 DCC 目录名解析或创建 `dcc_file_category`，并复制模板类别治理配置，导致 NAS 目录名进入 DCC 文件类别。

## Regression Test

- `DccControlledFileNasTransferServiceTest#processWaitingTasks_usesSelectedCategoryInsteadOfCreatingDirectoryCategory`
- 断言导入文件提交给 `workflowService.submitControlledFileWithoutApproval` 时 `categoryId` 为所选类别，并验证 `categoryMapper.insert(...)` 未被调用。

## RED:

- `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest#processWaitingTasks_usesSelectedCategoryInsteadOfCreatingDirectoryCategory -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL，新增选择类别回归预期在旧实现下不满足。

## GREEN:

- `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest#processWaitingTasks_usesSelectedCategoryInsteadOfCreatingDirectoryCategory -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，1 test。
- `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFileNasTransferServiceTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，12 tests。

## Risk And Regression Scope

- 覆盖 NAS 转移目录同步、文件导入、长文件编号、ACL 快照、失败消息截断等既有服务级回归。
- 不执行真实 NAS 转移 E2E，避免在运行库额外创建目录、文件和任务数据；本次分类归属行为由服务测试直接覆盖。

## Verification

- Target regression and full NAS transfer service regression both passed after the fix.

## Blockers And Follow-Up

- none
