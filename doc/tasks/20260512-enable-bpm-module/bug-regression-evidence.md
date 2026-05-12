# Bug Regression Evidence: Enable BPM module

## Bug Summary

The server returned `[工作流模块 yudao-module-bpm - 已禁用][参考 https://doc.iocoder.cn/bpm/ 开启]` for BPM paths because `yudao-module-bpm` was not enabled in the backend build.

## Expected Behavior

The backend build includes `yudao-module-bpm`, and `yudao-server` can load BPM controllers from its runtime classpath.

## Reproduction

RED: `mvn -pl yudao-server -am "-Dtest=BpmModuleEnablementTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, Maven cannot resolve `cn.iocoder.boot:yudao-module-bpm:2026.04-SNAPSHOT` while building the current reactor.

## Root Cause

`yudao-module-bpm` was commented out in the root Maven reactor and the `cn.iocoder.boot:yudao-module-bpm` dependency was commented out in `yudao-server`.

## Regression Test

Added `BpmModuleEnablementTest`, which verifies that `cn.iocoder.yudao.module.bpm.controller.admin.task.BpmTaskController` is available from the `yudao-server` test runtime classpath.

## GREEN

GREEN: `mvn -pl yudao-server -am "-Dtest=BpmModuleEnablementTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS.

REGRESSION: `mvn -pl yudao-server -am "-Dmaven.test.skip=true" "-Dspring-boot.repackage.skip=true" package` -> PASS.

## Verification

- `mvn -pl yudao-server -am "-Dtest=BpmModuleEnablementTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS.
- `mvn -pl yudao-server -am "-Dmaven.test.skip=true" "-Dspring-boot.repackage.skip=true" package` -> PASS.

## Risk And Regression Scope

Risk is limited to backend Maven reactor and server runtime classpath. No API request/response schema, permission rule, or fallback path was changed.

## Blockers And Follow-Up

No blocker remains for build wiring. Target database must import the official BPM SQL before runtime BPM operations are used.
