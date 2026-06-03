# 缺陷回归证据：DCC 文件下载失败

## Bug

用户在 DCC 受控浏览页点击现行文件“下载”时，页面提示“下载失败，请查看错误提示后重试”。期望行为是：有下载权限的用户点击下载后，后端返回 DCC 加密文件字节、服务端文件名和审计证据响应头，前端可以读取文件名并触发浏览器下载。

## Expected

有下载权限的用户点击下载后，后端必须返回 DCC 加密文件字节、`Content-Disposition` 文件名和 DCC 审计证据响应头，并通过 `Access-Control-Expose-Headers` 暴露 `Content-Disposition`，前端必须完成浏览器下载。

## Reproduction

- API 复现命令：`node doc/tasks/20260602-dcc-download-failure/verify-download-response-headers.mjs`
- 真实前端路径：`http://localhost:8081` 登录测试租户 `aoteman`，点击 `DCC文控中心 -> DCC受控浏览 -> 下载`。

## Root Cause

运行中的 48081 后端使用旧包 `D:\ProjectPackage\Int\IntRuoyi\output\runtime\backend-20260602-200530.jar`。旧包下载响应返回 `200` 和文件字节，但 `Access-Control-Expose-Headers` 未包含 `Content-Disposition`，浏览器前端无法读取服务端文件名，触发前端下载契约错误并显示统一失败提示。当前源码已有正确响应头契约，修复动作是重新打包并把本机 48081 切换到当前源码 jar。

## Regression test added or updated

- 新增运行时回归脚本：`doc/tasks/20260602-dcc-download-failure/verify-download-response-headers.mjs`
- 既有源码回归测试：`DccControlledFilePreviewDownloadApiTest` 覆盖 DCC 下载响应头和证据头契约。

## RED command and expected failure

RED: `node doc/tasks/20260602-dcc-download-failure/verify-download-response-headers.mjs` -> FAIL，旧运行包返回的 `Access-Control-Expose-Headers` 不包含 `Content-Disposition`。

## GREEN command and passing result

GREEN: `node doc/tasks/20260602-dcc-download-failure/verify-download-response-headers.mjs` -> PASS，测试租户真实现行文件 `CODEX-E2E-FOURTH-5662414` 下载响应包含并暴露 `Content-Disposition`。

GREEN: `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFilePreviewDownloadApiTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，7 tests。

GREEN: Playwright 真实前端路径 -> PASS，浏览器下载 `codex-e2e-stamped.pdf.dcc`，下载字节 `1143`，失败 toast 数量 `0`。

## Verification

最终验证覆盖 API 回归脚本、DCC 控制器单测、真实前端路径 Playwright 下载事件和响应头断言。

## Risk and regression scope

本次没有改业务源码，只将本机运行包同步到已通过单测的当前源码构建。回归范围覆盖 DCC 下载响应头契约、证据头契约、运行时 API 下载和真实前端按钮下载。

## Blockers

无阻塞。E2E 前发现本机前端依赖目录缺失，已用 `pnpm install --frozen-lockfile` 按锁文件恢复并重启 8081；该操作未修改前端源码或 lockfile。
