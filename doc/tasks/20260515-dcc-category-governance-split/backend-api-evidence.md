## Scope

- Added an idempotent SQL patch for the DCC governance tab split menu.
- No backend API contract or business data model was changed in this task.
- Applied the same menu updates to the local runtime database for real frontend verification.

## Contract

- New menu path: `controlled-file/distribution`
  - component: `dcc/controlled-file/distribution/index`
  - component name: `DccControlledFileDistribution`
- New menu path: `controlled-file/training`
  - component: `dcc/controlled-file/training/index`
  - component name: `DccControlledFileTraining`
- Existing DCC menu paths remain unchanged.

## Validation

- Uses a standalone SQL patch file rather than mutating existing backend API behavior.
- Reuses existing `dcc:controlled-file:category:manage` permission for the new governance tabs, matching the reused category-scoped rule interfaces.

BDD: DCC 文控中心包含独立下发与培训页签 -> Given DCC 前端已拆出独立 `DCC下发` 与 `DCC培训` 页面 / When 本地或后续环境应用 DCC 菜单种子 / Then `DCC文控中心` 菜单可加载这两个新页签并映射到对应前端组件。

BDD: 原有类别与审批路线页签继续可达 -> Given DCC 菜单种子已补齐新页签 / When 用户打开 `DCC文件类别` 与 `DCC审批路线` / Then 原有路径与组件映射保持可用。

RED: existing DCC seed SQL contained no `controlled-file/distribution` or `controlled-file/training` menu entries.

GREEN: added `sql/mysql/20260515_dcc_governance_split_menu.sql` and applied matching live `system_menu` inserts/updates, after which the real frontend sidebar showed the two new tabs.

## Verification

- SQL patch file present:
  - `sql/mysql/20260515_dcc_governance_split_menu.sql`
- Local runtime DB verification:
  - menu ids `6808` / `6809` exist
  - sort order updated for sibling DCC menu items
- Real frontend verification:
  - sidebar under `DCC文控中心` displays `DCC下发` and `DCC培训`

## Blockers

- No blocker remains for the menu-seed split.
