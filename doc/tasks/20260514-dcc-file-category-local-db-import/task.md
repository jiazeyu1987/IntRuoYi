# Task: DCC file category local DB import

## Goal

Populate DCC file categories by directly reading the local IntAuth SQLite database with tools, while keeping the current DCC system code completely decoupled from IntAuth runtime integration.

## Scope

- Backend repository only.
- Remove the recently added runtime IntAuth coupling code from DCC.
- Import IntAuth file-category data into the current DCC runtime database with local tools.
- Preserve the current DCC frontend and backend contracts after decoupling.
- Do not introduce new runtime HTTP calls, shared tokens, or service-level IntAuth dependencies.

## Previous Task Check

- Previous backend task: `doc/tasks/20260514-dcc-file-category-intauth-sync/task.md`
- Status before this task: completed, but superseded by a newer user instruction that explicitly rejects runtime IntAuth coupling.
- Impact: this task must replace that runtime integration with a pure local-data import approach.

## Milestones

- [x] M1: Confirm the previous backend task status and create new task documentation before changing production files.
- [x] M2: Inspect current DCC file-category runtime data and identify a reliable local database access path.
- [x] M3: Record BDD and RED evidence for decoupled local import plus runtime-coupling removal.
- [x] M4: Remove the recently added runtime IntAuth coupling code from DCC.
- [x] M5: Import IntAuth file categories into the current DCC database and verify the resulting data.
- [x] M6: Run scoped verification, update evidence, and commit only this task's changes.

## Expected Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryMapperTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Direct database verification showing DCC `dcc_file_category` rows include the imported IntAuth file-category names.

## Current Status

Completed. IntAuth active file categories were read directly from `D:\ProjectPackage\Int\IntAuth\data\auth.db`, 48 missing categories were imported into DCC runtime table `dcc_file_category`, and `DccFileCategoryAdminServiceImpl` was restored to local-only list loading without runtime IntAuth calls.

## Blocker And Impact

- Blocker: none for the file-category scope.
- Impact: the DCC runtime database now contains the imported categories. A separate uncommitted IntAuth-based approval-position sync workstream still exists in this worktree and was intentionally left untouched because it is outside the file-category scope and may belong to another in-progress task.

## Final Verification Result

- `docker exec int-ruoyi-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 -N -B ruoyi-vue-pro -e "SELECT COUNT(1) FROM dcc_file_category WHERE deleted = 0;"`
- `docker exec int-ruoyi-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 -N -B ruoyi-vue-pro -e "SELECT code, name FROM dcc_file_category WHERE name IN ('包装设计','说明书','产品技术要求','生产许可/备案资料汇编') ORDER BY sort ASC;"`
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryMapperTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Completion Status

- Backend commit: `5762cf4304` `任务: 通过本地库导入DCC文件类别`
