# Bug Regression Evidence：远端重启 bucket SQL 引号解析

## Bug Summary

运行控制台重启测试服务器 `172.30.30.58` 后端时，远端 bucket 一致性检查失败，提示 `bash: command substitution:行2: 未预期的符号 '(' 附近有语法错误`。失败命令中的 MySQL SQL 使用双引号包裹，经过 PowerShell/SSH/native argument 传递后存在被远端 shell 剥离的风险，导致 SQL 函数括号暴露给 Bash 解析。

## Expected Behavior

远端重启脚本必须把 bucket 查询 SQL 作为完整 mysql `-e` 参数传递；在 SQL 可执行后，再按真实检查结果 fail fast。脚本不得跳过展厅媒体 bucket 检查。

## Reproduction

`python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py::test_remote_restart_quotes_mysql_bucket_sql_for_ssh_shell -q`

## Root Cause

`restart-int-ruoyi-remote.ps1` 通过 Windows PowerShell 调用 `ssh` 发送多行远端命令，bucket 查询 SQL 使用 `mysql -e "SELECT ... JSON_EXTRACT(config, '$.bucket') ..."`。嵌入的双引号在 PowerShell/native SSH 参数边界上不够稳定，一旦远端 shell 收到的 SQL 不再被双引号包住，`COALESCE(...)` / `JSON_EXTRACT(...)` 会被 Bash 当作命令语法解析，从而在 `(` 附近失败。

## Regression Test

新增 `test_remote_restart_quotes_mysql_bucket_sql_for_ssh_shell`，要求远端重启脚本使用 shell-safe 的单引号 SQL，并避免 `-e "SELECT ..."` 进入 SSH 远端命令。

## RED

RED: `python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py::test_remote_restart_quotes_mysql_bucket_sql_for_ssh_shell -q` -> FAIL，当前脚本未使用 shell-safe 单引号 SQL。

## GREEN

GREEN: `python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py::test_remote_restart_quotes_mysql_bucket_sql_for_ssh_shell -q` -> PASS。
GREEN: `python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py::test_remote_restart_blocks_showroom_media_bucket_inconsistency_before_backend_restart -q` -> PASS。
GREEN: `python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py -q` -> PASS，13 passed。
GREEN: `python -X utf8 -` 调用 `D:\Programs\Git\bin\bash.exe -n -c <bucket检查片段>` -> PASS。

## Verification

Verification: `git diff --check -- script/deploy/restart-int-ruoyi-remote.ps1 script/tests/test_runtime_control_scripts.py doc/tasks/20260604-remote-restart-bucket-sql-quoting` -> PASS，仅有 Windows 行尾规范化提示。

## Risk And Regression Scope

影响范围限定为 `script/deploy/restart-int-ruoyi-remote.ps1` 的 backend/full 重启前置检查；不修改发布、恢复、数据库或 MinIO 数据。

## Blockers And Follow-up

暂无。
