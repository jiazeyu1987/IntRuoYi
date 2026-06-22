# Backend API Evidence: eDHR 模板与 BPM 预检硬化

## Scope

- Endpoint: `GET /admin-api/mes/pro/edhr-batch-execution/rehearsal-readiness`
- Service: `MesProEdhrRehearsalReadinessService`
- Purpose: extend readiness checks for BPM definition-info cardinality and batch-record template cell-rule governance.

## API Contract

- API shape is unchanged.
- Response may now include:
  - `BPM_DEFINITION_INFO_MISMATCH`
  - `TEMPLATE_REPORT_MISSING`
  - `TEMPLATE_JSON_MISSING`
  - `TEMPLATE_CELL_RULE_UNREVIEWED`

## Data Contract

- Reads active BPM process definition, BPM definition info list, route batch-record bindings, report metadata, and Jimu report JSON.
- Does not write BPM rows, report metadata, report JSON, signature authorization, roles, menus, or route config.

## Auth And Permissions

- Endpoint permission remains `mes:pro-edhr-batch-execution:query`.
- Missing or duplicate BPM/template prerequisites are returned as structured blockers.

## BDD

- `BDD: BPM 定义扩展信息必须唯一 -> Given eDHR BPM 激活定义存在 / When readiness 查询到 0 条或多条 bpm_process_definition_info / Then 返回 BPM_DEFINITION_INFO_MISMATCH blocker，且不继续假定可发起。`
- `BDD: 模板填写规则必须确认 -> Given 工艺路线绑定的批记录报表存在未确认 fillable 单元格 / When 调用 readiness / Then 返回 TEMPLATE_CELL_RULE_UNREVIEWED blocker，说明 reportId 和未确认数量。`
- `BDD: 预检只读不修复模板或 BPM -> Given readiness 发现 BPM 或模板缺口 / When 返回 BLOCKED / Then 不修改报表 JSON、不改 BPM startUserIds、不删除重复定义。`

## RED

RED: mvn -pl yudao-module-mes "-Dtest=MesProEdhrRehearsalReadinessServiceTest,MesProEdhrBatchExecutionControllerTest" test -> FAIL, expected reason: BPM/template readiness tests exposed missing implementation wiring and realistic report metadata fixtures.

## GREEN

GREEN: mvn -pl yudao-module-mes "-Dtest=MesProEdhrRehearsalReadinessServiceTest,MesProEdhrBatchExecutionControllerTest" test -> PASS, Tests run: 9, Failures: 0, Errors: 0, Skipped: 0.

## Validation

GREEN: python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260622-edhr-readiness-template-bpm-hardening\backend-api-evidence.md -> PASS, Backend API evidence is valid.

## Verification

Targeted unit/controller verification and evidence validator passed.

## Observability

- New blocker codes are stable enough for UI display and E2E assertions.

## Blockers

- None.
