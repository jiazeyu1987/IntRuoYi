# Request Analysis

## User Goal

在新的成对 worktree 中进入代码实现阶段。主 agent 只作为 reviewer 和 supervisor，使用多个子 agent 按已放行文档分波次开发；只有所有子 agent 工作完全符合文档、通过 BDD + 严格 TDD、无副作用、接口清晰后才允许最终放行。

## Current System

- 新实现 worktree：
  - 后端：`D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-implementation\ruoyi-vue-pro`
  - 前端：`D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-implementation\yudao-ui-admin-vue3`
- 分支名：`task/20260526-foolproof-ops-implementation`
- 本分支基于已提交的文档分支：
  - 后端文档提交：`dd87fdf1d4`
  - 前端文档提交：`41a8a086`
- 权威输入：
  - `doc/tasks/20260526-foolproof-ops-docs/review-report.md`
  - `doc/tasks/20260526-foolproof-ops-docs/prd.md`
  - `doc/tasks/20260526-foolproof-ops-docs/dev-plan.md`
  - `doc/tasks/20260526-foolproof-ops-docs/test-plan.md`
  - `doc/tasks/20260526-foolproof-ops-docs/subagent-output/*.md`
- 当前后端已有运行控制台基础能力：`overview`、`restart`、`actions`、`operations`、`operations/{operationId}/log`。
- 当前前端已有运行控制台页面和静态/E2E 脚本，但尚未实现傻瓜式运维十项能力。

## Constraints

- 第一条告警只发站内信，不接 webhook、短信、邮件、电话或钉钉。
- 必须先 RED，再 GREEN，再 REGRESSION；证据写入 `execution-log.md` 和 `test-report.md`。
- 不得引入 fallback、默认成功、mock 成功或静默降级。
- 实现前必须完成 `review-report.md` 的 RC-01 到 RC-03。
- E2E 必须走测试租户真实前端路径，API 只用于最终校验。
- 测试不得修改芋道源码租户数据。
- 中文文档与脚本输出必须按 UTF-8 读写。

## Unknowns

- 前端是否已具备可直接运行的 Playwright runner 和依赖。
- 测试租户账号、权限和站内信责任人是否满足真实 E2E。
- 备份 manifest、checksum、演练报告的真实产物路径是否足以支撑 AC-05、AC-10。
- 业务健康中的 ERP/MES/文件对象采集口径是否已有稳定真实来源。

## Risks

- 十项能力跨度较大，若不分波次会造成运行控制台大文件冲突。
- 高危动作 gate 若实现不严，会导致生产回滚或恢复仍可手填未知值。
- 如果站内信发送失败被吞掉，会直接违反 no-fallback 和告警闭环目标。
- 如果 E2E runner 缺失且用静态脚本冒充，会违反真实用户路径要求。

## Validation Surface

- 后端单元测试：`yudao-module-infra` runtimecontrol 相关服务测试。
- 后端回归测试：现有 `RuntimeControlServiceImplTest` 和站内信相关测试。
- 前端静态契约：`tests/e2e/runtime-control-static.spec.js`、`runtime-control-ops-static.spec.js`。
- 前端类型检查：`pnpm ts:check` 或项目已有等价命令。
- 前端真实路径：Playwright 登录测试租户并访问运行控制台。
- Reviewer 门禁：每轮检查逻辑、副作用、接口命名、TDD 证据、UI/易用性。

## Blocking Prerequisites

- RC-01：实现前统一接口命名，必须使用 `review-report.md` canonical contract。
- RC-02：AC-01 实现前确认站内信模板、测试租户责任人和责任人矩阵种子方案。
- RC-03：前端实现前确认测试 runner；缺 runner 时先补正式测试入口。
