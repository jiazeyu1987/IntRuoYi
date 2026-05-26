# BDD + 严格 TDD + Subagent-driven 实施计划

## 目的和范围

本文件由子 agent D 编写，用于指导后续 worker 在严格 BDD + TDD + Subagent-driven 模式下实现“傻瓜式运维十项能力”。本文件只定义验收、测试优先顺序、子 agent 分工、接口边界和阻断条件，不实施生产代码。

告警渠道按用户最新要求调整为站内信。第一阶段不接 webhook、短信、邮件、电话、钉钉等外部实时通知，也不能在文档或代码中宣称夜间无人登录时具备外部实时告警能力。

## 已审阅证据

- `doc/tasks/20260526-foolproof-ops-docs/prd.md`
- `doc/tasks/20260526-foolproof-ops-docs/dev-plan.md`
- `doc/tasks/20260526-foolproof-ops-docs/test-plan.md`
- `doc/tasks/20260526-foolproof-ops-docs/execution-log.md`
- `D:\ProjectPackage\Int\IntRuoyi\docs\server-access.md`
- `D:\ProjectPackage\Int\IntRuoyi\docs\login-access.md`
- `yudao-module-infra/src/main/java/cn/iocoder/yudao/module/infra/service/runtimecontrol`
- `yudao-module-infra/src/test/java/cn/iocoder/yudao/module/infra/service/runtimecontrol/RuntimeControlServiceImplTest.java`
- `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\yudao-ui-admin-vue3\src/api/infra/runtimeControl/index.ts`
- `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\yudao-ui-admin-vue3\src/views/infra/runtime-control/index.vue`
- `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\yudao-ui-admin-vue3\tests\e2e\runtime-control-static.spec.js`
- `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\yudao-ui-admin-vue3\tests\e2e\runtime-control-ops-static.spec.js`

## 总体验收矩阵

| AC | 能力 | 对应任务 | 最低验收 | 主要测试 |
| --- | --- | --- | --- | --- |
| AC-01 | 站内信告警 | T1 | 运维异常生成告警事件，向责任人发送站内信，记录 sent/failed/BLOCKED 状态；发送失败不能伪成功。 | `RuntimeOpsAlertServiceImplTest`、站内信 API mock 失败测试、站内信列表 E2E |
| AC-02 | 责任人矩阵 | T1 | 发布、备份、数据、验收、告警、reviewer 角色可配置；缺必填责任人阻断生产发布、生产回滚、数据恢复和告警关闭。 | `RuntimeOpsResponsibilityServiceImplTest`、危险操作阻断测试、权限测试 |
| AC-03 | 决策向导 | T2 | 运行控制台按应用异常、数据异常、发布前检查、发布后观察、备份演练、磁盘风险推荐动作，并显示阻断原因。 | `RuntimeOpsGuideServiceImplTest`、前端静态契约、Playwright 向导路径 |
| AC-04 | 应用回滚候选 | T2 | 回滚只能选择系统生成且可验证的镜像候选，不能手填未知镜像标签。 | `RuntimeRollbackCandidateServiceImplTest`、非法 candidateId 阻断测试 |
| AC-05 | 数据恢复候选 | T2 | 恢复只能选择已校验、已演练、manifest 完整的备份点；恢复前必须生成现场快照要求。 | `RuntimeRestoreCandidateServiceImplTest`、缺演练/缺 manifest 阻断测试 |
| AC-06 | 发布前检查和发布后观察 | T3 | 一键生成 PASS/WARN/BLOCKED/NO-GO 报告；缺关键证据不能显示 PASS。 | `RuntimeInspectionServiceImplTest`、报告 DTO 契约测试、E2E 只读巡检 |
| AC-07 | 业务健康面板 | T3 | 展示登录、ERP、MES、文件对象、API 错误、慢请求、任务失败状态。 | `RuntimeBusinessHealthServiceImplTest`、面板渲染测试、API 最终校验 |
| AC-08 | HTTP 探针 | T3 | backend、frontend、website 外部 HTTP 探针结果可查询、可记录、可触发站内信告警。 | `RuntimeProbeServiceImplTest`、探针失败告警联动测试 |
| AC-09 | 日志和磁盘容量 | T4 | 记录日志目录增长、磁盘容量、阈值和趋势；超阈值生成站内信。 | `RuntimeStorageGuardServiceImplTest`、阈值边界测试 |
| AC-10 | 备份演练可视化 | T4 | 展示备份点、manifest、checksum、演练报告、最近验证时间和可恢复状态。 | `RuntimeBackupDrillServiceImplTest`、manifest 读取失败测试 |
| AC-11 | 事故闭环 | T4 | 告警或高危操作生成事故记录；关闭前必须有验证结果、责任人、剩余风险、复盘状态和关闭人。 | `RuntimeIncidentServiceImplTest`、关闭权限测试、E2E 事故详情 |

