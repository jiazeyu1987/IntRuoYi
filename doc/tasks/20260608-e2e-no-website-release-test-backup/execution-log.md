# 执行日志：E2E 构建不含展厅发布包并部署测试/备份

BDD: E2E 构建不含展厅和 OnlyOffice 的发布包 -> Given 本机运行控制台加载当前 `int_main` 代码 / When 运维点击“构建发布包”且保持“发布展厅构筑包”和“发布 OnlyOffice”未选中 / Then 构建命令使用 `-Component intruoyi`，发布包 manifest 记录 `includeShowroomBuildPackage=false` 和 `onlyOfficeIncluded=false`。

BDD: E2E 部署发布包到测试服务器 -> Given 发布包构建成功且 manifest 完整 / When 运维通过运行控制台执行“部署发布包到测试服” / Then 测试服健康检查通过，部署记录显示成功。

BDD: E2E 标记测试通过并部署到备份服务器 -> Given 测试服部署成功 / When 运维通过运行控制台标记测试通过并执行“上线备份服务器” / Then 备份服务器健康检查通过，部署记录显示成功，未访问正式服务器。

INFO: `docs\server-access.md` 确认测试服务器 `172.30.30.58`、备份服务器 `172.30.30.59`；正式服务器访问内容被移除且本任务禁止访问正式服务器。

GREEN: 本机运行态预检 -> `show-int-ruoyi-local-status.ps1 -WorktreeName int_main -Json` 返回 running，8081/48081 均 HTTP 200。

INFO: 发现 48081 和 8081 曾漂移到 `worktrees\edhr_jimu`；已重启本机后端与前端到主仓库 `int_main`，并在后端启动进程继承 `INTRUOYI_RUNTIME_CONTROL_PROD_HOST=127.0.0.1`，避免运行控制台概览触发正式服状态探测。

GREEN: 本机后端来源校验 -> 48081 进程命令行指向 `D:\ProjectPackage\Int\IntRuoyi\output\runtime\int_main\backend-runtime-control-20260608-152101.jar`，`repo-root=D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro`，健康检查返回 `{"status":"UP"}`。

GREEN: 本机前端来源校验 -> 8081 进程命令行指向 `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\node_modules\.bin\..\vite\bin\vite.js`，`http://127.0.0.1:8081/` 返回 HTTP 200。

RED: E2E preflight -> FAIL，`runtime-control-e2e-release-test-backup.js` 在登录和提交构建前检测到当前进程环境包含 `EDHR_S3_ENDPOINT=http://172.30.30.57:9000`；按正式服禁用要求立即停止，未提交 `build-release`。

INFO: 发布脚本风险复核 -> `script\deploy\publish-int-ruoyi.ps1` 会读取 `EDHR_S3_*`，在构建/部署阶段运行 `Invoke-EdhrStorageRetentionVerifier`，并写入发布包 `runtime-env/*.env` 与目标运行时 `.env`。若继续使用当前正式 endpoint，会访问正式对象存储并把正式 endpoint 绑定到测试/备份发布包。

RED: 测试服 eDHR S3 配置只读检查 -> FAIL，`ssh root@172.30.30.58 "grep EDHR_S3_ENDPOINT /opt/intruoyi/runtime/.env"` 返回 `EDHR_S3_ENDPOINT=http://172.30.30.57:9000`；继续发布会触发正式对象存储 verifier。

RED: 备份服 eDHR S3 配置只读检查 -> FAIL，`ssh root@172.30.30.59 "grep EDHR_S3_ENDPOINT /opt/intruoyi/runtime/.env"` 返回 `EDHR_S3_ENDPOINT=http://172.30.30.57:9000`；继续发布会触发正式对象存储 verifier。

BLOCKED: 缺少非正式 eDHR protected storage/Object Lock 配置 -> IMPACT，未构建发布包，未部署测试服，未部署备份服；需要提供测试/备份可验证的 `EDHR_S3_*` 配置或先完成非正式 eDHR Object Lock 存储准备任务。

CLOSEOUT PREVIEW: `python -X utf8 C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260608-e2e-no-website-release-test-backup --mode preview` -> PASS，keep=`task.md`、`execution-log.md`，delete candidate=`runtime-control-e2e-release-test-backup.js`；任务未完成且为 blocked，未执行 apply、未删除文件、未提交。

BDD: 目标环境绑定 eDHR 配置 -> Given 构建发布包需要写入 `runtime-env/test.env` 与 `runtime-env/backup.env` / When 操作员提供 `EDHR_S3_TEST_*` 和 `EDHR_S3_BACKUP_*` / Then 发布包必须把测试服和备份服分别绑定到对应非正式 protected storage，不得继承正式 `EDHR_S3_ENDPOINT`。

