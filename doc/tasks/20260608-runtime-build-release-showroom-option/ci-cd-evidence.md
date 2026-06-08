# CI/CD Environment Evidence

## Environment

本任务只修改本地发布脚本和本地运行控制台代码，不访问测试服、备份服务器或正式服务器。

## Commands

- `python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -q`
- `mvn -pl yudao-module-infra "-Dtest=RuntimeControlServiceImplTest" test`
- `$env:NODE_OPTIONS='--max-old-space-size=8192'; pnpm ts:check`
- `node tests\e2e\runtime-control-build-release-showroom-option-static.spec.js`

## Secrets

未新增、未读取、未记录任何服务器凭据或密钥。发布脚本新增的 `component` 逻辑不改变现有 NAS、SSH、Docker、MinIO 凭据来源。

## Pipeline

`publish-int-ruoyi.ps1` 新增 `intruoyi` 组件范围：后端 + 管理前端，不包含 Website。`build-release` manifest 写入 `component` 与 `includeShowroomBuildPackage`，`deploy-release` 未显式传 `-Component` 时从 manifest 读取组件范围。

## Verification

GREEN: `python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -q` -> PASS，71 passed。

## Rollback

回滚本任务代码即可恢复旧行为；发布包 manifest 新字段只影响新构建包。缺少 `component` 的旧包在未显式传 `-Component` 时 fail fast，不会静默按 full 发布。

## Blockers

无 CI/CD 脚本阻塞；本任务未执行真实 build-release 或 deploy-release。