## 最低接口契约

后续实现必须先写测试锁定接口契约，再实现最小生产代码。接口命名可以在 reviewer 审查时微调，但行为语义不得降级。

| 接口 | 方法 | 用途 | 关键失败条件 |
| --- | --- | --- | --- |
| `/infra/runtime-control/ops/alerts` | `GET` | 查询运维告警事件和站内信发送状态 | 缺权限返回真实错误 |
| `/infra/runtime-control/ops/alerts/dispatch` | `POST` | 按异常事件发送站内信 | 缺责任人、站内信 API 失败时记录 failed/BLOCKED |
| `/infra/runtime-control/ops/responsibilities` | `GET` | 查询责任人矩阵 | 配置缺失必须展示缺失项 |
| `/infra/runtime-control/ops/responsibilities` | `PUT` | 更新责任人矩阵 | 缺必填角色或无权限时失败 |
| `/infra/runtime-control/ops/guide/scenarios` | `GET` | 查询向导场景 | 场景配置缺失时返回 BLOCKED |
| `/infra/runtime-control/ops/guide/recommend` | `POST` | 根据场景推荐动作 | 缺证据或缺责任人时不能推荐高危动作 |
| `/infra/runtime-control/ops/rollback-candidates` | `GET` | 查询可回滚镜像候选 | manifest 缺失、环境不匹配、未验证候选不可用 |
| `/infra/runtime-control/ops/restore-candidates` | `GET` | 查询可恢复备份点 | 未校验、未演练、checksum/manifest 缺失不可用 |
| `/infra/runtime-control/ops/preflight` | `POST` | 发布前检查 | 缺备份、缺演练、探针失败时 BLOCKED/NO-GO |
| `/infra/runtime-control/ops/post-release-observation` | `POST` | 发布后观察 | 关键证据缺失不能 PASS |
| `/infra/runtime-control/ops/business-health` | `GET` | 业务健康面板 | 子系统不可达显示真实失败原因 |
| `/infra/runtime-control/ops/probes` | `GET` | 探针结果 | 探针超时记录 timeout，不改成 unknown success |
| `/infra/runtime-control/ops/storage` | `GET` | 日志和磁盘容量 | 采集失败显示 BLOCKED |
| `/infra/runtime-control/ops/backups` | `GET` | 备份和演练状态 | manifest 读取失败显示不可恢复 |
| `/infra/runtime-control/ops/incidents` | `GET` | 事故列表 | 缺权限失败 |
| `/infra/runtime-control/ops/incidents/{id}/close` | `POST` | 关闭事故 | 缺验证结果、责任人、剩余风险、复盘结论或关闭权限时失败 |
| `/infra/runtime-control/actions` | `POST` | 现有高危动作扩展候选校验 | 生产回滚/恢复缺 candidateId、责任人确认、PROD、原因、证据时阻断 |

接口返回状态必须显式使用 `PASS`、`WARN`、`BLOCKED`、`NO_GO`、`FAILED`、`SENT` 等枚举，不能用空字符串、默认成功或 `unknown` 掩盖失败。

## 十项能力的 BDD 与 TDD 序列

### C1：运维站内信告警

BDD: 站内信告警闭环 -> Given 备份失败、演练失败、磁盘超阈值或核心探针失败, When 运维告警调度识别异常, Then 系统必须生成告警事件、向责任人发送站内信、记录发送状态和失败原因，并在站内信中包含环境、服务、严重级别、触发指标、观察值、责任人、runbook 和操作入口。

RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeOpsAlertServiceImplTest test
```

预期失败原因：测试先行新增 `RuntimeOpsAlertServiceImplTest` 后，生产代码缺少 `RuntimeOpsAlertService`、告警事件 DO/DTO、站内信发送适配器或发送状态持久化，编译失败或断言失败。

GREEN 最小实现目标：实现告警事件创建、责任人解析、调用系统站内信 Admin 发送 API、保存 `sent/failed/BLOCKED` 状态；站内信失败只记录 failed，不能抛弃事件或标记 sent。

REGRESSION:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra,yudao-module-system -am -Dtest=RuntimeOpsAlertServiceImplTest,NotifySendServiceImplTest test
```

### C2：责任人矩阵和升级路径

BDD: 责任人缺失阻断高危动作 -> Given 生产发布、生产回滚、数据恢复或告警关闭需要发布负责人、数据责任人、验收人、告警 owner 和 reviewer, When 任一必填角色未配置或用户无确认权限, Then 系统必须阻断动作并返回缺失角色列表，不能自动使用创建人、管理员或默认用户替代。

RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeOpsResponsibilityServiceImplTest test
```

预期失败原因：缺少责任人矩阵服务、存储结构、必填角色校验和高危动作拦截点。

GREEN 最小实现目标：实现责任人矩阵 CRUD、必填角色枚举、环境维度配置、生产高危动作前置校验；缺角色返回 BLOCKED 和角色明细。

REGRESSION:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeOpsResponsibilityServiceImplTest,RuntimeControlServiceImplTest test
```

### C3：运行控制台决策向导

BDD: 运维场景推荐动作 -> Given IT 打开运行控制台且只知道问题现象, When 选择应用异常、数据异常、发布前检查、发布后观察、备份演练或磁盘风险, Then 系统必须推荐下一步动作、展示需要的候选、责任人和验证证据，并对缺失证据的高危路径显示 BLOCKED。

RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeOpsGuideServiceImplTest test
```

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\yudao-ui-admin-vue3
node tests/e2e/runtime-control-foolproof-guide-static.spec.js
```

预期失败原因：后端缺少向导场景推荐服务和 DTO；前端缺少向导入口、场景状态、阻断原因和动作推荐区域。

GREEN 最小实现目标：后端返回固定场景枚举和推荐规则；前端在运行控制台新增向导组件并接入接口；只展示推荐动作，不自动执行高危动作。

REGRESSION:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\yudao-ui-admin-vue3
node tests/e2e/runtime-control-static.spec.js
node tests/e2e/runtime-control-ops-static.spec.js
node tests/e2e/runtime-control-foolproof-guide-static.spec.js
pnpm ts:check
```

### C4：应用回滚候选约束

BDD: 回滚只能选择已验证镜像 -> Given 系统存在多个历史镜像标签和部署记录, When IT 选择应用异常并准备回滚, Then 页面只能展示系统生成、环境匹配、已备份、已验证的镜像候选；提交未知 candidateId 或手填 imageTag 必须失败。

RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeRollbackCandidateServiceImplTest test
```

预期失败原因：现有回滚动作仍依赖手填 `selectedImageTag`，缺少候选读取、候选校验和非法 candidateId 阻断。

GREEN 最小实现目标：从部署 manifest 或操作记录生成回滚候选；扩展现有 `actions` 请求只接受候选 ID；保留 `PROD` 和原因字段；非法候选返回 BLOCKED。

REGRESSION:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeRollbackCandidateServiceImplTest,RuntimeControlServiceImplTest test
```

### C5：数据恢复候选和现场快照要求

BDD: 恢复只能选择已演练备份点 -> Given 系统存在多个备份点, When IT 选择数据异常并准备恢复, Then 系统只允许选择 checksum 通过、manifest 完整、演练通过且环境匹配的备份点，并在恢复前要求生成现场快照说明和数据责任人确认。

RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeRestoreCandidateServiceImplTest test
```

预期失败原因：缺少恢复候选服务、演练状态读取、manifest 校验、现场快照要求和数据责任人确认字段。

GREEN 最小实现目标：实现恢复候选 DTO、manifest/checksum/drillStatus 校验、现场快照必填 gate；扩展恢复动作，缺候选或缺数据责任人时 BLOCKED。

