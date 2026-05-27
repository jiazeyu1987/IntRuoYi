# E2E Plan：电子签名治理增强

## Purpose and Scope

本文定义后续浏览器端到端验证路径。E2E 必须使用真实测试租户数据和真实前端入口，不得用 mock 数据或 API 替代用户路径。

## Evidence Reviewed

- `docs/acceptance/bdd-scenarios.md`
- `docs/system/frontend-design.md`
- `docs/server-access.md`
- `docs/login-access.md`

## User Paths

- Path 1：质量人员登录 `http://localhost:8081`，创建周期审阅批次，汇聚测试租户签名数据，查看异常明细。
- Path 2：质量人员创建整改项，责任人提交关闭证据，质量人员复核并签字关闭。
- Path 3：系统管理员打开留存恢复页面，查看测试 bucket 预检结果和恢复演练报告。
- Path 4：CSV owner 打开质量包页面，检查 URS/FRS/IQ/OQ/PQ、追溯矩阵、SOP、培训和变更控制状态。
- Path 5：架构 owner 打开策略页面，查看策略版本、动作字典、adapter 和例外审批。

## Browser or Client Steps

1. 使用测试租户账号登录。
2. 进入签名治理菜单。
3. 按页面操作创建、汇聚、审阅、整改、签字、导出。
4. 对正式环境只做只读访问和写请求计数，确认不修改正式数据。

## API Verification

API 仅用于最终核验：批次状态、snapshotHash、整改状态、签名记录、导出 manifest、恢复演练 hash 和策略版本。不得用 API 代替页面创建主流程。

## Console and Log Checks

检查浏览器 console、网络请求、后端日志和审计事件。出现 `No static resource`、SQL 缺列、权限不足、hash mismatch 或写请求打到正式租户时，E2E 失败。

## Test Blockers

- 前端无菜单或入口。
- 缺真实测试租户签名记录、eDHR 归档、DCC 证据、质量 owner、签名密码。
- 缺恢复演练环境或 Object Lock 测试 bucket。

