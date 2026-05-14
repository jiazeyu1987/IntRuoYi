# Execution Log: DCC approval positions sync from IntAuth

BDD: DCC 岗位列表同步 IntAuth 岗位 -> Given IntAuth internal quality-system positions returns active positions, When DCC requests approval positions, Then the local DCC position list is synchronized from IntAuth and returned without fallback to seed-only data.

BDD: 同名本地岗位保留 DCC 分配信息 -> Given a local DCC position already has assignments, When an IntAuth position with the same name is synchronized, Then DCC reuses the local row so assignments and route references remain attached.

BDD: IntAuth 同步配置缺失时快速失败 -> Given `yudao.dcc.int-auth.internal-service-token` is missing, When DCC tries to synchronize approval positions, Then the backend fails with an explicit config-missing error instead of silently returning local seed positions.

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccApprovalPositionAdminServiceImplTest,DccIntAuthPositionClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, test compile could not find `DccIntAuthPositionClient`, `DccIntAuthPositionClientImpl`, or the new IntAuth position sync error codes.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccApprovalPositionAdminServiceImplTest,DccIntAuthPositionClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, 9 tests passed and proved IntAuth-backed position sync, same-name adoption, hidden local seed filtering, mapped-position disablement, and fail-fast invalid/config-missing behavior.
