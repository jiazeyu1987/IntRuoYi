# Database Schema Evidence: 工艺路线工序对应工序设置主数据

## Data Change Goal and Affected Entities

- Goal: 按 `tenant_id + code` 编码优先规则，将全部有效 `mes_pro_route_process.process_id` 统一对应到 `mes_pro_process` 的规范工序主数据。
- Affected entities: `mes_pro_route_process`、`mes_pro_process`。

## Database Engine and Migration Tool

- Engine: MySQL 8.x，本机容器 `int-ruoyi-mysql`。
- Migration tool: 手工 SQL migration under `sql/mysql/`，带 fail-fast 预检和事务保护。

## Schema, Migration, Fixture, Seed, Index, or Constraint Changes

- 新增数据对齐 SQL：`sql/mysql/20260709_mes_route_process_master_alignment.sql`。
- 不新增表、字段、索引、fixture 或 seed。

## Data Safety Analysis

- 仅更新有效 `mes_pro_route_process` 的 `process_id`，不删除、不软删、不修改 `mes_pro_process`。
- 若存在空 `process_id`、断链、同编码不同名称、规范工序选择失败，SQL 使用 `SIGNAL SQLSTATE '45000'` 阻塞并回滚。
- 规范工序规则：同一 `tenant_id + code` 下，若名称一致，选择最小 `id`；若名称不一致，阻塞。

## Rollback or Recovery Plan

- 执行前生成受影响行预览；SQL 在临时表中保留旧 `process_id`。
- 如需回滚，可按执行前预览或数据库备份将受影响 `mes_pro_route_process.id` 更新回旧 `process_id`。
- 本任务不涉及生产服务器；若后续推广，必须先在测试服备份后执行。

## BDD Scenarios

- BDD: 多路线工序统一对应 -> Given 同一工序编码存在多个工序主数据记录 / When 执行数据对应脚本 / Then 所有工艺路线关系统一指向该编码的规范工序记录。
- BDD: 全部路线范围 -> Given 多条工艺路线均包含同一编码工序 / When 执行数据对应脚本 / Then 所有路线下该编码工序均完成对应。
- BDD: 编码冲突阻塞 -> Given 同一编码存在多个不同工序名称 / When 执行数据对应脚本 / Then 脚本失败并输出冲突，不更新关系表。
- BDD: 缺少编码来源阻塞 -> Given 工艺路线工序关系没有有效 process_id 且无法取得编码 / When 执行数据对应脚本 / Then 脚本失败并说明缺少前置数据。

## RED Command and Expected Failure

- RED: `python -X utf8 -m pytest script/tests/test_mes_route_process_alignment_sql.py -q` -> FAIL，缺少 `sql/mysql/20260709_mes_route_process_master_alignment.sql`。

## GREEN Command and Passing Result

- GREEN: `python -X utf8 -m pytest script/tests/test_mes_route_process_alignment_sql.py -q` -> PASS，5 tests。
- GREEN: `mvn.cmd -pl yudao-module-mes "-Dtest=MesProProcessServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，5 tests。

## Migration Verification

- GREEN: local-db-preflight -> PASS，有效关系 421 条，空 `process_id` 0 条，断链 0 条，同编码不同名称冲突 0 个，待归一 18 条。
- GREEN: local-db-apply -> PASS，SQL 预览 rows_to_update 18，实际 updated_rows 18。
- GREEN: local-db-post-verify -> PASS，有效关系 421 条，空 `process_id` 0 条，断链 0 条，待归一 0 条。
- Evidence files: `route-process-alignment-preview.tsv`、`route-process-alignment-post-verify.tsv`。

## Blockers

- None.
- GREEN: database evidence validation -> PASS。
- GREEN: closeout preview -> PASS，delete/blocked/warnings 均为 `<none>`。
- GREEN: git-stage-boundary -> PASS，暂存区仅包含本任务任务文档、SQL、SQL 契约测试、证据 TSV 与本任务请求日志条目。
