# Database Schema Evidence：删除通配真实验证产品数据

## Data Change Goal

逻辑删除租户 1 中中文名称严格匹配 `^.+真实验证[0-9]+$` 的验证产品数据，范围包含 `mdm_product` 和对应展厅源数据，防止后续展厅映射重新生成这些主数据。

## Database Engine And Migration Tool

- Database engine: MySQL
- Migration tool: 无结构迁移；使用受控事务执行逻辑删除数据更新。

## Affected Entities

- `mdm_product`
- `showroom_product`
- `showroom_product_revision`
- `showroom_product_cover_batch_task_item`

## Data Safety Analysis

- 仅处理 `tenant_id=1` 且 `deleted=0` 的记录。
- 匹配条件为中文名称严格正则 `^.+真实验证[0-9]+$`，不使用模糊包含删除。
- 删除方式为逻辑删除，不物理删除。
- 删除前后均记录计数和样例 ID。

## Rollback Or Recovery Plan

删除前记录匹配的 `mdm_product.id`、`showroom_product.id`、`showroom_product_revision.id`。如用户要求恢复，可在租户 1 内把这些 ID 的 `deleted` 恢复为 `0`，再执行展厅到主数据映射确认。

## BDD Scenarios

- BDD: 删除所有通配真实验证产品 -> Given 本机 `芋道源码/admin` 租户 1 中存在中文名称匹配 `^.+真实验证[0-9]+$` 的产品主数据或展厅产品 / When 执行删除 / Then 这些产品主数据和展厅源产品均被逻辑删除，后续产品主数据列表与展厅映射预览不再出现这些中文名称。
- BDD: 非验证产品不受影响 -> Given 产品主数据和展厅产品中存在正常产品 / When 删除 `^.+真实验证[0-9]+$` / Then 仅匹配该正则的记录被删除，正常产品保留。

## RED Command

- RED: 删除前数据库查询 `^.+真实验证[0-9]+$` -> FAIL，仍存在 `mdm_match_count=2`、`showroom_latest_match_count=2`、`all_matching_revision_count=20`。
- 删除前目标产品主数据 ID：`176,177`。
- 删除前目标展厅产品 ID：`249,250`。
- 引用核验：`dcc_controlled_file=0`，`showroom_hall_product=0`，`showroom_product_comment=0`，`showroom_release_document=0`，`showroom_product_revision_attachment=0`，`showroom_product_cover_batch_task_item=4`。

## GREEN Command

- GREEN: MySQL 事务逻辑删除 -> PASS，更新 `mdm_product=2`、`showroom_product=2`、`showroom_product_revision=20`、`showroom_product_cover_batch_task_item=4`。
- GREEN: 删除后数据库核验 -> PASS，`mdm_wildcard_match_count=0`，`revision_wildcard_match_count=0`，`showroom_active_wildcard_revision_join_count=0`，`active_cover_task_items_for_deleted_products=0`。
- GREEN: 负向核验 -> PASS，正常产品 `三通旋塞` 保留，`normal_mdm_name_count=2`，`normal_revision_name_count=15`。

## Migration Verification

- API 核验：`GET /admin-api/mdm/product/page?pageNo=1&pageSize=10` -> PASS，`total=164` 且当前页不含 `真实验证`。
- API 关键字核验：`GET /admin-api/mdm/product/page?pageNo=1&pageSize=10&keyword=真实验证` -> PASS，`total=0`。
- API 关键字核验：`GET /admin-api/mdm/product/page?pageNo=1&pageSize=10&keyword=编辑入口真实验证` -> PASS，`total=0`。
- 展厅映射预览：`GET /admin-api/showroom/product/mdm-mapping-preview` -> PASS，`totalCount=164`，`createCount=0`，`updateCount=164`，`linkedCount=0`，`failureCount=0`。

## Blockers

无。
