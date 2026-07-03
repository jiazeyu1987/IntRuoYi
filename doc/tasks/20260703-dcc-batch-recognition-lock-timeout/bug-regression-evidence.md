# Bug Regression Evidence: DCC 批量识别锁等待超时

## Bug Summary

DCC 受控浏览批量识别在配置多个 Codex worker 时，多个 worker 并发完成单文件识别后同时更新同一条批量任务进度行，容易触发 MySQL/InnoDB `Lock wait timeout exceeded; try restarting transaction`。截图显示 5 个 Codex worker 运行、仅处理 3 个文件后 3 个失败，最后错误为锁等待超时。

## Expected Behavior

不同 worker 可以并发识别不同文件，但批量任务进度行应由协调线程串行持久化，不能让 worker 并发争抢同一任务进度行；单文件真实识别失败仍应记录失败账本并更新最终统计。

## Reproduction Command

`mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileBatchRecognitionServiceTest#processWaitingTasksDoesNotLetWorkersConcurrentlyUpdateTaskProgressRow" "-Dsurefire.failIfNoSpecifiedTests=false" test`

## Root Cause

旧实现中 `processCandidates` 将每个候选文件交给 worker 后，worker 内部执行 `processOneCandidate -> updateProgressAfterCandidate -> updateTaskProgress`，直接调用 `taskMapper.updateById` 写 `dcc_controlled_file_batch_recognition_task` 同一行进度。5 个 worker 同时完成时会并发更新同一任务行，形成热点行锁。

## Regression Test

新增 `DccControlledFileBatchRecognitionServiceTest#processWaitingTasksDoesNotLetWorkersConcurrentlyUpdateTaskProgressRow`，通过模拟 5 个 worker 同时完成识别，并在 `taskMapper.updateById` 中检测并发进度行更新，证明旧实现会失败。

## RED: Regression

`mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileBatchRecognitionServiceTest#processWaitingTasksDoesNotLetWorkersConcurrentlyUpdateTaskProgressRow" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，旧实现触发 `task progress row updated concurrently by worker threads`，任务状态变成 `FAILED`。

## Fix

多 worker 模式改为 `ExecutorCompletionService<CandidateOutcome>`：worker 只执行文件级认领、识别和失败账本写入并返回处理结果；批量协调线程按完成结果串行调用 `updateProgressAfterCandidate` 写任务进度行。

## GREEN: Fix Verification

`mvn.cmd -pl yudao-module-dcc -am clean "-Dtest=DccControlledFileBatchRecognitionServiceTest#processWaitingTasksDoesNotLetWorkersConcurrentlyUpdateTaskProgressRow" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，1 test。

## Verification

`mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileBatchRecognitionServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，15 tests。

## Risk And Regression Scope

风险集中在批量识别任务进度刷新节奏：进度仍在每个文件完成后更新，但由协调线程串行写入。文件级识别、失败账本、停止任务、成功/失败统计保持既有语义。

## Blockers And Follow-Up

无阻塞。本轮未执行真实页面 E2E、未操作服务器、未修改 schema。
