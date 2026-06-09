# Database Schema Evidence

## Data Change Goal

Add a formal workstation-level shift-hours field so the artificial capacity editor can persist班次小时 without creating a separate scheduling resource table.

## Database Engine And Migration Tool

- Engine: MySQL for runtime SQL; H2-compatible SQL fixture for unit/integration tests.
- Migration style: repository SQL patch plus consolidated schema updates.

## Schema Changes

- `mes_md_workstation.shift_hours decimal(10,2) NULL COMMENT '班次小时数'`

## Data Safety

- Non-destructive nullable column.
- Existing rows keep current behavior through application default `10.5` until edited.
- Rollback: remove the added column only after confirming no code path reads it.

## BDD

BDD: 工作站保存班次小时 -> Given 工作站需要维护人工班次小时 / When 保存人工产能 / Then `shift_hours` 保存在 `mes_md_workstation`，不创建独立排产资源表。
BDD: 路线工序按工作站班次小时计算 -> Given 工作站配置 `shift_hours=8` / When 查询工艺路线工序列表 / Then 人工班次产能按 `单人产能/h * 人数 * 8` 计算。

## Verification

RED: `mvn -pl yudao-module-mes "-Dtest=MesProRouteProcessControllerWorkstationViewTest,MesProRouteResourceServiceImplTest" test` -> FAIL，测试引用 `shiftHours` 字段时编译失败。
GREEN: `rg -n "shift_hours|shiftHours|班次小时" ...` -> PASS，确认 MySQL 迁移、汇总 SQL、H2 测试表、DO、VO、mapper 和路线工序计算均包含新字段。
GREEN: `python -m pytest script\tests\test_mes_workstation_shift_hours_sql.py` -> PASS，2 tests。
GREEN: targeted backend tests passed after schema/contract implementation.

## Blockers

- None known.
