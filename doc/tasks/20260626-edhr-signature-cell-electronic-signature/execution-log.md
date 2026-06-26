# Execution Log：批记录签名格后端禁止普通字段写入

BDD: 后端拒绝签名格普通字段值 -> Given 请求保存字段变更且 valueType 为 SIGNATURE / When 后端校验字段变更 / Then 返回明确错误，不写字段审计、不生成签名记录。
BDD: 普通字段变更保持原电子签名链路 -> Given 请求保存文本或数字字段变更 / When 用户提供密码签名 / Then 字段审计和 FIELD_CHANGE 签名继续按现有流程保存。

READONLY: 已读取 `docs/experience-index.md`；本轮不执行服务器、真实库 schema 或真实登录写入动作。

RED: `mvn -pl yudao-module-mes -Dtest=MesProBatchRecordExecutionFieldAuditServiceTest#saveChanges_rejectsSignatureCellAsOrdinaryFieldValue test` -> FAIL，预期失败；`PRO_BATCH_RECORD_EXECUTION_FIELD_AUDIT_SIGNATURE_CELL_VALUE_FORBIDDEN` 错误码尚未实现，后端尚未拒绝 `SIGNATURE` 普通字段值。
