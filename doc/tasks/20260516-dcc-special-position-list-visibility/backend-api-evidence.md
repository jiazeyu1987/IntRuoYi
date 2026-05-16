# Backend API Evidence

## Scope

- Runtime contract: `GET /dcc/approval-positions`

## Contract

- Visible rows include:
  - active imported IntAuth positions (`source = INTAUTH:<id>`)
  - active fixed local positions `900333 / 900334`
- Fixed local display names:
  - `900333 -> 部门负责人`
  - `900334 -> 部门授权代表`

## Validation

- No new API endpoint is introduced.
- Existing IntAuth import path remains unchanged.
- Unrelated local seed rows must remain excluded.

BDD: 岗位分配页显示固定本地岗位 -> Given local MySQL already contains active fixed岗位 `900333 / 900334` / When the frontend requests `GET /dcc/approval-positions` / Then the response includes these two岗位 with user-facing names `部门负责人` and `部门授权代表`.

BDD: IntAuth 迁移岗位仍保持可见 -> Given imported IntAuth岗位 already exist locally / When the岗位列表接口返回可见岗位 / Then the imported `INTAUTH:*` rows remain visible and keep their current behavior。

BDD: 其他本地测试种子仍被排除 -> Given local test seed rows such as `source='E2E'` may exist / When the岗位列表接口返回可见岗位 / Then unrelated local seed rows remain hidden and are not accidentally exposed.

RED: targeted service expectation before the change -> FAIL, `getPositionList()` still filtered strictly by `source=INTAUTH:*` and dropped the two fixed local岗位.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-dcc -Dtest=DccApprovalPositionAdminServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS.

GREEN: live runtime API verification -> PASS, `GET /dcc/approval-positions` now returns `totalCount=33` and includes:
  - `900333 -> 部门负责人`
  - `900334 -> 部门授权代表`

## Verification

- Unit/service verification passed on `DccApprovalPositionAdminServiceImplTest`.
- Live backend jar was rebuilt and restarted with `INTERNAL_SERVICE_TOKEN=intkb-local-internal-token`.
- Live local MySQL names for `900333 / 900334` were updated and re-read successfully.
- Live `GET /dcc/approval-positions` includes both fixed local roles while still returning imported IntAuth roles.

## Blockers

- No blocker remains for the scoped岗位分配 list visibility fix.
- This task intentionally does not change broader local position lifecycle semantics beyond exposing the two fixed roles in the list.
