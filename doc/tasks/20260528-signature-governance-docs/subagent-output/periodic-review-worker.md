# Worker T2 输出：签名周期性审阅

## 检查过的证据

- DCC 后端签名记录、授权、授权审计、失败审计、锁定策略、证据详情与校验接口：
  - `DccControlledFileSignatureDO`
  - `DccElectronicSignatureAuthorizationDO`
  - `DccElectronicSignatureAuthorizationAuditDO`
  - `DccElectronicSignatureFailureAuditDO`
  - `DccElectronicSignaturePolicyDO`
  - `DccElectronicSignatureController`
  - `DccElectronicSignatureAuthorizationController`
- DCC 前端签名管理页面和 API：
  - `src/api/dcc/controlledFile/signatures.ts`
  - `src/views/dcc/controlled-file/signatures/index.vue`
- eDHR 后端签名记录、签名查询、字段审计链：
  - `MesProBatchRecordExecutionSignatureDO`
  - `MesProBatchRecordExecutionSignaturePageReqVO`
  - `MesProBatchRecordExecutionSignatureRespVO`
  - `MesProBatchRecordExecutionFieldAuditBatchDO`
  - SQL：`20260523_mes_batch_record_execution_edhr_v1.sql`、`20260526_edhr_field_audit_schema.sql`、`20260526_edhr_approval_archive_schema_contract.sql`
- eDHR 前端签名/字段审计 API：
  - `src/api/mes/pro/edhr/signatures.ts`
  - `src/api/mes/pro/edhr/fieldAudit.ts`
- Showroom 签名链路：
  - `ShowroomApprovalSignatureService`
  - `ShowroomChangeRequestSignatureDO`
  - `ShowroomApprovalSignatureRecord`
- IntAuth 参考签名体系：
  - `backend/services/electronic_signature/service.py`
  - `backend/services/electronic_signature/store.py`
  - `backend/database/schema/electronic_signatures.py`
- 既有任务证据：
  - `doc/tasks/20260516-dcc-electronic-signature-management`
  - `doc/tasks/20260526-dcc-electronic-signature-hardening-docs`
  - `doc/tasks/20260526-dcc-electronic-signature-hardening-implementation`
  - `doc/tasks/20260523-edhr-v1-execution-green-backend`
  - `doc/tasks/20260526-edhr-field-audit-implementation`
  - `doc/tasks/20260527-edhr-int-main-integration`
  - `doc/tasks/20260520-showroom-approval-signature-workflow`

## 写入文件

- `doc/tasks/20260528-signature-governance-docs/docs/system/signature-periodic-review-design.md`
- `doc/tasks/20260528-signature-governance-docs/subagent-output/periodic-review-worker.md`

## 未决 blocker

- 审阅 owner 角色、质量负责人升级路径、审阅周期和首个上线批次范围未确认。
- DCC/eDHR/Showroom/IntAuth 的异常判定规则版本未确认。
- IntAuth 只读数据访问方式、凭据和部署环境未确认。
- 审阅签字策略未确认：后续需决定复用 DCC 密码签名、IntAuth challenge，还是新增治理签名策略。
- 整改项是否对接既有 CAPA 系统未确认；未确认前只能实现治理模块内整改闭环。
- 正式环境审阅包保留期、存储位置和导出权限审批未确认。

## 是否可提交 reviewer

可提交 reviewer。本文已把周期性审阅设计成批次、签字、整改、关闭证据和升级路径闭环，包含 BDD 场景、RED/GREEN/REGRESSION 路径、no-fallback blocker、后续 subagent 写范围、API/状态/字段/权限/审计事件，以及对 DCC/eDHR/Showroom/IntAuth 的副作用边界。
