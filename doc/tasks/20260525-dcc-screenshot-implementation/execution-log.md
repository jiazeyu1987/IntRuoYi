# DCC 截图需求实现执行日志

BDD: 首版默认规则实现截图需求 -> Given 用户授权 Codex 按合理默认规则关闭待确认项 / When 进入 DCC 截图需求实现 / Then 每个默认规则必须写入任务文档，并通过 RED -> GREEN -> REGRESSION 验证后才可提交。

GREEN: 实现 worktree 创建 -> PASS，后端和前端均从 `task/20260525-dcc-requirements-analysis` 创建同名分支 `task/20260525-dcc-screenshot-implementation`。

GREEN: 任务文档创建 -> PASS，已创建 request-analysis、PRD、dev-plan、test-plan、task-state、execution-log、test-report。

## T1 - 后端受控文件元数据与下载基础

BDD: T1 后端基础字段与下载行为 -> Given 申请人提交 DCC 受控文件或用户下载 DCC 文件 / When 图纸源文件缺 PDF、产品编号非法、未确认非受控提醒、体系记录下载或现行文件存在待审批新版本 / Then 系统必须 fail fast 或返回正确状态，不得绕过审计和权限。

RED: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileQueryServiceTest,DccControlledFilePreviewDownloadApiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，预期失败：缺少 `drawingPdfFileId/productCode/needTraining/processType/modifying` 字段、下载确认参数和新错误码。

GREEN: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileQueryServiceTest,DccControlledFilePreviewDownloadApiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，64 tests passed，覆盖 AC-01、AC-02、AC-03、AC-04、AC-05。

REGRESSION: `python -m pytest script/tests/test_dcc_screenshot_t1_sql.py` -> PASS，确认 T1 SQL 迁移包含新增字段，满足仓库脚本测试门禁。

Changed paths:

- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/DccControlledFileController.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileSubmitReqVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileRespVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/dataobject/file/DccControlledFileDO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/enums/ErrorCodeConstants.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryService.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceImpl.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileWorkflowServiceImpl.java`
- `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileWorkflowServiceImplTest.java`
- `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceTest.java`
- `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFilePreviewDownloadApiTest.java`
- `script/tests/test_dcc_screenshot_t1_sql.py`
- `sql/mysql/20260525_dcc_screenshot_t1.sql`

Implemented behavior:

- 受控审批提交支持源文件、图纸 PDF、14 位产品编号、是否培训和流程类型字段。
- 图纸源文件缺少 PDF 时拒绝提交。
- 产品编号不满足 14 位字母数字时拒绝提交。
- 下载接口要求 `nonControlledWarningConfirmed=true`，未确认则拒绝并记录 `WARNING_UNCONFIRMED`。
- `fileNumber` 前 6 位为 `INT/RE` 且状态为 `ACTIVE` 的文件允许登录用户下载，仍要求下载确认与留痕。
- 查询响应返回 `modifying`、`currentActiveVersionNo` 和新增字段。

## T2 - 前端上传、列表和下载入口

BDD: T2 前端上传和下载入口 -> Given 申请人上传 DCC 受控文件或用户下载受控文件 / When 填写产品编号、培训要求、图纸 PDF 或触发下载 / Then 前端必须先校验并按后端契约提交，下载必须先确认非受控提醒。

RED: `node scripts/dcc-screenshot-t2-frontend.test.mjs` -> FAIL，预期失败：缺少产品编号、培训要求、图纸 PDF 上传、修改中标识和下载确认契约。

GREEN: `node scripts/dcc-screenshot-t2-frontend.test.mjs` -> PASS，4 tests passed。

REGRESSION: `node scripts/dcc-controlled-file-download-auth.test.mjs` -> PASS，3 tests passed；`node scripts/dcc-controlled-browser-version-selector.test.mjs` -> PASS，3 tests passed。

GREEN: `pnpm ts:check` -> PASS，前端类型检查通过。

GREEN: `python C:\Users\BJB110\.codex\skills\frontend-feature-delivery\scripts\validate_frontend_feature.py --evidence doc/tasks/20260525-dcc-screenshot-implementation/frontend-feature-evidence.md` -> PASS。

Changed paths:

- `src/api/dcc/controlledFile/workflow.ts`
- `src/views/dcc/controlled-file/upload/index.vue`
- `src/views/dcc/controlled-file/upload/submitter.ts`
- `src/views/dcc/controlled-file/mine/index.vue`
- `src/views/dcc/controlled-file/browser/index.vue`
- `src/views/dcc/controlled-file/detail/index.vue`
- `scripts/dcc-screenshot-t2-frontend.test.mjs`
- `doc/tasks/20260525-dcc-screenshot-implementation/frontend-feature-evidence.md`

Implemented behavior:

- 上传表单提交产品编号、是否需要培训、源文件和图纸 PDF。
- 图纸源文件未上传配套 PDF 时前端阻止提交。
- 列表和详情显示 `修改中` 标识。
- 下载入口统一先展示非受控文件提醒，再调用带确认参数的后端下载接口。

## T3 - 后端 DCC 流程动作与第四节点门禁

BDD: T3 DCC 流程动作和第四节点门禁 -> Given 审批人处理 DCC 受控文件任务 / When 执行回退、转交、加签、申请人选择会签人或第四节点文控审批 / Then 所有动作必须经 DCC 封装接口校验、签名留痕并同步 BPM；第四节点缺受控章 PDF 或必需培训记录时必须 fail fast。

RED: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileTaskActionApiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，预期失败：缺少 DCC 回退/转交/加签 VO 和服务接口、第四节点附件字段、培训记录字段和新错误码。

GREEN: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileTaskActionApiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，55 tests passed，覆盖 DCC 封装动作、申请人会签人选择和第四节点门禁。

GREEN: `python -m pytest script\tests\test_dcc_screenshot_t1_sql.py script\tests\test_dcc_screenshot_t3_sql.py` -> PASS，3 tests passed，覆盖 T1/T3 SQL 和 schema 字段。

REGRESSION: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileWorkflowServiceImplTest,DccControlledFileTaskActionApiTest,DccControlledFileQueryServiceTest,DccControlledFilePreviewDownloadApiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，77 tests passed。

REGRESSION: `mvn -pl yudao-module-dcc -am "-Dtest=DccBaseSchemaTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，4 tests passed。首次完整模块测试暴露既有 NAS transfer DO 未进入基础 schema，已补齐幂等建表并复验通过。

