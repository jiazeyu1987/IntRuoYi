# Bug Regression Evidence：运行控制台正式服访问门禁

## Bug Summary

运行控制台总览在默认配置下会把 `prod/172.30.30.57` 放入状态探测队列。用户当前任务明确禁止访问、发布或修改正式服务器，因此总览加载和正式服动作都必须 fail fast，不得触碰正式服。

## Expected Behavior

- 默认 `prod` 环境禁用访问。
- 运行控制台总览对 `prod` 返回 `BLOCKED/access-disabled`，不执行任何 `prod` 状态脚本。
- 正式服动作在服务端直接失败，不进入命令执行器。
- 测试服与备份服发布链路保持可执行。

## Reproduction

RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest#getOverviewShouldNotProbeProductionWhenAccessIsDisabled,RuntimeControlServiceImplTest#executeProductionActionsShouldFailFastWhenProductionAccessIsDisabled" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，`RuntimeControlProperties.Environment` 缺少 `accessEnabled` 门禁字段，运行控制台总览会默认把 `prod/172.30.30.57` 放入状态探测队列。

## Root Cause

`RuntimeControlProperties` 将 `prod` 配置为普通远端环境；`RuntimeControlServiceImpl#getOverview()` 对所有环境统一创建状态探测任务，且正式服动作只依赖 `PROD` 文本确认，没有当前任务级别的“正式服访问未授权”总开关。

## Regression Test

- 新增 `getOverviewShouldNotProbeProductionWhenAccessIsDisabled`，断言 `prod` 返回 `BLOCKED/access-disabled` 且 `commandExecutor.queryStatus()` 不会收到 `prod` 命令。
- 新增 `executeProductionActionsShouldFailFastWhenProductionAccessIsDisabled`，断言正式服动作服务端直接失败且不调用命令执行器。
- 既有正式服门禁相关用例在测试中显式 `setAccessEnabled(true)`，继续覆盖历史 `PROD` 确认逻辑。

## GREEN Evidence

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，37 个运行控制台服务用例通过。

VERIFY: 已登录本机后端读取 `/admin-api/infra/runtime-control/overview` -> PASS，`prod` 四个组件均为 `status=BLOCKED`、`runtimeState=access-disabled`、`actionEnabled=false`、`blockedReason=正式环境未授权，当前任务禁止访问正式服务器`。

GREEN: `node doc\tasks\20260604-runtime-console-test-backup-release-chain\runtime-console-test-backup-chain.e2e.cjs` -> PASS，测试服和备份服完整发布链路通过，本轮 operation 日志无 `172.30.30.57`。

## Verification

- 本机运行时总览验证：`prod` 四个组件均为 `BLOCKED/access-disabled`，不暴露正式服 URL。
- 单元回归验证：`RuntimeControlServiceImplTest` 37 个用例通过。
- 真实链路验证：发布包 `26-06-04 03:42:41` 构建、部署测试服、标记测试通过、上线备份服均通过；测试服与备份服运行镜像标签一致。
- 正式服边界验证：本轮四个 operation 日志未出现 `172.30.30.57`。

## Risk And Scope

- 风险：默认正式服动作被服务端禁用；如果后续有用户明确授权正式服操作，必须通过配置显式启用 `prod.accessEnabled=true`，并保留原 `PROD` 确认门禁。
- 回归范围：运行控制台总览、正式服动作、测试服发布、标记测试通过、备份服上线。

## Blockers

none.
