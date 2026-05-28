# Bug Regression Evidence：本地运行控制台日志目录不可读

## Bug

运行控制台容量/健康状态提示 `日志目录不存在或不可读：D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\logs`。

## Expected

本地 profile 的运行控制台应检查 Spring Boot 实际日志根目录 `${user.home}/logs`。如果配置的真实日志目录缺失或不可读，仍必须返回 `BLOCKED` 和明确原因。

## Reproduction

`python -m pytest script\tests\test_runtime_control_local_config.py -q`

修复前失败，因为 `application-local.yaml` 未显式配置 `yudao.runtime-control.storage-guard.log-dir`，服务使用 Java 默认值 `logs`。

## Root Cause

`RuntimeControlProperties.StorageGuard.logDir` 默认值是相对路径 `logs`，`RuntimeStorageGuardServiceImpl` 会按 `repoRoot` 解析相对路径，得到仓库根目录下的 `logs`。本地 profile 的 `logging.file.name` 实际写到 `${user.home}/logs/${spring.application.name}.log`，两个配置不一致。

## RED

RED: `python -m pytest script\tests\test_runtime_control_local_config.py -q` -> FAIL，预期失败原因：`application-local.yaml` 缺少 `storage-guard.log-dir`，导致本地运行控制台检查仓库根目录 `logs`。

## GREEN

GREEN: `python -m pytest script\tests\test_runtime_control_local_config.py -q` -> PASS。

GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeStorageGuardServiceImplTest" test` -> PASS，3 tests passed，确认真实缺失日志目录仍返回 `BLOCKED`。

GREEN: `mvn -pl yudao-server "-Dtest=RuntimeControlLocalConfigTest" test` -> PASS，1 test passed，确认后端本地配置契约显式覆盖 `storage-guard.log-dir`。

## Verification

- 已在 `application-local.yaml` 中增加 `yudao.runtime-control.storage-guard.log-dir: ${INTRUOYI_RUNTIME_CONTROL_LOG_DIR:${user.home}/logs}`。
- 已增加 `RuntimeControlLocalConfigTest` 作为后端 `src/test` 配置契约。
- 已确认本机 `C:\Users\BJB110\logs` 存在且可读。
- 未修改 `RuntimeStorageGuardServiceImpl` 的 fail-fast 逻辑。

## Blockers

本次修复无代码阻塞。额外运行本地封装状态脚本时，现有 worktree 映射存在不成对项 `showroom-hall-description-export`，脚本在进入状态探测前失败；该问题不属于本次日志目录配置修复范围。
