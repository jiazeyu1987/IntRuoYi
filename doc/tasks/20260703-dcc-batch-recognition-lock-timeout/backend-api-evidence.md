# Backend API Evidence: DCC 批量识别任务并发进度持久化

## Scope

后端服务：`DccControlledFileBatchRecognitionServiceImpl` 的批量识别任务执行器，覆盖 worker 并发处理、文件级认领、失败账本和任务进度持久化。

## API And Data Contract

不改变外部接口字段。`dcc_controlled_file_batch_recognition_task` 的 `processedCount/successCount/failedCount/skippedExistingCount/remainingCount/lastFailureMessage/status` 语义保持不变；`dcc_controlled_file_recognition_record` 失败账本语义保持不变。

## Auth, Permission, Validation, Error Behavior

本轮不改 Controller、权限注解或请求参数校验。缺少文件、识别服务异常等仍按单文件失败记录；批量任务级不可恢复异常仍失败并暴露最后错误。

## Required Config, Services, Fixtures, Migrations

不新增配置，不修改 schema，不新增迁移。测试使用现有 Mockito 单元测试 fixture。

## BDD Scenarios

- BDD: 并发 worker 不争抢任务进度行 -> Given 批量识别任务配置 5 个 worker 且候选文件为多个不同文件 / When 各 worker 并发完成单文件识别 / Then 单文件识别和识别账本可并发执行，但任务进度行只由协调线程按快照持久化，不因 worker 同时更新同一行产生锁等待超时。
- BDD: 文件识别失败仍记录失败账本 -> Given 某个文件识别服务在写入成功账本前失败 / When 批量任务继续处理后续文件 / Then 系统记录该文件失败账本和最后错误，并完成任务统计，不吞异常也不返回默认成功。

## RED: Regression

`mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileBatchRecognitionServiceTest#processWaitingTasksDoesNotLetWorkersConcurrentlyUpdateTaskProgressRow" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，旧实现 worker 并发写任务进度行导致任务 FAILED。

## GREEN: Fix Verification

`mvn.cmd -pl yudao-module-dcc -am clean "-Dtest=DccControlledFileBatchRecognitionServiceTest#processWaitingTasksDoesNotLetWorkersConcurrentlyUpdateTaskProgressRow" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，1 test。

## Verification

`mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileBatchRecognitionServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，15 tests，覆盖批量识别成功/失败、失败账本、停止任务、worker 并发数和进度持久化契约。

## Observability Touchpoints

保留既有任务 `lastFailureMessage` 和服务日志。锁等待不再作为单文件失败来源被 worker 并发进度写入放大。

## Blockers And Downstream Skill Needs

无阻塞；无 schema 变更，不需要数据库迁移证据。
