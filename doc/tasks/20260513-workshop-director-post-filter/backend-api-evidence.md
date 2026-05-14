# Backend API Evidence

## Scope

- MES workshop controller source in the workspace now includes a dedicated `GET /mes/md-workshop/charge-user-list` candidate endpoint.
- Live local data was provisioned so the `WORKSHOP_DIRECTOR` post exists and the two target users are assigned to it.

## Contract

- Intended source contract: `GET /mes/md-workshop/charge-user-list`
- Intended response: simplified user options for enabled users assigned to the `WORKSHOP_DIRECTOR` post.
- Live data verification:
  - post id `8`, code `WORKSHOP_DIRECTOR`, status `0`
  - user `539 / wuxiaolei` -> `postIds [8]`
  - user `1314 / guliya` -> `postIds [8]`

## Validation

- Live provisioning used authenticated admin APIs with `tenant-id: 1`.
- Intended controller permission is `mes:md-workshop:query`.
- Intended fail-fast errors:
  - `MD_WORKSHOP_CHARGE_POST_NOT_READY`
  - `MD_WORKSHOP_CHARGE_USER_EMPTY`

## BDD Scenarios

- `BDD: workshop owner candidates are limited to workshop directors -> Given an admin maintains system posts and MES workshops, When the admin opens the workshop form to choose a responsible user, Then only enabled users assigned to the WORKSHOP_DIRECTOR post are available to choose.`
- `BDD: workshop director post and user assignments exist in live data -> Given the local environment already contains users wuxiaolei and guliya, When the task provisions the WORKSHOP_DIRECTOR post and assigns those users to it, Then the post exists once, both users are attached to it, and missing users or write failures surface as explicit errors.`

RED:

- `mvn -pl yudao-module-mes -am -Dtest=MesMdWorkshopControllerChargeUserListTest "-Dsurefire.failIfNoSpecifiedTests=false" test`
- Result: FAIL before the new test could compile, because `yudao-module-system` currently has unrelated `framework.security` source compilation errors in this workspace.

GREEN:

- `mvn -pl yudao-module-mes -am -Dtest=MesMdWorkshopControllerChargeUserListTest "-Dsurefire.failIfNoSpecifiedTests=false" test`
- Live admin API verification on `48081` confirms the required post and user-post assignments exist.

## Verification

- Frontend live verification later issued `GET /system/post/page?...code=WORKSHOP_DIRECTOR` and paged `GET /system/user/page?...status=0` requests against `48081`, confirming the user-facing filter path consumed the provisioned data.

## Blockers

- None currently. The previously observed source-build blocker no longer reproduces in the current workspace, and the targeted regression test now passes.
