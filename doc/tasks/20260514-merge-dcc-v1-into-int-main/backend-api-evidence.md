# Backend API Evidence: Merge DCC backend history into int_main

## Scope

- Verified the original direct-merge blocker on clean committed `feature/dcc-v1-backend` history.
- Completed the missing-source gap with a dedicated source-branch commit.
- Integrated the safe DCC history into `int_main` by cherry-picking the compile-clean sequence while skipping the rejected IntAuth runtime sync commits.

## Verification

- RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\tmp-dcc-feature-clean\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryMapperTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Result: FAIL, committed `feature/dcc-v1-backend` history was still missing DCC source files.
  - Missing-source examples from compiler output:
    - `yudao-module-dcc/.../DccControlledFileMasterDO`
    - `yudao-module-dcc/.../DccFileCategoryDistributionRuleDO`
    - `yudao-module-dcc/.../DccControlledFileDistributionMapper`
    - `yudao-module-dcc/.../DccControlledFileMasterStatusEnum`
- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc clean compile -DskipTests`
  - Result: PASS after `bbdc00de5c` committed the missing DCC source set.
- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc clean compile -DskipTests`
  - Result: PASS on real `int_main` after cherry-picking the safe DCC history and adding the minimal local error-code patch.
- GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccFileCategoryMapperTest,DccCategoryPermissionAdminServiceImplTest,DccControlledFileWorkflowServiceImplTest,DccControlledFileFinalizationServiceImplTest,DccControlledFileQueryServiceTest,DccControlledFileTaskActionApiTest,DccTrainingAssignmentAckServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Result: PASS, 47 tests passed on real `int_main`.
