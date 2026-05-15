# Backend API Evidence: DCC 文件类别自动派生四层审批矩阵

- GREEN:
  - Command: `mvn --% -pl yudao-module-dcc -Dtest=DccBaseSchemaTest,DccCategoryApprovalMatrixAdminServiceImplTest,DccApprovalRouteAdminServiceImplTest,DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Result: PASS
- Backend contract changes:
  - `GET /dcc/file-categories/{categoryId}/matrix`
  - `PUT /dcc/file-categories/{categoryId}/matrix`
  - `POST /dcc/file-categories/import-intauth-matrix`
  - `GET /dcc/approval-routes` remains read-only and now returns stage `candidateSourceIds`
  - `POST /dcc/approval-routes/preview` now returns stage `candidateSourceType + candidateSourceIds + resolvedUserIds`
- Workflow changes:
  - submit freezes each stage's candidate position collection and resolved user ids
  - process start writes `PROCESS_APPROVE_USER_SELECT_ASSIGNEES`
  - approval task submit writes `nextAssignees` for downstream fixed stages
