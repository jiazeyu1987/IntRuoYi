# 任务：电子签名治理增强代码实施

## 目标

在当前独立 worktree `codex/20260528-signature-governance-docs` 中，按已放行文档实现电子签名治理增强代码。主 agent 作为 reviewer，使用多个子 agent 分工开发，并持续 review / 修复 / 复测，直到所有子 agent 的工作完全符合文档要求。

本任务必须覆盖四个功能点：

- 长期防篡改留存证据：MinIO Object Lock / WORM、归档保留策略、恢复演练证明签名证据和归档长期可恢复。
- 签名周期性审阅：签名权限、锁定、失败记录、异常签名证据由质量人员定期复核页面或报表。
- CSV/质量体系材料：URS/FRS、风险评估、IQ/OQ/PQ、追溯矩阵、电子签名 SOP、培训记录、变更控制。
- 跨模块统一策略：DCC、eDHR、Showroom、IntAuth 的签名链路由统一策略源约束，避免规则漂移。

## 输入文档

- `doc/tasks/20260528-signature-governance-docs/docs/system/retention-recovery-design.md`
- `doc/tasks/20260528-signature-governance-docs/docs/system/signature-periodic-review-design.md`
- `doc/tasks/20260528-signature-governance-docs/docs/quality/csv-quality-system-package.md`
- `doc/tasks/20260528-signature-governance-docs/docs/system/cross-module-signature-policy.md`
- `doc/tasks/20260528-signature-governance-docs/docs/system/backend-api-design.md`
- `doc/tasks/20260528-signature-governance-docs/docs/system/frontend-design.md`
- `doc/tasks/20260528-signature-governance-docs/docs/acceptance/bdd-scenarios.md`

## 范围

- 后端 worktree：`D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\ruoyi-vue-pro`
- 前端 worktree：`D:\ProjectPackage\Int\IntRuoyi\worktrees\20260528-signature-governance-docs\yudao-ui-admin-vue3`
- 分支：`codex/20260528-signature-governance-docs`
- 代码、测试、E2E 和任务证据都必须在本任务中更新。

## 非范围

- 不触碰正式数据、正式 MinIO bucket、live 审核矩阵或生产恢复动作。
- 不引入 mock success、fallback、静默降级或默认成功。
- 不在缺少 Object Lock、恢复演练环境、质量 owner、统一策略源或真实测试租户数据时宣称生产放行。

## 前置任务检查

- 文档任务 `doc/tasks/20260528-signature-governance-docs/task.md` 已完成并提交。
- 前端配套任务 `yudao-ui-admin-vue3/doc/tasks/20260528-signature-governance-docs/task.md` 已完成并提交。

## 里程碑

- [x] M1：创建代码实施任务文档骨架。
- [x] M2：planner 子 agent 完成 request-analysis / PRD，主 reviewer 审查通过。
- [x] M3：decomposer 子 agent 完成 dev-plan / test-plan，主 reviewer 审查通过。
- [x] M4：按任务图启动开发子 agent，所有改动遵守 disjoint write scope。
- [ ] M5：每个功能点都有后端测试、前端验证和 E2E 测试用例。
- [ ] M6：独立 tester 或主 reviewer 复测全部 E2E、回归测试和文档放行标准。
- [ ] M7：收尾清理预览、提交本任务直接改动。

## 放行标准

只有同时满足以下条件才可放行：

1. 四个功能点均有可运行代码，且行为完全符合已放行文档。
2. 每个功能点均有 E2E 测试用例；缺少真实前置条件时，E2E 必须证明 fail-fast 阻断路径，不能用 mock 成功替代。
3. 所有生产代码改动均先有 RED，再有 GREEN，再有 REGRESSION 证据，并记录在 `execution-log.md`。
4. 主 reviewer 确认每个子 agent 的代码没有越界改动、隐藏副作用、fallback 或接口漂移。
5. 后端、前端、E2E 和任务收尾验证均通过；若任一必需环境缺失，任务不得完成，必须记录 blocker 和影响。

## 预期验证

- 后端 Maven 定向测试和受影响模块回归测试。
- 前端类型检查、静态测试和受影响页面检查。
- 每个功能点至少一条 E2E：retention/recovery、periodic review、CSV package、cross-module policy。
- `task-closeout-cleanup` preview。

## 当前状态