REGRESSION:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeRestoreCandidateServiceImplTest,RuntimeControlServiceImplTest test
```

### C6：发布前检查和发布后观察

BDD: 巡检报告红黄绿门禁 -> Given 测试服或正式服需要发布或刚完成发布, When IT 点击发布前检查或发布后观察, Then 系统必须只读采集应用、组件、数据库、Redis、探针、备份、演练、API 错误、任务失败和关键业务路径，输出 PASS/WARN/BLOCKED/NO-GO 报告；缺关键证据不能显示 PASS。

RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeInspectionServiceImplTest test
```

预期失败原因：缺少巡检聚合服务、红黄绿状态枚举、证据缺失规则和报告持久化。

GREEN 最小实现目标：实现只读巡检聚合，关键检查项缺失时返回 BLOCKED 或 NO-GO；报告绑定操作 ID，可供高危动作门禁和事故记录引用。

REGRESSION:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeInspectionServiceImplTest,RuntimeControlServiceImplTest test
```

### C7：业务健康面板

BDD: 业务健康不是容器存活 -> Given backend、frontend 和 website 容器均显示运行中, When IT 查看业务健康面板, Then 系统必须同时展示登录、ERP、MES、文件对象、API 错误、慢请求和任务失败状态；任一采集器失败时展示真实失败原因，不得用容器 running 替代业务 PASS。

RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeBusinessHealthServiceImplTest test
```

预期失败原因：缺少业务健康采集服务、子系统状态 DTO、失败原因映射和前端面板字段。

GREEN 最小实现目标：实现业务健康只读聚合，明确 `status`、`observedValue`、`reason`、`checkedAt`、`evidenceRef`；前端按状态展示，不把缺失值显示为正常。

REGRESSION:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\yudao-ui-admin-vue3
node tests/e2e/runtime-control-business-health-static.spec.js
pnpm ts:check
```

### C8：backend/frontend/website 外部 HTTP 探针

BDD: 探针失败进入告警链路 -> Given backend、frontend 或 website 的外部访问地址不可达、超时或返回异常状态码, When 探针任务执行, Then 系统必须记录探针结果、失败原因、耗时和状态码，并在达到告警阈值时生成站内信告警事件。

RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeProbeServiceImplTest test
```

预期失败原因：缺少 HTTP 探针执行器、超时配置、结果持久化和告警联动。

GREEN 最小实现目标：实现外部 HTTP 探针，只读 GET 固定 URL，记录 statusCode/latency/error；失败达到阈值调用 C1 告警事件创建，站内信发送结果独立记录。

REGRESSION:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeProbeServiceImplTest,RuntimeOpsAlertServiceImplTest test
```

### C9：日志目录增长和磁盘容量防爆

BDD: 容量趋势触发站内信预警 -> Given 日志目录增长过快或磁盘使用率超过阈值, When 容量采集任务执行, Then 系统必须记录采样值、趋势、阈值命中原因，并向责任人发送站内信；采集失败必须显示 BLOCKED，不能默认容量正常。

RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeStorageGuardServiceImplTest test
```

预期失败原因：缺少日志目录和磁盘采集器、阈值配置、趋势记录和站内信联动。

GREEN 最小实现目标：实现容量采样 DTO、阈值规则、趋势记录和告警联动；路径不可访问时返回 BLOCKED 并记录错误。

REGRESSION:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeStorageGuardServiceImplTest,RuntimeOpsAlertServiceImplTest test
```

### C10：备份演练可视化和事故闭环

BDD: 备份演练状态可见 -> Given 系统存在备份 manifest、checksum 和演练报告, When IT 查看备份演练面板, Then 系统必须展示备份点、报告路径、最近验证时间、是否可恢复和不可恢复原因；缺 manifest、checksum 或演练报告时不能显示可恢复。

BDD: 事故关闭必须证据完整 -> Given 告警或高危操作生成事故记录, When reviewer 尝试关闭事故, Then 系统必须校验验证结果、责任人、剩余风险、复盘状态和关闭人，缺任一项必须失败。

RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeBackupDrillServiceImplTest,RuntimeIncidentServiceImplTest test
```

预期失败原因：缺少备份演练读取服务、事故 DO/DTO、事故创建入口、关闭门禁和 reviewer 权限校验。

