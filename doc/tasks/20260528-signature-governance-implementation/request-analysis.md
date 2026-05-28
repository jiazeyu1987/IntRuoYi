# Request Analysis

## User Goal

把 `doc/tasks/20260528-signature-governance-docs` 中已放行的电子签名治理设计转成后续代码实施可执行的需求边界。主 agent 后续担任 reviewer，多个 worker 子 agent 按 BDD + 严格 TDD 开发；每个功能点必须有真实前端路径 E2E 验收，不得用 mock、静态脚本成功或接口直调替代真实用户路径。

本 planner gate 只编辑：

- `doc/tasks/20260528-signature-governance-implementation/request-analysis.md`
- `doc/tasks/20260528-signature-governance-implementation/prd.md`

不得编辑 `task-state.json`、`dev-plan.md`、`test-plan.md`、`execution-log.md`、`test-report.md` 或任何生产代码。

## Input Design Evidence

- 长期留存与恢复：`doc/tasks/20260528-signature-governance-docs/docs/system/retention-recovery-design.md`
- 周期性审阅：`doc/tasks/20260528-signature-governance-docs/docs/system/signature-periodic-review-design.md`
- CSV/质量体系材料包：`doc/tasks/20260528-signature-governance-docs/docs/quality/csv-quality-system-package.md`
- 跨模块统一策略：`doc/tasks/20260528-signature-governance-docs/docs/system/cross-module-signature-policy.md`
- 后端 API 设计：`doc/tasks/20260528-signature-governance-docs/docs/system/backend-api-design.md`
- 前端设计：`doc/tasks/20260528-signature-governance-docs/docs/system/frontend-design.md`
- BDD 场景：`doc/tasks/20260528-signature-governance-docs/docs/acceptance/bdd-scenarios.md`

## Current System

### DCC

- DCC 签名事实主表来自 `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/dataobject/file/DccControlledFileSignatureDO.java`，已承载受控文件、版本、任务、签名人、动作、含义、源文件 hash、受控副本 hash、证据 hash、证据状态和签名时间。
- DCC 证据 hash 当前由 `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileSignatureEvidenceServiceImpl.java` 生成；设计要求保持现有 `SHA-256` 与 `HMAC_SHA256` 语义，缺 HMAC secret 或 key version 时继续 fail fast。
- DCC 授权、锁定与失败审计来自 `DccElectronicSignatureAuthorizationServiceImpl.java`、`DccElectronicSignatureFailureAuditServiceImpl.java`、`DccElectronicSignatureAuthorizationAuditServiceImpl.java`，对应 DO 位于 `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/dataobject/file/`。
- DCC 管理接口现状在 `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/signature/DccElectronicSignatureAuthorizationController.java`；现有权限不应被周期审阅页面复用为治理写权限。
- DCC 前端签名管理页为 `yudao-ui-admin-vue3/src/views/dcc/controlled-file/signatures/index.vue`，API 为 `yudao-ui-admin-vue3/src/api/dcc/controlledFile/signatures.ts`，证据展示工具为 `yudao-ui-admin-vue3/src/views/dcc/controlled-file/shared/signature-evidence.ts`。
- DCC 已有真实 E2E 与脚本线索包括 `yudao-ui-admin-vue3/scripts/dcc-signature-evidence-export.test.mjs`、`yudao-ui-admin-vue3/tests/e2e/dcc-nas-permission-real-data.e2e.js` 和历史任务目录 `yudao-ui-admin-vue3/doc/tasks/20260516-dcc-full-chain-real-e2e/`。

### eDHR

- eDHR 签名记录由 `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/batchrecord/MesProBatchRecordExecutionSignatureDO.java` 承载，字段审计链由 `MesProBatchRecordExecutionFieldAuditBatchDO.java`、`MesProBatchRecordExecutionFieldAuditItemDO.java` 承载。
- eDHR 归档对象由 `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/batchrecord/MesProBatchRecordExecutionArchiveDO.java` 与 `MesProBatchRecordExecutionArchiveEventDO.java` 承载；归档下载必须保留现有 SHA-256 校验，不允许在 PDF 失败时自动把 Excel/JSON 当作成功归档。
- eDHR 字段审计控制器和 VO 在 `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/batchrecord/` 下，测试线索包括 `MesProBatchRecordExecutionFieldAuditControllerTest.java`、`MesBatchRecordBaseSchemaTest.java`。
- eDHR 前端入口在 `yudao-ui-admin-vue3/src/views/mes/pro/edhr/`，包含 `ExecutionPage.vue`、`ApprovalPage.vue`、`TrackingPage.vue`、`SignaturePage.vue`、`FieldAuditPage.vue`、`FieldAuditDetailPage.vue`；API 位于 `yudao-ui-admin-vue3/src/api/mes/pro/edhr/`。
- eDHR E2E 现状包括 `yudao-ui-admin-vue3/tests/e2e/edhr-approval-tracking-real-flow.e2e.js`、`yudao-ui-admin-vue3/scripts/edhr-tracking-signature-contract.test.mjs`、`edhr-field-audit-ui-contract.test.mjs`、`edhr-approval-archive-gate.test.mjs`。

