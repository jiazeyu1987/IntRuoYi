# 跨模块统一电子签名策略

## 目的与范围

本文定义 DCC、eDHR、Showroom、IntAuth 的统一电子签名治理策略，目标是让签名动作、授权、密码验签、失败审计/锁定、证据 hash、策略版本、模块适配、迁移和例外审批有同一套可实施接口。本文不要求立即替换 DCC/eDHR 已通过链路；任何代码实施必须先以 adapter 包装现有链路，通过测试证明行为不变后再迁移权威源。

强制原则：

- No fallback by default：策略源缺失、模块未注册、动作未定义、授权无法校验、密码验签服务不可达、证据 hash 配置缺失时必须 fail fast。
- 不允许静默降级为本地默认策略、默认授权、默认成功签名、空 hash、历史兼容成功或 mock 成功。
- 统一策略必须显式记录 `policyVersion`、`actionCode`、`meaningCode`、`moduleCode`、`adapterVersion`、`evidenceSchemaVersion`。
- DCC/eDHR 当前已通过路径在迁移阶段只允许增量包裹和补齐证据，不允许重写现有签名记录含义。

## 已检查证据

- DCC 当前实现：
  - `yudao-module-dcc/src/main/java/.../DccSignatureVerificationServiceImpl.java` 使用 `AdminUserService.isPasswordMatch` 完成密码验签，使用 `DccElectronicSignatureAuthorizationService` 校验授权，并写入 `dcc_controlled_file_signature`。
  - `DccControlledFileSignatureEvidenceServiceImpl.java` 生成 `payloadVersion=v1`、`hashAlgorithm=HMAC_SHA256`、`sourceFileHash=SHA-256`、`evidenceHash`，配置缺失时抛错。
  - `DccElectronicSignatureFailureAuditServiceImpl.java` 基于 `dcc_electronic_signature_policy` 执行 15 分钟/5 次/30 分钟锁定策略，缺策略时 fail fast。
  - `sql/mysql/20260526_dcc_electronic_signature_hardening.sql` 已有授权状态、失败审计、证据 hash、策略表、历史 `HISTORICAL_UNBOUND` 标识。
- eDHR 当前实现：
  - `MesProBatchRecordExecutionSignatureService.java` 复用 DCC 授权服务校验签名授权，使用系统用户密码验签，记录 `SUBMIT/APPROVE/REJECT/ARCHIVE_SEAL/FIELD_CHANGE`。
  - `sql/mysql/20260523_mes_batch_record_execution_edhr_v1.sql` 定义 `mes_pro_batch_record_execution_signature`。
  - `sql/mysql/20260526_edhr_field_audit_schema.sql` 定义字段审计链、`signature_challenge_hash`、`signature_projection_hash`、`audit_hash`，缺签名表时 fail fast。
  - `sql/mysql/20260526_edhr_approval_archive_schema_contract.sql` 扩展审批快照、签名查询权限和归档 hash。
- Showroom 当前实现：
  - `sql/showroom/20260519_showroom_v1_schema.sql` 定义 `showroom_change_request_signature`、`showroom_version_audit`。
  - `sql/showroom/20260523_showroom_release_delivery_v1_schema.sql` 定义发布 `manifest_hash`、内容 `content_hash`、发布指针。
  - `sql/showroom/20260526_showroom_release_scope_migration.sql` 对历史 scoped release 不推断范围，旧数据保持显式 NULL。
- IntAuth/IntBatchRecord 当前实现：
  - `IntAuth/backend/database/schema/electronic_signatures.py` 定义 `electronic_signature_challenges`、`electronic_signatures`、`target_record_hash`、`record_hash`、`signature_hash`。
  - `IntBatchRecord/backend/services/intauth_signature_client.py` 已有远程 IntAuth 签名客户端，缺 base URL/token、服务不可达、响应非法时抛错。
  - `IntAuth/scripts/migrate_intbatchrecord_control_plane_to_intauth.py` 可把历史 IntBatchRecord 签名迁入 IntAuth 并计算 deterministic hash。

## 统一策略源

### 目标权威源

目标态由 IntAuth 提供跨系统策略 API，Ruoyi 内 DCC/eDHR/Showroom 通过统一签名治理模块调用。IntAuth 只负责身份、挑战、全局动作字典、签名证据索引、审计汇聚；业务模块仍负责业务对象锁、流程状态和业务快照。

