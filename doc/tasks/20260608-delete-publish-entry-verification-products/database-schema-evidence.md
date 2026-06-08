# Database Schema Evidence：删除发布入口真实验证产品数据

## Data Change Goal

逻辑删除租户 1 中中文名称严格匹配 `^发布入口真实验证[0-9]+$` 的验证产品数据，范围包含 `mdm_product` 和对应展厅源数据，防止后续展厅映射重新生成这些主数据。

## Database Engine And Migration Tool

- Database engine: MySQL
- Migration tool: 无结构迁移；使用受控事务执行逻辑删除数据更新。

## Affected Entities

- `mdm_product`
- `showroom_product`
- `showroom_product_revision`

## Data Safety Analysis

- 仅处理 `tenant_id=1` 且 `deleted=0` 的记录。
- 匹配条件为中文名称严格正则 `^发布入口真实验证[0-9]+$`，不使用模糊包含删除。
- 删除方式为逻辑删除，不物理删除。
- 删除前后均记录计数和样例 ID。

## Rollback Or Recovery Plan

删除前记录匹配的 `mdm_product.id`、`showroom_product.id`、`showroom_product_revision.id`。如用户要求恢复，可在租户 1 内把这些 ID 的 `deleted` 恢复为 `0`，再执行展厅到主数据映射确认。

## BDD Scenarios

- BDD: 删除发布入口验证产品 -> Given 本机 `芋道源码/admin` 租户 1 中存在中文名称匹配 `发布入口真实验证[0-9]+` 的产品主数据或展厅产品 / When 执行删除 / Then 这些产品主数据和展厅源产品均被逻辑删除，后续产品主数据列表与展厅映射预览不再出现这些中文名称。
- BDD: 非匹配产品不受影响 -> Given 产品主数据中存在正常产品和其他验证名称 / When 删除 `发布入口真实验证[0-9]+` / Then 仅匹配该正则的记录被删除，其他产品主数据和展厅产品保留。

## RED Command

- RED: 删除前数据库查询 `^发布入口真实验证[0-9]+$` -> FAIL，仍存在 `mdm_match_count=12`、`showroom_latest_match_count=12`、`all_matching_revision_count=113`。
- 删除前目标产品主数据 ID：`165,166,167,168,169,170,171,172,173,174,175,178`。
- 删除前目标展厅产品 ID：`238,239,240,241,242,243,244,245,246,247,248,251`。
- 引用核验：`dcc_controlled_file=0`，`showroom_hall_product=0`，`showroom_product_cover_batch_task_item=16`。

## GREEN Command

- GREEN: MySQL 事务逻辑删除 -> PASS，更新 `mdm_product=12`、`showroom_product=12`、`showroom_product_revision=113`、`showroom_product_cover_batch_task_item=16`。
- GREEN: 删除后数据库核验 -> PASS，`mdm_publish_match_count=0`，`revision_publish_match_count=0`，`showroom_active_publish_revision_join_count=0`，`active_cover_task_items_for_deleted_products=0`。
- GREEN: 负向核验 -> PASS，`negative_control_edit_mdm_count=2`，`negative_control_edit_revision_count=20`。

## Migration Verification

- API 核验：`GET /admin-api/mdm/product/page?pageNo=1&pageSize=10` -> PASS，`total=166` 且当前页不含 `发布入口真实验证`。
- API 关键字核验：`GET /admin-api/mdm/product/page?pageNo=1&pageSize=10&keyword=发布入口真实验证` -> PASS，`total=0`。
- 展厅映射预览：`GET /admin-api/showroom/product/mdm-mapping-preview` -> PASS，`totalCount=166`，`createCount=0`，`updateCount=166`，`linkedCount=0`，`failureCount=0`。

## Blockers

无。
