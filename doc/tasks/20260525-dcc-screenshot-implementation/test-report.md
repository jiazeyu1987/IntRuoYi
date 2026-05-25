# DCC 截图需求实现测试报告

当前 T1 到 T6 已完成。代码级 TDD/BDD 验证、后端 System+DCC 模块回归、前端静态契约与类型检查、测试租户真实上传和第一层审批路径均通过。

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
- unresolved issues: 无；T6 已完成测试租户真实路径收口。

## T6 Test Pass

- task id: `T6`
- tested cases: `TC-06`
- actual result: PASS
- expected result: 测试租户真实前端入口、受控文件上传提交、四层路线快照、BPM 待办、审批详情、电子签名和第一层审批推进均可用。
- environment: frontend `http://127.0.0.1:8089/`，backend `http://127.0.0.1:48089/actuator/health`，tenant `测试租户`，user `aoteman`。
- setup evidence: 本地测试租户 122 补齐 DCC 分类 `Codex Local DCC Category`、目录 `Codex Local DCC Documents`、四层审批路线、DCC 权限规则、电子签名授权、DCC BPM 流程定义和审核/批准按钮权限；未改芋道源码租户数据。
- route evidence: Playwright 打开 `/dcc/controlled-file/upload`、`/browser`、`/mine`、`/distribution` -> PASS，无 Access Denied、无接口错误、无控制台错误。
- submit evidence: Playwright 在 `DCC受控上传` 上传 `codex-local-trial-225424.txt` 并提交 -> PASS，`/upload-preview` 返回 200，`/submit` 返回文件 id `2054545668044044040`，页面跳转 `DCC我的文件` 并展示 `COD-225424`。
- database evidence: `dcc_controlled_file` 记录 `COD-225424`，状态 `PENDING_DOC_CONTROL_REVIEW`，流程实例 `a563e477-5849-11f1-a0ef-00155d615441`；四层快照和第一层 Flowable 待办均已生成。
- approval evidence: Playwright 从 `DCC审批任务` 进入详情，输入登录密码并点击“审核通过” -> PASS，`/approve-task` 返回 200 和 `data=true`，详情页状态变为 `待会签审核`。
- signature evidence: `dcc_controlled_file_signature` 写入第一层 `APPROVE`、`PASSWORD`、`password_verified=1`、comment=`Codex T6 approves first stage`。
- blockers: 无。
- unresolved issues: 无代码阻塞；本地试用依赖测试租户前置数据和运行中的 8089/48089 服务。
