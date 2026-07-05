# DCC 批量识别 failure_message 截断缺陷证据

## Bug Summary

- 批量识别进度弹窗出现 `Data truncation: Data too long for column 'failure_message' at row 1`。
- Expected: 单文件识别失败时，失败账本仍应写入可读失败原因，且不超过 `dcc_controlled_file_recognition_record.failure_message` 的 512 字符列契约。

## Reproduction

- 路径：批量识别中的单文件项目码识别失败，异常消息超过 512 字符。
- RED: `mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileProjectCodeRecognitionServiceTest#recognizeProjectCode_truncatesLongFailureMessageBeforePersistingRecord" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- RED result: FAIL，新增用例捕获失败账本，断言 `failureMessage.length() <= 512` 失败。

## Root Cause

- `DccControlledFileBatchRecognitionServiceImpl` 已对任务进度字段 `lastFailureMessage` 和批量补写失败账本做截断。
- `DccControlledFileProjectCodeRecognitionServiceImpl` 自身捕获异常并写失败账本时，`resolveFailureMessage` 直接返回原始异常消息，导致超长文本进入 `dcc_controlled_file_recognition_record.failure_message`。

## Regression Test

- 新增/更新：`DccControlledFileProjectCodeRecognitionServiceTest#recognizeProjectCode_truncatesLongFailureMessageBeforePersistingRecord`。
- 覆盖：Codex 内容识别抛出 600 字符异常时，失败账本状态为 `FAILED`、保留 `batchTaskId`，且 `failureMessage` 长度不超过 512。

## Verification

- GREEN: `mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileProjectCodeRecognitionServiceTest#recognizeProjectCode_truncatesLongFailureMessageBeforePersistingRecord" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- GREEN result: PASS，1 test。
- REGRESSION command: `mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileProjectCodeRecognitionServiceTest,DccControlledFileBatchRecognitionServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- REGRESSION result: PASS，43 tests。

## Risk And Scope

- 风险：仅截断失败原因文本，不改变识别匹配、任务计数、claim 或异常传播逻辑。
- 回归范围：DCC 项目码识别失败账本、DCC 批量识别进度统计。

## Blockers And Follow-up

- Blockers: none。
- Follow-up: 若未来扩展 `failure_message` 列宽，应同步更新服务常量和回归测试断言。
