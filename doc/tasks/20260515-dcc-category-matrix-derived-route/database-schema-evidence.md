# Database Schema Evidence: DCC 文件类别自动派生四层审批矩阵

## Data

- Category route nodes now persist candidate position collections through `candidate_source_ids`.
- Controlled-file route snapshots persist the same candidate position collections so submit-time state is frozen.
- Route preview payload and route response payload expose the stored candidate position collections.

## Migration

- Schema support is carried by the existing DCC runtime schema repair SQL in the worktree.
- Test schema was updated so DCC unit tests can persist and read the category matrix / route preview fields.

## Safety

- Matrix save validates:
  - fixed `文控` position exists and is active
  - signoff positions are not empty
  - approval positions count is exactly 2
  - referenced positions are active and present
- Workflow preview and submit fail fast if a fixed-stage route cannot be derived.

## Rollback

- If the matrix-derived route feature is rolled back, the added matrix endpoints and candidate position collection fields should be removed together; partial rollback would leave frontend and backend contracts inconsistent.

BDD: 文件类别自动派生固定四层路线 -> Given 一个启用的 DCC 文件类别已经配置审批矩阵 and 本地存在 DCC 审批岗位 `文控` / When 管理员预览或提交该类别的受控文件路线 / Then 系统固定派生四层路线并冻结候选岗位集合。

BDD: 派生前置缺失必须失败 -> Given 文控岗位缺失或矩阵岗位无效 / When 保存矩阵、预览或提交文件 / Then 后端以显式 blocker 失败。

RED: live `POST /admin-api/dcc/file-categories/import-intauth-matrix` -> FAIL, seed import rejected missing/inactive position references, proving schema-backed validation is active.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccCategoryApprovalMatrixAdminServiceImplTest,DccApprovalRouteAdminServiceImplTest,DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS.

## Verification

- DCC matrix admin service tests verify schema-backed persistence and validation.
- DCC route admin service tests verify route preview contract changes.
- DCC controlled-file workflow tests verify snapshot freezing of candidate position collections.

## Blockers

- No schema blocker remains for the code path itself; only live seed import depends on local position-master completeness.