### Showroom

- Showroom 签名表定义在 `sql/showroom/20260519_showroom_v1_schema.sql` 的 `showroom_change_request_signature`。
- Showroom 审批签名服务为 `yudao-module-showroom/src/main/java/cn/iocoder/yudao/module/showroom/workflow/service/ShowroomApprovalSignatureService.java`，相关测试为 `yudao-module-showroom/src/test/java/cn/iocoder/yudao/module/showroom/workflow/ShowroomApprovalSignatureServiceTest.java`。
- Showroom 发布 hash 与发布指针相关表和 DO 位于 `yudao-module-showroom/src/main/java/cn/iocoder/yudao/module/showroom/dal/dataobject/release/`，包括 `ShowroomReleaseDO.java`、`ShowroomReleaseSourceSnapshotDO.java`、`ShowroomReleasePointerDO.java`；测试资源 SQL 包含 `yudao-module-showroom/src/test/resources/sql/create_tables.sql`。
- Showroom 前端路由和 E2E 现状包括 `yudao-ui-admin-vue3/src/router/modules/showroom.ts`、`yudao-ui-admin-vue3/tests/e2e/showroom-product-publish-entry.spec.js`、`showroom-product-approval-route-no-dept.spec.js`。

### IntAuth / Cross-System

- IntAuth 电子签名 schema 位于 `D:\ProjectPackage\Int\IntAuth\backend\database\schema\electronic_signatures.py`。
- IntAuth challenge 与管理接口位于 `D:\ProjectPackage\Int\IntAuth\backend\app\modules\electronic_signature\routes\challenge.py`、`manage.py`、`router.py`。
- IntAuth 服务实现位于 `D:\ProjectPackage\Int\IntAuth\backend\services\electronic_signature\service.py`、`store.py`。
- IntAuth 测试包括 `D:\ProjectPackage\Int\IntAuth\backend\tests_intauth\test_electronic_signature_unit.py` 与真实/遗留前端 E2E `D:\ProjectPackage\Int\IntAuth\fronted\e2e\tests\docs.electronic-signatures.spec.js`、`fronted\legacy-mocked-e2e\tests\intauth.electronic-signatures.spec.js`。遗留 mocked E2E 不得作为本任务真实验收。

### Frontend and E2E

- 本项目后续前端本地入口固定为 `http://localhost:8081`，真实 E2E 必须用 Playwright 操作该入口，API 只用于最终核验。
- 后续新增治理页面设计入口为 `/signature-governance/periodic-review`、`/signature-governance/retention-recovery`、`/signature-governance/csv-package`、`/signature-governance/policy`。
- 现有运行控制和恢复类 E2E 包括 `yudao-ui-admin-vue3/tests/e2e/runtime-control-real-dr-flow.e2e.js`、`runtime-control-restore-data.e2e.js`、`runtime-control-real-data-all-features.e2e.js`，可作为真实路径和恢复演练风格参考，但不能替代本任务功能验收。
- 前端统一风格必须遵守 `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`；后续 worker 在改前端前必须读取该文件。

## Feature Scope

1. 长期防篡改留存与恢复演练：Object Lock/Versioning/Retention 预检、DCC/eDHR 留存 receipt、恢复演练报告、hash 重算、审计事件。
2. 签名周期性审阅：质量人员创建审阅批次、冻结快照、审阅异常、整改闭环、审阅签字、关闭和导出。
3. CSV/质量体系材料包：URS/FRS/风险/IQ/OQ/PQ/追溯矩阵/SOP/培训/变更单/发布批准状态与发布 gate。
4. 跨模块统一签名策略：DCC/eDHR/Showroom/IntAuth 的策略源、动作字典、adapter、授权/密码验签、失败审计、证据 projection 和例外审批。

## Non-Goals

- 不在本实施任务中改写正式 MinIO bucket、正式数据库、正式归档对象或 live 审核矩阵。
- 不把工程测试通过声明为 CSV 或法规符合性批准。
- 不把 IntAuth 自动切为 DCC/eDHR/Showroom 的生产权威源；权威源未确认前只允许显式 adapter/projection 方案。
- 不补造历史签名 hash，不把 `HISTORICAL_UNBOUND` 或历史不可验证记录改成新策略 `VALID`。
- 不新增测试专用前端控件、隐藏入口或 mock 成功路径来满足 E2E。
- 不绕过现有 DCC/eDHR/Showroom 业务流程、权限、签名失败审计、字段审计链或归档 hash 校验。

