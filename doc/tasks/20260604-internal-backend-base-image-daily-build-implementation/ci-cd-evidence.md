# CI/CD Evidence：内部基础镜像日常发布包构建

## Environments and Targets

- 日常构建环境：本机 Windows PowerShell 执行 `script/deploy/publish-int-ruoyi.ps1 -Mode build-release`。
- 发布包目标：NAS `Backup/ReleasePackage`。
- 后端业务镜像：`intruoyi-backend:<packageDirectoryName>`。
- 内部基础镜像：`intruoyi-backend-runtime-base:<version>`，通过离线 tar 分发到打包机。

## Required Inputs

- `BackendRuntimeBaseMode=offline-tar`
- `BackendRuntimeBaseTarPath`
- `BackendRuntimeBaseTarSha256`
- `BackendRuntimeBaseImage`
- `BackendRuntimeBaseDigest`
- `BackendRuntimeBaseVersion`

## Commands

- `python -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py script/tests/test_runtime_control_ops_scripts.py`
- `mvn -pl yudao-module-infra -Dtest=RuntimeControlServiceImplTest test`
- `powershell.exe -NoProfile -ExecutionPolicy Bypass -File script/deploy/publish-int-ruoyi.ps1 -Mode build-release -Component backend -ReleaseTag 20260604_internal_base_red -SkipDatabaseSync -SkipMinioSync`

## Secrets

- 本任务不新增密钥。
- 内部基础镜像离线参数不是密钥，但属于发布前置配置，必须由服务器侧配置或运维环境变量显式提供。

## Pipeline

- Runtime Control 构建发布包操作从服务器侧 `releasePackage` 配置读取基础镜像离线参数。
- `publish-int-ruoyi.ps1` 在 Maven、Vite、Docker build 之前校验内部基础镜像 tar 与 image id。
- 日常后端业务 Dockerfile 只接收 `BACKEND_RUNTIME_BASE_IMAGE` build arg，不再安装 apt 运行时依赖。

## Artifact Output

- 发布包镜像 tar：`intruoyi-images_<packageDirectoryName>.tar`
- 发布清单：`release-manifest.json`，包含基础镜像模式、镜像名、版本、image id 与 tar sha256。

## Rollback

- 如新打包链路阻塞，停止发布并保留现有已验证发布包；不得回退到外部 Docker Hub 或 Ubuntu apt 源日常构建方式。

## Blockers

- 缺少有效内部基础镜像 tar、tar sha256、镜像名、版本或 image id 时，真实发布包构建不能放行。

## RED Evidence

- Python 发布脚本和 Dockerfile 契约测试失败，确认当前日常打包仍未使用内部基础镜像。
- Java Runtime Control 参数拼接测试编译失败，确认当前配置模型缺少基础镜像参数。

## Verification

- PowerShell parse for both release scripts passed.
- Python release tooling tests passed: 66 tests, including script-level E2E fail-fast coverage.
- Runtime Control Java unit tests passed: 43 tests.
- Missing internal base image config blocks before Maven, Vite, Docker build, NAS copy, or server operations.
