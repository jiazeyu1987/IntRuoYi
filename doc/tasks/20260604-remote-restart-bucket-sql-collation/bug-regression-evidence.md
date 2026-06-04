# Bug Regression Evidence：远端 bucket SQL collation 错误

## Bug Summary

测试服后端重启已应用上一轮 SSH-safe SQL 后，MySQL 报 `Illegal mix of collations (utf8mb4_bin,COERCIBLE) and (latin1_swedish_ci,IMPLICIT) for operation 'coalesce'`。这说明脚本代码已应用，但 SQL 内的空字符串表达式与 JSON 返回值排序规则不一致。

## Expected Behavior

bucket 查询 SQL 不应混合不同 collation 的字符串表达式；若 bucket 正常存在，应返回 bucket；若返回 `NULL` 或空值，脚本应在重启前 fail fast。

## Reproduction

`python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py::test_remote_restart_bucket_sql_avoids_collation_sensitive_coalesce -q`

## Root Cause

上一轮为避免 SSH 远端 shell 解析 SQL 括号，把 SQL 改成了单引号包裹，并用 `CAST(0x242e6275636b6574 AS CHAR)` 表达 `$.bucket`、用 `SUBSTRING(CAST(0x20 AS CHAR), 1, 0)` 表达空字符串。测试服 MySQL 中 `JSON_UNQUOTE(JSON_EXTRACT(...))` 返回 `utf8mb4_bin` 字符串，而默认空字符串表达式带 `latin1_swedish_ci`，二者进入 `COALESCE` 后触发 collation 混用错误。

## Regression Test

新增 `test_remote_restart_bucket_sql_avoids_collation_sensitive_coalesce`，禁止远端 bucket SQL 使用 `COALESCE(JSON_UNQUOTE(...), ...)`，并要求 shell 显式处理 MySQL `NULL` 返回。

## RED

RED: `python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py::test_remote_restart_bucket_sql_avoids_collation_sensitive_coalesce -q` -> FAIL，脚本仍包含 collation-sensitive 的 `COALESCE`。

## GREEN

GREEN: `python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py::test_remote_restart_bucket_sql_avoids_collation_sensitive_coalesce -q` -> PASS。
GREEN: `python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py::test_remote_restart_quotes_mysql_bucket_sql_for_ssh_shell -q` -> PASS。
GREEN: `python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py::test_remote_restart_blocks_showroom_media_bucket_inconsistency_before_backend_restart -q` -> PASS。
GREEN: `python -X utf8 -m pytest script/tests/test_runtime_control_scripts.py -q` -> PASS，14 passed。
GREEN: `python -X utf8 -` 调用 `D:\Programs\Git\bin\bash.exe -n -c <bucket检查片段>` -> PASS。

## Verification

Verification: `git diff --check -- script/deploy/restart-int-ruoyi-remote.ps1 script/tests/test_runtime_control_scripts.py doc/tasks/20260604-remote-restart-bucket-sql-collation` -> PASS，仅有 Windows 行尾规范化提示。

## Risk And Regression Scope

影响范围限定为 `script/deploy/restart-int-ruoyi-remote.ps1` 的 backend/full 重启前置 bucket 查询；不修改测试服数据库、MinIO 或文件配置。

## Blockers And Follow-up

暂无。
