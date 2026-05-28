# Bug Regression Evidence：运行控制服务 Spring 构造器装配

## Bug Summary

本地后端重启时，Spring 创建运行控制相关 Bean 失败，日志显示 `No default constructor found`。启动失败发生在 NAS 备份读取修复之后，因为 `RuntimeBackupDrillServiceImpl` 和 `RuntimeOpsCandidateServiceImpl` 同时保留生产构造器和测试便利构造器，Spring 无法在多构造器场景下自动选择生产构造器。

## Expected Behavior

运行控制备份演练服务和回滚/恢复候选服务应通过 `RuntimeBackupNasRepository` 注入启动，不应因为测试便利构造器影响 Spring 生产装配。

## Reproduction

- Reproduction command: direct local backend start on `48081` after rebuilding `yudao-server.jar`。
- Observed failure: `RuntimeOpsCandidateServiceImpl` / `RuntimeBackupDrillServiceImpl` 启动阶段报 `No default constructor found`，应用退出。

## Root Cause

两个 `@Service` 类存在多个构造器，但生产构造器没有显式 `@Autowired`。Spring 在多构造器且无注解时尝试无参构造器，类中不存在无参构造器，导致 Bean 创建失败。

## Regression Test

- Added: `RuntimeControlSpringWiringTest.runtimeBackupServicesShouldUseExplicitSpringConstructors`
- Coverage: 使用 `AnnotationConfigApplicationContext` 注册 `RuntimeBackupNasRepository`、`RuntimeBackupDrillServiceImpl` 和 `RuntimeOpsCandidateServiceImpl`，验证 Spring 能按接口取得两个服务 Bean。

## RED Evidence

- RED: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlSpringWiringTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，expected reason: `RuntimeBackupDrillServiceImpl` 无明确 Spring 构造器，`No default constructor found`。

## GREEN Evidence

- GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlSpringWiringTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，1 test。
- GREEN: `mvn -pl yudao-module-infra "-Dtest=RuntimeControlSpringWiringTest,RuntimeBackupDrillServiceImplTest,RuntimeRollbackCandidateServiceImplTest,RuntimeRestoreCandidateServiceImplTest,RuntimeControlServiceImplTest,RuntimeControlHighRiskActionContractTest,RuntimeOpsGuideServiceImplTest,RuntimeOpsResponsibilityServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，51 tests。
- GREEN: local backend restart on `48081` with explicit local DCC signature evidence config -> PASS，`GET /actuator/health` 返回 `{"status":"UP"}`。

## Verification

- Targeted regression command passed for the new Spring wiring test.
- Runtime-control regression command passed for backup drill, rollback/restore candidates, high-risk actions, guide, responsibility, and Spring wiring.
- Local backend process PID `49576` is listening on `48081`; `Invoke-RestMethod http://127.0.0.1:48081/actuator/health` returned `{"status":"UP"}`。

## Risk And Scope

变更仅给两个生产构造器增加显式 Spring 注入标注，并增加装配回归测试。没有改变 NAS 目录读取逻辑、候选校验规则或高风险动作参数。

## Blockers And Follow-Up

- 官方本地重启脚本仍被全局 mixed worktree 配对校验阻断：`showroom-hall-description-export` 缺少配对前端 worktree。
- 本地数据库缺少 `dcc_nas_acl_restore_plan`，启动后 DCC NAS ACL 恢复计划定时任务会记录 SQL 错误；该问题不阻断本次运行控制后端重启。
