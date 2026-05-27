# 长期防篡改留存证据设计

## 目标与边界

本设计覆盖 DCC 电子签名证据、DCC 受控文件归档、eDHR 最终归档、恢复演练报告和运维证据的长期防篡改留存。目标是让后续代码任务可以证明：签名证据和归档对象在保留期内不可静默篡改、可按指定恢复点恢复、可重新计算 hash 并形成审计证据。

本轮和后续实施默认不直接修改正式 MinIO 存储桶、正式数据库或正式归档对象。任何生产启用只能走变更审批、测试环境演练、回滚预案和 Go/No-Go gate；缺少 Object Lock 能力、bucket 权限、恢复环境、owner 或样例归档时必须 fail fast，不得降级为普通备份、普通版本控制、人工截图或默认成功。

已检查的当前证据：

- DCC 签名证据：`DccControlledFileSignatureEvidenceServiceImpl` 使用 `SHA-256` 读取源文件和受控副本，并用 `HMAC_SHA256` 生成 `evidenceHash`；`DccSignatureEvidenceProperties` 在缺少 `dcc.signature.evidence.hmac-secret` 或 `key-version` 时启动失败。
- DCC 签名表：`dcc_controlled_file_signature` 已保存源文件 hash、受控副本 hash、证据 payload 版本、key 版本、证据 hash、算法和状态。
- eDHR 归档：`MesProBatchRecordExecutionArchiveServiceImpl` 已保存归档 `fileId`、`sha256`、源快照 hash、单元格 hash、字段审计 head hash、签名 hash、封存签名和归档事件；下载前重新读取文件并校验 SHA-256，不匹配则拒绝下载。
- backup-ops：`backup_ops_linux.py` 已生成 `manifest.json`、`checksums.txt`、`rehearsal-report.json` 和 `现场快照.md`，恢复演练校验后端健康、前端 HTTP、登录和样例文件下载；`RuntimeBackupDrillServiceImpl` 已把缺失 manifest、checksum、rehearsal report 或现场快照判定为不可恢复。
- 缺口：当前仓库未发现 MinIO Object Lock、WORM、bucket default retention、versioning 或 legal hold 的配置和检测实现。

## BDD 场景

BDD: Object Lock 前置检查失败即阻断留存启用 -> Given 长期留存目标 bucket 未启用 Object Lock 或无法读取 versioning/retention 状态, When 运维或代码任务尝试启用签名证据留存, Then 系统必须返回阻断原因并停止，不得降级写入普通 `yudao` bucket 或普通备份目录。

BDD: DCC 签名证据写入 WORM 留存 -> Given DCC 审批签名已产生源文件 hash、受控副本 hash 和 HMAC 证据 hash, When 后续留存服务把证据 manifest 写入专用 Object Lock bucket, Then 写入结果必须记录 object key、version id、retention mode、retain until、SHA-256、evidenceHash 和审计事件。

BDD: eDHR 归档下载前校验 hash -> Given eDHR 归档记录已封存且保存 SHA-256、源数据 hash 和封存签名, When 用户下载归档或恢复演练抽样读取归档, Then 服务必须重新读取对象字节并校验 SHA-256；校验失败时拒绝下载、记录失败事件并暴露错误。

BDD: 恢复演练证明归档可恢复 -> Given 备份点包含数据库 dump、对象快照、checksum、样例 DCC 签名证据和样例 eDHR 归档, When rehearsal 在独立恢复环境执行, Then 报告必须证明样例对象可读取、hash 匹配、签名 evidenceHash 可重算、归档下载接口返回同一 SHA-256。

BDD: 正式数据不被文档任务触碰 -> Given 本任务只产出设计文档, When reviewer 审查本轮改动, Then 不应出现任何生产 bucket 修改、正式数据恢复、live 审核矩阵改写或运行时配置变更。

## 存储与保留架构

后续代码应新增专用长期留存 bucket，而不是直接改造当前生产 `yudao` bucket。建议名称通过配置提供，例如 `yudao-signature-retention`。创建该 bucket 时必须显式启用 Object Lock 和 versioning；如果目标 MinIO 不支持或当前 bucket 创建时未带 Object Lock，任务必须阻断并要求新建专用 bucket，不能把 versioning-only 或 NAS 备份当成 WORM。

建议对象前缀：

- `dcc/signature-evidence/{tenantId}/{controlledFileId}/{signatureId}/manifest.json`
- `dcc/controlled-archive/{tenantId}/{revisionId}/{artifactType}/{archiveVersion}/artifact`
- `mes/edhr/archive/{tenantId}/{executionId}/{archiveId}/{artifactType}/artifact`
- `ops/rehearsal-evidence/{backupId}/{reportId}/report.json`
- `ops/rehearsal-evidence/{backupId}/{reportId}/hash-inventory.json`

