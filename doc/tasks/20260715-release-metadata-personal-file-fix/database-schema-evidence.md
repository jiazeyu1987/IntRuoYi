# Database Schema Evidence

## Goal

Unblock code-only release migration manifest generation by making 20260714 SQL migration metadata explicit and dependency identifiers valid.

## Engine And Migration Tool

- Database engine: MySQL-compatible IntRuoyi release SQL.
- Migration tooling: `script/release/run-release-migration-policy-gate.py` and release package manifest generation.

## Changes

- Added release metadata to `20260714_dcc_personal_file_decommission.sql`.
- Normalized `dependsOn` values to migration IDs without `.sql` suffixes in four 20260714 migrations.
- Added regression coverage for personal-file metadata and generic `.sql` suffix detection.

## Data Safety

- No destructive data operation was added by this task.
- Existing SQL intent is unchanged; only release metadata and dependency identifiers changed.
- `20260714_bpm_category_seed_fix.sql` remains `type=data`, so code-only release filtering can skip business data work as designed.

## Rollback

Revert the backend commit if metadata normalization causes an unexpected release manifest issue; no database writes have been performed by this fix.

## Verification

- RED: focused personal-file metadata test failed before SQL header repair.
- RED: full migration policy gate failed on `.sql` dependency suffixes.
- GREEN: `python -X utf8 -m pytest script/tests/test_dcc_personal_file_decommission.py script/tests/test_release_migration_metadata.py -q` -> `6 passed`.
- GREEN: `python -X utf8 script/release/run-release-migration-policy-gate.py --sql-root sql/mysql --output doc/tasks/20260715-release-metadata-personal-file-fix/migration-policy-gate.json` -> `status=passed`, `migrationCount=297`.
