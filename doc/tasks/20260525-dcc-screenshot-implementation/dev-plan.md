# DCC 截图需求实现开发计划

## Task Graph

### T1 - 后端受控文件元数据与下载基础

- task_id: `T1`
- title: 后端提交字段、图纸 PDF、产品编号、修改中、下载提醒留痕、体系记录下载
- objective: 扩展 DCC 受控文件核心模型和查询下载行为，覆盖 AC-01 到 AC-05。
- dependency_ids: []
- affected_paths:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/**`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/**`
  - `sql/**`
- write_scope:
  - DCC submit VO/DO/Mapper/Service/Controller
  - DCC query/download access log
  - DCC unit tests and migration SQL
- acceptance_ids: [AC-01, AC-02, AC-03, AC-04, AC-05]
- validation_steps:
  - RED: DCC submit metadata and download tests fail before implementation.
  - GREEN: DCC module targeted Maven tests pass.
- done_definition: 新字段可持久化，历史数据可查，新提交严格校验，下载留痕同步完成。

### T2 - 前端上传、列表和下载入口

- task_id: `T2`
- title: 前端上传表单、修改中标识、下载确认
- objective: 对接 T1 后端字段和下载契约，覆盖 AC-01 到 AC-05 的用户界面。
- dependency_ids: [T1]
- affected_paths:
  - `src/api/dcc/controlledFile/workflow.ts`
  - `src/views/dcc/controlled-file/upload/**`
  - `src/views/dcc/controlled-file/detail/**`
  - `src/views/dcc/controlled-file/**/index.vue`
- write_scope:
  - DCC 前端类型/API
  - 上传页字段与校验
  - 列表/详情修改中 tag
  - 下载确认弹窗
- acceptance_ids: [AC-01, AC-02, AC-03, AC-04, AC-05]
- validation_steps:
  - RED: 前端类型检查或组件测试暴露缺失字段/交互。
  - GREEN: `pnpm type-check` 或项目现有前端验证命令通过。
- done_definition: 用户可在页面提交新增字段，所有下载入口先确认再下载。

### T3 - 后端 DCC 流程动作与第四节点门禁

- task_id: `T3`
- title: DCC 回退、转交、加签、重提、培训记录、签章 PDF
- objective: 封装 BPM 动作并增加第四节点前置材料门禁。
- dependency_ids: [T1]
- affected_paths:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/**`
  - `yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/**`
- write_scope:
  - DCC workflow service/controller
  - DCC training record model
  - DCC stamped PDF upload
  - message job or notify integration
- acceptance_ids: [AC-06, AC-07, AC-08, AC-09, AC-10]
- validation_steps:
  - RED: BPM wrapper and gate tests fail before implementation.
  - GREEN: targeted Maven tests pass.
- done_definition: 流程动作只经 DCC 封装接口执行，第四节点缺材料 fail fast。

### T4 - 前端流程动作与第四节点页面

- task_id: `T4`
- title: DCC 详情流程动作、回退提醒、培训记录和签章 PDF 上传
- objective: 在 DCC 详情页和待办路径暴露 T3 能力。
- dependency_ids: [T3]
- affected_paths:
  - `src/api/dcc/controlledFile/workflow.ts`
  - `src/views/dcc/controlled-file/detail/**`
  - `src/views/dcc/controlled-file/upload/**`
  - `src/views/bpm/processInstance/detail/**`
- write_scope:
  - DCC 详情操作区
  - 待办/回退提示
  - 培训记录和 PDF 上传控件
- acceptance_ids: [AC-06, AC-07, AC-08, AC-09, AC-10]
- validation_steps:
  - RED/GREEN: 前端验证命令和 Playwright 冒烟。
- done_definition: 节点负责人和申请人可通过页面完成流程动作。

### T5 - 发放、打印、外来文件和密码策略

- task_id: `T5`
- title: 电子/纸质发放、流程打印、外来文件评审、密码策略
- objective: 完成截图剩余管理能力。
- dependency_ids: [T1, T3]
- affected_paths:
  - `yudao-module-dcc/**`
  - `yudao-module-system/**`
  - `src/views/dcc/**`
  - `src/views/system/**`
  - `src/views/Profile/**`
- write_scope:
  - DCC distribution and print/export
  - DCC external review process type
  - System password validation and expiry
  - Corresponding frontend pages
- acceptance_ids: [AC-11, AC-12, AC-13, AC-14, AC-15, AC-16]
- validation_steps:
  - RED/GREEN: DCC distribution/print tests, System password tests, frontend checks.
  - E2E: testing tenant real user paths.
- done_definition: 用户可试用全部剩余截图功能，系统密码策略生效。

### T6 - 系统级真实路径验证与收口

- task_id: `T6`
- title: 真实测试租户 E2E、回归、文档和提交收口
- objective: 对 AC-01 到 AC-16 做真实路径验证，记录结果并提交。
- dependency_ids: [T2, T4, T5]
- affected_paths:
  - `doc/tasks/20260525-dcc-screenshot-implementation/**`
  - test/e2e paths if existing
- write_scope:
  - execution log
  - test report
  - optional E2E specs
- acceptance_ids: [AC-01, AC-02, AC-03, AC-04, AC-05, AC-06, AC-07, AC-08, AC-09, AC-10, AC-11, AC-12, AC-13, AC-14, AC-15, AC-16]
- validation_steps:
  - Playwright real path E2E from the active local frontend port (`http://127.0.0.1:8089` for this worktree run)
  - Backend targeted regression
  - Frontend type/build checks
- done_definition: 所有 acceptance 有执行和测试证据，工作树干净，分别提交后端和前端改动。
- completion: 2026-05-25 已完成测试租户真实上传提交、BPM 待办生成、审批详情打开、第一层电子签名审批推进和数据库证据核验。

## Conflict Notes

- T1/T3/T5 都会触碰 DCC workflow，必须串行执行，避免服务层冲突。
- T2/T4/T5 都会触碰 DCC 前端详情页，必须按依赖顺序逐步改。
- 密码策略影响 System 全局，放入 T5，避免与 DCC 基础切片耦合。