### 当前迁移约束

DCC 当前已经有可运行的 `dcc_electronic_signature_policy`、授权、失败锁定和 HMAC 证据链；eDHR 当前依赖 DCC 授权服务。为避免破坏已通过链路，迁移前两阶段不得把 DCC/eDHR 直接切到 IntAuth 写签名。先建立统一接口和 adapter，并让 DCC adapter 继续调用现有 DCC 服务。

### 权威源选择 blocker

必须在代码实施前由 reviewer/业务负责人确认：

- IntAuth 是否正式成为 DCC/eDHR/Showroom 的唯一策略权威源。
- DCC 现有 `dcc_electronic_signature_policy` 是否保留为 DCC 本地执行表，还是迁移为 IntAuth 的策略投影。
- Ruoyi `AdminUserService` 密码 hash 是否仍为密码验签权威，还是改为 IntAuth challenge/password API。
- DCC 已有 `evidence_hash` HMAC key 管理由 DCC 配置继续持有，还是迁入 IntAuth key registry。

未确认前的实施规则：新增统一接口和测试，但 DCC/eDHR 生产签名仍走现有 DCC/Ruoyi 链路；不允许双读、自动切源或按服务可用性切换。

## 统一动作字典

统一动作由 `moduleCode + actionCode + meaningCode + businessStateTransition` 唯一表达。动作未注册必须拒绝签名。

| 模块 | actionCode | meaningCode 示例 | 业务含义 | 当前映射 |
| --- | --- | --- | --- | --- |
| DCC | `APPROVE` | `DOC_CONTROL_REVIEW_APPROVE`、`MATRIX_APPROVAL_APPROVE` | 审核/批准通过 | `DccSignatureVerificationServiceImpl` |
| DCC | `REJECT` | `*_REJECT` | 驳回 | 当前 DCC action |
| DCC | `RETURN` | `*_RETURN` | 回退 | 当前 DCC action |
| DCC | `TRANSFER` | `*_TRANSFER` | 转交 | 当前 DCC action |
| DCC | `ADD_SIGN` | `*_ADD_SIGN` | 加签 | 当前 DCC action |
| DCC | `DISTRIBUTION_ACK` | `DISTRIBUTION_ACK` | 发放接收确认 | 当前 DCC distribution action |
| DCC | `DISTRIBUTION_SIGN` | `DISTRIBUTION_SIGN` | 发放接收人加签 | 当前 DCC distribution action |
| eDHR | `SUBMIT` | `EDHR_EXECUTION_SUBMIT` | 电子批记录提交 | `MesProBatchRecordExecutionSignatureService` |
| eDHR | `APPROVE` | `EDHR_EXECUTION_APPROVE` | 审批通过 | 当前 eDHR approval signature |
| eDHR | `REJECT` | `EDHR_EXECUTION_REJECT` | 审批驳回 | 当前 eDHR approval signature |
| eDHR | `ARCHIVE_SEAL` | `EDHR_ARCHIVE_SEAL` | 归档封存 | 当前 archive seal |
| eDHR | `FIELD_CHANGE` | `EDHR_FIELD_CHANGE` | 字段修改签认 | 当前 field audit signature |
| Showroom | `CHANGE_APPROVE` | `SHOWROOM_CHANGE_APPROVE` | 变更请求审批通过 | 需 adapter 对接 |
| Showroom | `CHANGE_REJECT` | `SHOWROOM_CHANGE_REJECT` | 变更请求驳回 | 需 adapter 对接 |
| Showroom | `PUBLISH` | `SHOWROOM_RELEASE_PUBLISH` | 发布签名 | 需 adapter 对接发布 hash |
| IntAuth | `POLICY_APPROVE` | `SIGNATURE_POLICY_APPROVE` | 策略变更审批 | 需新增 |
| IntAuth | `EXCEPTION_APPROVE` | `SIGNATURE_EXCEPTION_APPROVE` | 例外审批 | 需新增 |

禁止项：

- 不允许 adapter 自行把未知 action 映射为 `APPROVE`、`OTHER` 或空字符串。
- 不允许因为历史数据缺 meaning 就默认补 `legacy` 后视为有效签名。
- 历史 `HISTORICAL_UNBOUND` 只能用于查询/审计标识，不能作为新签名成功条件。