## Constraints

- No fallback by default：缺配置、策略源、模块 adapter、Object Lock、owner、真实测试数据、账号、恢复权限或质量批准时必须 fail fast。
- 所有生产代码变更后续必须先 RED 再 GREEN，再 REGRESSION；BDD 与 TDD 证据写入 `execution-log.md`，但本 planner 不编辑该文件。
- E2E 必须使用真实测试租户和真实账号，不得使用 mock 数据、备份数据替代、API 直接写状态或测试专用 UI。
- 前端无入口时，后续实施必须先补真实前端入口；不得只用后端 API 宣称 E2E 通过。
- 生产环境只允许只读验证；任何写正式租户、正式 bucket、正式归档和 live 审核矩阵的动作都必须另走变更审批。
- 本 planner 不运行实现验证、不提交代码、不编辑任务状态文件。

## Unknowns

- Object Lock/Retention 测试环境、bucket 名称、权限、retention mode、默认保留期尚未确认。
- 恢复演练可用的独立验证环境、恢复操作权限、样例 DCC 签名 ID、样例 eDHR 归档 ID 尚未确认。
- 质量 owner、批准人、正式 CSV 模板、SOP 培训范围、变更单编号和 release gate owner 尚未确认。
- 统一策略权威源尚未确认：IntAuth 是否为目标唯一权威源，DCC 本地策略表如何保留或投影。
- 审阅签字策略尚未确认：复用 DCC 密码签名、IntAuth challenge，还是新增治理签名策略。
- 首个真实 E2E 的测试租户、质量账号、DCC/eDHR/Showroom/IntAuth 样例数据尚未确认。

## Risks

- WORM/Object Lock 不可逆配置可能导致误写长期保留对象；必须先测试环境预检和演练。
- 周期审阅若实时查询来源表而非冻结快照，会导致审阅证据不可复核。
- 统一策略若自动双读或服务不可达时切源，会引入静默降级和签名合规风险。
- CSV gate 若把工程测试等同质量批准，会造成发布违规。
- E2E 若用 mocked IntAuth 或接口造数，会掩盖真实登录、权限、菜单和签字交互缺口。

## Validation Surface

- 后端定向测试：DCC signature hardening、eDHR signature/field audit/archive、Showroom signature/release、IntAuth signature policy API、retention precheck/recovery、CSV quality gate。
- 前端测试：新增治理页面 vitest/typecheck，以及现有 DCC/eDHR/Showroom 页面回归。
- 真实 E2E：从 `http://localhost:8081` 登录真实测试租户账号，走 DCC/eDHR/Showroom/治理页面真实用户路径；IntAuth 只允许真实服务或明确标记为 blocker。
- 最终核验 API：仅用于比对数据库状态、hash、receipt、导出包、恢复报告和审计事件，不得替代前端操作。
- Reviewer gate：主 reviewer 必须检查 no-fallback、真实 E2E、BDD/TDD 证据、阻塞项、跨模块副作用和只提交当前任务文件。

## Blocking Prerequisites

| Blocker | Impact | Required Resolution |
| --- | --- | --- |
| Object Lock/Retention 测试环境缺失 | 长期留存预检、WORM receipt 和恢复演练无法真实通过 | 提供隔离测试 MinIO/S3 bucket，确认 Object Lock、Versioning、Default Retention、权限和测试凭据。 |
| 恢复演练权限缺失 | 无法证明 DCC/eDHR 样例从同一恢复点可恢复 | 提供独立 rehearsal runtime、backupId、恢复执行权限、样例 DCC 签名 ID、样例 eDHR 归档 ID。 |
| 质量 owner/模板/培训/变更单缺失 | CSV 包和发布 gate 必须保持 `BLOCKED` | 指定 QA owner、批准人、正式模板、培训计划、受训角色和 changeControlId。 |
| 统一策略权威源未确认 | 跨模块策略只能实现显式接口/adapter，不得生产切源 | 明确 IntAuth、DCC 本地策略、Ruoyi 密码验签、HMAC key registry 的权威边界。 |
| 审阅签字策略未确认 | 周期审阅无法完成最终签字和关闭验收 | 明确使用 DCC 密码、IntAuth challenge 或治理签名策略，并规定签名证据落点。 |
| 真实测试租户和账号缺失 | 所有 E2E 验收无法执行，不能用 mock 替代 | 提供测试租户、质量账号、DCC/eDHR/Showroom/IntAuth 样例数据和签名密码/挑战权限。 |

## Planner Output Status

`request-analysis.md` 与 `prd.md` 应作为后续 dev-plan/test-plan 的输入。若任一 blocker 未关闭，后续实现可以写 RED 测试和 fail-fast 门禁，但不得声明对应功能已可上线或 E2E 已通过。
