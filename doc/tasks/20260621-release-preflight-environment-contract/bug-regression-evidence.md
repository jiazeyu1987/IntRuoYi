# 发布包跨环境 preflight 契约回归

## Bug

维护仓真实页面在 `release-20260621-page-full-flow-v4` 执行“上线正式服”时，正式 operation `op-2026-06-21T050013146743700Z-46beb4fb-5f6c-4d2a-ba1c-4f1171a3f54b` 于执行阶段失败，日志明确报 `preflight-plan.json status must be passed before deploy-release: blocked`。

## Expected

同一个页面构建发布包用于 `测试服 -> 正式服 -> 备份服` 时，包内可以携带只适用于其他环境的迁移；prod preflight 必须显式跳过这些非目标环境迁移，并继续处理真正适用于 prod 的 required SQL，而不是把整份计划判成 `blocked`。

## Reproduction

- 真实页面路径：`http://127.0.0.1:48181/` -> `上线正式服` -> `release-20260621-page-full-flow-v4` -> `预览命令` -> `执行`
- 失败 operation：`D:\ProjectPackage\Int\IntRuoyiMaintance\runtime\runtime-control\op-2026-06-21T050013146743700Z-46beb4fb-5f6c-4d2a-ba1c-4f1171a3f54b.json`
- 失败日志：`D:\ProjectPackage\Int\IntRuoyiMaintance\runtime\runtime-control\logs\op-2026-06-21T050013146743700Z-46beb4fb-5f6c-4d2a-ba1c-4f1171a3f54b.log`
- 计划证据：`E:\Int\CacheData\IntRuoyi\publish-int-ruoyi\release-20260621-page-full-flow-v4\preflight-plan.json`

## Root Cause

当前跨环境发布契约存在三处不一致：

1. 页面构建发布包会携带 `allowedEnvironments=test,backup` 的 `post_release_role_e2e_gate*` 迁移。
2. `script\release\release_preflight_plan.py` 把这些“当前环境不适用”的迁移产出为 `BLOCKED_ENV_NOT_ALLOWED`，直接把整份 `preflight-plan` 判成 `blocked`。
3. `deploy-release` 在读回包内 required SQL 元数据时，当前脚本仍有把环境信息展平成全环境允许的风险，无法稳定表达“同一包跨环境推进，但每个环境只执行自己的 SQL”这一契约。

## RED

RED:

- `python -X utf8 -m pytest script\tests\test_release_preflight_plan.py script\tests\test_release_deploy_executor.py script\tests\test_release_migration_policy_gate.py script\tests\test_publish_int_ruoyi_to_test_tooling.py -q` -> FAIL
- `test_preflight_skips_environment_not_allowed` 与 `test_preflight_blocks_dependency_when_parent_is_skipped_for_environment` 失败，证明当前 `release_preflight_plan.py` 仍把非目标环境迁移判成 `BLOCKED_ENV_NOT_ALLOWED`，并会在 dependency 被环境跳过时错误放行 child。
- `test_executor_accepts_environment_skips_without_recording_state` 失败，证明当前 deploy executor 仍把 `SKIP_ENV_NOT_ALLOWED` 视为 unsupported action。
- `test_policy_gate_rejects_dependency_environment_superset` 失败，证明当前 migration policy gate 尚未阻断 “child allowedEnvironments 超出 dependency allowedEnvironments” 的不自洽组合。
- `test_deploy_release_uses_required_sql_from_release_manifest_not_current_worktree`、`test_build_release_packages_all_required_sql_across_environments`、`test_deploy_release_executes_only_preflight_apply_migrations` 失败，证明当前 `publish-int-ruoyi.ps1` 仍存在 build-release 只打当前环境 SQL、deploy-release 读回包内 required SQL 时丢失真实 `allowedEnvironments`、以及 preflight reader 不接受环境跳过动作的问题。

## GREEN

GREEN:

- `python -X utf8 -m pytest script\tests\test_release_preflight_plan.py -q` -> PASS，`11 passed`
- `python -X utf8 -m pytest script\tests\test_release_deploy_executor.py -q` -> PASS，`5 passed`
- `python -X utf8 -m pytest script\tests\test_release_migration_policy_gate.py -q` -> PASS，`7 passed`
- `python -X utf8 -m pytest script\tests\test_publish_int_ruoyi_to_test_tooling.py -q` -> PASS，`85 passed`
- 维护仓运行时脚本同步核对 -> PASS，`ops\deploy\publish-int-ruoyi.ps1` 与 `ops\release\*.py` 已包含 `SKIP_ENV_NOT_ALLOWED`、包内 `manifest.json` 读回与跨环境 required SQL 打包语义，下一步可回到真实页面从 build-release 重新起跑。

## Verification

- `python -X utf8 -m pytest script\tests\test_release_preflight_plan.py -q`
- `python -X utf8 -m pytest script\tests\test_release_deploy_executor.py -q`
- `python -X utf8 -m pytest script\tests\test_release_migration_policy_gate.py -q`
- `python -X utf8 -m pytest script\tests\test_publish_int_ruoyi_to_test_tooling.py -q`
- `python -X utf8 script\release\run-release-migration-policy-gate.py --sql-root sql\mysql`

## Risk And Regression Scope

- 风险范围：release preflight 环境跳过语义、dependency 环境兼容性、build-release 打包 SQL 范围以及 deploy-release 读回包内 required SQL metadata 的一致性。
- 回归范围：不得放松真正的 checksum/dependency/prerequisite 阻断；只能把“当前环境不适用”的迁移从整包阻断改为显式跳过，并确保包内元数据不丢失。

## Blockers

- 本任务修复完成前，维护仓真实页面链路无法继续完成“上线正式服 -> 上线备份服”。
