# 20260707 本机导出正式服导入并手动发布

## Task Goal
- 在本机 `芋道源码/admin` 导出展厅产品 zip 包。
- 在正式服导入该 zip 包。
- 在正式服执行“手动发布展厅”，并验证发布成功、Website 可访问。
- 中途遇到问题按根因修复，不引入 fallback、不吞异常、不绕过正式链路。

## Milestones
- [ ] M1：确认本机与正式服运行态、账号、脚本和数据包契约。
- [ ] M2：本机 `芋道源码/admin` 真实登录并导出展厅产品 zip。
- [ ] M3：正式服真实登录并导入本机导出的 zip。
- [ ] M4：正式服点击“手动发布展厅”并验证发布成功。
- [ ] M5：访问正式服 Website，确认当前 release 与页面数据生效。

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
- 已回退“冻结信息”导入导出改动，保持正式服当前契约兼容。
- 待执行本机导出、正式服导入、正式服手动发布和 Website 验证。
