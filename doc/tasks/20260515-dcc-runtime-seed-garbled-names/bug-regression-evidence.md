# Bug Regression Evidence: DCC runtime 种子中文名称乱码修复

## Bug Summary And Expected Behavior

- Bug summary: the real DCC runtime seed records currently return question-mark names in the backend API and render garbled rows in DCC directory management.
- Expected behavior: runtime seed directories and the related runtime category should render readable simplified Chinese names.

## Reproduction Command Or Path

- Regression command:
  - `python doc\tasks\20260515-dcc-runtime-seed-garbled-names\scripts\check_dcc_runtime_seed_names.py`
- Real user path:
  - `http://127.0.0.1:8081/dcc/controlled-file/directories`

## Root Cause

- The DCC directory page rendered garbled names because the backend API returned runtime seed records whose `name` values had already been persisted as literal question marks in MySQL.
- Table and connection charsets were both `utf8mb4`, so the corruption did not happen during read/serialize.
- The original Chinese labels were not recoverable from the database rows, so readable replacements had to be restored from the stable seed code semantics.

## Regression Test Added Or Updated

- Added `doc/tasks/20260515-dcc-runtime-seed-garbled-names/scripts/check_dcc_runtime_seed_names.py` to fail when the tracked runtime seed rows still contain `?`.

## RED Command And Expected Failure

RED: `python doc\tasks\20260515-dcc-runtime-seed-garbled-names\scripts\check_dcc_runtime_seed_names.py` -> FAIL, expected because the runtime seed names were still `DCC???????`, `??PDF??`, and `????????`.

## GREEN Command And Passing Result

GREEN: `python doc\tasks\20260515-dcc-runtime-seed-garbled-names\scripts\check_dcc_runtime_seed_names.py` -> PASS, after applying `sql/mysql/20260515_dcc_runtime_seed_name_fix.sql` the runtime seed names became readable Chinese.

## Verification

- Live local database rows now read:
  - `DCC_RUNTIME_ROOT` -> `DCC运行时根目录`
  - `DCC_RUNTIME_PDF` -> `运行时PDF目录`
  - `DCC_RUNTIME_CATEGORY` -> `运行时文件类别`
- The real page at `http://127.0.0.1:8081/dcc/controlled-file/directories` now renders readable Chinese names instead of question marks.

## Risk And Regression Scope

- Scope: DCC runtime seed records in `dcc_file_directory` / `dcc_file_category`, plus the tracked SQL fix used to persist the correction.
- Risk: low to medium, limited to seed data names shown in DCC governance UI.

## Blockers And Follow-Up Actions

- No remaining blocker for the local runtime page.
- Follow-up note: the exact original Chinese labels were already lost in the database, so the SQL fix restores readable code-aligned names instead of claiming byte-perfect historical recovery.
