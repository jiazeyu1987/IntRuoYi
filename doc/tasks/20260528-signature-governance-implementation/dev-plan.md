# Development Plan：电子签名治理增强实施任务图

## Gate Scope

本文件把已通过 planning gate 的 `request-analysis.md` 与 `prd.md` 拆成可并行执行的代码实施任务图。后续 worker 必须遵守 BDD + 严格 TDD、no-fallback、真实 E2E、UTF-8 与混合 Git 工作区策略。

本 decomposition gate 只规划，不修改生产代码。后续任何实现任务必须先在 `execution-log.md` 记录 BDD、RED、GREEN、REGRESSION 证据。

## Global Execution Rules

- 共享契约、错误码、SQL migration、`pom.xml`、菜单、路由、权限、全局枚举、全局 DTO、`package.json` 只能由主 reviewer 集成任务编辑；如实际存在 locale 文件，由 reviewer 集中处理。
- 各功能 worker 的 write scope 必须优先落在独立新包或独立新目录，避免改同一文件。
- 缺真实前置条件时，只能实现 fail-fast blocker 展示、静态合同测试和真实 E2E 负向路径；不得把完整 GREEN、上线可用或质量批准写成已完成。
- 后端主落点优先 `yudao-module-dcc` 的 `signature/controller/service/dal` 新包；DCC/eDHR/Showroom/IntAuth 现有链路只能通过明确 adapter/projection 包装，不得静默替换。
- 前端新增主落点优先 `yudao-ui-admin-vue3/src/api/signature-governance/` 与 `yudao-ui-admin-vue3/src/views/signature-governance/`。
- E2E 新增主落点优先 `yudao-ui-admin-vue3/tests/e2e/signature-governance-*.e2e.js`，必须从 `http://localhost:8081` 使用真实测试租户路径。

## Task Graph

```mermaid
flowchart TD
  R0["SG-GOV-00 reviewer shared contracts"]
  F1B["SG-GOV-F1-BE retention/recovery backend"]
  F1F["SG-GOV-F1-FE retention/recovery frontend"]
  F1E["SG-GOV-F1-E2E retention/recovery E2E"]
  F2B["SG-GOV-F2-BE periodic review backend"]
  F2F["SG-GOV-F2-FE periodic review frontend"]
  F2E["SG-GOV-F2-E2E periodic review E2E"]
  F3B["SG-GOV-F3-BE CSV package backend"]
  F3F["SG-GOV-F3-FE CSV package frontend"]
  F3E["SG-GOV-F3-E2E CSV package E2E"]
  F4B["SG-GOV-F4-BE cross-module policy backend"]
  F4F["SG-GOV-F4-FE cross-module policy frontend"]
  F4E["SG-GOV-F4-E2E cross-module policy E2E"]
  R1["SG-GOV-90 reviewer integration"]
  T1["SG-GOV-99 independent tester/regression gate"]

  R0 --> F1B --> F1F --> F1E
  R0 --> F2B --> F2F --> F2E
  R0 --> F3B --> F3F --> F3E
  R0 --> F4B --> F4F --> F4E
  F1E --> R1
  F2E --> R1
  F3E --> R1
  F4E --> R1
  R1 --> T1
```

## Tasks

### SG-GOV-00

