# 排产测试租户数据底座数据库证据

## Data Change Goal

从 `tenant_id=1` 只读提取排产相关真实样本，写入 `tenant_id=122`，补齐测试租户排产闭环 E2E 的基础数据。

## Affected Entities

- `mes_pro_route_product`
- `mes_md_workstation_worker`
- `mes_pro_work_order`
- `mes_pro_work_order_bom`
- `mes_pro_feedback_import_record`
- `mes_pro_feedback`

## Database Engine and Tool

- Engine: MySQL, local runtime `127.0.0.2:23306/ruoyi-vue-pro`
- Tool: Python + PyMySQL

## Data Safety

- Source tenant `1` is read-only.
- Target tenant `122` is the only write target.
- Script must run in one transaction and rollback on any missing natural-key mapping.
- Created rows must be identifiable by `creator='codex-scheduling-baseline'` where the table has `creator`; otherwise by task-specific SQL evidence.

## Rollback Plan

Delete or soft-delete only rows created by this task in `tenant_id=122`, identified by `creator='codex-scheduling-baseline'` and the recorded inserted IDs.

## BDD Scenarios

- BDD: 测试租户具备排产订单物料前置数据。
- BDD: 测试租户具备报工归属前置样本。
- BDD: 自然键映射失败时快速失败。

## RED

RED: `python -X utf8 doc\tasks\20260610-scheduling-test-tenant-data-baseline\scripts\scheduling_test_tenant_baseline.py --mode check` -> FAIL as expected:

```json
{
  "route_product_source": 15,
  "route_product_target": 4,
  "worker_ws_b040": 0,
  "selected_work_orders": 1,
  "selected_work_order_bom": 0,
  "baseline_feedback": 0,
  "baseline_feedback_import_record": 0,
  "complete": false
}
```

## GREEN

GREEN: `python -X utf8 doc\tasks\20260610-scheduling-test-tenant-data-baseline\scripts\scheduling_test_tenant_baseline.py --mode apply` -> PASS.

Inserted or reused target baseline:

- New copied items/products: `35`
- New route-product relations: `11`
- New workstation-worker row: `1` for `WS-B040`
- New work order row: `1` for `881MO090880`; existing target work order `881MO090863` was reused
- New work order BOM rows: `54`
- New feedback rows: `3`
- New feedback import records: `3`

Final `check` result:

GREEN: `python -X utf8 doc\tasks\20260610-scheduling-test-tenant-data-baseline\scripts\scheduling_test_tenant_baseline.py --mode check` -> PASS.

```json
{
  "route_product_source": 15,
  "route_product_target": 15,
  "worker_ws_b040": 1,
  "selected_work_orders": 2,
  "selected_work_order_bom": 54,
  "baseline_feedback": 3,
  "baseline_feedback_import_record": 3,
  "complete": true
}
```

## Migration Verification

- Admin source counts remained unchanged in the post-check: `mes_pro_route_product=15`, `mes_md_workstation_worker=4`, `mes_pro_work_order=1034`, `mes_pro_work_order_bom=58`, `mes_pro_feedback=123`, `mes_pro_feedback_import_record=123`.
- Test tenant now has `mes_pro_route_product=15`, `mes_md_workstation_worker=4`, `mes_pro_work_order_bom=54`, `mes_pro_feedback=3`, `mes_pro_feedback_import_record=3`.
- Sample work orders:
  - `881MO090863`, product `YXN.037.011.1002 / S012010-4`, BOM rows `27`.
  - `881MO090880`, product `YXN.037.011.1007 / S020015-4`, BOM rows `27`.
- Sample feedback/import rows:
  - `FB-SCHED-BL-001`, route `ROUTE-XLSX-00001`, process `B010`, workstation `WS-B010`.
  - `FB-SCHED-BL-002`, route `ROUTE-XLSX-00001`, process `B030`, workstation `WS-B030`.
  - `FB-SCHED-BL-003`, route `ROUTE-XLSX-00001`, process `PROC-XLSX-00001`, workstation `WS-PROC-XLSX-00001`.

## Blockers

None for this data baseline task. Future development still needs the formal scheduling-order tables and feedback attribution workflow.
