# Development Plan

## Task Graph

### T1

- task_id: T1
- title: 长期防篡改留存证据文档
- objective: 定义 MinIO/Object Lock/WORM、保留策略、归档恢复演练和签名证据长期可恢复的实施文档。
- dependency_ids: []
- affected_paths:
  - `docs/system/retention-recovery-design.md`
  - `subagent-output/retention-recovery-worker.md`
- write_scope:
  - `doc/tasks/20260528-signature-governance-docs/docs/system/retention-recovery-design.md`
  - `doc/tasks/20260528-signature-governance-docs/subagent-output/retention-recovery-worker.md`
- acceptance_ids: [AC-01, AC-05]
- validation_steps:
  - 检查文档包含存储策略、保留策略、恢复演练、hash 校验、失败行为、BDD/TDD。
  - 确认不要求直接修改正式数据或正式存储桶。
- done_definition: 文档可支撑后续实现且 reviewer 无 P0/P1 缺陷。

### T2

- task_id: T2
- title: 签名周期性审阅文档
- objective: 定义签名权限、锁定、失败记录、异常签名证据的质量人员周期复核页面/报表和闭环。
- dependency_ids: []
- affected_paths:
  - `docs/system/signature-periodic-review-design.md`
  - `subagent-output/periodic-review-worker.md`
- write_scope:
  - `doc/tasks/20260528-signature-governance-docs/docs/system/signature-periodic-review-design.md`
  - `doc/tasks/20260528-signature-governance-docs/subagent-output/periodic-review-worker.md`
- acceptance_ids: [AC-02, AC-05]
- validation_steps:
  - 检查文档包含审阅对象、审阅批次、签字确认、整改闭环、异常升级、BDD/TDD。
  - 确认审阅不是只读列表，而是可关闭的质量闭环。
- done_definition: 文档可支撑后续实现且 reviewer 无 P0/P1 缺陷。

### T3

- task_id: T3
- title: CSV/质量体系材料文档
- objective: 定义 URS/FRS、风险、IQ/OQ/PQ、追溯矩阵、SOP、培训、变更控制和发布门禁材料。
- dependency_ids: []
- affected_paths:
  - `docs/quality/csv-quality-system-package.md`
  - `subagent-output/csv-quality-worker.md`
- write_scope:
  - `doc/tasks/20260528-signature-governance-docs/docs/quality/csv-quality-system-package.md`
  - `doc/tasks/20260528-signature-governance-docs/subagent-output/csv-quality-worker.md`
- acceptance_ids: [AC-03, AC-05]
- validation_steps:
  - 检查 CSV 文档包含材料清单、owner、审批状态、追溯矩阵、验证证据、培训和变更控制。
  - 确认不把工程测试报告等同于质量批准。
- done_definition: 文档可支撑后续实现且 reviewer 无 P0/P1 缺陷。

### T4

- task_id: T4
- title: 跨模块统一签名策略文档
- objective: 定义 DCC、eDHR、Showroom、IntAuth 的统一策略源、动作字典、授权接口、失败行为和迁移边界。
- dependency_ids: []
- affected_paths:
  - `docs/system/cross-module-signature-policy.md`
  - `subagent-output/cross-module-policy-worker.md`
- write_scope:
  - `doc/tasks/20260528-signature-governance-docs/docs/system/cross-module-signature-policy.md`
  - `doc/tasks/20260528-signature-governance-docs/subagent-output/cross-module-policy-worker.md`
- acceptance_ids: [AC-04, AC-05]
- validation_steps:
  - 检查策略源、动作字典、接口、例外审批、迁移路径和模块边界是否清晰。
  - 确认不破坏当前 DCC/eDHR 已通过签名链路。
- done_definition: 文档可支撑后续实现且 reviewer 无 P0/P1 缺陷。

### T5

- task_id: T5
- title: 主 reviewer 集成审查
- objective: 审查四份子文档和整体 task artifacts，确认用户三条放行标准。
- dependency_ids: [T1, T2, T3, T4]
- affected_paths:
  - `test-report.md`
  - `reviewer-gate.md`
  - `task-state.json`
- write_scope:
  - `doc/tasks/20260528-signature-governance-docs/test-report.md`
  - `doc/tasks/20260528-signature-governance-docs/reviewer-gate.md`
  - `doc/tasks/20260528-signature-governance-docs/task-state.json`
- acceptance_ids: [AC-06]
- validation_steps:
  - 运行结构校验。
  - 运行静态章节和标记检查。
  - 逐条检查目标可实现性、BDD/TDD/subagent-driven、逻辑和接口清晰度。
- done_definition: Reviewer gate 为 PASS，或明确 BLOCKED 并列出阻塞影响。

## Conflict Analysis

T1 到 T4 写入范围互不重叠，可并行。T5 由主 reviewer 独占，不交给子 agent 修改。

