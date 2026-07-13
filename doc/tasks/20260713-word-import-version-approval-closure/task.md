# Word 导入升版审批闭环

## Task Goal

完成批记录 Word 升版导入后的审批闭环：生成 V2.0 等升版快照后，用户可在可见页面查看待审批版本，由非提交人执行通过或驳回，审批通过后切换当前可用版本，驳回后保留旧版本不被覆盖。

## Milestones

1. 补齐 BDD/TDD，覆盖待审批列表、提交人自审阻断、审批通过生效、审批驳回不生效。
2. 后端补充待审批查询与人工审核接口，复用现有版本审批事务、事件幂等和当前版本切换保护。
3. 前端在 eDHR 版本治理页增加“升版审批”入口，展示待审版本并提供通过/驳回操作。
4. 运行后端定向测试、前端静态契约测试和必要回归，记录 RED/GREEN/REGRESSION。

## Expected Verification

- 后端定向测试覆盖：待审批列表只返回 `PENDING_APPROVAL` 版本；提交人不能审批自己；非提交人通过后版本变 `APPROVED` 且定义 currentVersion 切换；非提交人驳回后版本变 `REJECTED` 且 currentVersion 不变。
- 前端静态契约覆盖：版本治理页有升版审批表格、刷新按钮、通过/驳回按钮、二次确认，并调用后端待审列表和审核接口。
- 不修改数据库 schema；不引入 fallback；不使用 mock 成功。

## 经验门禁

- PowerShell：中文文件读写、测试命令和日志记录必须显式 UTF-8，禁止默认 `Get-Content`/`Set-Content` 污染中文。
- 前端页面/表格/样式：遵循 IntPP 运营台风格，审批列表使用紧凑表格、短状态标签和明确操作按钮。
- 登录/E2E：如执行真实 E2E，必须先读取 `docs/login-access.md` 并跑官方登录预检；只允许测试租户写入，芋道源码租户仅最终只读验证。
- 批记录 Word 表单识别：本任务只补审批闭环，不改 Word 解析、结构化、视觉网格和导入算法。

## 设计约束检查

- 是否引入 fallback/降级/吞异常：否。
- 是否从根因和长期维护角度解决：是，新增正式待审入口和人工审核接口，闭合提交、审核、生效/驳回链路。
- 是否存在临时补丁或绕过：否。

## Current Status

completed

## Verification Result

- PASS：旧 HEAD 静态 RED 复核确认后端缺少 `/version-approval/pending` 与 `/version-approval/review`，前端缺少待审升版列表 API 和“升版审批”入口。
- PASS：后端补齐待审查询与人工审核接口，复用版本审批事务、提交人自审阻断、审批事件记录和 currentVersion 切换保护。
- PASS：前端 eDHR 版本治理页新增“升版审批”区块，说明审核人是具备版本审批权限且不是提交人的账号，入口就在本页；支持刷新、通过、驳回和错误提示。
- PASS：`node tests\e2e\batch-record-word-import-dialog-ui-static.spec.js`，确认红框内重建产线候选不会默认选中，黄框文件名/格式提示不再显示。
- PASS：`node tests\e2e\batch-record-version-approval-closure-static.spec.js`，确认前端待审列表、审核操作和权限契约。
- PASS：`mvn.cmd -pl yudao-module-mes -am "-Dtest=MesProBatchRecordReportServiceImplDbTest#batchRecordVersionApproval_pendingListAndManualApproveCloseLoop,MesProBatchRecordReportServiceImplDbTest#batchRecordVersionApproval_manualRejectKeepsCurrentVersionAndRecordsReason" "-Dsurefire.failIfNoSpecifiedTests=false" test`，2 tests。
- PASS：`task_closeout.py --task-id 20260713-word-import-version-approval-closure --mode preview/apply --worktree-closeout off`，无删除项、无阻塞、核心证据保留。
- 未执行芋道源码租户写入型完整 E2E：项目门禁禁止修改芋道源码租户数据；本闭环以代码级 TDD、静态契约和后端数据库回归验证，芋道源码仅可做最终只读复验。

## Cleanup Keep

- `doc/tasks/20260713-word-import-version-approval-closure/backend-api-evidence.md`
- `doc/tasks/20260713-word-import-version-approval-closure/frontend-feature-evidence.md`