- task_id: `SG-GOV-00`
- title: 主 reviewer 集成共享契约、错误码、SQL、权限和路由基线
- objective: 建立四个功能 worker 可依赖的最小共享骨架，集中处理冲突文件，确保后续 worker 不互相覆盖。
- dependency_ids: `[]`
- affected_paths:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/**`
  - `yudao-module-dcc/src/main/resources/mapper/signature/**`
  - `sql/**`
  - `yudao-module-dcc/pom.xml`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/enums/ErrorCodeConstants.java`
  - `yudao-ui-admin-vue3/src/api/signature-governance/**`
  - `yudao-ui-admin-vue3/src/router/**`
  - `yudao-ui-admin-vue3/src/utils/dict.ts`
  - `yudao-ui-admin-vue3/package.json`
- write_scope:
  - reviewer-only: SQL migration、错误码、共享 DTO/枚举、模块 pom、菜单、权限、路由注册、`package.json`；如实际存在 locale 文件，由 reviewer 集中处理。
  - worker-readable: 共享接口、VO、枚举、API client stub、权限编码清单。
- acceptance_ids: `AC-NF-001`, `AC-NF-002`, `AC-RG-001`, `AC-RG-002`
- validation_steps:
  - `mvn -pl yudao-module-dcc -DskipTests compile`
  - 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - 待具体 E2E 文件由对应任务创建后，再在前端 worktree 运行对应 `node --check tests/e2e/<具体文件名>.e2e.js` 的明确单文件命令。
- done_definition:
  - 共享契约能编译，错误码与权限编码唯一。
  - reviewer-only 冲突文件已标注归属，worker 任务不得直接编辑。
  - 缺策略源、bucket、owner、adapter 等前置时已有统一 fail-fast 错误模型。

### SG-GOV-F1-BE

- task_id: `SG-GOV-F1-BE`
- title: F1 留存与恢复后端
- objective: 实现 Object Lock/Versioning/Retention 预检、DCC/eDHR 留存 receipt、恢复演练报告、hash 重算和审计事件。
- dependency_ids: `["SG-GOV-00"]`
- affected_paths:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/controller/retention/**`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/service/retention/**`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/dal/**/retention/**`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/signature/retention/**`
- write_scope:
  - allowed: F1 新包、新 mapper、新测试、F1 局部配置类。
  - reviewer-only: SQL migration、全局错误码、pom 依赖、跨模块共享 DTO/枚举。
  - read-only integration sources: DCC signature/evidence service、eDHR archive DO/service。
- acceptance_ids: `AC-RR-001`, `AC-RR-002`, `AC-RR-003`, `AC-RR-004`, `AC-RR-005`, `AC-NF-001`, `AC-NF-002`
- validation_steps:
  - RED: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceRetention* test`
  - GREEN: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceRetention* test`
  - REGRESSION: `mvn -pl yudao-module-dcc -Dtest=*DccControlledFileSignatureEvidence*,*SignatureGovernanceRetention* test`
- done_definition:
  - 预检逐项暴露 bucket、Object Lock、Versioning、Default Retention、权限、owner、样例 DCC/eDHR 缺项。
  - 不存在普通 bucket、普通备份、空 receipt 或 mock receipt 成功路径。
  - hash mismatch、version id 缺失、报告写入失败、审计失败均使演练失败。

### SG-GOV-F1-FE

- task_id: `SG-GOV-F1-FE`
- title: F1 留存与恢复前端
- objective: 新增留存恢复页面，展示预检能力矩阵、blocker、恢复演练报告、hash 校验和 owner 复核状态。
- dependency_ids: `["SG-GOV-F1-BE"]`
- affected_paths:
  - `yudao-ui-admin-vue3/src/api/signature-governance/retention.ts`
  - `yudao-ui-admin-vue3/src/views/signature-governance/retention-recovery/**`
- write_scope:
  - allowed: F1 API client、F1 页面、F1 局部组件。
  - reviewer-only: 路由、菜单、权限、`package.json`；如实际存在 locale 文件，由 reviewer 集中处理。
- acceptance_ids: `E2E-F1`, `E2E-F1B`, `AC-E2E-001`, `AC-E2E-004`
- validation_steps:
  - RED: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - GREEN: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - REGRESSION: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`node --check tests/e2e/signature-governance-retention-recovery.e2e.js`
- done_definition:
  - 页面通过真实治理 API 显示 blocker，不在前端自行生成成功状态。
  - 缺真实 Object Lock 环境时，页面能给出可截图、可断言的 `BLOCKED` 结果。
  - 不新增测试专用按钮或隐藏入口。

### SG-GOV-F1-E2E

- task_id: `SG-GOV-F1-E2E`
- title: F1 留存与恢复真实 E2E
- objective: 用 Playwright 从真实前端入口验证预检负向路径，并在前置满足时验证恢复演练完整路径。
- dependency_ids: `["SG-GOV-F1-FE"]`
- affected_paths:
  - `yudao-ui-admin-vue3/tests/e2e/signature-governance-retention-recovery.e2e.js`
- write_scope:
  - allowed: F1 E2E 文件和必要测试说明。
  - reviewer-only: E2E 全局配置、账号密钥文件、菜单权限初始化。
- acceptance_ids: `E2E-F1`, `E2E-F1B`, `AC-E2E-001`, `AC-E2E-002`, `AC-E2E-003`, `AC-E2E-004`
- validation_steps:
  - RED: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-retention-recovery.e2e.js`
  - GREEN negative/blocker: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-retention-recovery.e2e.js --grep @blocked-precondition`
  - REGRESSION full when prerequisites exist: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-retention-recovery.e2e.js --grep @full-retention-recovery`
- done_definition:
  - 缺 Object Lock、恢复权限或样例数据时 E2E 断言页面为 `BLOCKED`，不是 skip。
  - 完整 GREEN 仅在真实 bucket、backupId、样例 DCC/eDHR 和恢复权限齐备后允许记录。

### SG-GOV-F2-BE

- task_id: `SG-GOV-F2-BE`
- title: F2 周期性审阅后端
- objective: 实现审阅批次、冻结快照、异常判定、整改、例外、签字阻断、关闭和导出后端能力。
- dependency_ids: `["SG-GOV-00", "SG-GOV-F4-BE"]`
- affected_paths:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/controller/review/**`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/service/review/**`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/dal/**/review/**`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/signature/review/**`
- write_scope:
  - allowed: F2 新包、新 mapper、新测试、快照/整改/导出局部实现。
  - reviewer-only: SQL migration、全局错误码、权限、共享枚举、审阅签字策略最终接线。
  - read-only integration sources: DCC/eDHR/Showroom/IntAuth 来源 adapter/projection。
- acceptance_ids: `AC-PR-001`, `AC-PR-002`, `AC-PR-003`, `AC-PR-004`, `AC-PR-005`, `AC-PR-006`
- validation_steps:
  - RED: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceReview* test`
  - GREEN: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceReview* test`
  - REGRESSION: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceReview*,*DccElectronicSignatureAuthorization* test`
- done_definition:
  - 汇聚生成冻结快照和 `snapshotHash`，后续审阅/导出不实时覆盖。
  - 开放、逾期、待复核整改阻断签字和关闭。
  - 审阅签字策略未确认时最终签字/关闭返回明确 blocker。

### SG-GOV-F2-FE

- task_id: `SG-GOV-F2-FE`
- title: F2 周期性审阅前端
- objective: 新增审阅批次列表、详情、异常明细、整改面板、例外审批、签字阻断和导出入口。
- dependency_ids: `["SG-GOV-F2-BE"]`
- affected_paths:
  - `yudao-ui-admin-vue3/src/api/signature-governance/periodicReview.ts`
  - `yudao-ui-admin-vue3/src/views/signature-governance/periodic-review/**`
- write_scope:
  - allowed: F2 API client、F2 页面、F2 局部组件。
  - reviewer-only: 路由、菜单、权限、`package.json`；如实际存在 locale 文件，由 reviewer 集中处理。
- acceptance_ids: `E2E-F2`, `E2E-F2B`, `AC-E2E-001`, `AC-E2E-004`
- validation_steps:
  - RED: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - GREEN: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - REGRESSION: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`node --check tests/e2e/signature-governance-periodic-review.e2e.js`
- done_definition:
  - 页面只消费批次快照 API，不直接拼接多模块生产接口。
  - 开放整改、缺审阅签字策略、缺 owner/规则/数据源均可见且阻断。
  - 导出入口基于冻结快照。

### SG-GOV-F2-E2E

- task_id: `SG-GOV-F2-E2E`
- title: F2 周期性审阅真实 E2E
- objective: 用质量账号从前端创建批次、汇聚真实数据、处理整改、验证签字阻断和导出。
- dependency_ids: `["SG-GOV-F2-FE"]`
- affected_paths:
  - `yudao-ui-admin-vue3/tests/e2e/signature-governance-periodic-review.e2e.js`
- write_scope:
  - allowed: F2 E2E 文件和必要测试说明。
  - reviewer-only: E2E 全局配置、账号密钥文件、菜单权限初始化。
- acceptance_ids: `E2E-F2`, `E2E-F2B`, `AC-E2E-001`, `AC-E2E-002`, `AC-E2E-003`, `AC-E2E-004`
- validation_steps:
  - RED: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-periodic-review.e2e.js`
  - GREEN negative/blocker: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-periodic-review.e2e.js --grep @blocked-precondition`
  - REGRESSION full when prerequisites exist: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-periodic-review.e2e.js --grep @full-periodic-review`
- done_definition:
  - 缺质量账号、样例数据或签字策略时 E2E 断言 `BLOCKED`。
  - 完整 GREEN 仅在真实测试租户、质量账号、审阅签字策略和样例数据齐备后允许记录。

### SG-GOV-F3-BE

- task_id: `SG-GOV-F3-BE`
- title: F3 CSV/质量体系材料包后端
- objective: 实现质量包状态、文档状态、追溯矩阵、工程验证与 QA 批准分离、release gate blocker。
- dependency_ids: `["SG-GOV-00", "SG-GOV-F1-BE"]`
- affected_paths:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/controller/csv/**`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/service/csv/**`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/dal/**/csv/**`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/signature/csv/**`
- write_scope:
  - allowed: F3 新包、新 mapper、新测试、质量包局部状态机。
  - reviewer-only: SQL migration、全局错误码、菜单权限、发布 gate 对外接线。
- acceptance_ids: `AC-CSV-001`, `AC-CSV-002`, `AC-CSV-003`, `AC-CSV-004`
- validation_steps:
  - RED: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceCsv* test`
  - GREEN: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceCsv* test`
  - REGRESSION: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernanceCsv*,*SignatureGovernanceRetention* test`
- done_definition:
  - 缺 owner、模板、培训、变更单、QA 批准或恢复证据时 release gate 返回 `BLOCKED`。
  - 工程测试通过仅作为 evidence，不自动改变 QA approval。
  - 追溯矩阵能关联需求、设计、测试、证据、owner、blocker、qualityApprovalRef。

### SG-GOV-F3-FE

- task_id: `SG-GOV-F3-FE`
- title: F3 CSV/质量体系材料包前端
- objective: 新增 CSV 包页面，展示质量文档、追溯矩阵、培训、变更控制、QA 批准和 release gate 状态。
- dependency_ids: `["SG-GOV-F3-BE"]`
- affected_paths:
  - `yudao-ui-admin-vue3/src/api/signature-governance/csvPackage.ts`
  - `yudao-ui-admin-vue3/src/views/signature-governance/csv-package/**`
- write_scope:
  - allowed: F3 API client、F3 页面、F3 局部组件。
  - reviewer-only: 路由、菜单、权限、`package.json`；如实际存在 locale 文件，由 reviewer 集中处理。
- acceptance_ids: `E2E-F3`, `E2E-F3B`, `AC-E2E-001`, `AC-E2E-004`
- validation_steps:
  - RED: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - GREEN: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - REGRESSION: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`node --check tests/e2e/signature-governance-csv-package.e2e.js`
- done_definition:
  - 页面清晰分离工程验证、质量批准和 release gate。
  - 缺质量 owner/模板/培训/变更单/QA 批准时展示具体 blocker。
  - 前端不提供把 `BLOCKED` 手工改成 `GO` 的测试入口。

### SG-GOV-F3-E2E

- task_id: `SG-GOV-F3-E2E`
- title: F3 CSV/质量体系材料包真实 E2E
- objective: 用 release reviewer 从前端验证 CSV 包缺项阻断，并在质量材料齐备时验证追溯矩阵和发布批准状态。
- dependency_ids: `["SG-GOV-F3-FE"]`
- affected_paths:
  - `yudao-ui-admin-vue3/tests/e2e/signature-governance-csv-package.e2e.js`
- write_scope:
  - allowed: F3 E2E 文件和必要测试说明。
  - reviewer-only: E2E 全局配置、账号密钥文件、菜单权限初始化。
- acceptance_ids: `E2E-F3`, `E2E-F3B`, `AC-E2E-001`, `AC-E2E-002`, `AC-E2E-003`, `AC-E2E-004`
- validation_steps:
  - RED: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-csv-package.e2e.js`
  - GREEN negative/blocker: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-csv-package.e2e.js --grep @blocked-precondition`
  - REGRESSION full when prerequisites exist: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-csv-package.e2e.js --grep @full-csv-package`
- done_definition:
  - 缺质量材料时 E2E 断言 release gate 为 `BLOCKED`。
  - 完整 GREEN 仅在 QA owner、正式模板、培训、变更单、QA 批准和恢复证据齐备后允许记录。

### SG-GOV-F4-BE

- task_id: `SG-GOV-F4-BE`
- title: F4 跨模块统一策略后端
- objective: 实现统一策略契约、动作字典、adapter 注册、授权/密码验签约束、失败审计、证据 projection 和例外审批。
- dependency_ids: `["SG-GOV-00"]`
- affected_paths:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/controller/policy/**`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/service/policy/**`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/service/adapter/**`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/signature/dal/**/policy/**`
  - `yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/signature/policy/**`
- write_scope:
  - allowed: F4 新包、新 adapter/projection、新测试。
  - reviewer-only: SQL migration、全局错误码、共享枚举、DCC/eDHR/Showroom 生产签名路径接线、IntAuth 权威源切换。
  - read-only integration sources: DCC、eDHR、Showroom、IntAuth 当前签名服务和测试。
- acceptance_ids: `AC-CMP-001`, `AC-CMP-002`, `AC-CMP-003`, `AC-CMP-004`, `AC-CMP-005`, `AC-CMP-006`, `AC-CMP-007`
- validation_steps:
  - RED: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernancePolicy* test`
  - GREEN: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernancePolicy* test`
  - REGRESSION: `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernancePolicy*,*DccSignatureVerification*,*DccElectronicSignatureAuthorization* test`
- done_definition:
  - 未注册 action、缺 adapter、缺策略源、验签源不可达均 fail fast 且业务状态不推进。
  - DCC adapter 不改变 HMAC payload、授权审计、失败锁定和原 `evidenceHash`。
  - IntAuth 权威源未确认前只允许只读 projection/例外审批/测试租户试运行，不生产切源。

### SG-GOV-F4-FE

- task_id: `SG-GOV-F4-FE`
- title: F4 跨模块统一策略前端
- objective: 新增策略页面，展示 policyVersion、动作字典、adapter 状态、策略源、证据 projection 和例外审批。
- dependency_ids: `["SG-GOV-F4-BE"]`
- affected_paths:
  - `yudao-ui-admin-vue3/src/api/signature-governance/policy.ts`
  - `yudao-ui-admin-vue3/src/views/signature-governance/policy/**`
- write_scope:
  - allowed: F4 API client、F4 页面、F4 局部组件。
  - reviewer-only: 路由、菜单、权限、`package.json`；如实际存在 locale 文件，由 reviewer 集中处理。
- acceptance_ids: `E2E-F4`, `E2E-F4B`, `AC-E2E-001`, `AC-E2E-004`
- validation_steps:
  - RED: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - GREEN: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - REGRESSION: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`node --check tests/e2e/signature-governance-policy.e2e.js`
- done_definition:
  - 页面展示策略源未确认、adapter 缺失、action 未注册等 blocker。
  - 不允许前端静默隐藏禁用 adapter 或自动切换策略源。
  - projection 与来源模块记录可追踪。

### SG-GOV-F4-E2E

- task_id: `SG-GOV-F4-E2E`
- title: F4 跨模块统一策略真实 E2E
- objective: 用真实 DCC/eDHR/Showroom 签名路径验证已注册动作 projection，并验证未注册动作或禁用 adapter 的 fail-fast 行为。
- dependency_ids: `["SG-GOV-F4-FE"]`
- affected_paths:
  - `yudao-ui-admin-vue3/tests/e2e/signature-governance-policy.e2e.js`
- write_scope:
  - allowed: F4 E2E 文件和必要测试说明。
  - reviewer-only: E2E 全局配置、账号密钥文件、菜单权限初始化。
- acceptance_ids: `E2E-F4`, `E2E-F4B`, `AC-E2E-001`, `AC-E2E-002`, `AC-E2E-003`, `AC-E2E-004`
- validation_steps:
  - RED: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-policy.e2e.js`
  - GREEN negative/blocker: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-policy.e2e.js --grep @blocked-precondition`
  - REGRESSION full when prerequisites exist: 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-policy.e2e.js --grep @full-cross-module-policy`
- done_definition:
  - 缺真实测试租户、签名密码/challenge、Showroom/eDHR/DCC 样例或 IntAuth 可访问环境时 E2E 断言 `BLOCKED`。
  - 完整 GREEN 仅在真实来源模块签名路径均可操作并完成最终 API 核验后允许记录。

### SG-GOV-90

- task_id: `SG-GOV-90`
- title: 主 reviewer 最终集成与冲突文件收束
- objective: 合并四条功能线，统一冲突文件，确认 no-fallback、权限、审计、真实 E2E/blocker、提交边界。
- dependency_ids: `["SG-GOV-F1-E2E", "SG-GOV-F2-E2E", "SG-GOV-F3-E2E", "SG-GOV-F4-E2E"]`
- affected_paths:
  - reviewer-only 冲突文件全集：SQL、错误码、pom、菜单、权限、路由、`package.json`、全局 E2E 配置；如实际存在 locale 文件，由 reviewer 集中处理。
  - 四条功能线新增目录。
- write_scope:
  - reviewer-only: 冲突文件、集成 glue、任务文档证据更新。
  - no worker edits after gate unless reviewer 指派返工。
- acceptance_ids: `AC-RG-001`, `AC-RG-002`, `AC-RG-003`, `AC-RG-004`
- validation_steps:
  - `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernance* test`
  - 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-*.e2e.js`
  - 对 blocker 存在场景，确认 E2E 断言 `BLOCKED` 而非 skip 或 mock pass。
- done_definition:
  - reviewer-only 文件只由主 reviewer 修改。
  - 四个功能点均有真实 E2E 通过或可验证 `BLOCKED` 结果。
  - 未关闭 blocker 不被写成上线可用。

### SG-GOV-99

- task_id: `SG-GOV-99`
- title: 独立 tester / 系统回归 gate
- objective: 独立验证实现结果与 PRD、BDD、设计文档、no-fallback、真实 E2E 和提交边界一致。
- dependency_ids: `["SG-GOV-90"]`
- affected_paths:
  - `doc/tasks/20260528-signature-governance-implementation/test-report.md`
  - 只读检查实现和测试文件。
- write_scope:
  - allowed: 测试报告和必要问题记录。
  - forbidden: 生产代码、业务测试代码、task-state 除非主 agent 明确指派。
- acceptance_ids: `AC-RG-001`, `AC-RG-002`, `AC-RG-003`, `AC-RG-004`
- validation_steps:
  - `mvn -pl yudao-module-dcc -Dtest=*SignatureGovernance* test`
  - 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npm run ts:check`
  - 在前端 worktree `D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3` 运行：`npx playwright test tests/e2e/signature-governance-*.e2e.js`
  - 抽查 DCC/eDHR/Showroom 原签名路径回归测试。
- done_definition:
  - 独立 tester 明确放行、返工或阻塞。
  - 每个未关闭 blocker 有影响、解除条件和不可上线范围。
  - 没有 mock 成功、接口直写状态、静默 fallback 或生产写入。

## Blocker Ordering Rules

| Blocker | Allows Before Resolution | Blocks Until Resolution |
| --- | --- | --- |
| Object Lock/Retention 测试环境缺失 | F1 fail-fast 后端测试、前端 blocker 展示、E2E `@blocked-precondition` | F1 完整 receipt GREEN、恢复演练完整 GREEN、AC-RR-002 至 AC-RR-005 上线结论 |
| 恢复演练权限缺失 | 恢复演练不可开始的 BLOCKED 行为 | F1B 完整恢复报告、F1E `@full-retention-recovery` |
| 质量 owner/模板/培训/变更单缺失 | F3 release gate `BLOCKED`、CSV 页面缺项展示 | F3B 完整 GO、F3E `@full-csv-package` |
| 统一策略权威源未确认 | F4 adapter/projection、策略源未确认 BLOCKED、只读 projection | 生产切源、IntAuth 替换 DCC/eDHR 生产链路、AC-CMP-006 完整放行 |
| 审阅签字策略未确认 | F2 创建、汇聚、整改、签字 BLOCKED | F2 完整签字关闭、F2E `@full-periodic-review` |
| 真实测试租户和账号缺失 | 静态合同测试、页面 blocker 展示、E2E `BLOCKED` 断言 | 任一功能完整真实 E2E GREEN |

## Decomposition Self-Check

- 四个功能点均拆为后端、前端、E2E 独立任务，并接入 reviewer 集成和独立 tester gate。
- 任务图存在明确依赖，不是平铺清单。
- 冲突文件均标为 reviewer-only，功能 worker write scope 尽量 disjoint。
- 每个任务包含 task_id、title、objective、dependency_ids、affected_paths、write_scope、acceptance_ids、validation_steps、done_definition。
- blocker 对执行顺序的影响已明确：可先实现 fail-fast 和负向 E2E，但不能伪造完整 GREEN。
