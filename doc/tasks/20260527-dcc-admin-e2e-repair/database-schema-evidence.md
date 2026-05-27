# Database Schema Evidence

## Scope

- DCC 电子签名授权、签名证据和策略 schema。

## RED

- Pending.

## GREEN

- `python -X utf8 -m pytest script\tests\test_dcc_sql_scripts.py -q` -> PASS, 4 tests。

## Data Safety

- 目标迁移 `sql/mysql/20260526_dcc_electronic_signature_hardening.sql` 使用 `ADD COLUMN`、`CREATE TABLE IF NOT EXISTS`、`INSERT IGNORE` 与字段状态初始化。
- 远端执行前必须保留 schema/data 证据；测试租户可写，`芋道源码` 租户不得写入测试数据。
