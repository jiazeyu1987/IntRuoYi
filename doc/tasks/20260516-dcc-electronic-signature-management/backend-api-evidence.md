# Backend API Evidence: DCC 电子签名管理与审批签名留痕

Status: implemented

Delivered endpoints and enforcement:

- `GET /admin-api/dcc/electronic-signatures/page`
- `GET /admin-api/dcc/electronic-signature-authorizations/page`
- `PUT /admin-api/dcc/electronic-signature-authorizations/{userId}`
- `PUT /admin-api/bpm/task/approve` and `PUT /admin-api/bpm/task/reject` now reject
  DCC controlled-file tasks and force operators back to the DCC signature flow.
- DCC signature creation now fails fast when the current user is not authorized
  for DCC electronic signatures.

Verification:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc,yudao-module-bpm -Dtest=DccBaseSchemaTest,DccControlledFileSignatureServiceTest,DccElectronicSignatureAuthorizationServiceTest,DccElectronicSignatureManagementServiceTest,BpmTaskExternalSignatureGuardTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS

Schema and runtime artifacts:

- `sql/mysql/20260513_dcc_base_schema.sql`
- `sql/mysql/20260515_dcc_runtime_schema_repair.sql`
- `sql/mysql/20260516_dcc_electronic_signature_management.sql`

Acceptance coverage:

- DCC approval actions reject operators without signature authorization.
- DCC approval actions continue to persist signature evidence on success.
- DCC signature-management APIs expose real signature rows and authorization rows.
- Generic BPM approval endpoints cannot bypass DCC electronic signature policy.
