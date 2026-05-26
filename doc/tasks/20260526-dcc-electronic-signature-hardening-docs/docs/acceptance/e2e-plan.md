# E2E Plan: DCC 电子签名强化

## Purpose and Scope

本文定义 DCC 电子签名强化的真实用户路径 E2E。E2E 必须使用 Playwright 操作前端，接口只用于最终校验，不得用 mock 或备份数据替代真实测试租户。

## Evidence Reviewed

- `docs/acceptance/bdd-scenarios.md`
- `docs/acceptance/test-data.md`
- `docs/acceptance/subagent-driven-plan.md`
- `docs/login-access.md`
- `D:\ProjectPackage\Int\IntPP\FRONTEND_STYLE.md`
- Existing frontend route `http://localhost:8081`

## User Paths

Path 1: 管理员启用授权

1. 登录测试租户 DCC 管理员。
2. 进入 DCC 电子签名管理。
3. 打开签名授权页签。
4. 搜索测试审批人。
5. 启用授权并填写原因。
6. 打开授权审计，确认审计记录存在。

Path 2: 授权审批人完成签名

1. 登录已授权审批人。
2. 进入 DCC 待办或受控文件详情。
3. 打开签名弹窗。
4. 输入正确密码和审批意见。
5. 提交签名。
6. 验证文件详情签名留痕新增证据记录。

Path 3: 未授权用户被拒绝

1. 登录未授权审批人。
2. 进入分配给该用户的 DCC 审批任务。
3. 输入正确密码提交签名。
4. 验证页面显示未授权错误，任务状态不变。

Path 4: 密码失败审计和锁定

1. 登录已授权审批人。
2. 在签名弹窗输入错误密码。
3. 在 15 分钟窗口内连续重复 5 次。
4. 验证页面显示 30 分钟锁定状态。
5. 管理员查询失败审计和授权状态。

Path 5: 导出签名证据

1. 登录具有导出权限的用户。
2. 打开已完成审批的 DCC 文件。
3. 导出受控副本或归档证据。
4. 验证导出材料包含签名证据清单。

## Browser or Client Steps

- Use Playwright from the frontend worktree.
- Start from `http://localhost:8081`.
- Use real login from `docs/login-access.md`.
- Do not click hidden controls or add test-only UI.
- Record screenshot on failure and final success.
- If the real frontend entry or route is missing, record a blocker and return to Worker B; do not create temporary E2E-only controls.

## API Verification

After browser flow, verify via API or database query:

- Signature row count and evidence fields.
- Authorization audit row.
- Failure audit row.
- Lock state.
- BPM task status.
- Export evidence summary.

APIs are final verification only; they must not replace browser operations for user paths.

## Subagent Reviewer Gate

- Worker C may write E2E scripts only against real user paths defined in this file.
- Worker A must provide tenant-scoped real test data and reset procedure before Worker C runs destructive paths.
- Worker B2/Worker B must provide the real frontend entry, route and API contract before Worker C runs browser verification.
- Reviewer must block any E2E evidence that uses mock data, backup data, API-only signing, hidden controls, or non-test tenant mutations.
- Reviewer must block any GREEN claim unless the command was run and the evidence is archived in `execution-log.md`.

## Console and Log Checks

- Browser console must not contain Vue runtime errors.
- Network calls must not return unauthorized, 500, or silent success for failed signing.
- Backend logs must not contain plaintext passwords.
- Evidence generation failures must include controlled file ID and error code.

## Test Blockers

- Test tenant accounts with known passwords are required.
- DCC approval route and current task assignment must exist.
- Real test files with source and controlled-copy artifacts are required.
- The real frontend entry and DCC routes under `http://localhost:8081` must exist.
- Export path must be available in the frontend before Path 5 can run.
- Playwright script creation belongs to the implementation task before E2E GREEN can run.
