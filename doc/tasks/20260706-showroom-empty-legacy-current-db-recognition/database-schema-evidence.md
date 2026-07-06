# 数据库与 SQL 证据

## 范围

- 表：`showroom_product`、`showroom_product_revision` 只读查询来源。
- 生成物：受保护 `UPDATE showroom_product` SQL。
- 本任务不执行 SQL，不修改本地库、测试库或正式库。

## 安全约束

- 只更新 `tenant_id` + `product_code` 精确命中的 `INT-*` 当前产品。
- 只在 `legacy_product_code IS NULL` 时更新。
- 通过 `NOT EXISTS` 防止同租户旧编号已被其他产品占用。
- 不修改中英文名称、图片、讲解、展柜关系、版本数据或导入接口参数。

## 验证状态

- `python script/showroom_generate_current_empty_legacy_mapping_sql.py` 已生成 `sql/mysql/20260706_showroom_current_empty_legacy_product_code_backfill.sql`。
- SQL 包含 11 条 `UPDATE showroom_product`。
- 安全扫描确认：
  - 不包含 `product_064`，避免把“微导管（外周）”误写到 `INT-64`。
  - 不包含 `product_075`，避免把“可降解鼻窦药物支架”误写到 `INT-75`。
  - 不包含 `INT-83`，`product_149` 冲突时选择邻近且中英文一致的 `INT-150`。
  - 每条 UPDATE 都包含 `legacy_product_code IS NULL` 与 `NOT EXISTS` 占用保护。
- 本任务未执行 SQL，不修改任何数据库。
