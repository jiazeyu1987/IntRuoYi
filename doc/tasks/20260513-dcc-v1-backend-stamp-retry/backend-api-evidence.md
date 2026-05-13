# Scope

- DCC stamp retry API
- DCC stamp failure recovery path

## Contract

- A `STAMP_FAILED` controlled file can be retried explicitly.
- Retry must reuse the existing DCC finalization path and update the DCC record and stamp record consistently.
- Retry must fail fast for records that are not in `STAMP_FAILED`.

## Validation

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileFinalizationServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-server -am -DskipTests package` -> PASS
- Direct isolated-runtime retry verification -> PASS

## BDD:

- 管理员对盖章失败的 DCC 文件执行重试

## RED:

- `mvn --% -f D:\wt\dccred2\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileFinalizationServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, because the retry method and retry-specific error code were missing

## GREEN:

- `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\.worktrees\dcc-v1-backend\pom.xml -pl yudao-module-dcc -Dtest=DccControlledFileFinalizationServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS
- `curl.exe -s -X POST "http://127.0.0.1:48082/admin-api/dcc/controlled-files/2054545668044042241/stamp-retry" -H "Authorization: Bearer <fresh-admin-token>"` -> PASS

## Verification

- Backend exposes an explicit stamp-retry endpoint.
- Retry is limited to `STAMP_FAILED` records in service-level validation.
- The isolated runtime can recover a failed record back to `STAMPED`.

## Blockers

- None after implementation.
