# Request Command Log

## 2026-07-02 任务：20260702-schedule-order-workorder-code-display

### 用户需求

- `排产工单列表里,工单编号不显示`

### 已执行命令

- `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderControllerTest#getScheduleOrderPage_backfillsWorkOrderCodeFromLinkedWorkOrderWhenScheduleCodeMissing test` -> RED FAIL，复现历史排产记录 `erpWorkOrderCode` 为空时响应未补齐工单编码。
- `mvn -pl yudao-module-mes -Dtest=MesProScheduleOrderControllerTest#getScheduleOrderPage_backfillsWorkOrderCodeFromLinkedWorkOrderWhenScheduleCodeMissing test` -> GREEN PASS，1 个后端目标回归测试通过。
- `node tests/e2e/mes-schedule-order-workorder-link-static.spec.js` -> PASS。
- `node tests/e2e/mes-schedule-order-freeze-visibility-static.spec.js` -> PASS。
- `node tests/e2e/mes-pro-schedule-order-pool-static.spec.js` -> PASS。
- `python C:\Users\BJB110\.codex\skills\bug-regression-fix-loop\scripts\validate_bug_regression.py --evidence doc/tasks/20260702-schedule-order-workorder-code-display/bug-regression-evidence.md` -> PASS。
- `python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --workspace D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro --task-id 20260702-schedule-order-workorder-code-display --mode preview` -> PASS，预览无阻塞，未执行删除。

## 2026-07-01 任务：20260701-fix-mes-scheduler-role-scope-prod-missing

### 用户需求

- `/goal 成功构建并发布到测试服务器,正式服务器,备份服务器`

### 已执行命令

- `ssh root@172.30.30.57 ... mysql ...` -> PASS，只读确认正式库租户 1 缺少 `排产员/mes_scheduler`，并确认 `20260629_mes_smart_scheduling_role_scope` 在 prod 失败。
- `rg -n "Missing enabled MES scheduler role|mes_scheduler|排产员" ...` -> PASS，定位 SQL 当前对排产员角色只 fail fast，不创建基线。
- `apply_patch` -> 新建任务文档、数据库证据文档，并补充 RED 合同测试。
- `python -X utf8 -m pytest script/tests/test_mes_smart_scheduling_role_scope_sql.py -q` -> FAIL，确认 RED。
- `apply_patch` -> 更新 `20260629_mes_smart_scheduling_role_scope.sql`，恢复/创建租户 1 排产员角色并解析目标 ID。
- `python -X utf8 -m pytest script/tests/test_mes_smart_scheduling_role_scope_sql.py script/tests/test_mes_smart_scheduling_role_assignment_sql.py -q` -> PASS，26 passed。
- `python -X utf8 script/release/run-release-migration-policy-gate.py --sql-root sql/mysql` -> PASS，migrationCount=236。
- `python -X utf8 tool/verify_tdd_compliance.py --repo . --task-dir doc/tasks/20260701-fix-mes-scheduler-role-scope-prod-missing` -> PASS。
- `apply_patch` -> 标记后端任务完成，记录后续必须使用新提交、新 releaseTag 重新发布。

## 2026-07-01 任务：20260701-edhr-phase6-module-dedup

### 用户需求

- `当前实现的phase1~5与edhr里其他的模块有重复的吗,或者其他有哪些edhr的模块可以删除吗`
- `继续`

### 已执行命令

- `Get-Content -Encoding utf8 D:\ProjectPackage\Int\IntRuoyi\docs\powershell-memory.md`
- `Get-Content -Encoding utf8 D:\ProjectPackage\Int\IntRuoyi\docs\experience-index.md`
- `Get-Content -Encoding utf8 D:\ProjectPackage\Int\IntRuoyi\docs\worktree-memory.md`
- `Get-Content -Encoding utf8 C:\Users\BJB110\.codex\skills\simplify-codebase\SKILL.md`
- `rg -n "EdhrRelease|Release|Audit|DomainTrace|PermissionMatrix|DhrTemplate|Recordbook|BatchExecution|Workbench|Simulate|Review" yudao-module-mes/src/main yudao-module-mes/src/test doc/tasks/20260701-edhr-phase6-module-dedup -S`
- `apply_patch` -> 新建并更新 Phase 6 后端任务台账与执行日志，记录后端无已证明可安全删除接口，本轮不删除放行、审计、权限、模板、记录簿等专业后台能力。
- `python C:\Users\BJB110\.codex\skills\task-closeout-cleanup\scripts\task_closeout.py --task-id 20260701-edhr-phase6-module-dedup --mode preview` -> BLOCKED，无删除项；因当前分支无法快进合并到 `int_main` 且主工作区 `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro` 有脏改，未执行 apply。
- `git add -- doc/tasks/20260701-edhr-phase6-module-dedup/task.md doc/tasks/20260701-edhr-phase6-module-dedup/execution-log.md`
- `git commit -m '任务: 记录eDHR后端去重结论'` -> FAIL，缺少 `TDD_TASK_DIR`。
- `$env:TDD_TASK_DIR='D:\ProjectPackage\Int\IntRuoyiWorktrees\edhr_phase\ruoyi-vue-pro\doc\tasks\20260701-edhr-phase6-module-dedup'; git commit -m '任务: 记录eDHR后端去重结论'` -> PASS，提交 `cda9574ef7`。
