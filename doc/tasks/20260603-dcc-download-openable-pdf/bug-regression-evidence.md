# Bug Regression Evidence: DCC 默认下载返回可打开 PDF

## Bug Summary

DCC 受控文件默认下载此前返回 AES-GCM 加密 `.dcc` 包，用户从 DCC 页面下载后不能直接打开 PDF。用户已确认默认下载策略应改为可直接打开的受控 PDF，并要求检查其它 DCC 下载入口后统一修改。

## Expected Behavior

所有 DCC 受控文件默认下载入口复用同一下载契约：返回真实受控 PDF 文件名、`application/pdf` 内容和 PDF 字节；响应保留 `X-DCC-Download-Request-Id`、`X-DCC-Access-Event-Code`、`X-DCC-Plain-SHA256` 审计证据；默认下载不再返回 `.dcc` 后缀、加密策略头、artifact 头或密文摘要头。

## Reproduction

- RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFileQueryServiceTest#readDownloadFile_returnsOpenableControlledPdfWithoutEncryptionPackage test` -> FAIL，旧服务层仍依赖加密网关并抛出 `DCC download encryption contract is missing`。
- RED: `mvn -pl yudao-module-dcc -Dtest=DccControlledFilePreviewDownloadApiTest#downloadControlledFile_returnsOpenablePdfAndDoesNotExposeEncryptionPackageHeaders test` -> FAIL，旧 Controller 仍暴露加密包响应头。
- RED: `node scripts/dcc-frontend-api-fail-closed-contract.test.mjs` -> FAIL，旧前端契约仍要求 `X-DCC-Encryption-Policy-Version`。

## Root Cause

根因在 `DccControlledFileQueryServiceImpl.readDownloadFile` 的服务层交付策略：读取源文件前后会创建下载审计，但最终调用 AES-GCM 下载加密网关生成密文包，Controller 和前端契约也随之要求密文包证据头。多个前端按钮复用 `triggerControlledFileDownload`，因此必须统一修改服务层产物契约和前端下载头断言，而不是只改单个按钮或文件名。

## Regression Tests

- 后端服务层与 Controller：`DccControlledFileQueryServiceTest`、`DccControlledFilePreviewDownloadApiTest`。
- 前端契约：`scripts/dcc-frontend-api-fail-closed-contract.test.mjs`。
- 真实路径 E2E：`doc/tasks/20260603-dcc-download-openable-pdf/verify-openable-pdf-download.e2e.mjs`。

## Verification

- GREEN: `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFilePreviewDownloadApiTest,DccControlledFileQueryServiceTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，51 tests。
- GREEN: `node scripts\dcc-frontend-api-fail-closed-contract.test.mjs` -> PASS，10 tests。
- GREEN: `$env:NODE_OPTIONS='--max-old-space-size=8192'; pnpm ts:check` -> PASS。
- E2E: `node doc\tasks\20260603-dcc-download-openable-pdf\verify-openable-pdf-download.e2e.mjs` -> PASS，测试租户 `aoteman` 下载真实受控文件 `2054545668044046252`，详情页和 viewer 模式均保存 `codex-e2e-stamped.pdf`，响应为 `application/pdf`，SHA256 匹配 `X-DCC-Plain-SHA256`，旧加密头不存在。

## Risk And Regression Scope

本次不新增 fallback，也不保留默认 `.dcc` 交付分支。风险集中在下载审计字段名仍沿用 `encryption_*` 历史命名，当前按交付审计记录使用，密文字段置空；已由服务层测试覆盖成功记录、审计失败关闭、源文件读取失败关闭和响应头契约。

## Blockers And Follow-up

- 当前 blocker：无。
- 后续如要恢复加密包交付，应作为单独显式需求新增独立入口或策略，不得重新把默认下载静默切回 `.dcc`。
