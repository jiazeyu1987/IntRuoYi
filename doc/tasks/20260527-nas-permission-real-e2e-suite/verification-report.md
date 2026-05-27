# 独立放行报告：NAS 权限恢复真实 E2E 后端修复

## Objective

验证后端修复是否支撑 NAS 权限转移恢复真实 E2E，并判断当前代码是否可融合进 `int_main`。

## Checklist

| 检查项 | 结论 | 证据 |
| --- | --- | --- |
| 表结构列宽支持真实版本与 `sha256:` hash | PASS | SQL pytest 3 个测试通过，测试库已演练迁移 |
| 恢复计划后台执行 | PASS | `DccNasPermissionRestoreExecutionSchedulerTest` 通过，测试租户真实恢复 `restoreId=5` 完成 |
| 调度异常 no-fallback | PASS | 调度器 fail-fast 单测通过，异常不再 catch-and-continue |
| DCC 目录访问规则 `subjectType` 字符串契约 | PASS | `DccDirectoryControllerTest`、`DccDirectoryAdminServiceImplTest` 通过，前端访问规则类型同步 |
| 测试租户真实 E2E 写路径 | PASS | `PASS: test-write taskId=42, restoreId=12, directories=2, rules=47, unmapped=0, savedMappings=0, blockers=0` |
| 芋道源码/admin 只读验证 | PASS | `PASS: admin-readonly baseUrl=http://172.30.30.58:8081` |
| 身份映射保存分支 | PASS | `PASS: test-mapping taskId=39, restoreId=10, directories=2, rules=47, unmapped=1, savedMappings=1, blockers=0` |
| blocker/禁用恢复分支 | PASS | `PASS: test-blocker taskId=41, unmapped=0, blockers=1` |
| fixture 非污染 | PASS | 后续 `test-write taskId=42` 在 mapping/blocker 后仍 `unmapped=0, blockers=0` |

## Decision

- `int_main`：GO。后端目标测试、测试租户真实写路径、身份映射分支、blocker 分支、fixture 非污染复验和芋道源码/admin 只读验证已通过。
- Release：GO for this E2E/data gate。发布前仍需按常规发布清单复核目标环境和待合并 diff。
- Commit：可按任务边界提交本任务相关改动；不得混入无关并行改动。