GREEN 最小实现目标：实现备份演练只读面板数据、可恢复状态规则、事故记录创建和关闭 gate；告警和高危操作都能关联事故 ID。

REGRESSION:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\ruoyi-vue-pro
mvn -pl yudao-module-infra -am -Dtest=RuntimeBackupDrillServiceImplTest,RuntimeIncidentServiceImplTest,RuntimeControlServiceImplTest test
```

## 集成 E2E 要求

E2E 必须使用真实用户路径和测试租户。账号、租户、入口以 `D:\ProjectPackage\Int\IntRuoyi\docs\login-access.md` 为准，不在测试代码中硬编码正式环境账号，不修改芋道源码租户数据。

Playwright 操作顺序：

1. 从 `http://localhost:8081` 或测试环境前端入口打开登录页。
2. 使用测试租户登录。
3. 进入运行控制台真实页面。
4. 查看站内信入口或站内信列表，确认运维告警可见。
5. 打开决策向导，选择应用异常和数据异常，确认候选列表和阻断原因。
6. 执行只读发布前检查，确认 PASS/WARN/BLOCKED/NO-GO 报告。
7. 查看业务健康、探针、日志磁盘、备份演练和事故详情。
8. 尝试非法高危动作，例如未知 candidateId、缺 PROD、缺原因、缺责任人，必须被阻断。
9. API 只用于最终校验 E2E 后端状态，例如查询告警事件、事故记录和巡检报告，不得替代前端操作路径。

E2E RED:

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\yudao-ui-admin-vue3
pnpm exec playwright test tests/e2e/runtime-control-foolproof-ops.spec.js --project=chromium
```

预期失败原因：前端页面尚无向导、候选约束、巡检报告、业务健康、备份演练和事故闭环 UI；若 Playwright runner 或配置缺失，则按 blocker B-01 处理，不能改用纯静态脚本冒充真实 E2E。

E2E GREEN：

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\yudao-ui-admin-vue3
pnpm exec playwright test tests/e2e/runtime-control-foolproof-ops.spec.js --project=chromium
```

E2E REGRESSION：

```powershell
cd D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-foolproof-ops-docs\yudao-ui-admin-vue3
node tests/e2e/runtime-control-static.spec.js
node tests/e2e/runtime-control-ops-static.spec.js
pnpm exec playwright test tests/e2e/runtime-control-foolproof-ops.spec.js --project=chromium
pnpm ts:check
```

## 后续子 agent 波次和边界

### Wave 0：契约和 RED 测试骨架

- 后端测试 agent：只写 `yudao-module-infra/src/test/java/.../runtimecontrol/ops/*Test.java` 和必要测试 fixture；不得写生产实现。
- 前端测试 agent：只写 `tests/e2e/runtime-control-foolproof-*.spec.js`、必要 Playwright 配置或测试依赖变更；不得改业务页面。
- reviewer：检查 RED 是否真实失败，失败原因是否来自缺能力而不是语法错误、编码错误或环境误配。

冲突控制：Wave 0 不修改 `RuntimeControlServiceImpl.java`、`index.vue` 或 SQL 正式迁移。

### Wave 1：后端 T1 站内信告警和责任人矩阵

- 后端 agent B1 写入范围：`yudao-module-infra/src/main/java/.../runtimecontrol/ops/alert`、`.../ops/responsibility`、`sql`、对应 mapper/DO/DTO、`pom.xml` 中必要模块依赖。
- 禁止范围：不改前端页面，不改现有发布脚本安全确认语义。
- reviewer 放行条件：AC-01、AC-02 RED/GREEN 证据完整；缺责任人和站内信失败均不伪成功。

### Wave 2：后端 T2 决策向导和候选约束

- 后端 agent B2 写入范围：`.../ops/guide`、`.../ops/candidate`、现有 `RuntimeControlServiceImpl` 的高危动作 gate。
- 冲突控制：只在现有动作入口增加候选校验和责任人校验，不重写命令执行器。
- reviewer 放行条件：AC-03、AC-04、AC-05 均能阻断未知候选、缺演练、缺 manifest、缺 PROD、缺原因和缺责任人。

### Wave 3：后端 T3 巡检、业务健康和探针

