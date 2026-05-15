# Backend API Evidence: DCC 文件类别自动派生四层审批矩阵

## Scope

- Added category approval-matrix APIs:
  - `GET /dcc/file-categories/{categoryId}/matrix`
  - `PUT /dcc/file-categories/{categoryId}/matrix`
  - `POST /dcc/file-categories/import-intauth-matrix`
- Updated route preview and route response payloads so DCC can expose candidate position collections.
- Updated controlled-file workflow and route-preview behavior to support derived fixed four-stage approval semantics.

## Contract

- Matrix read/write contract:
  - `categoryId`
  - `routeVersionNo`
  - `effectiveTime`
  - `remark`
  - `signoffPositionIds`
  - `approvalPositionIds`
- Route preview contract now returns:
  - `candidateSourceType`
  - `candidateSourceIds`
  - `approvalMode`
  - `resolvedUserIds`

## Validation

- Stage 1 and stage 4 require the fixed DCC position `文控`.
- Stage 2 requires one or more signoff positions and resolves to all-required approval mode.
- Stage 3 requires exactly two approval positions and resolves to any-one approval mode.
- Missing or inactive positions fail fast with explicit blockers.

BDD: 文件类别自动派生固定四层路线 -> Given 一个启用的 DCC 文件类别已经配置审批矩阵 and 本地存在 DCC 审批岗位 `文控` / When 管理员预览或提交该类别的受控文件路线 / Then 系统固定派生 `文控审核 -> 审核会签 -> 批准 -> 文控批准` 四层路线。

BDD: 第二层审核会签必须全部同意 -> Given 文件类别矩阵第二层配置了多个审核会签 DCC 角色 / When 只部分人员完成审批 / Then 文件不得提前推进到第三层。

BDD: 第三层批准任一通过即可推进 -> Given 文件类别矩阵第三层配置了两个批准 DCC 角色 / When 任意一个批准通过 / Then 文件推进到第四层。

BDD: 派生前置缺失必须失败 -> Given 文控岗位缺失或矩阵岗位无效 / When 预览、保存矩阵或提交文件 / Then 后端返回精确 blocker，而不是回退到默认路线。

RED: live `POST /admin-api/dcc/file-categories/import-intauth-matrix` -> FAIL, returned `Category approval matrix references an inactive or missing DCC position`, which proves the seed import fails fast when current local position master data cannot satisfy matrix references.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccCategoryApprovalMatrixAdminServiceImplTest,DccApprovalRouteAdminServiceImplTest,DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, 40 targeted DCC matrix/route/workflow tests green.

## Verification

- Matrix admin service tests: PASS
- Route admin service tests: PASS
- Controlled-file workflow tests: PASS
- Live matrix seed import blocker stays explicit and actionable instead of silent fallback.

## Blockers

- Live `import-intauth-matrix` currently requires the local DCC position master data to cover all seeded matrix position names; the current blocker is precise and expected.
