# Backend API Evidence: Merge DCC IntAuth position sync into int_main

## Scope

- Added IntAuth position-sync error codes to the `int_main` DCC module.
- Added the IntAuth DCC config validation path and position-sync client on `int_main`.
- Updated the DCC approval-position admin service to synchronize from IntAuth and hide unmapped local seed rows.
- Added focused regression tests for the position-sync service and IntAuth client.
- Added local runtime config keys for `yudao.dcc.int-auth`.

## Verification

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc clean compile -DskipTests`
  - Result: PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccApprovalPositionAdminServiceImplTest,DccIntAuthPositionClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Result: PASS with 9/9 tests green
