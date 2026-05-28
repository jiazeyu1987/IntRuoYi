# PRD：电子签名治理增强代码实施

## Goal

在现有 DCC、eDHR、Showroom、IntAuth 电子签名能力基础上，实现可验证、可审阅、可恢复、可发布门禁的电子签名治理增强。实施必须保持 no-fallback 默认策略：缺少前置条件时 fail fast 并暴露影响，不得静默降级、mock 成功、补造历史证据或绕过真实前端路径。

## Scope

### F1 长期防篡改留存与恢复演练

为 DCC 签名证据、DCC 受控归档、eDHR 封存归档、恢复演练报告建立长期留存能力，包含 Object Lock/Versioning/Retention 预检、写入 receipt、hash 重算、恢复演练报告、审计事件和 owner 复核状态。

当前事实：

- DCC 证据由 `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileSignatureEvidenceServiceImpl.java` 生成。
- eDHR 归档由 `yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/dal/dataobject/pro/batchrecord/MesProBatchRecordExecutionArchiveDO.java` 保存。
- 运行恢复类 E2E 参考 `yudao-ui-admin-vue3/tests/e2e/runtime-control-real-dr-flow.e2e.js`、`runtime-control-restore-data.e2e.js`。
- 当前仓库未确认已有 MinIO Object Lock/WORM/default retention 配置，必须作为 blocker 处理。

### F2 签名周期性审阅

新增质量人员可执行的周期审阅闭环：创建批次、冻结快照、汇聚 DCC/eDHR/Showroom/IntAuth 签名和授权事实、判定异常、创建整改、关闭复核、审阅签字、关闭批次和导出审阅包。

当前事实：

- DCC 来源包括 `DccControlledFileSignatureDO.java`、`DccElectronicSignatureAuthorizationDO.java`、`DccElectronicSignatureFailureAuditDO.java`。
- eDHR 来源包括 `MesProBatchRecordExecutionSignatureDO.java`、`MesProBatchRecordExecutionFieldAuditBatchDO.java`。
- Showroom 来源包括 `sql/showroom/20260519_showroom_v1_schema.sql` 的 `showroom_change_request_signature`。
- 前端新增页面应基于 `yudao-ui-admin-vue3/src/views/dcc/controlled-file/signatures/index.vue` 和 `yudao-ui-admin-vue3/src/views/mes/pro/edhr/` 的真实数据交互风格，但不能把现有管理页当作审阅闭环。

### F3 CSV/质量体系材料包

实现工程验证与质量批准分离的 CSV 质量包状态和发布门禁：URS、FRS、风险、IQ/OQ/PQ、追溯矩阵、SOP、培训记录、变更单、证据归档、QA 批准和 release gate 结果均可查询、可阻断、可追溯。

当前事实：

- 质量包设计输入为 `doc/tasks/20260528-signature-governance-docs/docs/quality/csv-quality-system-package.md`。
- 现有发布/恢复 gate 参考 `yudao-ui-admin-vue3/tests/e2e/runtime-control-promote-prod-real-flow.e2e.js`、`runtime-control-real-data-all-features.e2e.js`。
- 质量 owner、模板、培训、变更单尚未确认；缺失时只能返回 `BLOCKED`，不得宣称质量批准完成。

### F4 跨模块统一签名策略

实现跨 DCC/eDHR/Showroom/IntAuth 的统一策略契约、动作字典、adapter 注册、授权判定、密码验签源、失败审计、证据 projection 和例外审批。第一阶段必须包装现有链路并证明行为不变；权威源未确认前不得自动切换生产签名源。

当前事实：

- DCC 当前密码验签和授权在 `DccSignatureVerificationServiceImpl.java`、`DccElectronicSignatureAuthorizationServiceImpl.java`。
- eDHR 当前签名和字段审计在 `MesProBatchRecordExecutionSignatureDO.java`、`MesProBatchRecordExecutionFieldAuditBatchDO.java` 及其服务/控制器。
- Showroom 当前签名和发布 hash 在 `ShowroomApprovalSignatureService.java`、`ShowroomReleaseDO.java`、`ShowroomReleaseSourceSnapshotDO.java`。
- IntAuth 电子签名 schema 与服务位于 `D:\ProjectPackage\Int\IntAuth\backend\database\schema\electronic_signatures.py`、`D:\ProjectPackage\Int\IntAuth\backend\services\electronic_signature\service.py`。

## Non-Goals

