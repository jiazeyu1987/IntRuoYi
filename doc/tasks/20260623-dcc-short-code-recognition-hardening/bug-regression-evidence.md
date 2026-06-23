# Bug Summary and Expected Behavior

- Bug：DCC 文件名直连识别当前使用 `containsIgnoreCase` + 最长唯一编码规则，短编码如 `IN`、`OC`、`EC` 可能在普通文件名 token 中被误识别，随后直接跳过内容识别并回写错误项目。
- Expected Behavior：低置信度短编码不能仅凭文件名直接命中；只有边界清晰且高置信度的编码才允许直连。

## Reproduction Command or Path

- 通过 `DccControlledFileProjectCodeRecognitionServiceTest` 新增短编码误命中样例复现。

## Root Cause

- 当前 `recognizeProjectCodeFromSourceFileName(...)` 对候选编码仅做 `containsIgnoreCase` 过滤，再按“最长唯一编码”直接命中；这会把低置信度短编码以及嵌入更长 ASCII token 的编码子串误当作完整项目编码，并跳过后续内容识别。

## Regression Test Added or Updated

- `DccControlledFileProjectCodeRecognitionServiceTest`

## RED Command and Expected Failure

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-dcc-short-code-recognition-hardening\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileProjectCodeRecognitionServiceTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL，3 个新增回归用例显示当前实现未调用 `fileService.getFileContent(...)` 和 `codexCliClient.recognizeProjectCode(...)`，说明文件名直连误命中仍在发生。

## GREEN Command and Passing Result

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-dcc-short-code-recognition-hardening\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileProjectCodeRecognitionServiceTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，`Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`
GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyiWorktrees\ruoyi-vue-pro-dcc-short-code-recognition-hardening\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileProjectCodeRecognitionServiceTest,DccProjectCodeCodexCliClientImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，`Tests run: 20, Failures: 0, Errors: 0, Skipped: 0`

## Verification

- 已验证短编码嵌入长 token、两位短编码独立片段、长编码嵌入更长 ASCII token 三类样例都会继续正式识别链路，不再直接跳过内容读取。
- 已验证现有长编码快捷路径 `RE-STM-MM-017-04` 相关测试仍通过。

## Risk and Regression Scope

- 风险：如果规则收得过严，可能误伤原本稳定的长编码快捷路径。
- 回归范围：`DccControlledFileProjectCodeRecognitionServiceImpl` 文件名直连规则与 `DccProjectCodeCodexCliClientImpl` 触发边界。

## Blockers and Follow-up Actions

- 如需最终验证低置信度文件名继续走内容识别，需等测试服内容识别运行时任务完成后联动验证。