RED: 非正式 eDHR 配置阻塞根因 -> FAIL，当前脚本只能从通用 `EDHR_S3_*` 写入 `runtime-env/*.env`，无法让测试服和备份服使用不同非正式 endpoint。

RED: `python -X utf8 -m pytest script/tests/test_edhr_protected_storage_publish_tooling.py -q` -> FAIL，新增 `test_release_runtime_env_can_bind_edhr_storage_per_target_environment` 失败，原因是 `publish-int-ruoyi.ps1` 尚无 `Resolve-TargetPublishRuntimeValue` / `Get-TargetSpecificEdhrEnvName`，也无 `EDHR_S3_TEST_*`、`EDHR_S3_BACKUP_*`、`EDHR_S3_PROD_*` 解析。

GREEN: `python -X utf8 -m pytest script/tests/test_edhr_protected_storage_publish_tooling.py -q` -> PASS，5 passed；发布脚本已支持 `EDHR_S3_TEST_*`、`EDHR_S3_BACKUP_*`、`EDHR_S3_PROD_*` 目标环境绑定解析。

GREEN: PowerShell parser check -> PASS，`publish-int-ruoyi.ps1` 无语法解析错误。

INFO: 备份服非正式 eDHR bucket 准备 -> 在 `172.30.30.59` 的 `intruoyi-minio` 内创建 `edhr-retention-verifier-20260608`，启用 versioning 与 Object Lock。

GREEN: 测试服 eDHR Object Lock verifier -> PASS，endpoint `http://172.30.30.58:9000`，bucket `edhr-retention-verifier-20260530`，versioning/ObjectLock/retention/legal hold/delete denied/readback 全部通过。

GREEN: 备份服 eDHR Object Lock verifier -> PASS，endpoint `http://172.30.30.59:9000`，bucket `edhr-retention-verifier-20260608`，versioning/ObjectLock/retention/legal hold/delete denied/readback 全部通过。

GREEN: 本机运行态复检 -> `show-int-ruoyi-local-status.ps1 -WorktreeName int_main -Json` 返回 running，8081/48081 均 HTTP 200。

GREEN: E2E preflight -> PASS，Playwright 登录本机 `http://localhost:8081` 后调用真实 preview；构建参数包含 `-Component intruoyi`、`-SkipDatabaseSync`、`-SkipMinioSync`，不包含 `-IncludeOnlyOffice`，且 `-ProdServerHost 127.0.0.1`。

RED: E2E full -> FAIL before submit，弹窗中未找到 `发布展厅构筑包` 复选框；未提交 `build-release`。根因是 8081 Vite 进程漂移到 `worktrees\paichan`，不是当前主仓库前端。

GREEN: 本机前端来源修正 -> `restart-int-ruoyi-local.ps1 -Component frontend -WorktreeName int_main` 后，8081 命令行指向 `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3\node_modules\.bin\..\vite\bin\vite.js`，HTTP 200。

RED: E2E full -> FAIL before submit，登录阶段未等待用户名输入框渲染完成即填表，未提交任何运行控制台动作。

INFO: E2E 脚本稳定性修正 -> 登录流程增加 `input[placeholder="请输入用户名"]` 可见等待，只调整测试脚本等待时机，不修改产品逻辑。

BDD: 恢复候选接口有界返回 -> Given NAS 中存在大量历史备份点 / When 运行控制台加载恢复候选用于“标记测试通过” / Then 后端只扫描最近 30 个备份点，接口快速返回可用或阻断原因，不因旧备份无限枚举导致前端超时。

RED: `mvn -pl yudao-module-infra -Dtest=RuntimeRestoreCandidateServiceImplTest test` -> FAIL，新增 `listRestoreCandidatesShouldScanOnlyRecentBackupPoints` 失败，原因是恢复候选列表返回 35 个历史备份点而不是最近 30 个。

GREEN: `mvn -pl yudao-module-infra -Dtest=RuntimeRestoreCandidateServiceImplTest test` -> PASS，14 tests passed；恢复候选列表已限制扫描最近 30 个备份点。

GREEN: `python -X utf8 -m pytest script/tests/test_edhr_protected_storage_publish_tooling.py -q` -> PASS，10 passed；不含 Website/OnlyOffice 的发布工具逻辑保持通过。

GREEN: PowerShell parser check -> PASS，`publish-int-ruoyi.ps1` 无语法解析错误。

REGRESSION: `mvn -pl yudao-module-infra -Dtest=RuntimeRestoreCandidateServiceImplTest test` -> PASS，14 tests passed。

REGRESSION: `python -X utf8 -m pytest script/tests/test_edhr_protected_storage_publish_tooling.py -q` -> PASS，10 passed。

REGRESSION: PowerShell parser check -> PASS，`publish-int-ruoyi.ps1` 无语法解析错误。
