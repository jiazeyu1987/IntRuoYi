# Database Schema Evidence

## Goal

修复 DCC 浏览索引迁移的发布依赖元数据，使发布迁移策略门禁能识别已有基础迁移。

## Affected Entities

- `dcc_file_directory`
- `dcc_controlled_file`

## Database Engine And Migration Tool

- Engine: MySQL。
- Migration mechanism: `sql/mysql/20*.sql` + `script/release/run-release-migration-policy-gate.py`。

## Data Safety

本次不改 DDL 正文、不执行数据库写入，只将 `dependsOn=20260513_dcc_base_schema.sql` 改为 `dependsOn=20260513_dcc_base_schema`，与脚本生成的 `migrationId=Path.stem` 保持一致。

## Rollback

如需回滚，恢复该 SQL 首行元数据即可；不会影响已执行数据库结构。

## BDD

`BDD: 迁移依赖 ID 可解析 -> Given 20260617 DCC 浏览索引迁移依赖 20260513 DCC 基础表, When 发布迁移策略门禁扫描 sql/mysql, Then dependsOn 应引用已存在的 migrationId 20260513_dcc_base_schema 并通过依赖解析。`

## RED

`RED: python -X utf8 script\release\run-release-migration-policy-gate.py --sql-root sql\mysql -> FAIL, dependsOn missing migration '20260513_dcc_base_schema.sql' for migrationId '20260617_dcc_browser_performance_indexes'`

## GREEN

`GREEN: python -X utf8 script\release\run-release-migration-policy-gate.py --sql-root sql\mysql -> PASS, status=passed, migrationCount=147`

## Verification

- 首行元数据改为 `dependsOn=20260513_dcc_base_schema`。
- `release_migration_manifest.py` 使用 `path.stem` 作为 `migrationId`，因此依赖 ID 不带 `.sql` 后缀。

## Blockers

- 无剩余阻塞。