保留策略：

- DCC 签名证据、DCC 受控发布归档、eDHR 封存归档：默认保留期由质量体系 owner 配置，建议不低于设备/批记录业务要求的最长留存期；具体年限必须由质量 owner 确认后写入配置。
- 恢复演练报告和 hash inventory：保留期不得短于对应备份点保留期和审计追溯期，且不得短于最近一次生产发布留证周期。
- `COMPLIANCE` mode 具有不可缩短/不可删除风险；第一阶段建议在测试环境验证 `GOVERNANCE` mode 加明确 bypass 禁用策略，生产是否使用 `COMPLIANCE` 必须单独变更批准。
- 不允许对象覆盖。相同业务对象再归档必须创建新 object version 或新 key，并保留旧版本。

## 配置项

后续代码任务可以新增以下配置，缺失均 fail fast：

| 配置项 | 用途 | 缺失行为 |
| --- | --- | --- |
| `signature.retention.enabled` | 是否启用长期 WORM 留存 | `true` 时缺任一必要项启动失败；`false` 只表示未启用，不得宣称已满足长期留存 |
| `signature.retention.bucket` | 专用 Object Lock bucket | 阻断留存写入 |
| `signature.retention.endpoint` | MinIO/S3 endpoint | 阻断预检和写入 |
| `signature.retention.access-key-ref` / `secret-key-ref` | 凭据引用，不落明文 | 阻断预检和写入 |
| `signature.retention.default-mode` | `GOVERNANCE` 或 `COMPLIANCE` | 阻断预检 |
| `signature.retention.default-days` | 默认保留天数 | 阻断预检 |
| `signature.retention.require-object-lock` | 必须为 `true` | 非 true 阻断 |
| `signature.retention.require-versioning` | 必须为 `true` | 非 true 阻断 |
| `signature.retention.owner-role` | 质量/IT owner 角色 | 阻断启用和报告放行 |
| `signature.retention.sample.dcc-signature-id` | 演练样例 DCC 签名 | 阻断恢复演练 |
| `signature.retention.sample.edhr-archive-id` | 演练样例 eDHR 归档 | 阻断恢复演练 |

## 服务接口

后续后端应以独立服务承接长期留存，不把 WORM 逻辑散落在 DCC、MES 和 backup-ops 中。

`RetentionPreflightService`

- `RetentionPreflightResult preflight()`
- 检查 endpoint、凭据、bucket 存在性、Object Lock、versioning、default retention、owner 配置和样例数据。
- 任一失败返回明确错误码并阻断启用。

`SignatureRetentionService`

- `RetentionObjectReceipt retainDccSignature(Long signatureId)`
- `RetentionObjectReceipt retainEdhrArchive(Long archiveId)`
- `RetentionVerifyResult verifyObject(RetentionObjectRef ref)`
- 写入前读取业务记录并重算 SHA-256/HMAC；写入后读取 object stat，保存 version id 和 retention 元数据。

`RetentionRecoveryDrillService`

- `RecoveryDrillReport runDrill(String backupId, Long dccSignatureId, Long edhrArchiveId)`
- 只能指向恢复演练环境或测试环境。若环境标记为 production 或 bucket 为正式 bucket，必须阻断。
- 校验数据库记录、对象内容、version id、SHA-256、evidenceHash、归档下载接口和 rehearsal report。

`RetentionAuditEventService`

- 记录预检、写入、校验、下载失败、恢复演练、策略变更、停用和 owner 签核事件。
- 事件写入失败时业务动作失败，不允许只写对象不写审计。

## 数据字段

建议新增 `signature_retention_object`：

| 字段 | 说明 |
| --- | --- |
| `id` | 主键 |
| `tenant_id` | 租户 |
| `source_module` | `DCC` / `EDHR` / `OPS` |
| `source_type` | `SIGNATURE_EVIDENCE` / `ARCHIVE_ARTIFACT` / `RECOVERY_REPORT` |
| `source_id` | 签名、归档或报告 ID |
| `bucket` | Object Lock bucket |
| `object_key` | 对象 key |
| `object_version_id` | MinIO/S3 version id，必填 |
| `object_etag` | 对象 ETag，仅作对象存储元数据，不替代 SHA-256 |
| `sha256` | 对象字节 SHA-256 |
| `business_hash` | DCC `evidenceHash` 或 eDHR `signatureHash` |
| `retention_mode` | `GOVERNANCE` / `COMPLIANCE` |
| `retain_until` | 保留到期时间 |
| `legal_hold_status` | `ON` / `OFF` |
| `write_receipt_json` | object stat、policy、versioning、retention 快照 |
| `verify_status` | `PENDING` / `PASSED` / `FAILED` |
| `last_verified_at` | 最近校验时间 |
| `failure_reason` | 失败原因 |
| `created_by` / `created_at` | 写入人和时间 |

