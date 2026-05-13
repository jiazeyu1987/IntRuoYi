# Scope

- Directory tree visibility for browser and admin users
- Controlled-file page query visibility for browser-style reads
- Preservation of requester-owned my-file reads

## Contract

- `/dcc/directories/tree` must honor current-user visibility for ordinary users while preserving full visibility for DCC directory-management users.
- Controlled-file page queries used by the browser must be limited to the caller's query-authorized directories.
- Requester-owned my-file queries must keep returning the submitter's own records even if directory query rules do not include that directory.

## Validation

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccDirectoryAdminServiceImplTest,DccDirectoryAccessPermissionServiceTest,DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS

## BDD:

- 普通用户只看到有 query 权限的目录树
- 管理员仍可看到全量目录树
- 受控文件分页对 browser 风格查询执行目录权限过滤
- 提交人查看我的文件不受目录 query 限制误伤

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccDirectoryAdminServiceImplTest,DccDirectoryAccessPermissionServiceTest,DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, query-visible directory trees and browser-style page permission filtering were not implemented yet.

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccDirectoryAdminServiceImplTest,DccDirectoryAccessPermissionServiceTest,DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence doc/tasks/20260513-dcc-v1-backend-browser-permission-contract/backend-api-evidence.md` -> PASS

## Verification

- Added browser-permission contract behavior in:
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/directory/DccDirectoryAccessPermissionService.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/directory/DccDirectoryAccessPermissionServiceImpl.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/directory/DccDirectoryAdminService.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/directory/DccDirectoryAdminServiceImpl.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/directory/DccDirectoryController.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/controller/admin/directory/vo/DccDirectoryRespVO.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileWorkflowService.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileWorkflowServiceImpl.java`
  - `yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/mysql/file/DccControlledFileMapper.java`
- Added targeted tests:
  - `DccDirectoryAccessPermissionServiceTest`
  - updated `DccDirectoryAdminServiceImplTest`
  - updated `DccControlledFileWorkflowServiceImplTest`
- Current contract after this slice:
  - ordinary users only see query-visible directory branches
  - directory-management users still see all enabled directories
  - browser-style controlled-file page reads are limited to query-visible directories
  - my-file requests using requesterId equal to current user are not incorrectly filtered out

## Blockers

- None at task start.
