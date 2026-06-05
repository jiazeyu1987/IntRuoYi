# DCC 产品名称识别 Codex CLI 参数回归证据

## Bug Summary

用户点击 DCC 详情页“识别”后，后端调用 Codex CLI 失败：

`Codex CLI exited with code 2: error: unexpected argument '--ask-for-approval' found`

## Expected Behavior

后端使用当前配置的 Codex CLI 非交互执行产品名称识别时，approval 策略参数必须被当前 CLI 接受，请求不得因为 CLI 参数顺序错误在进入识别前失败。

## Reproduction

`codex exec --ask-for-approval never --help` -> FAIL，当前 CLI 报 `unexpected argument '--ask-for-approval'`。

`codex --help` -> 当前 CLI 显示 `--ask-for-approval` 是顶层参数，不是 `exec` 子命令参数。

## Root Cause

`DccProductNameCodexCliClientImpl` 当前把 `--ask-for-approval never` 追加在 `exec` 子命令之后，当前 Codex CLI 版本只在顶层命令接受该参数，因此子命令参数解析直接退出 code 2。

## Regression Test

新增/更新 `DccProductNameCodexCliClientImplTest`，用测试 CLI 断言 `--ask-for-approval never` 出现在 `exec` 之前；旧实现应失败，新实现应返回产品名称。

## RED

RED: `mvn -pl yudao-module-dcc -Dtest=DccProductNameCodexCliClientImplTest test` -> FAIL，新增回归测试复现 `Codex CLI exited with code 2: error: unexpected argument '--ask-for-approval' found`。

## GREEN

GREEN: `mvn -pl yudao-module-dcc -Dtest=DccProductNameCodexCliClientImplTest test` -> PASS，2 项测试通过。

`mvn -pl yudao-module-dcc '-Dtest=DccControlledFileProductNameRecognitionControllerTest,DccControlledFileMetadataUpdateControllerTest,DccControlledFileProductNameRecognitionServiceTest,DccControlledFileMetadataUpdateServiceTest,DccProductNameCodexCliClientImplTest' test` -> PASS，15 项测试通过。

`cmd.exe /c codex.cmd --ask-for-approval never exec --help` -> PASS，退出码 0，未出现 `unexpected argument`。

本地 48081 后端替换新 runtime jar 后 `/actuator/health` -> `UP`；通过前端代理调用不存在文件 ID 的识别接口返回 `Controlled file does not exist`，未再出现静态资源或 CLI 参数错误。

## Verification

GREEN: `python C:\Users\BJB110\.codex\skills\bug-regression-fix-loop\scripts\validate_bug_regression.py --evidence doc/tasks/20260605-dcc-product-name-recognition/bug-regression-evidence.md` -> PASS。

## Risk And Scope

影响范围限制在 DCC 产品名称识别的 Codex CLI 进程启动参数。不得引入 fallback，不得吞掉 CLI 失败，不得改为模拟识别结果。

## Blockers

无。
