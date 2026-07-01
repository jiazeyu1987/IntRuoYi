# 数据库变更证据：DCC 文件查阅矩阵分类解析

## Data Change Goal

修复 `20260613_dcc_file_view_matrix_seed.sql` 在目标库同时存在历史同名分类和矩阵编码分类时的误判。新的解析规则为：优先使用 `DCC_FVM_*` 编码分类；仅在编码分类不存在时复用唯一同名历史分类；真正的多编码或多同名冲突继续 fail fast。

## Affected Entities

- `dcc_file_category`
- `dcc_controlled_file`
- `dcc_file_view_matrix_*` seed 相关访问规则和目录绑定
- `infra_release_migration`

## Database Engine And Migration Tool

- Database engine: MySQL 8.0
- Migration path: repository SQL under `sql/mysql`, executed by `publish-int-ruoyi.ps1` required SQL release workflow.

## Schema / Seed Changes

- No schema column or index change.
- Seed logic change only:
  - Adds `tmp_dcc_file_view_matrix_category_code_match`
  - Adds `tmp_dcc_file_view_matrix_category_name_match`
  - Changes ambiguity detection to prefer code matches over legacy name matches.
  - Keeps unique legacy-name reuse when no code match exists.

## Data Safety Analysis

- No production data was manually edited during diagnosis or fix.
- Existing coded matrix categories are preserved and selected deterministically.
- Existing legacy categories are preserved and only used when no coded category exists.
- If multiple coded rows exist, or multiple legacy rows exist with no coded row, the SQL still blocks with bounded `SIGNAL`.

## Rollback / Recovery Plan

- Code rollback: revert this SQL/test commit and rebuild a new releaseTag.
- Data rollback: not applicable for this code change because it does not manually mutate live data outside the required SQL workflow.
- If release SQL fails again, keep the failed operation as evidence, inspect target data read-only, and fix SQL contract rather than changing production rows manually.

## BDD Scenarios

- BDD: code-first category resolution -> Given 正式库存在历史同名分类和新矩阵编码分类 / When 执行 DCC 文件查阅矩阵 seed SQL / Then SQL 使用编码分类作为稳定解析结果，不把历史同名分类计入歧义失败。
- BDD: legacy unique category reuse -> Given 目标库没有矩阵编码分类但存在唯一历史同名分类 / When 执行 DCC 文件查阅矩阵 seed SQL / Then SQL 复用该唯一分类并保持幂等。
- BDD: true category ambiguity still fails -> Given 目标库存在多个编码分类或无编码分类且存在多个同名分类 / When 执行 DCC 文件查阅矩阵 seed SQL / Then SQL fail fast 并输出 128 字符以内的 SIGNAL 信息。

## RED Evidence

- RED: `python -m pytest script/tests/test_dcc_view_matrix_message_text_sql.py -q` -> FAIL, expected reason=SQL lacks code-first category resolution for legacy duplicate names.

## GREEN Evidence

- GREEN: `python -m pytest script/tests/test_dcc_view_matrix_message_text_sql.py -q` -> PASS.
- GREEN: `python -X utf8 script/release/run-release-migration-policy-gate.py --sql-root sql/mysql` -> PASS.
- GREEN: `python -X utf8 tool/verify_tdd_compliance.py --repo D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro --task-dir doc/tasks/20260701-fix-dcc-fvm-category-legacy-duplicates --paths ...` -> PASS.

## Migration Verification

- Migration policy gate passed with `migrationCount=236`.
- The changed SQL keeps `release-migration` metadata and existing `allowedEnvironments=test,backup,prod`.

## Blockers

- Prior blocker: promote-prod for `release-20260701-1720-signal-syntax-fix-v2` failed on `DCC_FILE_VIEW_MATRIX_CATEGORY_PRECHECK_FAILED`.
- Current fix blocker: none after targeted verification; next step is commit and rebuild a new releaseTag from clean release worktrees.