## 统一 API/DTO/枚举

### 后端服务接口

建议在 Ruoyi 后端新增 `yudao-module-signature` 或在确认归属前放入 `yudao-module-system` 的签名治理包。未获准新增模块前不得创建额外文件；后续 worker 需按 reviewer 确认范围实施。

```java
public interface UnifiedSignaturePolicyService {
    SignaturePolicySnapshot requirePolicy(SignaturePolicyQuery query);
    SignatureActionDefinition requireAction(SignatureActionQuery query);
    SignatureAuthorizationDecision requireAuthorization(SignatureAuthorizationQuery query);
    SignaturePasswordVerificationResult verifyPassword(SignaturePasswordVerificationCommand command);
    SignatureEvidenceResult createEvidence(SignatureEvidenceCommand command);
    SignatureVerificationResult verifyEvidence(SignatureEvidenceVerifyCommand command);
}
```

### DTO

`SignaturePolicyQuery`

- `tenantId`
- `moduleCode`
- `businessObjectType`
- `actionCode`
- `policyVersion`
- `requestedAt`

`SignaturePolicySnapshot`

- `policyId`
- `policyVersion`
- `sourceSystem`
- `moduleCode`
- `failureWindowMinutes`
- `failureThreshold`
- `lockMinutes`
- `passwordVerificationMode`
- `hashAlgorithm`
- `evidenceSchemaVersion`
- `keyVersion`
- `status`
- `effectiveFrom`
- `effectiveTo`

`SignatureActionDefinition`

- `moduleCode`
- `actionCode`
- `meaningCode`
- `meaningLabel`
- `requiredPermission`
- `requiredBusinessState`
- `nextBusinessState`
- `requiresPassword`
- `requiresReason`
- `requiresObjectHash`
- `adapterVersion`
- `status`

`SignatureAuthorizationQuery`

- `tenantId`
- `moduleCode`
- `actorId`
- `actionCode`
- `businessObjectType`
- `businessObjectId`
- `requiredPermission`
- `policyVersion`

`SignaturePasswordVerificationCommand`

- `tenantId`
- `actorId`
- `passwordPlaintext`
- `moduleCode`
- `actionCode`
- `businessObjectType`
- `businessObjectId`
- `requestId`
- `remoteIp`
- `userAgent`

`SignatureEvidenceCommand`

- `tenantId`
- `moduleCode`
- `businessObjectType`
- `businessObjectId`
- `businessObjectVersion`
- `businessObjectHash`
- `actionCode`
- `meaningCode`
- `actorId`
- `actorSnapshot`
- `reasonText`
- `signedAt`
- `policyVersion`
- `evidenceSchemaVersion`
- `adapterEvidencePayload`

### 枚举

- `SignatureModuleCode`: `DCC`、`EDHR`、`SHOWROOM`、`INTAUTH`
- `SignatureActionCode`: 上述动作字典值
- `SignatureAuthorizationState`: `UNAUTHORIZED`、`ENABLED`、`DISABLED`、`LOCKED`
- `SignatureEvidenceStatus`: `VALID`、`INVALID`、`HISTORICAL_UNBOUND`、`REVOKED_BY_EXCEPTION`
- `SignatureFailureType`: `PASSWORD_INVALID`、`AUTHORIZATION_MISSING`、`ACTION_UNDEFINED`、`POLICY_MISSING`、`ADAPTER_UNREGISTERED`、`EVIDENCE_HASH_INVALID`
- `SignaturePolicyStatus`: `DRAFT`、`ACTIVE`、`DISABLED`、`RETIRED`

## 模块 adapter 合约

```java
public interface SignatureModuleAdapter {
    SignatureModuleCode moduleCode();
    String adapterVersion();
    SignatureObjectSnapshot requireObjectSnapshot(SignatureObjectRef ref);
    SignatureActionDefinition requireActionDefinition(String actionCode, String meaningCode);
    void requireBusinessState(SignatureObjectRef ref, SignatureActionDefinition action);
    void persistSignature(SignaturePersistCommand command);
    SignatureVerificationResult verifyExistingSignature(SignatureExistingRef ref);
}
```

Adapter fail fast 条件：