- 不修改正式 bucket、正式归档对象、正式数据库、正式租户数据或 live 审核矩阵。
- 不用普通备份、普通 versioning、NAS 快照、截图或人工报告替代 Object Lock/WORM 证据。
- 不将 mocked E2E、静态合同测试或 API 直调写状态作为真实 E2E 通过证据。
- 不把 CSV 工程测试通过当作 QA 批准、法规认证或发布放行。
- 不自动把 IntAuth/DCC/Ruoyi 任一策略源设为权威源；切源必须另有明确批准。
- 不改写历史签名为新策略有效，不补造 hash，不把 `HISTORICAL_UNBOUND` 视为新签名成功。

## User or System Scenarios

- 运维/系统管理员在真实测试环境执行长期留存预检；系统检查 Object Lock、Versioning、Default Retention、权限、owner、样例 DCC 签名和 eDHR 归档，缺任一项时显示 blocker 并停止。
- 运维/系统管理员在独立验证环境运行恢复演练；系统使用同一 backupId 恢复并校验 DCC 签名证据、eDHR 归档、object version id、SHA-256、evidenceHash、archive sha256、恢复报告和审计事件。
- 质量人员创建周期审阅批次；系统冻结 DCC/eDHR/Showroom/IntAuth 来源快照，生成 `snapshotHash`，并把异常签名、历史未绑定、授权异常、锁定异常和策略例外逐项呈现。
- 质量人员处理审阅异常；系统要求创建整改、上传关闭证据、复核或批准带有效期的例外，存在开放或逾期整改时拒绝审阅签字和批次关闭。
- release reviewer 打开 CSV/质量体系材料包；系统展示 URS、FRS、风险、IQ/OQ/PQ、追溯矩阵、SOP、培训、变更单、QA 批准和证据索引，缺质量前置时 release gate 返回 `BLOCKED`。
- 签名用户在 DCC/eDHR/Showroom 真实业务路径执行签名动作；系统按统一策略 action/meaning/adapter/policyVersion 校验，策略源缺失、动作未注册或 adapter 不可用时 fail fast，业务状态不推进。
- 主 reviewer 执行放行 gate；系统或文档证据必须证明四个功能点均有真实 E2E 验收或明确 blocker，且不存在 mock 成功、静默 fallback、接口直写状态或未授权生产写入。

## Functional Requirements

### F1 Requirements：Retention / Recovery

- FR-F1-01：系统必须提供留存预检，检查 endpoint、bucket、Object Lock、Versioning、Default Retention、retention mode、权限、owner、样例 DCC 签名和样例 eDHR 归档。
- FR-F1-02：预检任一前置缺失时返回明确 blocker，禁止写入普通 bucket 或普通备份路径作为成功。
- FR-F1-03：DCC 签名证据留存必须记录 object key、version id、retention mode、retain until、SHA-256、DCC `evidenceHash`、写入 receipt 和审计事件。
- FR-F1-04：eDHR 归档留存必须记录 archiveId、fileId、archive SHA-256、signatureHash、object version id、retention metadata；下载或恢复抽样必须重算 SHA-256。
- FR-F1-05：恢复演练必须在独立验证/测试环境使用同一 backupId，验证 DCC 签名证据、eDHR 归档、对象 stat、hash inventory 和 rehearsal report。
- FR-F1-06：WORM 证据报告写入失败、hash mismatch、version id 缺失、owner 未复核时，演练不得标记为通过。

### F2 Requirements：Periodic Review

- FR-F2-01：质量人员必须能创建审阅批次，填写 owner、周期、范围、规则版本、到期日和原因。
- FR-F2-02：批次汇聚必须从 DCC/eDHR/Showroom/IntAuth 读取真实来源并生成冻结快照和 `snapshotHash`；后续审阅/导出不得实时覆盖快照。
- FR-F2-03：缺 owner、周期、数据源、权限、规则版本、审阅签字策略任一前置时，创建或汇聚必须失败为 `BLOCKED`。
- FR-F2-04：异常签名、hash mismatch、锁定异常、授权异常、历史未绑定、策略例外必须进入逐项判定，不能一键默认通过。
- FR-F2-05：整改项必须包含 owner、期限、根因、行动计划、关闭证据、证据 hash、复核人和状态。
- FR-F2-06：存在 `OPEN`、`OVERDUE`、待复核整改时拒绝审阅签字；关闭批次必须已签字且所有必需整改关闭或例外批准。
- FR-F2-07：最终导出必须来自冻结快照，包含批次摘要、异常明细、整改、例外、签字、hash 和审计事件。

