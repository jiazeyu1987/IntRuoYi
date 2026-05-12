# Backend API Evidence: Enable BPM module

## Contract

The backend build must include the BPM module so `/admin-api/bpm/**` is served by BPM controllers instead of the disabled-module default controller.

## Scope

- Endpoint scope: `/admin-api/bpm/**` backend controllers.
- Service scope: Maven module wiring for `yudao-module-bpm` into `yudao-server`.
- Data contract: no request or response contract changed by this task.
- Auth and permissions: existing BPM controller annotations and permission checks are reused unchanged.
- Validation and error behavior: no validation behavior changed; no fallback or exception swallowing was added.
- Required config and migrations: target databases must import the official BPM SQL for `bpm_` tables before runtime BPM operations are used.

## Validation

No request validation contract changed. This task validates module availability through the `yudao-server` runtime classpath and backend package build.

## BDD

BDD: BPM backend module is included in the runtime build -> Given the server currently returns the disabled-module message for `/admin-api/bpm/**`, When BPM is enabled according to `https://doc.iocoder.cn/bpm/`, Then the root Maven reactor includes `yudao-module-bpm` and `yudao-server` depends on `yudao-module-bpm` so BPM controllers can be compiled into the server.

## RED

RED: `mvn -pl yudao-server -am "-Dtest=BpmModuleEnablementTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, Maven cannot resolve `cn.iocoder.boot:yudao-module-bpm:2026.04-SNAPSHOT` while building the current reactor; `BpmModuleEnablementTest` is present but the build fails before `yudao-server` tests because BPM is missing from the reactor.

## GREEN

GREEN: `mvn -pl yudao-server -am "-Dtest=BpmModuleEnablementTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS, `BpmModuleEnablementTest` loads `cn.iocoder.yudao.module.bpm.controller.admin.task.BpmTaskController` from the `yudao-server` test runtime classpath.

REGRESSION: `mvn -pl yudao-server -am "-Dmaven.test.skip=true" "-Dspring-boot.repackage.skip=true" package` -> PASS, the backend reactor packages successfully with BPM included.

## Verification

- `mvn -pl yudao-server -am "-Dtest=BpmModuleEnablementTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS.
- `mvn -pl yudao-server -am "-Dmaven.test.skip=true" "-Dspring-boot.repackage.skip=true" package` -> PASS.

## Root Cause

Static inspection found `yudao-module-bpm` commented out in the root Maven reactor and in `yudao-server`. RED verification confirmed the missing reactor module blocks the current backend build because `yudao-module-crm` depends on `yudao-module-bpm`.

## Database And Runtime Prerequisites

The target database must import the official BPM SQL so `bpm_` tables exist before BPM runtime operations are used. Flowable will create `ACT_` and `FLW_` tables during startup.

## Risk And Regression Scope

Enabling BPM changes the backend Maven reactor and server runtime classpath. Regression scope is Maven module wiring and server packaging.

## Observability

The existing disabled-module banner/default-controller message is left unchanged for environments where BPM is not compiled into the server. No new logging path was added.

## Blockers

None for build wiring. Runtime BPM operations require importing the official BPM SQL into the target database first.
