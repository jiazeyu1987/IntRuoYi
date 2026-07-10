# Backend API Evidence

## Scope

- `GET /mes/pro/schedule-order/process-wip-statistics`
- `PUT /mes/pro/schedule-order/process-wip-settings`
- Route schedule config save/list behavior.

## API Contract

- WIP rows are keyed by `routeVersionId + routeProcessId`.
- Response exposes route identity and retains process identity for display.
- Settings request requires `routeVersionId` and `routeProcessId`.
- Missing canonical route config returns an explicit business error.

## Auth And Validation

- Existing permissions remain unchanged.
- Required route identifiers are validated.
- No fallback to product config or stale snapshot config.

## BDD:

- Same route process across products returns one row.
- Same process across routes returns separate rows.
- Saving one row affects only the exact route process.

## TDD Evidence

- RED: grouping and save tests failed while the implementation used `processId`.
- RED: stale-snapshot display test failed until current route-process and process-master lookup was introduced.
- GREEN: `MesProScheduleOrderServiceImplTest` passed 43 tests.
- GREEN: combined schedule-order, route-config, and route-copy set passed 65 tests.
- GREEN: route copy fails explicitly when any route process lacks a canonical config and writes only generic configs.
- GREEN: Playwright captured settings requests containing `routeVersionId` and `routeProcessId` without `processId`; night shift was restored after verification.
- Observability: existing operation log remains enabled.
- Blocker: the test tenant lacks a real same-base-process-across-two-routes WIP fixture, so that one scenario remains unit-tested only.

## Verification

- Targeted backend tests passed 65 cases.
- Frontend static contract, production build, and available real UI flows passed.

## Blockers

- Cross-route split lacks a real test-tenant WIP fixture with one shared base process.
- Full MES suite has baseline failures reproduced independently.