### F3 Requirements：CSV / Quality Package

- FR-F3-01：系统必须维护质量包状态，覆盖 URS、FRS、风险评估、IQ/OQ/PQ、追溯矩阵、SOP、培训记录、变更单、发布批准和证据索引。
- FR-F3-02：每个质量文档必须有 documentId、version、status、owner、reviewers、approvers、sourceEvidence、changeControlId 和签名含义。
- FR-F3-03：release gate 必须读取质量包状态；缺质量 owner、正式模板、培训记录、变更单、QA 批准、恢复证据任一项时返回 `BLOCKED`。
- FR-F3-04：追溯矩阵必须把需求、设计、测试、证据、owner、状态、blocker 和质量批准引用关联起来。
- FR-F3-05：工程验证和 QA 批准必须分离展示；任何测试通过只能作为证据，不能自动改变质量批准状态。

### F4 Requirements：Cross-Module Policy

- FR-F4-01：统一策略必须显式记录 `policyVersion`、`moduleCode`、`actionCode`、`meaningCode`、`adapterVersion`、`evidenceSchemaVersion` 和策略源。
- FR-F4-02：策略源缺失、模块 adapter 未注册、动作未定义、授权不可校验、密码验签源不可达、证据 hash 配置缺失时必须 fail fast。
- FR-F4-03：DCC adapter 第一阶段必须包装现有 DCC 服务，不改变 HMAC payload 字段顺序、失败锁定、授权审计和原 `evidenceHash`。
- FR-F4-04：eDHR adapter 第一阶段必须保持字段审计链、`signature_challenge_hash`、`field_audit_head_hash`、`cell_values_hash` 和归档 hash 校验。
- FR-F4-05：Showroom adapter 必须绑定 change request 或 release 对象快照；发布签名必须绑定 `release_id`、`manifest_hash` 和 source snapshot hash。
- FR-F4-06：IntAuth adapter 在权威源 blocker 关闭前只能用于策略/例外审批、只读 projection 或测试租户试运行，不得自动替换 DCC/eDHR 生产签名。
- FR-F4-07：历史不可验证记录只能标记为 `HISTORICAL_UNBOUND`、`LEGACY_VERIFIED_BY_SOURCE` 或例外批准状态，不得改为新策略 `VALID`。

## Non-Functional Requirements

- NFR-01：所有写操作必须有审计事件；审计写入失败时业务动作失败。
- NFR-02：所有跨模块治理写接口必须校验租户、权限、状态机、版本号或幂等键。
- NFR-03：大批次汇聚和导出必须分页、限流、可观察；不得拖慢 DCC/eDHR 签名主路径。
- NFR-04：错误响应必须包含缺失前置条件和影响，不得吞异常或返回默认成功。
- NFR-05：前端必须遵守 `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`，治理页面采用表格、筛选、详情抽屉、状态标签、证据下载和签字弹窗，不得新增测试专用控件。
- NFR-06：所有中文文档、脚本和测试证据必须按 UTF-8 处理。

## E2E Acceptance Requirements

- E2E-F1：从 `http://localhost:8081` 使用真实测试租户系统/运维账号进入留存恢复页面，执行预检；当测试 bucket 缺 Object Lock 或权限时，页面显示 blocker 和影响，后端无普通 bucket 成功 receipt。
- E2E-F1B：在 Object Lock 测试环境可用时，真实选择样例 DCC 签名和 eDHR 归档运行恢复演练；Playwright 下载/查看报告，最终 API 仅核验 object version id、SHA-256、evidenceHash、archive sha256、审计事件和 owner review 状态。
- E2E-F2：质量账号从前端创建周期审阅批次，选择 DCC/eDHR/Showroom/IntAuth 范围并汇聚真实测试数据；页面展示冻结快照、异常、整改、例外、签字阻断和关闭状态。
- E2E-F2B：存在开放整改时，Playwright 点击审阅签字必须被拒绝；关闭证据上传、质量复核、签字关闭后才能导出最终审阅包。
- E2E-F3：release reviewer 从前端质量包页面打开 CSV 包；缺质量 owner、模板、培训、变更单或 QA 批准时，release gate 显示 `BLOCKED`，不能通过 API 或前端按钮改成成功。
- E2E-F3B：当质量材料齐备时，Playwright 查看追溯矩阵和发布批准页，最终 API 核验 qualityApprovalRef、changeControlId、training evidence、IQ/OQ/PQ evidenceRef 和 release gate 状态。
- E2E-F4：测试租户在 DCC/eDHR/Showroom 真实签名路径发起已注册动作，统一策略页面可看到 action、meaning、adapter、policyVersion 和 evidence projection；原业务签名结果仍可在来源模块验证。
- E2E-F4B：提交未注册 action、禁用 adapter 或缺策略源时，真实前端路径必须 fail fast，业务状态不推进，失败审计可查；不得自动改用默认策略或另一策略源。

