# Bug Regression Evidence：运行控制台总览超时

## Bug Summary And Expected Behavior

- 现象：运行控制台顶部显示 `运维矩阵：timeout of 70000ms exceeded`。
- 期望：总览接口在前端 70 秒超时前返回；慢探测项应显示明确错误或真实健康结果，不得拖垮整页加载。

## Reproduction

- 命令：登录本机后端后调用 `GET http://localhost:48081/admin-api/infra/runtime-control/overview`，客户端 `TimeoutSec=70`。
- 修复前结果：`seconds=70.02`，请求超时。

## Root Cause

- `RuntimeControlServiceImpl.queryStatusesConcurrently()` 在同一条顺序 Stream 中先 `supplyAsync()` 再 `join()`。
- Java Stream 按元素推进，导致每个状态探测提交后立即等待，16 个探测实际串行执行。
- 串行探测叠加远程 SSH 和 HTTP 探测耗时后超过前端 70 秒超时。

## Regression Test

- 新增 `RuntimeControlServiceImplTest#getOverviewShouldQueryStatusesConcurrently`。
- 测试用 `AtomicInteger` 记录同时执行的 `queryStatus` 数，要求总览期间最大并发数大于 1。

## RED

RED:

- `mvn -pl yudao-module-infra -Dtest=RuntimeControlServiceImplTest#getOverviewShouldQueryStatusesConcurrently test`
- 结果：FAIL，`maxActiveQueries` 未超过 1。

## GREEN

GREEN:

- `mvn -pl yudao-module-infra -Dtest=RuntimeControlServiceImplTest#getOverviewShouldQueryStatusesConcurrently test`
- 结果：PASS。
- `mvn -pl yudao-module-infra -Dtest=RuntimeControlServiceImplTest test`
- 结果：PASS，32 tests passed。

## Runtime Verification

- 本机 48081 后端已重新打包并重启，运行 jar：`D:\ProjectPackage\Int\IntRuoyi\output\runtime\backend-20260601-134533.jar`。
- `GET /admin-api/infra/runtime-control/overview` 使用 70 秒客户端超时验证：`seconds=16.55`，`code=0`。

## Risk And Regression Scope

- 影响范围：运行控制台总览状态矩阵加载。
- 风险：一次总览会真正并发触发 16 个状态脚本；状态脚本自身仍有 20 秒命令超时，慢探测会显式显示错误，不会静默成功。
- 回归范围：运行控制台状态矩阵、操作记录、发布/备份操作入口。

## Blockers And Follow-Up Actions

- 无阻塞。
- 后续可单独处理 Backup/Production 前端 `pdfWorker` MIME 与 OnlyOffice 探测的真实 `degraded` 状态，本任务不把它们伪装为成功。
