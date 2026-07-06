# 执行日志：MES 手动重排应用系统异常修复

- BDD: 手动重排应用返回明确成功或业务错误 -> Given 用户已完成有效重排预览且排产前检查无阻断 / When 调用 replanApply / Then 后端不得因内部持久化约束返回泛化系统异常，成功时写入任务和追溯日志，失败时返回可定位的业务错误。
- GREEN: experience-preflight -> PASS，已读取 `docs/powershell-memory.md` 与 `docs/login-access.md`；本轮仅允许本机验证，不访问测试服/正式服。
- BLOCKER: login-preflight -> 官方最小登录路径启动 Playwright 失败，错误为 `Invalid file descriptor to ICU data received`，发生在浏览器启动阶段，未进入登录页；因此本轮暂不执行真实写入型 E2E，转为日志、接口和单元回归定位。
- ROOT_CAUSE: runtime-log -> `E:\Int\CacheData\IntRuoyi\runtime\backend-20260706-125836.out.log` 中 `/admin-api/mes/pro/auto-schedule/replan/apply` 在写入排产任务和 eDHR 缺少批次号告警后，提交阶段抛出 `org.springframework.transaction.UnexpectedRollbackException: Transaction rolled back because it has been marked as rollback-only`。
- ROOT_CAUSE: transaction-boundary -> `openOrCreateFromScheduleCompletion` 是 `@Transactional(rollbackFor = Exception.class)`；缺少批次号属于可预期业务前置条件，但异常从事务代理抛出后即使外层捕获，当前事务也已被标记 rollback-only。
- RED: `mvn --% -pl yudao-module-mes -Dtest=MesProAutoScheduleServiceImplTest#apply_shouldNotEnterTransactionalEdhrCreationWhenSchedulePrerequisiteMissing -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL，单模块缺少上游 `yudao-module-bpm` 编译产物，无法完成 RED 执行；随后改用 `-am` 补齐依赖链。
- CHANGE: `MesProEdhrBatchExecutionService#getScheduleCompletionMissingItems` -> 新增非事务前置条件检查入口，复用批次号、产品、工艺路线、工序、绑定和候选池校验。
- CHANGE: `MesProAutoScheduleServiceImpl#createEdhrBatchExecutionsAfterScheduleCompletion` -> 创建 eDHR 批次前先执行非事务前置检查；缺少前置条件时写入 `EDHR_BATCH_CREATION` warning 并 `continue`，不再进入事务创建方法。
- CHANGE: `MesProAutoScheduleServiceImplTest#apply_shouldNotEnterTransactionalEdhrCreationWhenSchedulePrerequisiteMissing` -> 锁定缺少批次号时排产应用仍成功、任务写入、已排数量同步、产生警告且不调用事务创建方法。
- GREEN: `mvn --% -pl yudao-module-mes -am -Dtest=MesProAutoScheduleServiceImplTest#apply_shouldNotEnterTransactionalEdhrCreationWhenSchedulePrerequisiteMissing -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，1 test, 0 failures, 0 errors。
- GREEN: `mvn --% -pl yudao-module-mes -am -Dtest=MesProAutoScheduleServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS，47 tests, 0 failures, 0 errors。
- GREEN: task-closeout-cleanup preview -> PASS，保留 `task.md` 与 `execution-log.md`，建议删除附属 `bug-regression-evidence.md`，blocked/warnings 均为 `<none>`。
- BLOCKER: task-closeout-cleanup apply -> 脚本只识别英文 `Current Status` 小节，中文 `当前状态` 被判定为 unknown；已补充 `Current Status: completed` 后重试。
- GREEN: task-closeout-cleanup apply -> PASS，删除附属 `bug-regression-evidence.md`，保留 `task.md` 与 `execution-log.md`，blocked/warnings 均为 `<none>`。
