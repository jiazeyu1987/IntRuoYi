# Database Schema Evidence: DCC 文件类别自动派生四层审批矩阵

- RED:
  - Command: `mvn --% -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccCategoryApprovalMatrixAdminServiceImplTest,DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Result: FAIL, the new matrix contract and `candidate_source_ids` persistence model were still missing.
- GREEN:
  - Command: `mvn --% -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccCategoryApprovalMatrixAdminServiceImplTest,DccApprovalRouteAdminServiceImplTest,DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Result: PASS
- Delivered schema changes:
  - `dcc_category_approval_route_node` adds `candidate_source_ids`
  - `dcc_controlled_file_route_snapshot` adds `candidate_source_ids`
  - runtime repair backfills old `candidate_source_id` into `candidate_source_ids`
  - runtime repair forces `MATRIX_APPROVAL` legacy rows to `approve_method=ANY`, `require_all_approvals=0`
- Seed support:
  - bundled resource `yudao-module-dcc/src/main/resources/seeds/dcc-category-approval-matrix.json`
  - import service resolves category code plus DCC position names and fails fast on missing positions