- adapter 未注册：`SIGNATURE_ADAPTER_UNREGISTERED`
- 对象不存在或租户不匹配：`SIGNATURE_OBJECT_NOT_FOUND`
- 当前业务状态不允许动作：`SIGNATURE_BUSINESS_STATE_INVALID`
- 业务对象 hash 无法计算：`SIGNATURE_OBJECT_HASH_MISSING`
- persist 返回 0 行：`SIGNATURE_PERSIST_FAILED`

### DCC adapter

第一阶段只包装现有 `DccSignatureVerificationServiceImpl`、`DccControlledFileSignatureEvidenceServiceImpl`、`DccElectronicSignatureFailureAuditServiceImpl`。必须保持：

- action 映射仍按现有 DCC switch 处理；新增统一字典测试先覆盖现有 action。
- HMAC payload 字段顺序不得改变。
- `DCC_SIGNATURE_EVIDENCE_HMAC_SECRET`、`DCC_SIGNATURE_EVIDENCE_KEY_VERSION` 缺失仍 fail fast。
- 新增统一接口时不得绕过 DCC 现有失败审计/锁定。

### eDHR adapter

第一阶段包装 `MesProBatchRecordExecutionSignatureService`：

- 保留当前 `DccElectronicSignatureAuthorizationService` 授权调用，直到权威源 blocker 关闭。
- `FIELD_CHANGE` 必须继续绑定 `signature_challenge_hash`、`field_audit_revision`、`field_audit_head_hash`、`cell_values_hash`。
- 字段审计链验证失败不得创建签名成功结果。

### Showroom adapter

Showroom 当前已有变更请求签名表、版本审计和发布 hash，但缺统一密码验签/失败锁定证据。实施时必须：

- 先为 `showroom_change_request_signature` 和发布 `manifest_hash` 定义对象快照。
- 发布签名必须绑定 `release_id`、`manifest_hash`、`source_snapshot_hash` 或可重算 source snapshot。
- 若历史 Showroom 签名缺密码验签证据，只标记历史不可验证，不得补造成功验签。

### IntAuth adapter

IntAuth 目标负责统一 challenge、签名记录和跨模块审计，但迁移前不得替换 DCC/eDHR 生产链路。IntAuth adapter 用于：

- 策略变更审批签名。
- 例外审批签名。
- 后续跨模块签名索引与验证。
- 从 DCC/eDHR/Showroom 接收只读 evidence projection。

## 授权校验与权限

授权校验必须同时满足：

1. 用户存在、未禁用、租户匹配。
2. 策略存在且为 `ACTIVE`。
3. 模块 adapter 已注册。
4. 动作定义存在且 `status=ACTIVE`。
5. 用户具备动作所需权限。
6. 签名授权状态为 `ENABLED` 且未处于锁定期。
7. 业务对象状态允许该动作。

建议权限：

- DCC：沿用 `dcc:controlled-file:signature:manage`，动作执行继续使用 DCC 现有任务/发放权限。
- eDHR：沿用 `mes:pro-batch-record-execution:signature-query`，执行动作新增/确认 `mes:pro-batch-record-execution:signature-create`。
- Showroom：新增 `showroom:signature:create`、`showroom:signature:query`、`showroom:release:signature-publish`。
- IntAuth：新增 `intauth:signature-policy:manage`、`intauth:signature-exception:approve`、`intauth:signature-audit:query`。

授权无法校验时不得回退为仅校验角色、仅校验菜单、仅校验流程待办。

## 密码验签

当前 Ruoyi DCC/eDHR 使用 `AdminUserService.isPasswordMatch`。统一策略的目标接口为 `verifyPassword`，但实现源必须显式配置：

- `RUOYI_SYSTEM_PASSWORD`：使用 Ruoyi `system_users.password`。
- `INTAUTH_CHALLENGE`：使用 IntAuth challenge/consume/create。

未确认源之前，DCC/eDHR 保持 `RUOYI_SYSTEM_PASSWORD`。Showroom 新增签名时必须显式选择同一源；不得在 IntAuth 不可达时改用 Ruoyi 密码，也不得在 Ruoyi 校验失败后改用 IntAuth。

密码失败必须写审计；审计写入失败时签名请求整体失败。锁定生效后后续验签直接返回锁定错误，不再尝试密码比对。

## 失败审计与锁定

统一失败审计事件：

