# Scope

- DCC backend file category list synchronization from IntAuth
- IntAuth internal contract consumption for `/internal/quality-system/file-categories`
- Preservation of existing DCC local governance records during sync

## Contract

- `/dcc/file-categories` must surface categories sourced from IntAuth.
- The DCC backend must preserve existing local governance data when a same-name category already exists locally.
- Missing IntAuth client configuration must fail fast with an explicit backend error.
- The implementation must not add fallback data sources, silent downgrade, or mock-success behavior.

## Validation

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryAdminServiceImplTest,DccIntAuthFileCategoryClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `git diff --check -- yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/enums/ErrorCodeConstants.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccFileCategoryAdminServiceImpl.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthFileCategoryClient.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthFileCategoryClientImpl.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthProperties.java yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/category/DccFileCategoryAdminServiceImplTest.java yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthFileCategoryClientImplTest.java yudao-server/src/main/resources/application-local.yaml doc/tasks/20260514-dcc-file-category-intauth-sync/task.md doc/tasks/20260514-dcc-file-category-intauth-sync/execution-log.md doc/tasks/20260514-dcc-file-category-intauth-sync/backend-api-evidence.md` -> PASS

## BDD:

- DCC category list absorbs IntAuth file categories.
- Existing DCC category governance survives IntAuth sync.
- Removed IntAuth categories are explicitly disabled in DCC.
- Missing IntAuth client configuration fails fast.

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryAdminServiceImplTest,DccIntAuthFileCategoryClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL before implementation, because the DCC backend still lacked `DccIntAuthFileCategoryClient`, `DccIntAuthProperties`, `DccIntAuthFileCategoryClientImpl`, and the explicit IntAuth sync error codes referenced by the tests.

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryAdminServiceImplTest,DccIntAuthFileCategoryClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `git diff --check -- yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/enums/ErrorCodeConstants.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccFileCategoryAdminServiceImpl.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthFileCategoryClient.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthFileCategoryClientImpl.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthProperties.java yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/category/DccFileCategoryAdminServiceImplTest.java yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthFileCategoryClientImplTest.java yudao-server/src/main/resources/application-local.yaml doc/tasks/20260514-dcc-file-category-intauth-sync/task.md doc/tasks/20260514-dcc-file-category-intauth-sync/execution-log.md doc/tasks/20260514-dcc-file-category-intauth-sync/backend-api-evidence.md` -> PASS

## Verification

- The DCC backend now calls IntAuth `GET /internal/quality-system/file-categories` through a dedicated client that validates config and payload instead of silently continuing on bad input.
- `DccFileCategoryAdminServiceImpl#getCategoryList()` keeps the existing frontend contract while synchronizing new IntAuth categories into local `dcc_file_category`.
- Same-name local categories are adopted instead of duplicated, so DCC governance records stay attached.
- Previously mapped IntAuth categories that no longer appear in the active source list are explicitly disabled.
- No frontend code change is required because all DCC category consumers already read `/dcc/file-categories`.

## Blockers

- Runtime verification precondition not yet satisfied in the current shell: `INTERNAL_SERVICE_TOKEN` is blank.