缺少真实测试租户、账号、Object Lock bucket、恢复权限、质量 owner、审阅签字策略或 IntAuth 可访问环境时，对应 E2E 必须记录为 `BLOCKED`，不得用 mock 成功替代。

## Acceptance Criteria

### Retention / Recovery

- AC-RR-001：留存预检能明确检查 Object Lock、Versioning、Default Retention、retention mode、权限、owner 和样例对象；任一缺失返回 blocker。
- AC-RR-002：DCC 签名证据 receipt 包含 object key、version id、retention metadata、SHA-256、`evidenceHash` 和审计事件。
- AC-RR-003：eDHR 归档 receipt 包含 archiveId、fileId、archive SHA-256、signatureHash、version id 和 retention metadata。
- AC-RR-004：恢复演练使用独立验证环境和同一 backupId，能重新下载样例并比对 DCC/eDHR hash；不匹配时演练失败。
- AC-RR-005：WORM 证据、恢复报告或 hash inventory 写入失败时，不得标记演练成功。

### Periodic Review

- AC-PR-001：质量人员可创建含 owner、周期、范围、规则版本和 due date 的审阅批次。
- AC-PR-002：汇聚生成冻结快照和 `snapshotHash`，导出和审阅均基于该快照。
- AC-PR-003：DCC/eDHR/Showroom/IntAuth 来源记录能进入审阅明细，且来源表、来源 ID、来源 hash 可追踪。
- AC-PR-004：hash 异常、授权异常、锁定异常、历史未绑定和策略例外必须要求判定、整改或例外批准。
- AC-PR-005：存在开放、逾期或待复核整改时，审阅签字和关闭批次均被拒绝。
- AC-PR-006：最终导出包含批次摘要、明细、整改、例外、签字、hash 和审计事件。

### CSV Package

- AC-CSV-001：质量包状态覆盖 URS、FRS、风险、IQ/OQ/PQ、追溯矩阵、SOP、培训、变更单、发布批准和证据索引。
- AC-CSV-002：缺质量 owner、正式模板、培训、变更单、QA 批准或恢复证据时，release gate 返回 `BLOCKED`。
- AC-CSV-003：工程测试通过不会自动改变 QA approval 状态。
- AC-CSV-004：追溯矩阵可从需求追到设计、测试、证据、owner、blocker 和 qualityApprovalRef。

### Cross-Module Policy

- AC-CMP-001：统一动作字典覆盖 DCC、eDHR、Showroom、IntAuth 的已定义 action 和 meaning。
- AC-CMP-002：策略源缺失、adapter 未注册、动作未定义、授权不可校验、密码验签源不可达时 fail fast，业务状态不推进。
- AC-CMP-003：DCC adapter 不覆盖原 `evidenceHash`，不改变 HMAC payload 字段顺序、授权审计和失败锁定行为。
- AC-CMP-004：eDHR adapter 不绕过字段审计链、签名 challenge hash、cell values hash 和归档 hash 校验。
- AC-CMP-005：Showroom 发布签名绑定 `release_id`、`manifest_hash` 和 source snapshot；签名失败时发布指针不移动。
- AC-CMP-006：IntAuth 权威源未确认前，不得自动替换 DCC/eDHR 生产签名链路。
- AC-CMP-007：历史不可验证记录不得被改写为新策略 `VALID`。

### E2E

- AC-E2E-001：每个功能点至少有一个真实 Playwright 用户路径验收，入口为 `http://localhost:8081` 或明确的 IntAuth 真实前端入口。
- AC-E2E-002：API 只用于最终核验，不得替代前端创建、签字、整改、恢复演练或发布 gate 操作。
- AC-E2E-003：E2E 使用真实测试租户和账号，不使用 mocked IntAuth、mock 数据、接口直写状态、备份数据替代或测试专用 UI。
- AC-E2E-004：缺真实前置条件时 E2E 记录 `BLOCKED`，并写明影响和解除条件。

### No-Fallback

