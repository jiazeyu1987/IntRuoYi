# Verification Report：芋道源码 admin 运行控制台

## Objective

使用 `芋道源码 / admin / admin123` 经真实前端路径访问本地运行控制台，确认页面和只读接口可用，并确认本次验证不触发运行控制写操作。

## Requirement Checklist

| Requirement | Evidence | Result |
| --- | --- | --- |
| 后端 `48081` 健康 | `Invoke-RestMethod http://127.0.0.1:48081/actuator/health` returned `{"status":"UP"}` | PASS |
| 使用主租户账号 | `docs/login-access.md` 确认 `芋道源码 / admin / admin123`；E2E 显式传入同一组环境变量 | PASS |
| 使用真实前端路径 | 主前端在 `8082` 启动，显式代理 `48081`，Playwright 访问 `/infra/monitors/runtime-control` | PASS |
| 运行控制台可见 | E2E 等待 `运行控制台` 与 `站内信告警` 可见 | PASS |
| 主要只读接口正常 | AC-01 至 AC-11 输出全部 `ADMIN_READONLY_PASS` | PASS |
| 不触发写操作 | E2E 收集 `/infra/runtime-control` 非 GET 请求，结果 `YUDAO_ADMIN_READONLY_PASS` | PASS |

## Commands

- RED: `RUNTIME_CONTROL_E2E_BASE_URL=http://127.0.0.1:8081 node tests\e2e\runtime-control-yudao-admin-readonly.e2e.js` -> FAIL，当前 `8081` 不是主前端，不能代表本次主前端与当前后端组合。
- GREEN: direct backend readonly API check with `芋道源码/admin/admin123` -> PASS，运行控制候选和备份点接口均返回 `code=0`。
- GREEN: `RUNTIME_CONTROL_E2E_BASE_URL=http://127.0.0.1:8082 RUNTIME_CONTROL_E2E_VERIFY_TENANT=芋道源码 RUNTIME_CONTROL_E2E_VERIFY_USERNAME=admin RUNTIME_CONTROL_E2E_VERIFY_PASSWORD=admin123 node tests\e2e\runtime-control-yudao-admin-readonly.e2e.js` -> PASS。

## Result

PASS. 在主前端 `8082` + 当前后端 `48081` 组合下，`芋道源码/admin` 可以访问运行控制台，只读验收 AC-01 至 AC-11 全部通过。

## Notes

- `8081` 当前由另一个前端 worktree 占用；本次未停止该进程，改用 `8082` 验证主前端，避免影响其他工作。
- 后端运行日志仍存在本地库缺少 `dcc_nas_acl_restore_plan` 的定时任务错误；本次运行控制台只读验证未被该错误阻断。
