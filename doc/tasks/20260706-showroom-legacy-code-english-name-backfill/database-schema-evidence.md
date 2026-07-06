# 数据库回填证据

## Data Change Goal

- 目标实体：`showroom_product.legacy_product_code`。
- 目标变更：为旧编号为空的当前 `INT-*` 产品补齐可唯一英文名确认的 `product_*` 旧编号。
- 不变范围：不修改 schema、不修改产品名称、不修改 revision、图片、讲解、展柜关系或导入接口。

## Database Engine And Migration Tool

- 数据库引擎：MySQL。
- 迁移方式：生成受保护 SQL 文件，由后续授权流程决定是否执行。

## Data Safety Analysis

- SQL 必须限定 `tenant_id`、`product_code`、`deleted = 0`、`legacy_product_code IS NULL`。
- SQL 必须通过 `NOT EXISTS` 防止同租户已有其他产品占用相同 `product_*`。
- 多候选、无候选、候选已有旧编号、候选非 `INT-*` 均不得生成 UPDATE。

## Rollback Or Recovery Plan

- 若 SQL 执行后需要回滚，可按生成报告中的映射清单将对应 `INT-*` 产品 `legacy_product_code` 恢复为 `NULL`。
- 本任务默认不执行 SQL，因此无运行态库回滚动作。

## BDD Scenarios

- BDD: 英文名严格唯一补齐旧编号 -> Given/When/Then 见 `execution-log.md`。
- BDD: 英文名不可唯一时阻塞 -> Given/When/Then 见 `execution-log.md`。
- BDD: 导入规则保持旧编号精确匹配 -> Given/When/Then 见 `execution-log.md`。

## RED/GREEN Evidence

- RED: `python -m pytest script/tests/test_showroom_english_name_legacy_mapping_generator.py` -> FAIL, expected reason: 英文名回填 SQL 生成器不存在。
- GREEN: `python -m pytest script/tests/test_showroom_english_name_legacy_mapping_generator.py` -> PASS, 4 tests。
- GREEN: `python script/showroom_generate_english_name_legacy_mapping_sql.py` -> PASS_WITH_BLOCKERS，生成 8 条受保护 SQL，16 条 blocker 保留在报告。
- GREEN: `mvn -pl yudao-module-showroom -Dtest=ShowroomProductExcelImportExportIntegrationTest test` -> PASS, 53 tests。

## Migration Verification

- 生成 SQL 文件：`sql/mysql/20260706_showroom_legacy_product_code_english_name_backfill.sql`。
- 生成报告：`doc/tasks/20260706-showroom-legacy-code-english-name-backfill/english-name-backfill-report.json`。
- 初始英文名唯一阶段报告结果：`status=PASS_WITH_BLOCKERS`、`mapping_count=8`、`blocker_count=16`。
- 后续任务 `20260706-showroom-legacy-code-proximity-backfill` 已在同一生成器中加入邻近编号推理，将当前 SQL/报告扩展为 `mapping_count=12`、`blocker_count=12`。
- SQL 检查：每条 `UPDATE showroom_product` 都带 `tenant_id`、`product_code`、`deleted = 0`、`legacy_product_code IS NULL` 和 `NOT EXISTS` 占用保护；0 条 `showroom_product_revision` 更新。
- 本任务未执行 SQL 写库。

## Blockers

- 剩余 16 条英文名不可唯一映射项继续 blocker，不生成 SQL；需要人工确认后另行处理。
