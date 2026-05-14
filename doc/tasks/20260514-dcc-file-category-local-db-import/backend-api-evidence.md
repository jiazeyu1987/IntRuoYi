# Scope

- Remove DCC runtime IntAuth coupling code
- Import IntAuth file-category data into DCC runtime storage with local tools only

## Contract

- Current DCC code must not depend on IntAuth runtime HTTP endpoints or tokens.
- DCC file categories must exist in local DCC runtime data after the import.
- The task must fail fast if the DCC runtime database cannot be accessed.

## Validation

- `docker exec int-ruoyi-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 -N -B ruoyi-vue-pro -e "SELECT COUNT(1) FROM dcc_file_category WHERE deleted = 0;"` -> PASS, returned `49`
- `docker exec int-ruoyi-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 -N -B ruoyi-vue-pro -e "SELECT code, name FROM dcc_file_category WHERE name IN ('包装设计','说明书','产品技术要求','生产许可/备案资料汇编') ORDER BY sort ASC;"` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryMapperTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS

## BDD:

- DCC file categories are imported without runtime IntAuth coupling.
- DCC backend no longer carries runtime IntAuth integration code.

## RED:

- User rejected the previous runtime IntAuth integration approach and required local tool-driven DB import with no file-category runtime IntAuth dependency.
- Direct host `pymysql` login to DCC MySQL failed, so host-side DB write was blocked until the verified container-local `mysql` path was used.

## GREEN:

- Active IntAuth file categories were read directly from `D:\ProjectPackage\Int\IntAuth\data\auth.db`.
- `48` missing file categories were inserted into DCC runtime table `dcc_file_category`.
- File-category runtime IntAuth sync code was removed from `DccFileCategoryAdminServiceImpl`.
- `DccFileCategoryMapperTest` passed after the file-category service was restored to local-only behavior.

## Verification

- DCC runtime table now contains imported file categories from the local IntAuth SQLite database.
- The file-category service no longer performs runtime IntAuth synchronization.
- No current-system code change was made to introduce a new IntAuth dependency for the file-category path.
- A separate uncommitted approval-position IntAuth sync workstream remains in this worktree and was intentionally not modified in this task.
- Task commit: `5762cf4304` `任务: 通过本地库导入DCC文件类别`

## Blockers

- None for the file-category scope after switching to container-local MySQL access.
