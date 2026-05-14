# Backend API Evidence: DCC approval positions sync from IntAuth

## Scope

- Added an IntAuth-backed DCC approval-position client against `/internal/quality-system/positions`.
- Updated DCC approval-position list loading to synchronize local rows from IntAuth before returning the list.
- Preserved existing local assignment rows by reusing same-name local positions instead of replacing their primary keys.
- Kept the existing `/dcc/approval-positions` controller contract unchanged for the frontend.

## Verification

- RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccApprovalPositionAdminServiceImplTest,DccIntAuthPositionClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Result: FAIL at test compile because the IntAuth position client and position sync error codes did not exist yet.
- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccApprovalPositionAdminServiceImplTest,DccIntAuthPositionClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Result: PASS with 9/9 tests green.
  - Coverage highlights:
    - sync creates new IntAuth-backed DCC positions when no local row exists
    - sync adopts same-name local rows and preserves assignment bindings
    - sync disables mapped positions removed from IntAuth
    - list output hides unmapped local seed positions so DCC displays IntAuth-sourced positions only
    - client fails fast on missing token and invalid payload
