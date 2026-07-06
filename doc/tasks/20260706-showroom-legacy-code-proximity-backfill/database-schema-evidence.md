# 数据库回填证据

## Data Change Goal

- 目标实体：`showroom_product.legacy_product_code`。
- 目标变更：为英文名严格唯一补齐后仍阻塞的同中英文多候选项，按唯一最近编号推理补齐 `product_*` 旧编号。
- 不变范围：不修改 schema、不修改产品名称、不修改 revision、图片、讲解、展柜关系或导入接口。

## Database Engine And Migration Tool

- 数据库引擎：MySQL。
- 迁移方式：生成受保护 SQL 文件，由后续授权流程决定是否执行。

## Data Safety Analysis

- SQL 必须限定 `tenant_id`、`product_code`、`deleted = 0`、`legacy_product_code IS NULL`。
- SQL 必须通过 `NOT EXISTS` 防止同租户已有其他产品占用相同 `product_*`。
- 邻近推理只允许中英文均严格相等、候选均为空旧编号、最近距离唯一且 `distance <= 1` 的多候选项。
- 距离并列、距离过大、候选已有旧编号、候选非 `INT-*` 均不得生成 UPDATE。

## Rollback Or Recovery Plan

- 若 SQL 执行后需要回滚，可按生成报告中的映射清单将对应 `INT-*` 产品 `legacy_product_code` 恢复为 `NULL`。
- 本任务默认不执行 SQL，因此无运行态库回滚动作。

## BDD Scenarios

- BDD: 多候选用邻近编号唯一推理 -> Given/When/Then 见 `execution-log.md`。
- BDD: 邻近编号不可判定时继续阻塞 -> Given/When/Then 见 `execution-log.md`。
- BDD: 导入规则保持旧编号精确匹配 -> Given/When/Then 见 `execution-log.md`。

## RED/GREEN Evidence

- RED: `python -m pytest script/tests/test_showroom_english_name_legacy_mapping_generator.py` -> FAIL, expected reason: 同中英文多候选仍被记录为 `ENGLISH_NAME_MATCH_NOT_UNIQUE`。
- GREEN: `python -m pytest script/tests/test_showroom_english_name_legacy_mapping_generator.py` -> PASS, 6 tests。
- GREEN: `python script/showroom_generate_english_name_legacy_mapping_sql.py` -> PASS_WITH_BLOCKERS，生成 12 条受保护 SQL，12 条 blocker 保留在报告。
- GREEN: `mvn -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest test` -> PASS, 53 tests。

## Migration Verification

- 更新 SQL 文件：`sql/mysql/20260706_showroom_legacy_product_code_english_name_backfill.sql`。
- 更新报告：`doc/tasks/20260706-showroom-legacy-code-english-name-backfill/english-name-backfill-report.json`。
- 报告结果：`status=PASS_WITH_BLOCKERS`、`mapping_count=12`、`blocker_count=12`。
- SQL 检查：12 条 `UPDATE showroom_product`；0 条 `showroom_product_revision` 更新；每条 UPDATE 都带 `tenant_id`、`product_code`、`deleted = 0`、`legacy_product_code IS NULL` 和 `NOT EXISTS` 占用保护。
- 邻近推理映射：tenant 1/122 的 `product_066 -> INT-67`、`product_149 -> INT-150`，最近距离均为 1。
- 本任务未执行 SQL 写库。

## Blockers

- 剩余 12 条仍不可唯一推理，不生成 SQL；需要人工确认后另行处理。
