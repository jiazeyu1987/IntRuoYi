# Bug Regression Evidence：中文发布包名构建失败

## Bug Summary and Expected Behavior

运行控制台“构建发布包”传入 `ReleaseTag=26-06-04 21:22:26 QMS已导入` 后，发布脚本在包名校验阶段失败。期望行为是保留可读 `ReleaseTag` 用于 manifest、日志和历史记录，同时生成确定性的 ASCII 安全目录名用于本地发布目录、Docker tag 和 NAS 包路径；如果进程收到 `�` 这类 Unicode 替换字符，应明确阻塞并提示调用方传参编码已经损坏。

## Reproduction Command or Path

`powershell.exe -NoProfile -ExecutionPolicy Bypass -File D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\deploy\publish-int-ruoyi.ps1 -Mode build-release -ReleaseTag "26-06-04 21:22:26 QMS已导入" -SkipDatabaseSync -SkipMinioSync -NasConfigPath D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\runtime\runtime-control\nas-release-config\ec25cb31-94fb-4845-93b3-81907a0a07bd.json -NasServer 172.30.30.4 -NasShare IT共享 -NasReleaseRoot Backup/ReleasePackage`

## Root Cause

`script/deploy/publish-int-ruoyi.ps1` 的 `ConvertTo-ReleasePackageDirectoryName` 只把空格转 `_`、冒号转 `-`，随后用 `^[A-Za-z0-9][A-Za-z0-9_.-]{0,127}$` 校验目录名。中文说明属于非 ASCII 字符，被当作非法包名字符直接拒绝；如果调用链或输出链已把中文损坏成 `�`，旧错误也无法指出编码损坏的真正问题。

## Regression Test Added or Updated

`script/tests/test_publish_int_ruoyi_to_test_tooling.py` 新增：

- `test_publish_script_encodes_chinese_release_tag_to_ascii_directory_name`
- `test_publish_script_blocks_corrupted_release_tag_encoding`

## RED Command and Expected Failure

- RED: `python -X utf8 -m pytest script\tests\test_publish_int_ruoyi_to_test_tooling.py -k "chinese_release_tag or corrupted_release_tag" -q` -> FAIL，旧函数拒绝 `26-06-04 21:22:26 QMS已导入`，且 `QMS�ѵ���` 只返回泛化非法字符错误。

## GREEN Command and Passing Result

- GREEN: `python -X utf8 -m pytest script\tests\test_publish_int_ruoyi_to_test_tooling.py -k "chinese_release_tag or corrupted_release_tag" -q` -> PASS，2 passed。
- GREEN: `python -X utf8 -m pytest script\tests\test_publish_int_ruoyi_to_test_tooling.py -q` -> PASS，58 passed。
- GREEN: PowerShell parser check for `script\deploy\publish-int-ruoyi.ps1` -> PASS。
- GREEN: `python -X utf8 -m pytest script\tests\test_runtime_control_ops_scripts.py script\tests\test_runtime_control_scripts.py -q` -> PASS，19 passed。

## Verification

- Verification: `26-06-04 21:22:26 QMS已导入` 转换为 `26-06-04_21-22-26_QMS-u87cbe719ab3b`，符合发布目录、Docker tag 与 NAS 路径正则。
- Verification: `26-06-04 21:22:26 QMS�ѵ���` 触发 fail fast，错误包含 `ReleaseTag contains Unicode replacement characters` 与 `command invocation encoding is corrupted`。

## Risk and Regression Scope

修复范围限定在发布脚本 `ReleaseTag` 到包目录名的转换规则，以及对应脚本契约测试。未修改后端动作 API、NAS 凭据、数据库/MinIO 同步、部署目标或发布门禁；没有引入 fallback、mock 成功、异常吞噬或静默降级。

## Blockers and Follow-up Actions

当前无。真实构建发布包仍会访问 NAS 与本机构建依赖，本任务已完成本地脚本契约与语法验证。
