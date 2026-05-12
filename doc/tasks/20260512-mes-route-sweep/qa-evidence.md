# QA Evidence: MES route sweep

## Scope

Feature under test: all child routes under the MES system menu in the running admin frontend.

## Matrix

| Requirement | Test |
| --- | --- |
| MES child routes are discoverable from the real UI or menu data | Playwright route discovery and route list capture |
| Each MES child route loads through the frontend router | Playwright authenticated navigation |
| Route initialization APIs do not return system exceptions | Browser network response capture |
| Frontend mounted hooks and charts do not throw unhandled errors | Browser console and page error capture |
| Backend does not log new MES SQL/system exceptions during sweep | Backend runtime log tail check |

## Test Data And Fixtures

- Environment: local frontend `http://localhost:8081` and local backend `http://localhost:48081`.
- Login: real local admin credentials `admin/admin123`, tenant `1`.
- Data: current local MySQL data in `int-ruoyi-mysql` database `ruoyi-vue-pro`.

## Test Types

- E2E: Playwright browser automation through the real frontend.
- API: only used to support route discovery or final diagnostics when the frontend path has already been exercised.
- Static inspection: only used to map routes when needed.
- Schema verification: generated SQL validated against MES DO declarations, then imported into the live local MySQL used by the running backend.

## RED:

- First Playwright route sweep against the real frontend and live backend failed: 54 of 61 MES routes returned route-initialization errors.
- Backend logs showed missing `mes_*` tables across MES base data, warehouse, device, tool, production, quality, and calendar modules.

## GREEN:

- `node doc\tasks\20260512-mes-route-sweep\scripts\generate-mes-base-schema.cjs`
- `node doc\tasks\20260512-mes-route-sweep\scripts\validate-mes-schema.cjs`
- `cmd /c "docker exec -i int-ruoyi-mysql mysql -uroot -p123456 ruoyi-vue-pro < sql\mysql\20260512_mes_base_schema.sql"`
- Second Playwright route sweep: 61 routes checked, 0 failures.

## Verification

- Route discovery from authenticated menu data found 61 MES leaf routes.
- Local MySQL now contains 133 `mes_*` tables.
- The second Playwright sweep completed with no business errors, request failures, console errors, page errors, or route-level 404s for MES routes.

## Blockers

No remaining blockers for the MES route sweep.
