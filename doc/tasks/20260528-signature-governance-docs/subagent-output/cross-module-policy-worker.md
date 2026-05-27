# Worker T4：跨模块统一签名策略输出

## 检查过的证据

- 使用 `rg` 检查了当前 worktree 中 DCC、eDHR/MES、Showroom、IntAuth/IntBatchRecord 相关签名、验签、hash、审计、锁定实现和任务文档。
- DCC 证据：`DccSignatureVerificationServiceImpl`、`DccControlledFileSignatureEvidenceServiceImpl`、`DccElectronicSignatureAuthorizationServiceImpl`、`DccElectronicSignatureFailureAuditServiceImpl`、`sql/mysql/20260526_dcc_electronic_signature_hardening.sql`。
- eDHR 证据：`MesProBatchRecordExecutionSignatureService`、`MesProBatchRecordExecutionFieldAuditServiceImpl`、`sql/mysql/20260523_mes_batch_record_execution_edhr_v1.sql`、`sql/mysql/20260526_edhr_field_audit_schema.sql`、`sql/mysql/20260526_edhr_approval_archive_schema_contract.sql`。
- Showroom 证据：`sql/showroom/20260519_showroom_v1_schema.sql`、`sql/showroom/20260523_showroom_release_delivery_v1_schema.sql`、`sql/showroom/20260526_showroom_release_scope_migration.sql`。
- IntAuth/IntBatchRecord 证据：`D:\ProjectPackage\Int\IntAuth\backend\database\schema\electronic_signatures.py`、`D:\ProjectPackage\Int\IntBatchRecord\backend\services\electronic_signature.py`、`D:\ProjectPackage\Int\IntBatchRecord\backend\services\intauth_signature_client.py`、`D:\ProjectPackage\Int\IntAuth\scripts\migrate_intbatchrecord_control_plane_to_intauth.py`。
- 任务证据：`doc/tasks/20260528-signature-governance-docs/task.md`、`doc/tasks/20260528-signature-governance-docs/execution-log.md`。

## 写入文件

- `doc/tasks/20260528-signature-governance-docs/docs/system/cross-module-signature-policy.md`
- `doc/tasks/20260528-signature-governance-docs/subagent-output/cross-module-policy-worker.md`

## 未决 blocker

- IntAuth 与 DCC 谁作为第一阶段统一策略权威源未确认。
- 密码验签权威源是 Ruoyi `AdminUserService` 还是 IntAuth challenge/password API 未确认。
- DCC 现有 HMAC key 和 `dcc_electronic_signature_policy` 是否迁入 IntAuth 未确认。
- Showroom 发布签名是否纳入电子签名质量体系范围未确认。
- 统一签名代码模块位置未确认。

## Reviewer 提交建议

可提交 reviewer。文档已覆盖统一策略源、动作字典、授权校验、密码验签、失败审计/锁定、签名证据 hash、模块 adapter、迁移路径、例外审批、BDD 场景、RED/GREEN/REGRESSION 验证路径、后续 subagent 拆分和 blocker。当前输出仅写入指定两个文件，未修改 DCC/eDHR 现有代码链路。

