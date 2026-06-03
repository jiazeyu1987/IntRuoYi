# DCC 下载文件名运行态复查证据

## Bug

用户反馈提交 `e327ae6248` 后，当前页面点击 `下载当前受控版本/下载当前受控副本` 仍提示 `DCC download response missing required filename`。

## Expected

真实浏览器点击下载按钮时，后端响应必须暴露 `Content-Disposition`，前端应能读取文件名并触发下载，不出现 `DCC download response missing required filename`。

## Reproduction

本机后端当前进程为 `java -jar D:\ProjectPackage\Int\IntRuoyi\output\runtime\backend-20260603-095342.jar --server.port=48081`。使用测试租户 `tenant-id=122`、账号 `aoteman`，在新 Playwright 浏览器上下文打开 `http://localhost:8081/dcc/controlled-file/detail/2054545668044046252` 和 `?viewer=1&from=detail` 后分别点击下载按钮。

## Root Cause

当前运行态没有复现后端响应头缺失。直接 API 与真实浏览器响应均包含：

- `content-disposition: attachment; filename="codex-e2e-stamped.pdf.dcc"`
- `access-control-expose-headers: Content-Disposition,X-DCC-Access-Event-Code,X-DCC-Download-Request-Id,X-DCC-Encryption-Policy-Version,X-DCC-Artifact-Id,X-DCC-Plain-SHA256,X-DCC-Cipher-SHA256`

因此本轮证据指向用户当前旧标签页/旧浏览器状态，或用户点击的并非本机 `localhost/127.0.0.1:8081 -> 127.0.0.1:48081` 这条已验证链路。

## RED

RED: 用户手工点击当前标签页 -> FAIL, 用户仍看到 `DCC download response missing required filename`。

## GREEN

GREEN: 新 Playwright 浏览器点击详情页 `下载受控文件` -> PASS, 下载文件名 `codex-e2e-stamped.pdf.dcc`，无错误 toast。

GREEN: 新 Playwright 浏览器点击预览模式 `下载当前受控副本` -> PASS, 下载文件名 `codex-e2e-stamped.pdf.dcc`，无错误 toast。

GREEN: 新 Playwright 浏览器使用 `http://127.0.0.1:8081` 入口点击详情页下载 -> PASS, 响应 `access-control-allow-origin` 为 `http://127.0.0.1:8081`，无错误 toast。

## Verification

- 直接 API 下载响应头检查 -> PASS，`Content-Disposition` 与 `Access-Control-Expose-Headers` 均存在。
- Playwright 详情页下载 -> PASS，`content-disposition` 可见，下载成功。
- Playwright 预览模式下载 -> PASS，`content-disposition` 可见，下载成功。
- Playwright `127.0.0.1:8081` 入口下载 -> PASS，下载成功。

## Blockers

未拿到用户当前手工点击的具体 URL、文件 ID 与浏览器 DevTools Network 响应头；当前本机新浏览器链路无法复现该错误。