- 状态：in_progress
- 当前阶段：M4
- 已完成：SG-GOV-00 共享契约、后端错误码、前端共享权限码与 blocker 类型基线已完成 RED/GREEN。
- 已完成：SG-GOV-F1/F2/F3/F4 后端服务契约均已完成 RED/GREEN 与 reviewer 复测。
- 已完成：后端 API/controller 契约已接入 retention precheck、periodic review batch、CSV release gate、current policy 四个入口；路由、权限、VO 映射和 fail-fast blocker 已完成 RED/GREEN 与回归。
- 已完成：前端 API client、电子签名治理工作台页面、隐藏路由、页面静态契约与类型检查均已完成 RED/GREEN。
- 已完成：retention/recovery、periodic review、CSV package、policy 四个真实 E2E 脚本和共享 helper 已建立，静态契约与语法检查通过。
- 已完成：独立 reviewer 门禁报告 `verification-report.md` 已完成，结论为 NO-GO。
- 已完成：E2E helper 增加实际登录租户校验，避免配置测试租户但页面仍用默认租户时误判通过。
- 已完成：测试租户账号 `aoteman/admin123` 已通过可见租户控件校验并进入统一策略真实请求。
- 阻塞：真实 Playwright E2E 仍为 NO-GO；当前本地后端 `127.0.0.1:48098` 未运行本后端 worktree 签名治理 API，`/admin-api/signature-governance/policies/current` 返回 `No static resource ...`。真实 DCC 签名样本、eDHR 归档样本、CSV release gate 数据、统一策略权威源、Object Lock/恢复演练环境仍缺失时，不得放行完整 GREEN。

## 进度记录

### 2026-05-28 09:27 +08:00

- Planner 子 agent 完成 `request-analysis.md` 与 `prd.md`，主 reviewer 审查通过。
- Decomposer 子 agent 完成 `dev-plan.md` 与 `test-plan.md`，主 reviewer 审查通过。
- 主 reviewer 完成 SG-GOV-00 最小共享契约：
  - 后端：签名治理错误码、模块枚举、blocker 模型、权限码。
  - 前端：`src/api/signature-governance/shared.ts` 共享模块码、blocker 类型和权限码。
  - 验证：后端定向 Maven 测试、前端共享契约静态测试、前端 `npm run ts:check` 均通过。

### 2026-05-28 10:01 +08:00

- Worker Sartre 完成 F1 留存恢复服务契约，主 reviewer 要求补充 sourceType mismatch RED/GREEN 后通过。
- Worker Parfit/Aristotle 完成 F4 统一策略 policy/adapter 服务契约；主 reviewer 发现并修复 `PolicyServiceImpl` 过早注册 Spring `@Service` 的启动副作用风险。
- 验证：
  - `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernanceRetention* test` PASS，9 tests。
  - `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernancePolicy* test` PASS，8 tests。
  - `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*DccControlledFileSignatureEvidence*,*SignatureGovernanceRetention* test` PASS，14 tests。
  - `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernance* test` PASS，21 tests。
- 未放行项：API/controller、前端页面、四个功能点真实 E2E、F2 周期审阅、F3 CSV/质量包仍待实施。

### 2026-05-28 10:27 +08:00

- Worker Meitner 完成 F2 周期审阅服务契约，主 reviewer 复跑通过。
- Worker Lagrange 完成 F3 CSV/质量体系材料包服务契约，主 reviewer 复跑通过，并确认 CSV 包返回集合不可变。
- 验证：
  - `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernanceReview* test` PASS，5 tests。
  - `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernanceCsv* test` PASS，9 tests。
  - `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernance* test` PASS，35 tests。
- 未放行项：四个功能点的 API/controller、前端页面、真实 E2E 仍未完成；当前只是服务契约层通过。

### 2026-05-28 10:41 +08:00

- 主 reviewer 完成后端 API/controller 契约：
  - `POST /signature-governance/retention/precheck`
  - `POST /signature-governance/periodic-review/batches`
  - `POST /signature-governance/csv/packages/{releaseId}/release-gate`
  - `GET /signature-governance/policies/current`
