# Scope

- DCC workflow submit persistence for `dcc_controlled_file`
- DCC workflow route snapshot persistence for `dcc_controlled_file_route_snapshot`

## Contract

- `/dcc/controlled-files/submit` must be able to persist the controlled-file header row.
- `/dcc/controlled-files/submit` must be able to persist the resolved route snapshots.
- The fix must not add fallback storage or bypass the DCC workflow service.

## Validation

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileMapperTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-server -am -DskipTests package` -> PASS
- Direct runtime verification against `48082` -> PASS, `submit` returned controlled-file id `2054538769366069249` and created one runtime BPM task

## BDD:

- 提交人通过 DCC 提交接口创建一条受控文件审批单

## RED:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileMapperTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL before the fix, because the H2 DCC schema lacked `effective_date`
- Direct submit verification against `48082` -> FAIL before the fix, because MySQL rejected the insert with `Field 'id' doesn't have a default value`

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileMapperTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileWorkflowServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `curl.exe -s -X POST "http://127.0.0.1:48082/admin-api/dcc/controlled-files/submit" ... --data-binary @dcc-happy-path-submit.json` -> PASS, returning `{"code":0,"msg":"","data":"2054538769366069249"}`

## Verification

- DCC base schema now declares `AUTO_INCREMENT` ids for the DCC tables instead of raw `BIGINT NOT NULL`.
- The H2 test schema now matches the workflow columns, including `effective_date` and `remark`.
- The mapper test proves inserts succeed without manually assigning `id`.
- The real runtime submit path now persists the file row, route snapshot row, and BPM runtime task.

## Blockers

- Code blocker: resolved.
- Runtime note: the isolated validation environment needed the DCC file storage to point at an accessible local MinIO bucket before submit verification could run; that prerequisite was already addressed during the previous upload-contract task.
