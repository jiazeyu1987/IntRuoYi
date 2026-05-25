# CI/CD Environment Evidence

## Environment

- 测试服务器：`172.30.30.58`。
- 远端运行目录：`/opt/intruoyi/runtime`。
- 后端健康检查：`http://172.30.30.58:48081/actuator/health`。
- 管理前端：`http://172.30.30.58:8081/`。
- Website：`http://172.30.30.58:8083/` 与 `http://172.30.30.58:8083/showroom`。
- 发布 tag：`20260525_135729`。

## Commands

- 发布前状态：`script\deploy\show-int-ruoyi-test-status.bat` -> PASS。
- 发布脚本工具测试：`python -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -q` -> PASS, 24 passed。
- 默认发布：`D:\ProjectPackage\Int\IntRuoyi\publish-int-ruoyi-to-test.bat default` -> PASS。
- 发布后状态：`script\deploy\show-int-ruoyi-test-status.bat` -> PASS。
- 发布后 HTTP：后端健康检查、管理前端、Website root、Website showroom、Website release current 均返回 HTTP `200`。

## Secrets

- 本次未新增或提交数据库、MinIO、SSH 密码或 token。
- 发布脚本继续从本地/远端运行时读取 MySQL 与 MinIO 凭据，工具测试覆盖不得在仓库中硬编码 `MYSQL_ROOT_PASSWORD=123456`、`infini_rag_flow` 或 `rag_flow`。
- SSH 访问使用项目既有 `ssh root@172.30.30.58` 链路。

## Pipeline

- 默认发布执行后端 jar 构建、管理前端 Vite 构建、Website 构建、后端/前端 Docker 镜像构建与导出、MySQL dump/import、MinIO mirror、远端 compose 启动。
- 本次未使用 `skip-db`、`skip-minio` 或 `skip-data`。
- 管理前端 Vite 构建保持 `NODE_OPTIONS=--max-old-space-size=8192`、`VITE_BASE_URL=http://172.30.30.58:48081`、`VITE_BASE_PATH=/`、`VITE_OUT_DIR=dist-intruoyi-test`，并改为直接 shell 调用，避免 `Start-Process` 捕获 `pnpm` 时触发 exit code `-1`。
- Website Nginx 模板覆盖 `/showroom/release/` 与 `/showroom/assets/` 后端代理，避免 release runtime API 落入 SPA fallback。

## Verification

- `intruoyi-backend`、`intruoyi-frontend` 使用 tag `20260525_135729`，`intruoyi-website`、`intruoyi-mysql`、`intruoyi-redis` 均运行。
- `http://172.30.30.58:48081/actuator/health` -> HTTP `200`。
- `http://172.30.30.58:8081/` -> HTTP `200`。
- `http://172.30.30.58:8083/` -> HTTP `200`。
- `http://172.30.30.58:8083/showroom` -> HTTP `200`。
- `http://172.30.30.58:8083/showroom/release/current` -> release `20260525T061337Z-e03a7b68bf1a`。
- Playwright 测试租户真实前端路径重新发布展厅 release 后，Website manifest `506` 个资产 HEAD 检查 failures `[]`。

## Rollback

- 远端保留 release 目录 `/opt/intruoyi/releases/20260525_135729`，但发布脚本已清理临时 tar/sql 文件。
- 如需回滚运行态，应按服务器访问说明使用远端 compose 与已保留镜像 tag 回退；不得用 mock 数据或跳过健康检查替代回滚验证。

## Blockers

无剩余阻塞。