- `SIGNATURE_PASSWORD_FAILED`
- `SIGNATURE_USER_LOCKED`
- `SIGNATURE_POLICY_MISSING`
- `SIGNATURE_ACTION_UNDEFINED`
- `SIGNATURE_ADAPTER_UNREGISTERED`
- `SIGNATURE_AUTHORIZATION_DENIED`
- `SIGNATURE_EVIDENCE_HASH_INVALID`
- `SIGNATURE_EXCEPTION_APPROVED`

最小字段：

- `eventId`
- `tenantId`
- `moduleCode`
- `businessObjectType`
- `businessObjectId`
- `actionCode`
- `meaningCode`
- `actorId`
- `policyVersion`
- `failureType`
- `failureMessage`
- `lockedUntil`
- `requestId`
- `remoteIp`
- `userAgent`
- `createdAt`
- `prevHash`
- `eventHash`

锁定策略第一阶段沿用 DCC `dcc_electronic_signature_policy` 的 `password_failure_window_minutes`、`password_failure_threshold`、`lock_minutes`。迁移到 IntAuth 后必须先复制策略版本并通过回归证明同一用户、同一失败序列产生同一锁定结果。

## 签名证据 hash

统一证据 hash 分两层：

1. 业务对象 hash：模块 adapter 对业务对象快照计算，算法默认 `SHA-256`。
2. 签名证据 hash：对规范化 payload 计算，DCC 当前为 `HMAC_SHA256`。

统一 canonical payload 必须包含：

- `evidenceSchemaVersion`
- `policyVersion`
- `moduleCode`
- `businessObjectType`
- `businessObjectId`
- `businessObjectVersion`
- `businessObjectHash`
- `actionCode`
- `meaningCode`
- `actorId`
- `actorSnapshot`
- `signedAt`
- `reasonText`
- `adapterVersion`
- `adapterEvidencePayload`

DCC 第一阶段保留现有 canonical payload 字段和顺序；统一 payload 只作为外层 projection，不得重算并覆盖 DCC `evidence_hash`。eDHR 字段审计保留 `signature_projection_hash`、`audit_hash` 和 `field_audit_head_hash`；统一 evidence 只引用这些 hash。

## 数据迁移字段

后续 schema 需最小新增字段，禁止重写历史签名：

- DCC `dcc_controlled_file_signature`：如需统一索引，只新增 nullable projection 字段 `unified_policy_version`、`unified_action_code`、`unified_evidence_ref`。
- eDHR `mes_pro_batch_record_execution_signature`：新增 nullable `unified_policy_version`、`unified_meaning_code`、`unified_evidence_ref`。
- Showroom `showroom_change_request_signature`：新增 `policy_version`、`meaning_code`、`object_hash`、`evidence_hash`、`evidence_status`、`failure_audit_ref`。
- IntAuth：新增或扩展 `signature_policies`、`signature_action_definitions`、`signature_module_adapters`、`signature_exception_approvals`、`signature_audit_events`。

历史迁移规则：

- 可迁移为 `HISTORICAL_UNBOUND` 或 `LEGACY_VERIFIED_BY_SOURCE`，但不得标记为新策略 `VALID`。
- 缺少原始文件/hash/key 时不补造 hash。
- 迁移脚本必须输出阻塞清单，不允许跳过坏数据后返回成功。

## BDD 场景

BDD: 统一策略缺失必须阻断签名 -> Given DCC 用户提交审批签名且策略源未返回 ACTIVE policy, When 统一签名服务处理该动作, Then 请求失败为 `SIGNATURE_POLICY_MISSING` 且不写入签名成功记录。

BDD: 模块未注册必须阻断签名 -> Given Showroom 发布动作未注册 adapter, When 用户执行发布签名, Then 请求失败为 `SIGNATURE_ADAPTER_UNREGISTERED` 且发布指针不移动。

BDD: 动作未定义必须阻断签名 -> Given eDHR 请求动作 `AUTO_APPROVE` 不在动作字典, When adapter 解析动作, Then 请求失败为 `SIGNATURE_ACTION_UNDEFINED` 且不创建 eDHR signature row。

BDD: DCC 现有签名链路迁移后保持可验 -> Given 已有 DCC 审批签名包含 `evidence_hash` 和 source hash, When 统一 projection 被创建, Then 原 DCC 验证结果仍为 VALID 且原 `evidence_hash` 不被覆盖。

