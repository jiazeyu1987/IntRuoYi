# Test Plan

## Documentation Gate Checks

已执行并通过：

- `rg -l "^BDD:" doc/tasks/20260526-dcc-gap8-doc-code/subagent-docs`
- `rg -l "^RED:" doc/tasks/20260526-dcc-gap8-doc-code/subagent-docs`
- `rg -l "^GREEN:" doc/tasks/20260526-dcc-gap8-doc-code/subagent-docs`
- `rg -l "^REGRESSION:" doc/tasks/20260526-dcc-gap8-doc-code/subagent-docs`
- `git status --short` in backend worktree：仅新增任务文档。
- `git status --short` in frontend worktree：无改动。

## Code Development Test Gates

每个功能切片必须先 RED，再 GREEN，再回归。

### R01/R02

- 后端 RED/GREEN：`DccControlledFileUploadServiceImplTest`、`DccControlledFileWorkflowServiceImplTest`、`AdminPasswordPolicyVoValidationTest`、`AdminUserServiceImplTest`、`AdminAuthServiceImplTest`。
- 前端 RED/GREEN：`scripts/dcc-screenshot-t2-frontend.test.mjs`、`scripts/system-password-policy-frontend.test.mjs`。
- E2E：上传白名单、图纸 PDF、密码设置入口、过期密码登录。

### R05/R07

- 后端 RED/GREEN：撤回后删除/重提、外来评审扩展字段、评审结论、输出物、普通受控文件不受影响。
- 前端 RED/GREEN：撤回后操作入口、外来评审字段、任务表单、详情展示。
- E2E：主动撤回后删除/重新提交；外来文件提交、评审、文控确认、完成查看。

### R09/R10

- 后端 RED/GREEN：培训记录上传节点、第四节点校验调整、单文件发放计划、正式发布读取计划、接收人加签回归。
- 前端 RED/GREEN：申请人培训记录待办、第四节点电子发放接收人选择。
- E2E：需要培训的流程先到申请人节点；文控选择接收人；正式发布后接收人可加签。

### R11/R12

- 后端 RED/GREEN：纸质发放记录查询、纸质接收人登记、模板配置、模板校验、DOCX/HTML 渲染、权限与租户隔离。
- 前端 RED/GREEN：纸质记录表格/导出/打印、模板配置页、详情页导出/打印。
- E2E：纸质发放回收导出打印；有效 Word 模板导出；无效模板失败。

## Full Regression

最终至少执行：

- `mvn -pl yudao-module-dcc test`
- `mvn -pl yudao-module-system test`
- `mvn -pl yudao-server -am -DskipTests package`
- `pnpm ts:check`
- `pnpm build:test`
- DCC 截图相关 Playwright 真实路径 E2E。

缺测试租户、BPM 定义、上传服务、模板依赖或前端入口时必须 fail fast 并记录影响，不得 mock 成功。
