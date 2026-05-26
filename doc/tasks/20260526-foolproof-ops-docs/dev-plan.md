# Dev Plan：傻瓜式运维十项能力

> 本文件是开发前任务图，不实施生产代码。子 agent 输出审查通过后，后续 worker 才可按本图进入严格 TDD。

## Task Graph

### T1

- task_id: T1
- title: 站内信告警与责任人矩阵
- objective: 设计运维告警事件、站内信发送、责任人矩阵、发送状态和升级路径。
- dependency_ids: []
- affected_paths: `ruoyi-vue-pro/yudao-module-infra`, `ruoyi-vue-pro/sql`, `ruoyi-vue-pro/doc/tasks/20260526-foolproof-ops-docs`
- write_scope: 后端告警聚合、站内信调用、配置和测试文档。
- acceptance_ids: AC-01, AC-02
- validation_steps: 后端单元测试、站内信发送失败测试、权限测试、UTF-8 文档检查。
- done_definition: 缺责任人或站内信失败不会伪成功；站内信 payload 和状态可追溯。

### T2

- task_id: T2
- title: 运行控制台决策向导和候选约束
- objective: 设计场景向导、应用回滚候选、数据恢复候选和危险确认流程。
- dependency_ids: [T1]
- affected_paths: `ruoyi-vue-pro/yudao-module-infra`, `yudao-ui-admin-vue3/src/views/infra/runtime-control`, `yudao-ui-admin-vue3/src/api/infra/runtimeControl`
- write_scope: 运行控制台 API、候选接口、前端向导和测试文档。
- acceptance_ids: AC-03, AC-04, AC-05
- validation_steps: 候选接口 RED/GREEN、前端向导组件测试、Playwright 真实路径。
- done_definition: 回滚/恢复不能手填未知值；缺演练或缺 manifest 的候选不可选。

### T3

- task_id: T3
- title: 一键巡检、发布观察和业务健康面板
- objective: 设计发布前检查、发布后观察、业务健康聚合和红黄绿报告。
- dependency_ids: [T1]
- affected_paths: `ruoyi-vue-pro/yudao-module-infra`, `yudao-ui-admin-vue3/src/views/infra/runtime-control`
- write_scope: 巡检聚合 API、业务健康查询、前端面板和测试文档。
- acceptance_ids: AC-06, AC-07, AC-08
- validation_steps: 只读查询测试、探针失败测试、前端面板状态测试、E2E 巡检。
- done_definition: 报告能表达 PASS/WARN/BLOCKED/NO-GO，缺证据不能显示 PASS。

### T4

- task_id: T4
- title: 日志容量、备份演练可视化和事故闭环
- objective: 设计日志增长/磁盘容量、防爆告警、备份演练可视化和事故闭环。
- dependency_ids: [T1, T3]
- affected_paths: `ruoyi-vue-pro/yudao-module-infra`, `yudao-ui-admin-vue3/src/views/infra/runtime-control`
- write_scope: 日志容量采集、备份演练报告读取、事故记录和前端详情。
- acceptance_ids: AC-09, AC-10, AC-11
- validation_steps: 阈值告警测试、manifest 读取测试、事故关闭权限测试、E2E 查看事故详情。
- done_definition: 事故记录可从告警或操作生成，必须包含验证证据和关闭责任人。

## Conflict Notes

- T2、T3、T4 都会扩展运行控制台前端页面，后续实现必须拆分为独立组件，避免多人同时改一个大 `index.vue`。
- T1、T3、T4 都会读取运维状态，后续实现应先定义共享 DTO 和只读采集服务，避免重复查询。
