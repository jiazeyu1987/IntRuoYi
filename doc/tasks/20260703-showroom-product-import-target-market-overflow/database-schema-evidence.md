# Database Schema Evidence：展厅产品 target_market 扩容

## Data Change Goal

修复测试服导入展厅产品资源包时 `showroom_product_revision.target_market` 超过 255 字符导致数据库截断的问题。

## Affected Entity

- MySQL 表：`showroom_product_revision`
- 字段：`target_market`
- 测试表：`yudao-module-showroom/src/test/resources/sql/create_tables.sql`

## Database Engine and Migration Tool

- 运行库：MySQL
- 单测库：H2
- 迁移方式：仓库 SQL 脚本，由发布/运维流程按目标环境执行。

## Schema Changes

- `target_market` 从 `varchar(255)` 扩为 `text`。
- 新增迁移脚本 `sql/showroom/20260703_showroom_product_target_market_text.sql`。
- 同步更新初始 schema 与 H2 测试建表脚本。

## Data Safety Analysis

本次为字段放宽，不删除、不截断、不重写已有数据；已有 `varchar(255)` 内容可原样保留。风险集中在回滚时，如存在超过 255 字符的新数据，回滚会失败或截断，因此回滚前必须先检查长度。

## Rollback Plan

如需回滚，先执行长度检查：

```sql
SELECT id, CHAR_LENGTH(target_market) AS len
FROM showroom_product_revision
WHERE CHAR_LENGTH(target_market) > 255;
```

确认无超长数据后再执行：

```sql
ALTER TABLE showroom_product_revision
    MODIFY COLUMN target_market varchar(255) DEFAULT NULL;
```

## BDD

- BDD: 长在售国家列表可导入 -> Given 产品导入数据中 `target_market` 超过 255 字符 / When 导入并保存产品修订 / Then 数据库应完整持久化该字段，不触发截断。

## RED/GREEN Evidence

- RED: `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest#importProductExcelShouldPersistLongSalesCountryList" test` -> FAIL，H2 报 `Value too long for column "target_market CHARACTER VARYING(255)"`。
- GREEN: `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-showroom "-Dtest=ShowroomProductExcelImportExportIntegrationTest#importProductExcelShouldPersistLongSalesCountryList" test` -> PASS。
- GREEN: `python -X utf8 -m pytest script/tests/test_showroom_sql_scripts.py script/tests/test_showroom_release_sql_contract.py -q` -> PASS，`20 passed in 0.39s`。

## Migration Verification

- 测试服执行前：`target_market varchar(255) YES`。
- 测试服执行后：`target_market text YES`。
- 仓库迁移脚本：`sql/showroom/20260703_showroom_product_target_market_text.sql`，metadata 标记 `allowedEnvironments=test,backup,prod`、`dependsOn=20260519_showroom_v1_schema`、`type=schema`、`riskLevel=medium`。

## Test Server Runtime Verification

- GREEN: Playwright 真实页面导入资源包成功，返回 `totalRows=150`、`failureCount=0`、`awardTotalRows=46`、`awardFailureCount=0`。

## Blockers

暂无。