- 后端 agent B3 写入范围：`.../ops/inspection`、`.../ops/health`、`.../ops/probe`。
- 冲突控制：所有采集接口默认只读；接口超时和采样窗口显式配置；探针失败只产生状态和告警事件，不自动重启或修复。
- reviewer 放行条件：AC-06、AC-07、AC-08 能表达 PASS/WARN/BLOCKED/NO-GO，缺证据不能 PASS。

### Wave 4：后端 T4 日志磁盘、备份演练和事故闭环

- 后端 agent B4 写入范围：`.../ops/storage`、`.../ops/backup`、`.../ops/incident`。
- 冲突控制：备份演练面板只读取 manifest、checksum 和报告；不改写 live 备份点；事故关闭只写事故记录，不修改业务数据。
- reviewer 放行条件：AC-09、AC-10、AC-11 均有 fail-fast 测试，事故关闭缺证据必失败。

### Wave 5：前端运行控制台集成

- 前端 shell agent F0：只负责在 `src/views/infra/runtime-control/index.vue` 建立最小挂载点和布局，避免多人同时大改同一文件。
- 前端 feature agent F1：写 `components/RuntimeOpsAlertPanel.vue`、`RuntimeResponsibilityMatrix.vue`。
- 前端 feature agent F2：写 `components/RuntimeDecisionGuide.vue`、`RuntimeCandidateSelector.vue`。
- 前端 feature agent F3：写 `components/RuntimeInspectionReport.vue`、`RuntimeBusinessHealthPanel.vue`、`RuntimeProbePanel.vue`。
- 前端 feature agent F4：写 `components/RuntimeStorageGuardPanel.vue`、`RuntimeBackupDrillPanel.vue`、`RuntimeIncidentPanel.vue`。
- API agent FA：写 `src/api/infra/runtimeControl/ops.ts` 和类型定义。

冲突控制：除 F0 外，其他前端 agent 不直接重排 `index.vue`；组件之间通过明确 props 和 API 模块交互，不互相改对方组件。

### Wave 6：测试和集成验证

- 测试 agent T1：运行后端单元测试和模块回归。
- 测试 agent T2：运行前端静态契约、类型检查和 Playwright 真实路径。
- 测试 agent T3：执行只读测试环境联调，按 `server-access.md` 和 `login-access.md` 验证，不修改正式数据。
- reviewer：汇总 AC-01 到 AC-11 证据，确认没有副作用、无 fallback、接口清晰后才放行。

## 实现顺序和依赖图

```mermaid
flowchart TD
  A["AC-01 站内信告警"] --> B["AC-02 责任人矩阵"]
  B --> C["AC-03 决策向导"]
  B --> D["AC-04 回滚候选"]
  B --> E["AC-05 恢复候选"]
  B --> F["AC-06 巡检报告"]
  F --> G["AC-07 业务健康"]
  F --> H["AC-08 HTTP 探针"]
  H --> I["AC-09 日志磁盘"]
  F --> J["AC-10 备份演练"]
  D --> K["AC-11 事故闭环"]
  E --> K
  I --> K
  J --> K
```

顺序要求：

1. 先做 Wave 0 RED 测试骨架，不允许先写生产实现。
2. 先实现 T1，因为站内信告警和责任人矩阵是 T2、T3、T4 的共同门禁。
3. T2 和 T3 可在 T1 通过后并行，但不得同时改同一后端类或同一前端组件。
4. T4 依赖 T1 和 T3，因为事故闭环需要告警、责任人和巡检证据。
5. 前端组件可在后端接口契约稳定后并行开发，最终由 F0 做一次运行控制台集成。
6. 全量 E2E 只能在后端、前端和测试租户数据准备完成后执行。

## 真实数据和 E2E 数据边界

- 测试统一使用测试租户，禁止修改芋道源码租户数据。
- E2E 只用 Playwright 操作前端真实页面。
- API 只能用于最终校验，例如读取告警事件、巡检报告、事故记录。
- 只读巡检可以访问测试服真实地址；生产环境最终只做只读验证，发现问题回测试租户修复。
- 不得为 E2E 临时增加前端按钮、隐藏错误、绕过权限或注入 mock 成功数据。
- 备份点、manifest、checksum 和演练报告必须来自真实脚本产物或测试环境等效真实产物，不能手写假报告。
- 站内信测试只能发给测试租户配置的测试管理员或明确指定的运维测试用户。

