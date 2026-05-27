# Verification Report：运行控制台真实数据 E2E

## Objective

验证 AC-01 到 AC-11 是否均具备真实数据 Playwright E2E，并确认测试租户功能路径、芋道源码/admin 复核、BDD/TDD 证据和交付前置条件均可放行。

## Requirement Checklist

| Requirement | Status | Evidence |
|---|---|---|
| AC-01 到 AC-11 每项至少一个真实 E2E | PASS | `runtime-control-real-data-all-features.e2e.js` 输出 11 个 `AC-xx PASS` |
| 测试租户执行功能路径 | PASS | `TEST_TENANT_PASS` |
| 芋道源码/admin 复核 | PASS | `YUDAO_ADMIN_VERIFY_PASS`，无运行控制台非 GET 请求 |
| 芋道源码/admin 专用只读复验 | PASS | `runtime-control-yudao-admin-readonly.e2e.js` 输出 `AC-01 ADMIN_READONLY_PASS` 到 `AC-11 ADMIN_READONLY_PASS`、`YUDAO_ADMIN_READONLY_PASS` |
| 不执行真实 DR | PASS | 脚本未调用 destructive DR 动作 |
| 缺少模板前置条件不降级 | PASS | AC-09 RED 后新增 insert-only SQL seed 与 no-overwrite seed test |
| 文档证据完整 | PASS | `task.md`、`test-plan.md`、`execution-log.md`、`test-report.md`、`review-report.md` 已更新 |

## Verification Commands

- `node tests\e2e\runtime-control-real-data-all-features.e2e.js` -> PASS。
- `node tests\e2e\runtime-control-foolproof-static.spec.js` -> PASS。
- `node --check tests\e2e\runtime-control-real-data-all-features.e2e.js` -> PASS。
- `node --check tests\e2e\runtime-control-rollback-app.e2e.js; node --check tests\e2e\runtime-control-restore-data.e2e.js` -> PASS。
- `mvn -pl yudao-module-infra -Dtest=RuntimeControlNotifyTemplateSeedTest test` -> PASS，2 tests passed。
- `python -X utf8 -m pytest script\tests\test_runtime_control_notify_sql.py -q` -> PASS，2 tests passed。
- `mvn -pl yudao-module-infra "-Dtest=RuntimeControlNotifyTemplateSeedTest,RuntimeStorageGuardServiceImplTest,RuntimeProbeServiceImplTest" test` -> PASS，6 tests passed。
- `node tests\e2e\runtime-control-yudao-admin-readonly.e2e.js` -> PASS，输出 `AC-01 ADMIN_READONLY_PASS` 到 `AC-11 ADMIN_READONLY_PASS`、`YUDAO_ADMIN_READONLY_PASS`。

## Gate Decision

PASS。当前任务可放行并可进入提交；真实 DR 验证仍在本任务范围外。

Final E2E evidence after Docker dependency recovery: `AC-01 PASS` through `AC-11 PASS`, `TEST_TENANT_PASS`, `YUDAO_ADMIN_VERIFY_PASS`, incident `E2E事故-1779866553908`.

Final `int_main` admin readonly evidence: `AC-01 ADMIN_READONLY_PASS` through `AC-11 ADMIN_READONLY_PASS`, `YUDAO_ADMIN_READONLY_PASS`; no runtime-control non-GET request was observed by the Playwright script.

Residual performance risk: `/admin-api/infra/runtime-control/overview` currently took about `41058 ms` in the admin readonly run because it aggregates real status scripts. This does not block the requested read-only functional verification, but it should be treated as a separate performance hardening item if the ops page must be responsive within seconds.

备注：当前后端 `GET /capacity/status` 会保存采样快照，超阈值时还可能生成告警。本次验证证明芋道/admin 复核路径可用且没有显式运行控制台写接口调用；若后续要求严格零副作用读模型，需要单独改造容量采样接口。

后端 reviewer 曾指出 seed 的 UPDATE 可能覆盖或复活已有模板；已改为 insert-only，并由 `RuntimeControlNotifyTemplateSeedTest` 断言禁止 `UPDATE` 与 overwrite-style upsert。
