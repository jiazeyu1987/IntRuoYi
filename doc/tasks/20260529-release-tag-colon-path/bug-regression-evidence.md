# Bug Regression Evidence：冒号发布包名构建路径错误

## Bug Summary and Expected Behavior

运行控制台构建发布包默认传入 `ReleaseTag=YY-MM-DD HH:MM:SS`，发布脚本把该值直接作为 Windows 本地目录名，导致 `New-Item` 在冒号处失败。期望行为是保留可读 `ReleaseTag`，同时使用确定性的文件系统安全目录名存储和查找发布包。

## Reproduction Command or Path

`powershell.exe -NoProfile -ExecutionPolicy Bypass -File D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\deploy\publish-int-ruoyi.ps1 -Mode build-release -ReleaseTag 26-05-29 10:18:24 -SkipDatabaseSync -SkipMinioSync -NasConfigPath <runtime-json> -NasReleaseRoot int-ruoyi/releases`

## Root Cause

`script/deploy/publish-int-ruoyi.ps1` 在 `ReleaseTag` 非空时执行 `$Tag = $ReleaseTag`，随后 `$releaseDir = Join-Path $localTempRoot $Tag`。默认发布包名包含 `:`，Windows 文件系统路径段不支持该字符。

## Regression Test Added or Updated

`script/tests/test_publish_int_ruoyi_to_test_tooling.py` 增加发布包目录名转换合同测试。

## RED Command and Expected Failure

- RED: `python -X utf8 -m pytest script\tests\test_publish_int_ruoyi_to_test_tooling.py -q` -> FAIL，新增 `test_publish_script_uses_path_safe_directory_for_human_release_tag` 发现脚本缺少 `ConvertTo-ReleasePackageDirectoryName`。

## GREEN Command and Passing Result

- GREEN: `python -X utf8 -m pytest script\tests\test_publish_int_ruoyi_to_test_tooling.py -q` -> PASS，23 passed。
- GREEN: `python -X utf8 -m pytest script\tests\test_runtime_control_ops_scripts.py -q` -> PASS，5 passed。
- GREEN: PowerShell parser check for `script\deploy\publish-int-ruoyi.ps1` -> PASS。
- GREEN: `python C:\Users\BJB110\.codex\skills\bug-regression-fix-loop\scripts\validate_bug_regression.py --evidence doc/tasks/20260529-release-tag-colon-path/bug-regression-evidence.md` -> PASS。

## Verification

- Verification: inline conversion check -> PASS，`26-05-29 10:18:24` 转换为 `26-05-29_10-18-24`，符合发布目录和 Docker tag 正则。

## Risk and Regression Scope

修复范围限定在发布脚本目录名转换和 NAS 包路径定位；不改变后端动作 API、不跳过构建步骤、不吞异常、不引入 mock 或静默降级。

## Blockers and Follow-up Actions

当前无。
