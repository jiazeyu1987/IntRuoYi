# Development Plan

## 执行原则

- 本计划是 `20260526-foolproof-ops-implementation` 实现任务的规范计划文件。
- 当前任务由主 agent 作为 reviewer，子 agent 分波次开发与验证；所有阶段必须保留 BDD、RED、GREEN、REGRESSION 证据。
- 未获得真实 DR 明确授权前，不得提交备份、恢复数据、回滚版本等破坏性操作。
- T6 未放行前，不得提交、合并、清理 worktree 或声明任务完成。

## 里程碑

### 里程碑 1：T0 契约校准和 RED 测试骨架

目标：按 reviewer canonical contract 写后端/前端契约测试，确认 RED 失败来自缺能力而非环境或语法错误。

涉及文件：

- `yudao-module-infra/src/test/java/**/runtimecontrol/**`
- `../yudao-ui-admin-vue3/tests/e2e/**`
- `doc/tasks/20260526-foolproof-ops-implementation/**`

交付物：

- 后端 canonical contract 测试。
- 前端静态契约测试。
- BDD 与 RED 失败原因记录。

验证：

- 运行新增后端测试和前端静态测试，记录 RED 失败原因。

完成定义：

- RED 测试锁定 canonical contract、站内信、候选、巡检、事故等关键行为，且失败原因明确。

### 里程碑 2：T1 站内信告警与责任人矩阵

目标：实现 AC-01、AC-02，形成后续高危动作共同门禁。

涉及文件：

- `yudao-module-infra/src/main/java/**/runtimecontrol/**`
- `yudao-module-infra/src/test/java/**/runtimecontrol/**`
- `sql/mysql/**`
- `doc/tasks/20260526-foolproof-ops-implementation/**`

交付物：

- 站内信告警服务和失败态。
- 责任人矩阵门禁。
- 后端测试与执行证据。

验证：

- `RuntimeOpsAlertServiceImplTest`
- `RuntimeOpsResponsibilityServiceImplTest`
- 相关 controller / permission 测试。

完成定义：

- 缺模板、缺责任人、站内信发送失败均不伪成功；高危动作可调用统一责任人门禁。

### 里程碑 3：T2 决策向导和回滚/恢复候选约束

目标：实现 AC-03、AC-04、AC-05，并接入现有 `/actions` 高危动作 gate。

涉及文件：

- `yudao-module-infra/src/main/java/**/runtimecontrol/**`
- `yudao-module-infra/src/test/java/**/runtimecontrol/**`

交付物：

- 决策向导服务。
- 回滚候选和恢复候选服务。
- 高危动作候选前置校验。

验证：

- `RuntimeOpsGuideServiceImplTest`
- `RuntimeRollbackCandidateServiceImplTest`
- `RuntimeRestoreCandidateServiceImplTest`
- `RuntimeControlServiceImplTest`

完成定义：

- 未知候选、缺演练、缺 manifest、缺 `PROD`、缺原因、缺责任人均在脚本执行前阻断。

### 里程碑 4：T3 巡检、业务健康和探针

目标：实现 AC-06、AC-07、AC-08，所有采集默认只读并显式返回状态。

涉及文件：

- `yudao-module-infra/src/main/java/**/runtimecontrol/**`
- `yudao-module-infra/src/test/java/**/runtimecontrol/**`

交付物：

- 巡检服务。
- 业务健康服务。
- 探针服务和失败告警联动。

验证：

- `RuntimeInspectionServiceImplTest`
- `RuntimeBusinessHealthServiceImplTest`
- `RuntimeProbeServiceImplTest`

完成定义：

- 缺关键证据不能 `PASS`；探针失败可联动站内信告警。

### 里程碑 5：T4 日志磁盘、备份演练和事故闭环

目标：实现 AC-09、AC-10、AC-11。

涉及文件：

- `yudao-module-infra/src/main/java/**/runtimecontrol/**`
- `yudao-module-infra/src/test/java/**/runtimecontrol/**`

交付物：

- 容量阈值和告警。
- 备份点可恢复性只读判断。
- 事故创建、动作记录和关闭门禁。

验证：

- `RuntimeStorageGuardServiceImplTest`
- `RuntimeBackupDrillServiceImplTest`
- `RuntimeIncidentServiceImplTest`

完成定义：

- 阈值异常生成站内信；备份不可恢复原因清晰；事故关闭缺证据必失败。

### 里程碑 6：T5 前端 API 和运行控制台组件集成

目标：按后端 canonical contract 实现前端 API 类型、页面组件和阻断态交互。

涉及文件：

- `../yudao-ui-admin-vue3/src/api/infra/runtimeControl/**`
- `../yudao-ui-admin-vue3/src/views/infra/runtime-control/**`
- `../yudao-ui-admin-vue3/tests/e2e/**`

交付物：

- 前端 canonical API。
- 十项能力组件。
- 候选-only 回滚/恢复交互。
- 静态、类型和真实路径验证证据。

验证：

- `runtime-control-static.spec.js`
- `runtime-control-ops-static.spec.js`
- `runtime-control-foolproof-static.spec.js`
- `pnpm ts:check`
- Playwright 真实路径。

完成定义：

- 页面展示站内信、责任人、向导、候选、巡检、业务健康、探针、容量、备份演练和事故闭环；高危动作不可手填未知值。

### 里程碑 7：T6 独立测试、review-fix-loop 和最终放行

目标：由独立 tester 与 reviewer 验证 AC-01 到 AC-11，缺陷返回对应 worker 修复，直到放行或记录阻塞。

涉及文件：

- `doc/tasks/20260526-foolproof-ops-implementation/**`
- `.review-fix-loop/**`

交付物：

- 独立测试报告。
- review-fix-loop 报告。
- 最终放行或阻塞结论。
- 收尾预览证据。

验证：

- 后端模块测试。
- 前端类型检查。
- 前端静态契约。
- Playwright 真实路径。
- 真实 DR E2E 或明确阻塞证据。
- cleanup preview。

完成定义：

- 所有 AC 均有执行证据和独立测试证据。
- 无 unresolved blocker。
- reviewer `final_decision=pass`。

## 当前阻塞

- T0 到 T5 已完成。
- T6 保持 `BLOCKED`：真实备份/恢复/回滚 DR 链路缺少用户明确授权、`RUNTIME_CONTROL_ALLOW_REAL_DR=1`、current-code Linux action origin，以及已演练恢复候选 `RUNTIME_CONTROL_REAL_DR_RESTORE_BACKUP_ID`。
- 本地 current-code HTTP 只读验证只证明候选接口和恢复门禁，不替代 Linux 测试服真实 DR 实操。

## Conflict Notes

- T0 不写生产代码，避免与 T1 到 T5 冲突。
- T2、T3、T4 均可能新增 Controller 方法，但不得互相改写同一服务的业务规则。
- T5 前端由一个集成 worker 串行完成，避免多人同时重排 `index.vue`。
- T6 只写测试报告、reviewer 放行单和门禁状态；除非 review-fix-loop 明确返回缺陷，否则不修业务代码。
