# Bug Regression Evidence

## Bug Summary And Expected Behavior

构建发布包时，后端镜像在 `Dockerfile.backend` 的 apt 安装阶段失败：`apt-get update && apt-get install -y --no-install-recommends python3 docker.io docker-compose-v2` 退出码 100。

期望行为：Docker BuildKit 能解析 Ubuntu apt 源并安装后端镜像运行控制台需要的 Python、Docker CLI 与 Compose 插件；失败时明确阻断发布，不生成不完整发布包。

## Reproduction

RED: 默认容器 DNS 失败：

```powershell
docker run --rm eclipse-temurin:21-jre sh -lc "set -eux; getent hosts archive.ubuntu.com; getent hosts security.ubuntu.com"
```

RED: 默认 BuildKit DNS 失败：

```powershell
@'
FROM eclipse-temurin:21-jre
RUN getent hosts archive.ubuntu.com && getent hosts security.ubuntu.com
'@ | docker build --progress=plain --no-cache -f - .
```

## Root Cause

宿主机当前可用 DNS 为 `223.5.5.5` 和 `114.114.114.114`；Docker Desktop daemon 原配置为 `192.168.101.1` 和 `1.1.1.1`。原配置在容器内无法解析 `archive.ubuntu.com` 和 `security.ubuntu.com`，导致 `apt-get update` 失败。

`JSONArgsRecommended` 只是 Dockerfile CMD shell 形式警告，不是本次构建失败根因。

## Regression Test Added Or Updated

本次是本机 Docker Desktop 环境修复，未修改生产代码测试。回归验证采用确定性 Docker run、BuildKit DNS、apt 安装模拟和真实后端 Dockerfile 构建命令。

## RED Evidence

- `docker run --rm eclipse-temurin:21-jre sh -lc "set -eux; getent hosts archive.ubuntu.com; getent hosts security.ubuntu.com"` -> FAIL，`getent hosts archive.ubuntu.com` 退出码 1。
- 最小 BuildKit Dockerfile `RUN getent hosts archive.ubuntu.com && getent hosts security.ubuntu.com` -> FAIL，退出码 2。
- `docker run --dns 192.168.101.1 ... getent hosts archive.ubuntu.com` -> FAIL。
- `docker run --dns 1.1.1.1 ... getent hosts archive.ubuntu.com` -> FAIL。

## GREEN Evidence

GREEN: Docker daemon DNS repair -> PASS，更新 `C:\Users\BJB110\.docker\daemon.json` 的 `dns` 为 `223.5.5.5`、`114.114.114.114`，执行 `docker desktop restart` 成功。

GREEN: default Docker run DNS -> PASS，`docker run --rm eclipse-temurin:21-jre sh -lc "set -eux; getent hosts archive.ubuntu.com; getent hosts security.ubuntu.com"` 成功。

GREEN: BuildKit DNS -> PASS，最小 BuildKit DNS Dockerfile 构建成功。

GREEN: BuildKit apt install simulation -> PASS，最小 BuildKit apt 模拟安装 `apt-get update && apt-get install -s --no-install-recommends python3 docker.io docker-compose-v2` 成功。

GREEN: real backend Dockerfile build -> PASS，真实后端 Dockerfile 构建 `intruoyi-backend:codex-dns-verify` 成功。

## Verification

验证命令覆盖默认 Docker run DNS、默认 BuildKit DNS、BuildKit apt 安装模拟和真实 `Dockerfile.backend` 构建。临时验证镜像 `intruoyi-backend:codex-dns-verify` 已删除。

## Risk And Regression Scope

风险：修改的是本机 Docker Desktop daemon DNS，会影响本机后续 Docker 容器和构建解析路径；未修改生产代码、服务器、数据库、MinIO、NAS 或发布脚本。

回归范围：发布包构建中的后端镜像 apt 阶段已恢复；完整发布包仍需用户按原发布命令重新执行，以继续后续前端镜像、镜像导出、NAS 上传和部署步骤。

## Blockers And Follow-Up

无阻塞。临时验证镜像 `intruoyi-backend:codex-dns-verify` 应在收尾清理中删除。
