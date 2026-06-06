# Bug Regression Evidence：hall_01 发布缺少画布布局

## Bug

手动发布展厅失败：`SHOWROOM_RELEASE_HALL_BLOCKED: hallId=1 hallCode=hall_01 reason=SHOWROOM_REQUIRED_FIELD_MISSING: hall canvas layout is required`。

## Expected

发布阶段必须只接受已保存完整画布矩形布局的展柜产品映射。缺少布局时应明确失败，不得生成默认布局或静默发布。

用户已明确授权数据修复：将 `芋道源码/admin` 租户中布局信息为 `NULL` 的展柜产品映射写入后端默认布局信息。

## Reproduction

- 用户手动发布展厅 -> FAIL：`SHOWROOM_RELEASE_HALL_BLOCKED: hallId=1 hallCode=hall_01 reason=SHOWROOM_REQUIRED_FIELD_MISSING: hall canvas layout is required`。
- 只读 SQL：`hall_id=1 tenant_id=1 hall_code=hall_01 name=心内介植入展柜 mapping_count=24 complete_layout_count=0 missing_layout_count=24`。

## Root Cause

- `芋道源码/admin` 租户的 `hall_01` 已有 24 条产品映射，但 `showroom_hall_product.layout_x/layout_y/layout_width/layout_height` 全部为 `NULL`。
- 发布阶段代码在 `ShowroomReleaseAssembler` 中对每个展柜调用 `ShowroomHallCanvasLayoutPolicy.requireCanvasLayout`，该策略要求每条映射必须具备完整画布矩形布局；缺失布局时按 fail-fast 契约阻止发布。
- 全租户核对后确认：`tenant_id=1` 中除 `hall_03 / 外周介植入展柜` 已完整外，其余 7 个展柜均为整柜布局为空，共 137 条映射。

## Regression Test

- 本轮为授权数据修复，不修改生产代码；RED/GREEN 使用只读统计和事务化数据修复命令记录。

## RED:

- 用户手动发布展厅 -> FAIL，预期原因：`hall_01` 缺少正式画布布局。
- `java RepairAdminDefaultLayouts` dry-run -> FAIL，预期原因：`tenant_id=1` 有 7 个整柜空布局展柜，`REPAIR_TARGET_COUNT=7`。

## GREEN:

- `java RepairAdminDefaultLayouts --apply` -> PASS，更新 137 条 `showroom_hall_product` 映射，提交成功。
- `java RepairAdminDefaultLayouts` dry-run -> PASS，`tenant_id=1` 的 8 个展柜均布局完整，`REPAIR_TARGET_COUNT=0`。

## Verification

- 只读 SQL 验证 `hall_01` 的 24 条映射布局字段全部缺失。
- 代码路径验证发布阶段不会生成默认布局，也不会跳过缺失布局展柜。
- 修复后只读 SQL 验证所有 `tenant_id=1` 展柜的 `complete_count = mapping_count`，`all_null_count=0`，`partial_count=0`。

## Blockers

- 若缺失数据位于 `芋道源码/admin` 租户，未经用户明确授权不得写入修复。
- 当前确认为 `tenant_id=1 / 芋道源码/admin`，阻塞解除需要在该租户保存 `hall_01` 完整画布布局后重新发布。
- 2026-06-07：用户已明确授权写入 `芋道源码/admin` 租户默认布局；阻塞解除中。
- None after authorized data repair.
