# 20260707 本机导出正式服导入并手动发布

## Task Goal
- 在本机 `芋道源码/admin` 导出展厅产品 zip 包。
- 在正式服导入该 zip 包。
- 在正式服执行“手动发布展厅”，并验证发布成功、Website 可访问。
- 中途遇到问题按根因修复，不引入 fallback、不吞异常、不绕过正式链路。

## Milestones
- [x] M1：确认本机与正式服运行态、账号、脚本和数据包契约。
- [ ] M2：本机 `芋道源码/admin` 真实登录并导出展厅产品 zip。
- [ ] M3：正式服真实登录并导入本机导出的 zip。
- [ ] M4：正式服点击“手动发布展厅”并验证发布成功。
- [ ] M5：访问正式服 Website，确认当前 release 与页面数据生效。
- [x] M6：按用户要求恢复冻结信息改动，正式服先不加入冻结字段/导入导出冻结信息。
- [x] M7：发布恢复版本到正式服，并验证后端/前端/PDF worker 健康、正式库无冻结列、后端近 30 分钟无冻结字段 SQL 错误。

## Expected Verification
- 本机导出的 zip 文件存在、可读，且不包含冻结信息字段或 sheet。
- 正式服导入接口或真实页面导入返回成功，并能查到导入后产品/语音数据。
- 正式服手动发布返回 `code=0` 和新 `releaseId`。
- `http://172.30.30.57:8083/` 可访问且不再显示 release 更新失败。

## 经验门禁
- 已读取 `docs/powershell-memory.md`，PowerShell 中文和多行命令必须 UTF-8 显式处理，禁止 `&&` 和 Bash heredoc。
- 已读取 `docs/server-access.md`、`docs/login-access.md`、`docs/release-backup-restore.md`，正式服操作限本次用户授权目标。
- 高风险动作前必须记录 `GREEN: experience-preflight -> PASS`。

## 设计约束检查
- `是否引入 fallback/降级/吞异常`：否。
- `是否从根因和长期维护角度解决`：是；先按服务器当前契约恢复，不把未上线字段导入正式服。
- `是否存在临时补丁或绕过`：否。

## Current Status
- 已按最新要求恢复“冻结信息”相关改动：本次不向导入导出包加入冻结信息，不要求正式库存在冻结字段。
- 已发布正式服恢复版本 `20260707_showroom_freeze_restore_v2`。
- 正式服发布后验证通过：后端健康检查 200、管理前端 200、PDF worker 200；`showroom_product` 不存在 `frozen_flag` / `frozen_hall_count`；近 30 分钟后端日志无冻结字段、`Unknown column`、`BadSqlGrammarException` 相关错误；release lock 为 `APPLIED`。
- 本任务当前收尾范围为“恢复冻结改动并发布验证”。原本的本机 zip 导出、正式服导入、手动发布展厅和 Website 8083 验证尚未在本次恢复收尾中完成，后续应继续按原链路单独验证。

## Final Verification
- `mvn -pl yudao-module-showroom '-Dtest=ShowroomProductExcelImportExportIntegrationTest,ShowroomApiRuntimeProductPageTest' test`：PASS。
- 测试服发布 `20260707_showroom_freeze_restore_v2`：PASS。
- `mark-tested`：PASS。
- 正式服 dry-run preflight：PASS。
- 正式服发布 `20260707_showroom_freeze_restore_v2`：PASS。
- 正式服发布后验证：PASS，证据见 `evidence/prod-freeze-restore-post-deploy-verification.txt`。