建议新增 `signature_retention_audit_event`：

- `event_type`: `PREFLIGHT_PASSED`、`PREFLIGHT_FAILED`、`OBJECT_RETAINED`、`OBJECT_VERIFY_PASSED`、`OBJECT_VERIFY_FAILED`、`DOWNLOAD_BLOCKED_HASH_MISMATCH`、`RECOVERY_DRILL_STARTED`、`RECOVERY_DRILL_PASSED`、`RECOVERY_DRILL_FAILED`、`RETENTION_POLICY_CHANGED`、`RETENTION_DISABLED`
- `severity`: `INFO` / `WARN` / `ERROR` / `BLOCKING`
- `actor_id`、`actor_name`、`client_ip`、`user_agent`
- `source_module`、`source_type`、`source_id`
- `object_ref_json`
- `before_json`、`after_json`
- `message`
- `created_at`

建议新增 `signature_retention_recovery_report`：

- `report_id`
- `backup_id`
- `environment`
- `runner`
- `started_at` / `completed_at`
- `status`
- `dcc_signature_id`
- `dcc_evidence_hash`
- `dcc_source_file_sha256`
- `dcc_object_key`
- `dcc_object_version_id`
- `edhr_archive_id`
- `edhr_archive_sha256`
- `edhr_download_sha256`
- `edhr_object_key`
- `edhr_object_version_id`
- `backup_manifest_path`
- `checksums_path`
- `rehearsal_report_path`
- `sample_download_result`
- `hash_inventory_path`
- `failure_code`
- `failure_reason`
- `owner_review_status`

## 下载与恢复失败行为

- 缺少业务记录、`fileId`、object key、version id、SHA-256、retention metadata 或 owner 配置时，下载/恢复/演练必须失败。
- SHA-256 不匹配时拒绝下载，写 `DOWNLOAD_BLOCKED_HASH_MISMATCH`，不得返回对象字节。
- Object Lock bucket 不可访问、retention 不匹配、versioning 关闭、样例对象不存在时恢复演练为 `FAILED` 或 `BLOCKED`，不得标记 `PASSED`。
- 不允许在 WORM 写入失败时只保留数据库记录并显示成功；数据库记录和对象 receipt 必须同一业务事务语义完成，失败则状态为 `FAILED` 并暴露原因。
- 不允许在 eDHR PDF 恢复失败时自动改用 Excel/JSON 作为成功结果；替代格式只能作为额外证据，不能替代目标归档。

## 恢复演练流程

1. 预检：读取配置，确认当前环境不是正式生产恢复目标，确认 owner、样例 DCC 签名、样例 eDHR 归档、备份点、Object Lock bucket 和 rehearsal runtime 均存在。
2. 备份点校验：读取 `manifest.json`、`checksums.txt`、`rehearsal-report.json` 和 `现场快照.md`，并重新计算 checksum；缺失或空文件阻断。
3. 数据恢复：在独立 rehearsal runtime 恢复数据库和对象快照，不覆盖测试服正常 runtime，不触碰正式数据。
4. 样例校验：通过真实登录和受控下载接口读取样例 DCC/eDHR 对象，重新计算 SHA-256，重算 DCC evidenceHash，校验 eDHR archive `sha256`。
5. Object Lock 校验：读取对象 stat，确认 version id、retention mode、retain until 和 legal hold 与数据库 receipt 一致。
6. 报告写入：生成 `signature_retention_recovery_report`、`hash-inventory.json` 和审计事件；写报告失败则演练失败。
7. owner 复核：质量/IT owner 在后续审阅任务中签核报告，未签核不能作为上线放行证据。

## 运维证据

每次生产启用或演练必须保留：

- Object Lock bucket 创建命令、versioning 状态、retention policy 快照和权限快照。
- 预检报告：配置项、owner、bucket、样例对象、MinIO 版本、测试结果。
- 写入 receipt：object key、version id、retention mode、retain until、sha256、业务 hash。
- 恢复演练报告：备份点、恢复环境、样例签名、样例归档、下载接口、hash inventory 和失败详情。
- 操作审计：操作者、审批单、执行时间、命令入口、日志路径。

证据本身也应写入 WORM bucket；若证据报告写入 WORM 失败，则演练不得通过。

## 副作用、迁移与停用

不可逆风险：

- `COMPLIANCE` mode 下对象到期前不可删除且不可缩短保留期，误写会占用长期存储并可能无法回滚。
- Object Lock 必须在 bucket 创建时启用；对已有生产 bucket 的直接改造不可作为默认方案。
- 开启 versioning 后对象删除会产生 delete marker，运维脚本必须识别 version id，不能只按 key 判断。

迁移策略：