- AC-NF-001：缺前置条件、配置、权限、策略、owner、bucket、样例数据或审计写入失败时，系统失败并暴露错误。
- AC-NF-002：不得静默切换 bucket、策略源、密码验签源、数据源、算法、导出格式或恢复对象。
- AC-NF-003：不得吞异常、返回默认成功、生成空批次成功、跳过坏数据成功或 mock 成功。

### Reviewer Gate

- AC-RG-001：主 reviewer 必须确认后续 worker 均按 BDD + 严格 TDD 记录 RED/GREEN/REGRESSION 证据。
- AC-RG-002：主 reviewer 必须检查只提交当前任务直接产物，不夹带他人改动、生产数据改动或临时输出。
- AC-RG-003：主 reviewer 必须确认四个功能点的真实 E2E、fail-fast 负向路径、权限、审计和 no-fallback 约束均通过或明确 `BLOCKED`。
- AC-RG-004：存在任一未关闭 blocker 时，对应功能不得标记为上线可用，任务状态只能是部分完成或阻塞。

## Dependencies and Constraints

- 必须先确认 Object Lock/Retention 测试环境和恢复演练权限，才能验收 AC-RR-002 至 AC-RR-005。
- 必须先确认质量 owner、正式模板、培训、变更单和 QA 批准人，才能验收 AC-CSV-002 和 E2E-F3B。
- 必须先确认统一策略权威源和审阅签字策略，才能验收 AC-CMP-006、AC-PR-005 和完整审阅关闭。
- 必须提供真实测试租户、账号、签名密码/challenge、DCC 样例、eDHR 样例、Showroom 样例和 IntAuth 可访问环境，才能完成 AC-E2E-001 至 AC-E2E-003。

## BDD Scenarios

- BDD: Object Lock 前置检查失败即阻断留存启用 -> Given 测试 bucket 未启用 Object Lock 或权限不足 / When 运维在留存恢复页面执行预检 / Then 系统显示 blocker，不写普通 bucket 成功 receipt。
- BDD: 恢复演练证明签名证据可恢复 -> Given 存在同一 backupId、样例 DCC 签名和 eDHR 归档 / When 运维在验证环境执行恢复演练 / Then 报告证明对象可读取且 SHA-256 与 evidenceHash 匹配。
- BDD: 质量人员创建周期审阅批次 -> Given owner、周期、规则和数据源齐备 / When 质量账号创建并汇聚批次 / Then 系统生成冻结快照和 `snapshotHash`。
- BDD: 审阅签字前存在开放整改 -> Given 批次存在 `OPEN` 或 `OVERDUE` 整改 / When 质量人员提交审阅签字 / Then 系统拒绝签字并列出阻塞项。
- BDD: CSV 包缺质量批准时发布失败 -> Given 工程测试通过但 owner、培训、模板、变更单或 QA 批准缺失 / When reviewer 执行 release gate / Then 结论为 `BLOCKED`。
- BDD: 策略动作未注册必须阻断 -> Given 模块提交未知 actionCode / When 用户在真实签名路径提交 / Then 请求 fail fast，业务状态不推进并写失败审计。
- BDD: 历史不可验证签名保持风险标识 -> Given 历史签名缺源文件 hash / When 汇聚审阅或统一 projection / Then 系统保留风险标识，不改写为 `VALID`。

## Required Blockers

| Blocker | Must Be Shown In Product Behavior |
| --- | --- |
| Object Lock/Retention 测试环境 | 留存预检和恢复演练页面/API 均能显示缺 bucket、Object Lock、Versioning、Retention 或权限的 blocker。 |
| 恢复演练权限 | 无 rehearsal runtime、backupId、恢复权限、样例 DCC/eDHR 时，恢复演练不可开始或结果为 `BLOCKED`。 |
| 质量 owner/模板/培训/变更单 | CSV 包和 release gate 显示具体缺项，不能进入 GO。 |
| 统一策略权威源 | 策略激活页面/API 显示权威源未确认，禁止生产切源。 |
| 审阅签字策略 | 周期审阅可创建/汇聚/整改，但最终签字关闭保持阻塞，直到策略确认。 |
| 真实测试租户和账号 | E2E 计划和执行结果必须标记阻塞，不能以 mock 或接口造数替代。 |

## Implementation Planning Notes

后续 dev-plan 应按四个功能点拆分 worker，并设置 reviewer 集成 gate。推荐先写 fail-fast RED 测试和 blocker 展示，再实现最小 GREEN 路径；真实 E2E 前置未满足时，应以 `BLOCKED` 作为正确结果，而不是跳过验收。
