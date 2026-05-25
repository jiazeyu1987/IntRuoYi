# DCC 截图需求实现测试报告

当前已完成 T1、T2、T3。T4 前端流程动作与第四节点页面进入 ready。

## T1 Test Pass

- task id: `T1`
- tested cases: `TC-01`、`TC-02`
- actual result: PASS
- expected result: AC-01 到 AC-05 相关后端单测通过。
- evidence: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileQueryServiceTest,DccControlledFilePreviewDownloadApiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> BUILD SUCCESS，64 tests passed。
- regression evidence: `python -m pytest script/tests/test_dcc_screenshot_t1_sql.py` -> PASS，1 test passed。
- blockers: 无。
- unresolved issues: T4/T5/T6 尚未完成；真实路径 E2E 等待后续切片。

## T2 Test Pass

- task id: `T2`
- tested cases: `TC-03`
- actual result: PASS
- expected result: AC-01 到 AC-05 相关前端上传、列表、详情、下载确认契约通过。
- evidence: `node scripts/dcc-screenshot-t2-frontend.test.mjs` -> PASS，4 tests passed。
- regression evidence: `node scripts/dcc-controlled-file-download-auth.test.mjs` -> PASS，3 tests passed；`node scripts/dcc-controlled-browser-version-selector.test.mjs` -> PASS，3 tests passed；`pnpm ts:check` -> PASS。
- blockers: 无。
- unresolved issues: T4 还需要把流程动作和第四节点附件入口接到页面。

## T3 Test Pass

- task id: `T3`
- tested cases: `TC-04` 后端部分
- actual result: PASS
- expected result: AC-06 到 AC-10 后端 DCC 流程动作、申请人会签选择、第四节点材料门禁通过。
- RED evidence: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileTaskActionApiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，缺少预期接口、字段和错误码。
- GREEN evidence: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileTaskActionApiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，55 tests passed。
- regression evidence: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileTaskActionApiTest,DccControlledFileQueryServiceTest,DccControlledFilePreviewDownloadApiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，77 tests passed。
- schema evidence: `python -m pytest script\tests\test_dcc_screenshot_t1_sql.py script\tests\test_dcc_screenshot_t3_sql.py` -> PASS，3 tests passed；`mvn -pl yudao-module-dcc -am "-Dtest=DccBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，4 tests passed。
- full backend evidence: `mvn -pl yudao-module-dcc -am test` -> PASS，211 tests passed。
- blockers: 无。
- unresolved issues: 前端 T4 需隐藏或替换 BPM 通用动作，避免用户绕过 DCC 专用回退、转交、加签接口。
