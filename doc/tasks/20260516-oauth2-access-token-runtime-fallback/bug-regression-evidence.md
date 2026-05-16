# Bug Regression Evidence

## Bug Summary And Expected Behavior

- Bug: fresh login could succeed, but the first protected request afterward
  still 500ed because Redis access-token lookup threw a runtime
  `ClassCastException`.
- Expected behavior: if Redis token lookup fails at runtime, the service should
  continue with the existing MySQL token lookup path instead of surfacing a 500
  to callers.

## Reproduction

- Runtime symptom: protected requests such as `/admin-api/dcc/file-categories`
  failed right after fresh login.
- Targeted regression command:
  `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system -Dtest=OAuth2TokenServiceRuntimeFallbackTest,OAuth2AccessTokenRedisDAOTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Root Cause

- `OAuth2TokenServiceImpl.getAccessToken()` trusted the Redis DAO call to be
  self-contained.
- In the live runtime, the Redis lookup could still throw a runtime exception
  before the service reached the MySQL fallback logic.
- Because the service did not catch that runtime failure, the protected request
  aborted before the DB lookup had a chance to recover.

## Regression Test Added

- `yudao-module-system/src/test/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2TokenServiceRuntimeFallbackTest.java`

This regression test asserts that:

- a runtime Redis lookup failure does not abort `getAccessToken`
- the service falls back to `oauth2AccessTokenMapper.selectByAccessToken`
- the successfully recovered token is written back to Redis

## Verification

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-system -Dtest=OAuth2TokenServiceRuntimeFallbackTest,OAuth2AccessTokenRedisDAOTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, `OAuth2TokenServiceRuntimeFallbackTest` observed the runtime `ClassCastException` escaping from `oauth2AccessTokenRedisDAO.get(...)`.

GREEN: same Maven command -> PASS.

GREEN: live runtime follow-up -> PASS, fresh login plus `/admin-api/dcc/file-categories` now returns `code=0` instead of a token-cache 500.

## Risk And Regression Scope

- The fix is limited to service-level error containment around Redis token
  lookup.
- Redis healthy-path behavior remains unchanged.
- The DB fallback path already existed, so this change only restores that path
  under runtime cache failure.

## Blockers And Follow-up

- No blocker remains for this scoped backend fix.
- Follow-up: the broader DCC frontend entry/watermark task is still blocked by
  runtime DCC route configuration data, which is separate from this OAuth2
  token fallback issue.