- 第一阶段只在测试环境新建专用 bucket 并运行预检，不复制正式对象。
- 第二阶段对测试租户样例 DCC/eDHR 归档写入 WORM receipt，跑恢复演练。
- 第三阶段经变更批准后生产新建专用 bucket；生产历史对象迁移必须逐批读取、hash 校验、写入 receipt、抽样恢复，不能批量覆盖。
- 当前 `yudao` bucket 继续服务现有文件访问；WORM bucket 只存长期证据对象或证据 manifest。

停用/回滚策略：

- 停用只能关闭新的留存写入入口，不删除历史 WORM 对象。
- 如预检失败，保持原业务签名和归档流程可见为“长期 WORM 未启用”，不得宣称合规留存已满足。
- 如生产启用后发现策略错误，新增写入暂停，保留受控下载和历史校验能力，质量 owner 决定是否创建新 bucket 迁移。

## 后续代码任务拆分

Subagent A：存储预检与配置

- 写范围：后端配置类、MinIO/S3 Object Lock client、预检服务、单元测试。
- 独立测试入口：`mvn --% -pl yudao-module-infra -Dtest=*RetentionPreflight* test`
- RED：缺 Object Lock/versioning/default retention 时预检失败。
- GREEN：测试 MinIO mock 或专用集成环境返回完整 bucket receipt 时预检通过。

Subagent B：DCC 签名证据留存

- 写范围：`yudao-module-dcc` 签名完成后的留存调用、`signature_retention_object` 映射、DCC 签名证据校验测试。
- 独立测试入口：`mvn --% -pl yudao-module-dcc -Dtest=*SignatureRetention* test`
- RED：WORM 写入失败时签名不得返回长期留存成功。
- GREEN：签名证据 receipt 包含 SHA-256、evidenceHash、version id 和 retention metadata。

Subagent C：eDHR 归档留存与下载校验

- 写范围：`yudao-module-mes` 归档封存后的留存 receipt、下载校验事件、归档恢复样例 API。
- 独立测试入口：`mvn --% -pl yudao-module-mes -Dtest=*ExecutionArchive*Retention* test`
- RED：归档对象 hash 不匹配时下载失败并记录事件。
- GREEN：封存归档写入 WORM receipt，下载前 SHA-256 校验通过。

Subagent D：恢复演练与运维报告

- 写范围：`backup-ops` rehearsal 扩展、`RuntimeBackupDrillService` 报告字段、hash inventory、报告校验测试。
- 独立测试入口：`python -m pytest script/tests/test_backup_ops_tooling.py` 和 `mvn --% -pl yudao-module-infra -Dtest=*RuntimeBackupDrill* test`
- RED：缺样例归档、缺 rehearsal report、缺 Object Lock receipt 时演练不可恢复。
- GREEN：独立 rehearsal runtime 生成可解析的恢复报告和 WORM 证据 receipt。

## RED / GREEN / REGRESSION 验证路径

RED: `rg -n "Object Lock|WORM|Versioning|retention|signature_retention|RecoveryDrillReport|BDD:|RED:|GREEN:|REGRESSION:" doc/tasks/20260528-signature-governance-docs/docs/system/retention-recovery-design.md` -> 初始缺文档时应失败或缺关键项。

GREEN: `python C:\Users\BJB110\.codex\skills\system-design-docs\scripts\validate_system_design.py --root doc/tasks/20260528-signature-governance-docs` -> 文档结构通过。

GREEN: `rg -n "No fallback|fail fast|Object Lock|WORM|Versioning|Retention|BDD:|RED:|GREEN:|REGRESSION:|Subagent|signature_retention|RecoveryDrillReport" doc/tasks/20260528-signature-governance-docs` -> 关键约束可检索。

REGRESSION: 后续代码实施后运行 DCC、MES、Infra 和 backup-ops 的独立测试入口，再由 reviewer 用真实测试环境 Playwright/API 下载样例归档并比对 SHA-256；API 只用于最终核验，不替代真实用户路径。

## Design Blockers

- 质量 owner 尚未确认各类记录的法定/业务保留年限，不能写死生产默认天数。
- 当前证据未显示正式或测试 MinIO 已启用 Object Lock/Versioning/Default Retention。
- 当前恢复演练样例配置只有 `sampleFilePath`，缺少固定 DCC 签名证据 ID 和 eDHR 归档 ID。
- 生产 WORM bucket 创建、权限模型、legal hold 使用条件和 `COMPLIANCE` mode 是否允许仍需变更审批。

## Test Blockers

- 本文档任务不执行真实 MinIO bucket 创建、不改正式存储桶、不恢复正式数据。
- Object Lock 集成测试需要专用测试 MinIO 或隔离 bucket；若不可用，相关代码任务必须阻断。
- 恢复演练必须使用独立 rehearsal runtime 和真实测试租户样例，不得用 mock 数据、手写报告或旧备份替代。
