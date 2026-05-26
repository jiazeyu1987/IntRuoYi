# Reviewer 放行报告：傻瓜式运维十项能力开发文档

## 评审结论字段

- `logic_status`: `PASS`
- `bdd_tdd_status`: `PASS`
- `interface_status`: `PASS_WITH_REQUIRED_CANONICAL_NAMESPACE`
- `side_effect_status`: `PASS`
- `blocking_issues`: `[]`
- `required_changes`: `RC-01`, `RC-02`, `RC-03`
- `final_decision`: `PASS_FOR_IMPLEMENTATION_PLANNING`

## 评审范围

- 后端主控文档：`task.md`、`request-analysis.md`、`prd.md`、`dev-plan.md`、`test-plan.md`
- 子 agent 后端契约：`subagent-output/backend-runtime-control-contract.md`
- 子 agent 站内信告警：`subagent-output/observability-site-message-alerts.md`
- 子 agent BDD/TDD 计划：`subagent-output/bdd-tdd-subagent-plan.md`
- 子 agent 前端交互设计：`../yudao-ui-admin-vue3/doc/tasks/20260526-foolproof-ops-docs/subagent-output/frontend-ops-console-design.md`

## 用户三条放行标准审查

### 1. 目标可实现且没有副作用

结论：`PASS`。

证据：

- 十项能力均有明确落点：站内信告警、责任人矩阵、决策向导、回滚/恢复候选、巡检、业务健康、探针、日志磁盘、备份演练和事故闭环均在后端契约、前端设计和 TDD 计划中覆盖。
- 第一条告警按用户要求固定为站内信，不接 webhook、短信、邮件、电话、钉钉等外部实时通知，也不承诺夜间外部叫醒能力。
- 高危动作的副作用控制清晰：生产回滚、数据恢复、发布提升、事故关闭必须在脚本执行前完成责任人、候选、演练、manifest、验证证据和 `PROD` 确认校验。
- 文档要求查询和采集接口保持只读，采集失败展示 `BLOCKED` 或 `NO_GO`，不得把异常转换为 `PASS`。
- 文档要求站内信发送失败记录为 `failed` 并向上暴露，不能伪造 `sent`，也不能静默改用其他通道。

### 2. 文档按 BDD + 严格 TDD + Subagent-driven 组织

结论：`PASS`。

证据：

- 主控文档和执行日志已先写 BDD 场景，再进入子 agent 文档阶段。
- 四份子 agent 输出均包含 BDD、RED、GREEN、REGRESSION 或等价 TDD 序列。
- BDD/TDD 计划明确后续 Wave 0 到 Wave 6 的子 agent 分工、验收证据、真实 E2E 边界和 fail-fast 检查清单。
- 后续实现要求先写 RED 测试锁定接口、权限、失败路径和副作用边界，再写最小生产实现，最后做回归验证。

### 3. 逻辑自洽、接口清晰

结论：`PASS_WITH_REQUIRED_CANONICAL_NAMESPACE`。

证据：

- 业务语义自洽：站内信由后端发送并记录状态，前端只展示和跳转；候选由服务端生成，前端不能手填未知镜像或备份点；事故关闭必须有验证证据。
- 权限和责任边界清晰：后端负责权限、责任人、候选、演练、事故门禁；前端负责可扫描展示、阻断态交互、危险确认和真实路径 E2E。
- 接口语义清晰，但子 agent 文档中的路径命名存在三种写法：后端契约使用 `/infra/runtime-control/{resource}`，BDD/TDD 计划使用 `/infra/runtime-control/ops/{resource}`，前端设计使用 `foolproof-overview` 和 `inspection-reports`。该问题不影响文档阶段放行，但代码实现前必须以本报告的统一接口命名为准。

## 统一接口命名决议

实现前 RED 测试、Controller、前端 API 类型和 E2E 均必须使用以下 canonical contract。除现有接口外，不新增 `/ops` 子前缀，不使用 `/inspection-reports` 作为巡检资源名。

现有接口保持：