REGRESSION: `mvn -pl yudao-module-dcc -am test` -> PASS，211 tests passed。

Changed paths:

- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/DccControlledFileController.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileApproveTaskReqVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileCreateSignTaskReqVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileReturnTaskReqVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileTransferTaskReqVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileRespVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/file/vo/DccControlledFileSubmitReqVO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/dataobject/file/DccControlledFileDO.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/enums/ErrorCodeConstants.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceImpl.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileWorkflowService.java`
- `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileWorkflowServiceImpl.java`
- `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileQueryServiceTest.java`
- `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileTaskActionApiTest.java`
- `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileWorkflowServiceImplTest.java`
- `yudao-module-dcc/src/test/resources/sql/create_tables.sql`
- `script/tests/test_dcc_screenshot_t3_sql.py`
- `sql/mysql/20260513_dcc_base_schema.sql`
- `sql/mysql/20260525_dcc_screenshot_t3.sql`

Implemented behavior:

- 新增 DCC 专用 `return-task`、`transfer-task`、`sign-task` 接口，统一走 DCC 任务校验、电子签名和 BPM 原生动作。
- 回退后同步 DCC 状态到目标审批节点，并记录“有流程回退，需处理”原因。
- 转交后同步当前节点 route snapshot 处理人，转交用户后续可继续通过 DCC 接口审批。
- 加签后同步当前节点 route snapshot 处理人集合，避免加签用户被 DCC 业务校验挡住。
- 提交时支持申请人选择会签人，只覆盖当前流程实例的 `MATRIX_REVIEW` 快照和 BPM 变量，不改审批矩阵配置。
- 第四节点文控审批前必须上传受控章 PDF；若文件要求培训，则必须同时上传申请人培训记录。
- 详情响应返回 `trainingRecordFileId`，便于前端显示和后续复用。
- 基础 schema 和测试 schema 补齐 T1/T3 字段，并补齐已有 NAS transfer task 建表，使 DCC schema 门禁保持一致。
