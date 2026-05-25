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