- `GET /infra/runtime-control/overview`
- `POST /infra/runtime-control/restart`
- `POST /infra/runtime-control/actions`
- `GET /infra/runtime-control/operations`
- `GET /infra/runtime-control/operations/{operationId}/log`

新增接口使用：

- `GET /infra/runtime-control/foolproof-overview`：只读聚合前端首屏所需摘要；如果实现波次不做聚合接口，前端必须改为组合调用下列真实接口，不能伪造聚合数据。
- `GET /infra/runtime-control/owner-matrix`
- `POST /infra/runtime-control/owner-matrix`
- `PUT /infra/runtime-control/owner-matrix/{id}`
- `GET /infra/runtime-control/alerts/page`
- `POST /infra/runtime-control/alerts`
- `POST /infra/runtime-control/alerts/{id}/resend-site-message`
- `POST /infra/runtime-control/alerts/{id}/acknowledge`
- `GET /infra/runtime-control/wizard/scenarios`
- `POST /infra/runtime-control/wizard/recommendation`
- `GET /infra/runtime-control/rollback-candidates`
- `GET /infra/runtime-control/restore-candidates`
- `POST /infra/runtime-control/inspection-runs`
- `GET /infra/runtime-control/inspection-runs/{id}`
- `GET /infra/runtime-control/business-health`
- `POST /infra/runtime-control/probes/run`
- `GET /infra/runtime-control/probes/latest`
- `GET /infra/runtime-control/capacity/status`
- `GET /infra/runtime-control/backup-points`
- `GET /infra/runtime-control/backup-points/{backupId}`
- `GET /infra/runtime-control/incidents/page`
- `POST /infra/runtime-control/incidents`
- `POST /infra/runtime-control/incidents/{id}/actions`
- `POST /infra/runtime-control/incidents/{id}/close`

动作请求决议：

- `rollback-app` 必须提交服务端生成的 `selectedImageCandidateId`；服务端根据候选解析真实镜像标签。仅提交自由文本 `selectedImageTag` 必须失败并返回明确错误。
- `restore-data` 必须提交服务端生成的 `selectedBackupCandidateId`；服务端根据候选解析真实备份点。仅提交自由文本 `selectedBackupId` 必须失败并返回明确错误。
- 现有响应字段和操作日志读取接口不得删除；高危动作增加前置校验不属于副作用，属于安全门禁。

## 必改项

### RC-01：实现前统一接口命名

后续 Wave 0 必须先写接口契约 RED 测试，并按本报告“统一接口命名决议”校准后端契约、前端 API 类型和 E2E。未经该校准不得进入生产代码实现。

### RC-02：实现前准备站内信与测试租户前置条件

后续实现 AC-01 前必须确认：

- 运维站内信模板存在且编码独立于业务模板。
- 测试租户存在可登录、可查看站内信的责任人账号。
- 责任人矩阵种子数据指向测试租户用户。
- 站内信发送失败、缺模板、缺责任人均有 RED 测试，不得 mock 成功。

### RC-03：实现前确认前端测试命令

前端文档给出的 `pnpm exec vitest`、`node tests/e2e/...` 和 Playwright 命令必须在前端 worktree 中确认可执行。若当前项目未配置对应 runner，应先补正式测试入口；不得用接口脚本替代真实用户路径。

## 非阻塞观察项

- `foolproof-overview` 作为前端首屏聚合接口有价值，但不是十项能力的唯一入口。若实现阶段为了降低耦合选择不做聚合接口，必须删除前端设计中的该依赖，改用明确的真实接口组合。
- BDD/TDD 计划中列出的业务健康 ERP/MES/文件对象采集口径仍需在实现任务中进一步落到具体 SQL、API 或服务调用；缺口径时应返回 `BLOCKED` 并记录原因。

## 最终决定

本轮文档可以作为后续实现规划的输入放行，前提是实现前先完成 RC-01 到 RC-03。当前没有阻断文档阶段完成的问题；不得直接跳过统一接口命名进入代码实现。
