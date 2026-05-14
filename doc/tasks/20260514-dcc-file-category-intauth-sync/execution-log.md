# Execution Log: DCC file categories sync from IntAuth

BDD: DCC category list absorbs IntAuth file categories -> Given IntAuth internal quality-system file categories are available through the authenticated internal contract / When DCC reads its category list / Then DCC synchronizes those categories into its local category table and returns them through `/dcc/file-categories` without fallback to mock or placeholder data.

BDD: Existing DCC category governance survives IntAuth sync -> Given DCC already has a local category with governance data and the same business category name exists in IntAuth / When DCC synchronizes file categories / Then DCC reuses the existing local category record instead of creating a duplicate so bindings, permissions, routes, distribution, and training rules remain attached.

BDD: Removed IntAuth categories are explicitly disabled in DCC -> Given a DCC category is already mapped to IntAuth but the category is no longer returned by IntAuth / When DCC synchronizes file categories / Then DCC disables the mapped local category instead of silently keeping it active.

BDD: Missing IntAuth client configuration fails fast -> Given the DCC backend has no configured IntAuth internal token or base URL / When DCC tries to synchronize file categories / Then the request fails with an explicit configuration error and does not silently fall back to stale local-only data.

## Evidence

- M1: Completed. Previous backend task `doc/tasks/20260513-dcc-v1-backend-workflow-id-generation-fix/task.md` is completed.
- M2: Completed. This task document, execution log, and backend evidence file were created before production code changes.
- M3:
  - RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryAdminServiceImplTest,DccIntAuthFileCategoryClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, test compile reported the exact missing production pieces for this task: `DccIntAuthFileCategoryClient`, `DccIntAuthProperties`, `DccIntAuthFileCategoryClientImpl`, and the new explicit IntAuth sync error codes.
- M4:
  - GREEN: added `DccIntAuthProperties`, `DccIntAuthFileCategoryClient`, and `DccIntAuthFileCategoryClientImpl` so DCC can call IntAuth's internal file-category contract with explicit config validation and response validation.
  - GREEN: `DccFileCategoryAdminServiceImpl#getCategoryList()` now synchronizes IntAuth categories into `dcc_file_category` before returning the list, reuses same-name local categories, and disables missing mapped categories without changing the frontend response shape.
  - GREEN: `yudao-server/src/main/resources/application-local.yaml` now defines the local IntAuth base URL and reads the shared internal token from `INTERNAL_SERVICE_TOKEN`.
- M5:
  - GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryAdminServiceImplTest,DccIntAuthFileCategoryClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
  - GREEN: `git diff --check -- yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/enums/ErrorCodeConstants.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccFileCategoryAdminServiceImpl.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthFileCategoryClient.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthFileCategoryClientImpl.java yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthProperties.java yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/category/DccFileCategoryAdminServiceImplTest.java yudao-module-dcc/src/test/java/cn/iocoder/yudao/module/dcc/service/category/DccIntAuthFileCategoryClientImplTest.java yudao-server/src/main/resources/application-local.yaml doc/tasks/20260514-dcc-file-category-intauth-sync/task.md doc/tasks/20260514-dcc-file-category-intauth-sync/execution-log.md doc/tasks/20260514-dcc-file-category-intauth-sync/backend-api-evidence.md` -> PASS
- M6:
  - GREEN: frontend reassessment completed. Because `/dcc/file-categories` response shape is unchanged and existing DCC pages already read from this endpoint, no frontend code change is required for this task.
  - PREREQ: runtime sync still requires `INTERNAL_SERVICE_TOKEN` to be present before starting the DCC backend.