BDD: eDHR 字段审计链迁移后保持可验 -> Given FIELD_CHANGE 已绑定 `signature_challenge_hash`、`field_audit_head_hash` 和 `cell_values_hash`, When 统一策略 projection 被创建, Then 字段审计链验证仍为 VALID。

BDD: 密码失败触发审计和锁定 -> Given 用户在策略窗口内连续输错密码达到阈值, When 再次请求签名, Then 失败审计包含 `PASSWORD_INVALID` 且授权状态变为 `LOCKED`。

BDD: Showroom 发布签名绑定 manifest -> Given Showroom release manifest hash 已计算, When 发布人完成签名, Then 签名证据 payload 包含 `release_id`、`manifest_hash` 和 action `SHOWROOM_RELEASE_PUBLISH`。

BDD: 例外审批不改变历史证据 -> Given 某历史签名缺源文件 hash, When 质量负责人批准例外, Then 系统新增 `SIGNATURE_EXCEPTION_APPROVED` 事件，不修改原签名 evidence hash。

## RED/GREEN/REGRESSION 验证路径

RED:

- `mvn -pl yudao-module-dcc -Dtest=DccUnifiedSignaturePolicyMissingTest test` -> FAIL，当前不存在统一策略缺失门禁。
- `mvn -pl yudao-module-mes -Dtest=MesUnifiedSignatureActionDictionaryTest test` -> FAIL，当前 eDHR action 未接入统一动作字典。
- `mvn -pl yudao-module-showroom -Dtest=ShowroomUnifiedSignatureAdapterTest test` -> FAIL，当前 Showroom 未实现统一签名 adapter。
- `python -m pytest D:\ProjectPackage\Int\IntAuth\backend\tests_intauth\test_unified_signature_policy_api.py` -> FAIL，当前 IntAuth 未暴露统一策略 API。

GREEN:

- DCC worker 增加统一 adapter 包装现有 DCC 服务后，`DccUnifiedSignaturePolicyMissingTest`、`DccControlledFileSignatureEvidenceServiceTest`、`DccElectronicSignatureFailureAuditServiceTest` PASS。
- eDHR worker 增加统一 action dictionary 投影后，`MesUnifiedSignatureActionDictionaryTest`、`MesProBatchRecordExecutionSignatureServiceTest`、`MesProBatchRecordExecutionFieldAuditServiceImplTest` PASS。
- Showroom worker 增加 adapter 和 schema 后，`ShowroomUnifiedSignatureAdapterTest`、`test_showroom_sql_scripts.py` PASS。
- IntAuth worker 增加 policy/action API 后，`test_unified_signature_policy_api.py` 和现有 `test_api_smoke.py` PASS。

REGRESSION:

- `mvn -pl yudao-module-dcc -Dtest=DccControlledFileSignatureEvidenceServiceTest,DccElectronicSignatureAuthorizationServiceImplTest,DccElectronicSignatureFailureAuditServiceTest,DccBaseSchemaTest test`
- `mvn -pl yudao-module-mes -Dtest=MesBatchRecordBaseSchemaTest,MesProBatchRecordExecutionSignatureServiceTest,MesProBatchRecordExecutionFieldAuditServiceImplTest test`
- `python -m pytest script/tests/test_showroom_sql_scripts.py script/tests/test_showroom_version_center_sql.py`
- `python -m pytest D:\ProjectPackage\Int\IntAuth\backend\tests_intauth`

## Subagent-driven 实施拆分

Worker S1：统一契约与字典

- 写范围：统一接口、DTO、枚举、动作字典测试；不得改 DCC/eDHR 业务服务。
- 独立测试入口：`UnifiedSignatureActionDictionaryTest`。

Worker S2：DCC adapter

- 写范围：DCC adapter、DCC projection 字段、DCC adapter 测试。
- 禁止范围：不得改变现有 DCC canonical payload 字段顺序、HMAC 算法、失败锁定行为。
- 独立测试入口：`DccUnifiedSignatureAdapterTest`、现有 DCC signature hardening 测试。

Worker S3：eDHR adapter

- 写范围：eDHR adapter、action dictionary 映射、projection 字段。
- 禁止范围：不得绕过字段审计链和归档 hash 验证。
- 独立测试入口：`MesUnifiedSignatureAdapterTest`、字段审计链测试。

