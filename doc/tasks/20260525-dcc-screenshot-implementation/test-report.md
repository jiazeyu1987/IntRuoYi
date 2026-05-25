# DCC 截图需求实现测试报告

当前已完成 T1、T2、T3、T4。T5 后端与前端实现已通过目标验证，等待后端提交后进入 T6 系统级真实路径验证。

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

## T4 Test Pass

- task id: `T4`
- tested cases: `TC-04` 前端部分
- actual result: PASS
- expected result: AC-06 到 AC-10 相关前端流程动作、申请人会签选择、第四节点盖章 PDF/培训记录入口通过。
- evidence: `node scripts/dcc-screenshot-t4-frontend.test.mjs` -> PASS，4 tests passed。
- regression evidence: `node scripts/dcc-screenshot-t2-frontend.test.mjs` -> PASS，4 tests passed；`node scripts/dcc-controlled-file-download-auth.test.mjs` -> PASS，3 tests passed；`node scripts/dcc-controlled-browser-version-selector.test.mjs` -> PASS，3 tests passed；`pnpm ts:check` with `NODE_OPTIONS=--max-old-space-size=12288` -> PASS。
- blockers: 无。
- unresolved issues: T5 继续补齐发放回执、外来文件评审和密码策略。

## T5 Test Pass

- task id: `T5`
- tested cases: `TC-05`
- actual result: PASS
- expected result: AC-11 到 AC-16 相关电子发放签收、纸质发放回收、发放记录导出打印、外来文件评审和系统密码策略通过。
- RED evidence: `mvn -pl yudao-module-dcc -am "-Dtest=DccDistributionReceiptServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，缺少预期签收接口、VO、字段和错误码；`mvn -pl yudao-module-dcc -am "-Dtest=DccPaperDistributionAckServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，缺少纸质回收状态和服务接口；`mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileQueryServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，缺少外来文件流程类型；`mvn -pl yudao-module-system -am "-Dtest=AdminUserServiceImplTest,AdminAuthServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，缺少密码策略能力。
- GREEN evidence: `mvn -pl yudao-module-dcc -am "-Dtest=DccPaperDistributionAckServiceTest,DccDistributionReceiptServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，9 tests passed；`mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileQueryServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，69 tests passed；`mvn -pl yudao-module-system -am "-Dtest=AdminUserServiceImplTest,AdminAuthServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，62 tests passed。
- frontend evidence: `node scripts\dcc-screenshot-t5-frontend.test.mjs` -> PASS，3 tests passed；`pnpm ts:check` with `NODE_OPTIONS=--max-old-space-size=12288` -> PASS；frontend commit `ea324d5d 任务: 实现DCC发放回执前端入口`。
- schema evidence: `python -m pytest script\tests\test_dcc_screenshot_t1_sql.py script\tests\test_dcc_screenshot_t3_sql.py script\tests\test_dcc_screenshot_t5_sql.py script\tests\test_system_password_policy_sql.py` -> PASS，7 tests passed。
- regression evidence: `mvn -pl yudao-module-system,yudao-module-dcc -am "-Dtest=AdminUserServiceImplTest,AdminAuthServiceImplTest,DccDistributionReceiptServiceImplTest,DccPaperDistributionAckServiceTest,DccControlledFileWorkflowServiceImplTest,DccControlledFileQueryServiceTest,DccBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，DCC 82 tests passed，System 62 tests passed；`mvn -pl yudao-module-system,yudao-module-dcc -am test` -> PASS，System module 482 tests run with 9 skipped and 0 failures/errors，DCC module 219 tests run with 0 failures/errors。
- blockers: 无。
- unresolved issues: T6 仍需在测试租户真实路径上做 Playwright/E2E 收口。