## Fail-fast 和 No-fallback 检查清单

- 缺责任人：高危动作、告警关闭、生产发布、生产回滚、数据恢复必须 BLOCKED。
- 站内信失败：记录 failed 和失败原因，不标记 sent，不静默吞异常。
- 探针失败：记录状态码、超时或异常信息，不把失败组件显示为 PASS。
- 采集超时：显示 timeout/BLOCKED，不切换到旧缓存当作当前成功。
- 缺 manifest/checksum/演练报告：备份点不可恢复，不允许人工手填绕过。
- 未验证镜像标签：不可回滚，不允许手填 imageTag 绕过 candidateId。
- 缺 `PROD`、缺原因、缺责任人确认、缺证据：生产高危动作不得执行。
- 巡检缺关键证据：报告为 BLOCKED 或 NO-GO，不显示 PASS。
- 事故缺验证结果、剩余风险、复盘状态或关闭人：不得关闭。
- E2E 缺测试租户、登录失败或 Playwright 不可用：停止并报告，不改用 API 冒充真实路径。
- 中文文档和测试输出必须按 UTF-8 读写；PowerShell 5.1 不使用默认 `Get-Content`/`Set-Content` 处理中文。

## 证据记录模板

后续每个 worker 必须把证据追加到 `doc/tasks/20260526-foolproof-ops-docs/execution-log.md`，使用以下精确标记：

```markdown
BDD: <场景名> -> Given <前置条件>, When <动作>, Then <可观察结果>
RED: <命令> -> FAIL, <预期失败原因>
GREEN: <命令> -> PASS
REGRESSION: <命令> -> PASS
BLOCKER: <编号> -> <缺失前置条件>, impact: <影响>
```

## Blockers 和前置条件

| 编号 | 前置条件 | 当前结论 | 影响 | 处理要求 |
| --- | --- | --- | --- | --- |
| B-01 | 前端必须具备可执行的 Playwright runner 和配置 | `package.json` 未显示 `@playwright/test` 依赖，现有运行控制台测试主要是 Node 静态契约 | 无法完成真实用户路径 E2E | 前端测试 agent 必须先确认本地是否已有可用 runner；若无，先通过测试依赖和配置变更补齐，并记录 RED/GREEN |
| B-02 | 测试租户账号和运行控制台权限可用 | 需以 `login-access.md` 为准在 E2E 前复验 | 登录失败会阻断所有真实路径 E2E | 登录失败必须报告租户、入口和影响，不得切换正式租户替代 |
| B-03 | 责任人矩阵初始数据 | 当前 PRD 未指定具体人员 | 生产高危动作会被正确阻断，但无法实际放行动作 | 实现时提供配置页面和种子数据脚本模板；正式使用前由运维负责人配置 |
| B-04 | 备份 manifest、checksum、演练报告路径 | 需要实现 agent 按现有备份脚本确认实际产物路径 | AC-05、AC-10 无真实证据时必须 BLOCKED | 不允许用手写报告或 mock 数据替代 |
| B-05 | 业务健康 ERP/MES/文件对象采集口径 | PRD 定义了展示项，未定义每项具体 SQL/API | 业务健康只能先实现接口契约和明确 BLOCKED 原因 | 后端 B3 必须在 RED 测试中锁定每个采集器的真实数据来源 |

## 放行口径

本计划足以让 worker 开始按 RED -> GREEN -> REGRESSION 开发，但不得跳过上述 blockers。Reviewer 只有在以下条件全部满足时才能放行后续实现阶段：

1. AC-01 到 AC-11 都有 BDD 场景、RED 失败原因、GREEN 最小实现和 REGRESSION 命令。
2. 子 agent 写入范围清晰，前后端和测试不会无序改同一文件。
3. 高危动作保留 `PROD`、原因、责任人、候选和证据门禁。
4. 所有失败路径 fail fast，不引入 fallback、默认成功、mock 成功或静默降级。
5. E2E 走测试租户和 Playwright 真实路径，API 只做最终校验。
