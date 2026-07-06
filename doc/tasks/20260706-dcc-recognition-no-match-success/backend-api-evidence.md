# Backend API Evidence

## Scope

- Endpoint: `POST /dcc/controlled-files/{id}/recognize-project-code`
- Service: `DccControlledFileProjectCodeRecognitionServiceImpl`
- Batch task integration: `DccControlledFileBatchRecognitionServiceImpl`

## API Contract

- Matched result: return project code fields and `recognitionStatus=SUCCESS`.
- No-match result: return `controlledFileId`, `recognitionStatus=NO_MATCH`, and no matched project code fields.
- System failure: throw the existing service exception and persist `FAILED` recognition record when enough context exists.

## Data Contract

- Recognition ledger status values:
  - `SUCCESS`: matched a project/product entry.
  - `NO_MATCH`: recognition ran successfully but found no product/project entry.
  - `FAILED`: recognition workflow or dependency failed.

## Auth, Validation, And Errors

- Doc-control role requirement remains unchanged.
- Missing source file, missing candidates, missing version, invalid candidates, ambiguous matches, and downstream exceptions remain fail-fast errors.
- No-match is not an error and must not update product name/code on the controlled file.

## BDD

BDD: 识别完成但未匹配产品名称 -> Given 文控文件可读取且识别服务正常返回空结果, When 用户点击识别基础信息, Then 接口正常返回 `NO_MATCH`，识别记录写入未匹配状态，受控文件产品名称和编码不被改写。
BDD: 系统异常仍识别失败 -> Given 文件读取、配置、候选集或识别服务发生异常, When 用户点击识别基础信息, Then 后端继续 fail fast，记录 `FAILED`，前端展示失败提示。
BDD: 批量识别统计区分未匹配 -> Given 批量识别中某个文件正常完成但没有匹配基础信息, When 任务汇总进度, Then 该文件不计入系统失败，保留可人工确认的未匹配结果。

## Verification

- RED: `mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileProjectCodeRecognitionServiceTest#recognizeProjectCode_emptyAiResultPersistsNoMatchWithoutUpdatingFile,DccControlledFileBatchRecognitionServiceTest#processWaitingTasksTreatsNoMatchRecognitionAsCompletedSuccess,DccControlledFileBatchRecognitionServiceTest#processWaitingTasksTreatsExistingNoMatchLedgerAsCompletedSuccess" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, response VO did not expose `recognitionStatus`.
- GREEN: `mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileProjectCodeRecognitionServiceTest#recognizeProjectCode_emptyAiResultPersistsNoMatchWithoutUpdatingFile,DccControlledFileBatchRecognitionServiceTest#processWaitingTasksTreatsNoMatchRecognitionAsCompletedSuccess,DccControlledFileBatchRecognitionServiceTest#processWaitingTasksTreatsExistingNoMatchLedgerAsCompletedSuccess" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 3 tests, 0 failures.
- GREEN: `mvn.cmd -pl yudao-module-dcc -am "-Dtest=DccControlledFileProjectCodeRecognitionServiceTest,DccControlledFileBatchRecognitionServiceTest,DccControlledFileProjectCodeRecognitionControllerTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, 47 tests, 0 failures.

## Observability

- Single-file recognition ledger now records `status=NO_MATCH` for business-empty results.
- Batch recognition reuses ledger status and treats `NO_MATCH` as completed/non-failed.

## Blockers

- None.
