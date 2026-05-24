# 数据库证据：恢复本地展柜产品完整映射

## Data Change Goal And Affected Entities

- Goal: 将本地运行库 `showroom_hall_product` 恢复为 Excel 事实源中的 `166` 条展柜产品映射。
- Affected entity: `ruoyi-vue-pro.showroom_hall_product`
- Only data relation rows are changed. No schema, index, constraint, migration, Java, or Vue code changes are in scope.

## Database Engine And Tooling

- Engine: MySQL in local Docker container `int-ruoyi-mysql`
- Database: `ruoyi-vue-pro`
- Tooling: `mysql` CLI via Docker and reusable Python/openpyxl verification script.

## Schema / Migration / Fixture Changes

- Schema changes: none.
- Migration files: none.
- Fixture/seed operation: local data restore only, sourced from `D:\ProjectPackage\Int\IntRuoyi\resource\展厅产品与描述清单.xlsx`.

## Data Safety Analysis

- The script validates Excel sheet name, headers, required columns, duplicate display orders, hall existence, hall name equality, and product existence before applying.
- Apply mode uses one transaction: `DELETE FROM showroom_hall_product` followed by inserting all expected rows, then `COMMIT`.
- The operation is limited to local Docker MySQL and the `showroom_hall_product` table.
- This can make public display aggregation expose existing live preview/narration resource gaps again. That risk is recorded and must not be hidden by fallback.

## Rollback Or Recovery Plan

- Re-run the same script with `--mode apply` to restore Excel mapping again if drift reappears.
- If the user explicitly wants the minimal public display baseline again, use the documented `20260524-showroom-local-website-config-live-data-realign` task approach; do not apply it implicitly.

## BDD Scenarios

- BDD: 展柜产品映射恢复到 Excel 事实源 -> Given 本地 `showroom_hall_product` 当前只剩 8 条单产品映射 / When 使用 Excel 事实源事务性重建 `showroom_hall_product` / Then 8 个展柜产品数量恢复为 `26 / 28 / 27 / 17 / 10 / 20 / 11 / 27`，总映射数为 `166`。
- BDD: 恢复不掩盖 public display 资源缺口 -> Given 恢复后的多个产品可能缺少 live preview 或 narration / When 请求 public display 聚合接口 / Then 系统应继续按当前严格校验返回真实结果或明确失败，不得返回 mock、默认成功或 fallback 数据。

## RED / GREEN Evidence

- RED: `python -X utf8 doc\tasks\20260522-showroom-hall-mapping-match-excel\scripts\verify_and_restore_hall_mapping.py --mode verify` -> FAIL，当前 `showroom_hall_product` 为 `8` 条单产品映射，Excel 期望 `166` 条。
- GREEN: `python -X utf8 doc\tasks\20260522-showroom-hall-mapping-match-excel\scripts\verify_and_restore_hall_mapping.py --mode apply` -> PASS，事务性重建后 `db_hall_mapping_count=166`。
- GREEN: repeat verify -> PASS，当前 DB 映射与 Excel 完全一致。
- GREEN: SQL distribution check -> PASS，分布为 `26 / 28 / 27 / 17 / 10 / 20 / 11 / 27`。
- GREEN: authenticated admin API for tenant `1` and tenant `122` -> PASS，管理端接口返回完整产品数量。
- GREEN: public display probe -> PASS，`website-config` 返回 `code=0`。
- GREEN: Playwright frontend check -> PASS，真实展柜管理页面和维护产品弹窗显示完整数量。

## Migration Verification

- No schema migration was performed.
- Data restore was verified through reusable Excel comparison script, direct SQL, authenticated admin API, public display probe, and Playwright UI check.

## Blockers

- None currently.