Worker S4：Showroom adapter

- 写范围：Showroom 签名 schema、发布 manifest 绑定、adapter 和失败审计。
- 独立测试入口：`ShowroomUnifiedSignatureAdapterTest`、Showroom SQL contract tests。

Worker S5：IntAuth policy API

- 写范围：IntAuth 策略表、动作定义 API、challenge/password API、审计汇聚 API。
- 禁止范围：未关闭 blocker 前不得让 DCC/eDHR 生产链路改为 IntAuth 写签名。
- 独立测试入口：`test_unified_signature_policy_api.py`、`test_unified_signature_audit_api.py`。

Worker S6：迁移与回归

- 写范围：只读盘点脚本、projection backfill、阻塞报告、回滚脚本。
- 独立测试入口：迁移 dry-run 测试、DCC/eDHR/Showroom 全量回归。

## 迁移阶段

Phase 0：冻结现状

- 记录 DCC/eDHR 当前签名、失败审计、hash 验证测试基线。
- 不改生产行为。

Phase 1：统一接口只读投影

- 新增统一 DTO、动作字典、adapter 注册表。
- DCC/eDHR adapter 只读验证并创建 projection，不改变原签名写入路径。

Phase 2：Showroom 补齐签名治理

- Showroom 新增密码验签、失败审计、发布 manifest 证据绑定。
- 所有新 Showroom 签名必须使用统一动作字典。

Phase 3：IntAuth 权威源试运行

- 在测试租户启用 IntAuth policy/action API。
- DCC/eDHR 仍不切写；只比对 IntAuth policy 与 DCC policy 输出是否一致。

Phase 4：权威源切换

- 仅在 blocker 关闭、回归通过、业务批准后执行。
- 切换必须是显式配置和单向发布动作；不得自动探测服务可用性。

## 兼容禁止项

- 禁止双读后自动选择成功的一边。
- 禁止 IntAuth 不可达时回退到 DCC 策略，或 DCC 策略缺失时回退到 IntAuth 默认策略。
- 禁止把历史不可验证记录改写成 `VALID`。
- 禁止跳过失败审计以保证业务流程继续。
- 禁止 Showroom 发布指针在签名失败后移动。
- 禁止新增测试专用前端入口绕过真实签名路径。

## 回滚/停用策略

统一策略 rollout 必须按模块开关停用，但停用不是 fallback：

- `signature.unified.enabled=false`：禁止新统一签名入口，仅保留迁移前原链路；仅可在 Phase 1 前使用。
- `signature.module.<module>.adapter.enabled=false`：该模块统一签名入口 fail fast 为 `SIGNATURE_ADAPTER_DISABLED`；不得自动调用旧 adapter。
- IntAuth policy API 停用：所有依赖 IntAuth 的统一签名动作 fail fast；已明确仍处 Phase 0/1 的 DCC/eDHR 原链路不受影响。
- 回滚 migration：只移除 projection/新增统一表数据，不删除 DCC/eDHR 原签名记录。

## 例外审批

例外只允许解决历史不可验证或迁移阻塞，不允许绕过新签名控制。

例外审批必填：

- `exceptionId`
- `moduleCode`
- `businessObjectType`
- `businessObjectId`
- `signatureId`
- `exceptionType`
- `riskAssessment`
- `approvedBy`
- `approvedAt`
- `expiryAt`
- `compensatingControl`
- `evidenceRef`

例外审批自身必须由 IntAuth 或当前确认的权威签名服务签名，并写入 `SIGNATURE_EXCEPTION_APPROVED` 审计事件。例外通过后查询可以展示“已批准例外”，但验证结果仍不得从 `HISTORICAL_UNBOUND/INVALID` 改为 `VALID`。

## 未决 blocker

- IntAuth 与 DCC 谁是第一阶段策略权威源未确认。
- 密码验签权威源是 Ruoyi `AdminUserService` 还是 IntAuth challenge/password API 未确认。
- DCC HMAC key registry 是否迁入 IntAuth 未确认。
- Showroom 发布签名是否属于质量签名范围未确认；若不属于，仍需明确发布审批证据而不是电子签名证据。
- 统一签名模块放置位置未确认：新增 `yudao-module-signature` 还是归入 `yudao-module-system`。