- Reviewer 追加 Bean 注册 RED/GREEN：`SignatureGovernanceReviewServiceImpl` 和 `SignatureGovernanceCsvServiceImpl` 注册为 Spring service；`SignatureGovernancePolicyServiceImpl` 继续保持未注册，避免缺少统一策略权威源时产生启动副作用或伪可用状态。
- 证据文档：`backend-api-evidence.md`。
- 验证：
  - `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=SignatureGovernanceControllerTest test` PASS，6 tests。
  - `mvn --% -f pom.xml -pl yudao-module-dcc -Dtest=*SignatureGovernance* test` PASS，41 tests。
- 未放行项：前端页面、真实 E2E、策略源持久化/API、真实 Object Lock 与恢复演练证据仍待完成。

### 2026-05-28 11:24 +08:00

- Frontend API worker Raman 完成并提交 `d6e611e45 任务: 实现电子签名治理API客户端`，覆盖四个后端入口，`shared.ts` 未漂移。
- 主 reviewer 完成并提交 `ff5144b1b 任务: 实现电子签名治理工作台`，提供 `/signature-governance` 隐藏路由和长期留存、周期审阅、CSV质量包、统一策略四个页签。
- 主 reviewer 完成并提交 `2ffdb65a8 任务: 建立签名治理真实E2E门禁`，四个 E2E 文件与共享 helper 已建立。
- 前端验证：
  - `node scripts\signature-governance-shared-contract.test.mjs` PASS。
  - `node scripts\signature-governance-page-contract.test.mjs` PASS，2 tests。
  - `npm run ts:check` PASS。
  - `node tests\e2e\signature-governance-e2e-static.spec.js` PASS。
  - `node --check tests\e2e\signature-governance-real-flow-helper.js` 和四个 E2E 入口 PASS。
- E2E 阻塞：
  - `node tests\e2e\signature-governance-policy.e2e.js` FAIL fast，缺少 `SIGNATURE_GOVERNANCE_E2E_BASE_URL`、`SIGNATURE_GOVERNANCE_E2E_TENANT`、`SIGNATURE_GOVERNANCE_E2E_USERNAME`、`SIGNATURE_GOVERNANCE_E2E_PASSWORD`。
  - 影响：真实 Playwright E2E 未放行，整体验收和收尾清理不得执行为完成。

### 2026-05-28 11:29 +08:00

- 主 reviewer 按 `independent-verification-gate` 完成独立门禁报告：`verification-report.md`。
- 门禁结论：NO-GO。
- 已确认：后端契约、前端 API/工作台、静态 E2E 门禁均有可追溯证据。
- 未放行原因：真实 Playwright E2E、真实 Object Lock/WORM 与恢复演练证据、真实 CSV release gate 数据、统一策略权威源仍缺失。

### 2026-05-28 12:33 +08:00

- 按用户要求用 `admin/admin123` 尝试当前本地路径：
  - 当前 worktree 前端启动在 `http://127.0.0.1:18098`，后端使用已在线 `http://127.0.0.1:48098`。
  - 默认租户登录成功并进入 `/signature-governance`，但统一策略接口返回 `No static resource admin-api/signature-governance/policies/current`，说明本地后端端口不是当前后端 worktree 代码。
  - 显式要求非生产 `测试租户` 后，E2E helper fail-fast：`Login tenant mismatch: expected 测试租户, actual 芋道源码`。
- Reviewer 追加 E2E helper 租户校验 RED/GREEN，避免后续配置测试租户却实际使用默认租户。

### 2026-05-28 12:43 +08:00

- 按用户授权使用测试租户账号继续真实路径尝试：
  - `SIGNATURE_GOVERNANCE_E2E_TENANT=测试租户`
  - `SIGNATURE_GOVERNANCE_E2E_USERNAME=aoteman`
  - `SIGNATURE_GOVERNANCE_E2E_PASSWORD=admin123`
- Reviewer 修复 E2E helper 的租户读取范围，改为读取可见 Element Plus 租户选择控件，避免隐藏表单值干扰。
- 验证：
  - `node tests\e2e\signature-governance-e2e-static.spec.js` PASS。
  - `node --check tests\e2e\signature-governance-real-flow-helper.js` PASS。
  - `node tests\e2e\signature-governance-policy.e2e.js` 通过测试租户选择与账号输入，随后在后端请求处失败：`No static resource admin-api/signature-governance/policies/current`。
- 结论：测试租户账号 blocker 已解除；当前剩余主要阻塞是被测后端 endpoint 未运行当前后端 worktree 的签名治理 API。
