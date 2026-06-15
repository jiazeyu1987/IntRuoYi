# Database Schema Evidence

## Data Change Goal

本任务不新增业务 schema。目标是新增一个测试服 SQL 快应用入口，让操作者能在开发联调阶段显式选择 SQL 文件并快速应用到测试服数据库。

## Affected Entities

- Runtime Control 操作枚举与参数。
- 测试服远端 MySQL 容器 `intruoyi-mysql`。
- 目标数据库 `ruoyi-vue-pro`。

## Database Engine And Tool

- Engine: MySQL 8.0。
- Execution tool: `docker exec -i intruoyi-mysql mysql --default-character-set=utf8mb4 ruoyi-vue-pro`。
- Transport: SSH/SCP 到测试服临时目录。

## Safety Analysis

- 只允许测试服目标主机。
- SQL 文件必须由操作者显式指定。
- 执行前检查 SQL 文件存在、非空、扩展名为 `.sql`。
- 执行前检查目标库基础表 `system_tenant`。
- 不执行整库 dump/import，不删除数据库，不同步 MinIO。
- 不标记发布包状态，不写正式服。

## Rollback Or Recovery Plan

SQL 文件本身必须由操作者负责可回滚设计。该快应用入口只提供受控执行通道；遇到破坏性 SQL、回滚不明确或测试数据风险时，操作者应改走正式迁移/备份恢复流程。

## BDD Scenarios

- `BDD: 测试服 SQL 快应用 -> Given/When/Then`，见 `execution-log.md`。
- `BDD: 缺少前置条件直接失败 -> Given/When/Then`，见 `execution-log.md`。
- `BDD: 快应用不替代发布 -> Given/When/Then`，见 `execution-log.md`。

## RED Evidence

- RED: `python -X utf8 -m pytest script\tests\test_runtime_control_ops_scripts.py -q` initially failed because `apply-test-db-sql` and `script/deploy/apply-test-db-sql.ps1` did not exist.
- RED: `mvn -pl yudao-module-infra -Dtest=RuntimeControlServiceImplTest#executeApplyTestDbSqlShouldDispatchOnlyTestServerScript+executeApplyTestDbSqlShouldRequireSqlPath+executeNonDbQuickApplyActionShouldRejectSqlPath test` initially failed because `RuntimeControlActionReqVO` did not expose `sqlPath`.
- RED: `node tests\e2e\runtime-control-test-db-quick-apply-static.spec.js` initially failed because the runtime control frontend had no quick SQL apply action.

## GREEN Evidence

- GREEN: `python -X utf8 -m pytest script\tests\test_runtime_control_ops_scripts.py -q` passed with 6 tests.
- GREEN: `mvn -pl yudao-module-infra -Dtest=RuntimeControlServiceImplTest#executeApplyTestDbSqlShouldDispatchOnlyTestServerScript+executeApplyTestDbSqlShouldRequireSqlPath+executeNonDbQuickApplyActionShouldRejectSqlPath test` passed with 3 tests.
- GREEN: `mvn -pl yudao-module-infra -Dtest=RuntimeControlServiceImplTest test` passed with 65 tests.
- GREEN: `node tests\e2e\runtime-control-test-db-quick-apply-static.spec.js` passed.
- GREEN: `node tests\e2e\runtime-control-static.spec.js` passed.
- GREEN: `node tests\e2e\runtime-control-release-package-static.spec.js` passed.

## Migration Verification

- 本任务没有直接执行真实 SQL，不产生 schema 迁移落库结果。
- 快应用脚本静态门禁验证了：固定测试服 `172.30.30.58`、`.sql` 文件、非空 SQL、`system_tenant` 基表、`docker exec -i`、`--default-character-set=utf8mb4`、后端 `/actuator/health`。
- 后端单测验证了：新动作只调度 `script/deploy/apply-test-db-sql.ps1`，传入 `-SqlPath`、测试服 `-ServerHost 172.30.30.58` 和 `/opt/intruoyi/runtime`，且不追加 NAS 发布包参数。

## Blockers

真实测试服 SQL 执行需要当前任务明确授权和具体 SQL 文件；本实现任务不执行真实远端写库。
