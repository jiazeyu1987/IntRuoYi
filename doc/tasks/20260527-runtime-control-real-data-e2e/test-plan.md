# Test Plan：运行控制台真实数据 E2E

## 双租户策略

- 功能测试租户：`测试租户/aoteman/admin123`。
- 只读复核租户：`芋道源码/admin/admin123`。
- 测试租户可补权限、补测试数据或修复实现；芋道租户只做验证，不修改 live 数据。
- 如果芋道租户验证失败，必须回到测试租户或实现层修复，再重新执行测试租户和芋道租户验证。

## E2E 覆盖矩阵

| AC | 功能点 | 测试租户真实路径 | 芋道/admin 复核 | 当前状态 |
|---|---|---|---|---|
| AC-01 | 站内信告警 | 打开告警面板，触发容量采样后刷新告警，验证 `SENT/FAILED/BLOCKED` 状态可见 | 只读打开告警面板，验证状态列和详情可见 | covered |
| AC-02 | 责任人矩阵 | 使用测试租户真实 owner matrix 数据，验证必需责任人行可见 | 只读查看矩阵必填角色 | covered |
| AC-03 | 决策向导 | 加载六类场景并点击计算推荐，验证推荐动作不为空 | 只读查看决策向导面板 | covered |
| AC-04 | 回滚候选 | 打开回滚版本，验证服务端候选、候选选择器可见、无手填镜像标签 | 只读确认候选接口可用 | covered |
| AC-05 | 恢复候选 | 打开恢复数据，验证服务端候选、服务器状态、无手填备份输入 | 只读确认恢复候选接口可用 | covered |
| AC-06 | 巡检 | 点击执行巡检，验证检查项状态只来自 `PASS/WARN/BLOCKED/NO_GO` | 只读查看巡检报告面板 | covered |
| AC-07 | 业务健康 | 验证登录、ERP、MES、文件对象、API 错误、慢请求、任务失败七项 | 只读确认业务健康接口可用 | covered |
| AC-08 | 探针 | 点击执行探针，验证 backend/frontend 探针、耗时列和采样结果 | 只读确认最新探针状态接口可用 | covered |
| AC-09 | 日志/磁盘风险 | 查看容量面板，验证磁盘或日志指标和风险状态 | 只读确认容量接口可用 | covered |
| AC-10 | 备份演练 | 查看备份点，验证 manifest 或 checksum 证据可见 | 只读确认备份点接口可用 | covered |
| AC-11 | 事故闭环 | 创建测试事故、记录处置、空剩余风险和空关闭原因关闭时必须失败 | 只读查看事故入口和事故列表接口可用 | covered |

## RED 命令

```powershell
$env:RUNTIME_CONTROL_E2E_BASE_URL='http://127.0.0.1:8098'
$env:RUNTIME_CONTROL_E2E_ACTION_ORIGIN='http://127.0.0.1:48098'
$env:RUNTIME_CONTROL_E2E_TENANT='测试租户'
$env:RUNTIME_CONTROL_E2E_USERNAME='aoteman'
$env:RUNTIME_CONTROL_E2E_PASSWORD='admin123'
$env:RUNTIME_CONTROL_E2E_VERIFY_TENANT='芋道源码'
$env:RUNTIME_CONTROL_E2E_VERIFY_USERNAME='admin'
$env:RUNTIME_CONTROL_E2E_VERIFY_PASSWORD='admin123'
node tests\e2e\runtime-control-real-data-all-features.e2e.js
```

## RED 预期

- 初次 RED 应因缺少 `runtime-control-real-data-all-features.e2e.js` 或缺少逐项断言失败。
- 若测试环境未启动、Playwright 不可用、租户不可登录、权限不足或真实数据缺失，应 fail-fast 并记录前置条件影响。

## GREEN 标准

- 输出 11 个 `AC-xx PASS`。
- 输出 `TEST_TENANT_PASS` 和 `YUDAO_ADMIN_VERIFY_PASS`。
- 未提交真实 destructive DR。
- 未修改芋道租户数据。

## 回归命令

```powershell
node tests\e2e\runtime-control-foolproof-static.spec.js
node --check tests\e2e\runtime-control-real-data-all-features.e2e.js
node --check tests\e2e\runtime-control-rollback-app.e2e.js
node --check tests\e2e\runtime-control-restore-data.e2e.js
```

## 证据要求

- `execution-log.md` 已按 `BDD:`、`RED:`、`GREEN:` 记录。
- `test-report.md` 已列出 AC-01 到 AC-11 的 E2E 通过证据、租户、入口、是否修改数据。
- `review-report.md` 已记录 reviewer 放行结论。
