# DCC 下载文件名头回归证据

## Bug

点击 `下载当前受控版本` 后，前端提示 `DCC download response missing required filename`，下载流程无法继续保存后端返回的文件名。

## Expected

DCC 下载接口必须返回 `Content-Disposition` 文件名，并在跨域响应的 `Access-Control-Expose-Headers` 中暴露 `Content-Disposition`，同时继续暴露 DCC 下载审计与加密证据头。

## Reproduction

在当前代码下为 `DccControlledFilePreviewDownloadApiTest#downloadControlledFile_delegatesDownloadRequestIdToQueryServiceAndExposesEvidenceHeaders` 增加 `Content-Disposition` 暴露断言后运行目标测试，断言失败，证明后端响应未暴露文件名头。

## Root Cause

`DccControlledFileController.downloadControlledFile` 设置了 `Content-Disposition`，但 `Access-Control-Expose-Headers` 只包含 DCC 自定义证据头。前端与后端跨端口访问时，浏览器不会把未暴露的 `Content-Disposition` 交给 Axios，导致前端文件名解析为空并按契约报错。

## RED

RED: `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFilePreviewDownloadApiTest#downloadControlledFile_delegatesDownloadRequestIdToQueryServiceAndExposesEvidenceHeaders -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, `Access-Control-Expose-Headers` 未包含 `Content-Disposition`。

## GREEN

GREEN: `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFilePreviewDownloadApiTest#downloadControlledFile_delegatesDownloadRequestIdToQueryServiceAndExposesEvidenceHeaders -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, 下载响应已暴露 `Content-Disposition`。

## Verification

- `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFilePreviewDownloadApiTest#downloadControlledFile_delegatesDownloadRequestIdToQueryServiceAndExposesEvidenceHeaders -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS。
- `mvn --% -pl yudao-module-dcc -Dtest=DccControlledFilePreviewDownloadApiTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，7 tests。

## Blockers

无。
