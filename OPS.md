# IntRuoyi OPS Guide

## Purpose

This guide explains the current operations toolkit for IntRuoyi in this repository.

It covers:

- test publish
- production publish
- test restart
- production restart
- test status
- production status
- help and safety usage

## Main Entry

Preferred unified launcher:

- `运维工具.bat`

Location:

- `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\运维工具.bat`

Recommended invocation from `cmd`:

```bat
cmd /c "D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\运维工具.bat help"
```

Recommended invocation from the repository root:

```bat
运维工具.bat help
```

## Unified Menu

When run without arguments, `运维工具.bat` shows a two-level menu:

1. `Publish`
2. `Restart`
3. `Status`
4. `Help`
5. `Cancel`

Each of `Publish`, `Restart`, and `Status` then offers:

1. `Test`
2. `Production`
3. `Cancel`

## Direct Commands

The unified launcher also supports direct command routing.

Examples:

```bat
运维工具.bat test
运维工具.bat prod
运维工具.bat test-restart
运维工具.bat prod-restart
运维工具.bat test-status
运维工具.bat prod-status
运维工具.bat cancel
运维工具.bat help
```

## Environment Targets

### Test

- Host: `172.30.30.58`
- Runtime dir: `/opt/intruoyi/runtime`
- Frontend: `http://172.30.30.58:8081`
- Backend health: `http://172.30.30.58:48081/actuator/health`

### Production

- Host: `172.30.30.57`
- Runtime dir: `/opt/intruoyi/runtime`
- Frontend: `http://172.30.30.57:8081`
- Backend health: `http://172.30.30.57:48081/actuator/health`

## Publish Wrappers

### Test Publish Wrapper

File:

- `script\deploy\publish-int-ruoyi-to-test.bat`

Examples:

```bat
script\deploy\publish-int-ruoyi-to-test.bat
script\deploy\publish-int-ruoyi-to-test.bat default
script\deploy\publish-int-ruoyi-to-test.bat skip-db
script\deploy\publish-int-ruoyi-to-test.bat skip-minio
script\deploy\publish-int-ruoyi-to-test.bat skip-data
script\deploy\publish-int-ruoyi-to-test.bat cancel
```

Behavior:

- default publish uses the verified shared PowerShell publish script
- `skip-db` skips database import
- `skip-minio` skips MinIO object sync
- `skip-data` skips both database import and MinIO object sync

### Production Publish Wrapper

File:

- `script\deploy\publish-int-ruoyi-to-prod.bat`

Examples:

```bat
script\deploy\publish-int-ruoyi-to-prod.bat
script\deploy\publish-int-ruoyi-to-prod.bat default
script\deploy\publish-int-ruoyi-to-prod.bat default --yes
script\deploy\publish-int-ruoyi-to-prod.bat skip-db
script\deploy\publish-int-ruoyi-to-prod.bat skip-minio
script\deploy\publish-int-ruoyi-to-prod.bat skip-data
script\deploy\publish-int-ruoyi-to-prod.bat cancel
```

Behavior:

- targets production host `172.30.30.57`
- requires explicit `PROD` confirmation for real publish
- `default --yes` is the non-interactive operator path that skips the confirmation prompt

## Shared Publish Script

File:

- `script\deploy\publish-int-ruoyi-to-test.ps1`

This is the shared implementation behind both publish wrappers.

It currently handles:

- backend build
- frontend build
- image build and export
- remote image load
- remote MinIO sync
- remote MySQL data reset and import
- remote backend and frontend startup
- backend and frontend readiness checks

## Restart Wrappers

### Shared Restart Script

File:

- `script\deploy\restart-int-ruoyi-remote.ps1`

This script:

- restarts remote `backend` and `frontend` containers in place
- does not rebuild images
- does not import database data
- does not sync MinIO data
- waits for backend and frontend readiness

### Test Restart Wrapper

File:

- `script\deploy\restart-int-ruoyi-to-test.bat`

Example:

```bat
script\deploy\restart-int-ruoyi-to-test.bat
script\deploy\restart-int-ruoyi-to-test.bat cancel
```

### Production Restart Wrapper

File:

- `script\deploy\restart-int-ruoyi-to-prod.bat`

Example:

```bat
script\deploy\restart-int-ruoyi-to-prod.bat
script\deploy\restart-int-ruoyi-to-prod.bat cancel
```

Behavior:

- targets production host `172.30.30.57`
- requires explicit `PROD` confirmation before real restart
- `cancel` exits safely

## Status Wrappers

### Shared Status Script

File:

- `script\deploy\show-int-ruoyi-remote-status.ps1`

This script reports:

- whether the runtime directory exists
- current `intruoyi-*` container status
- backend health HTTP result
- frontend HTTP result

### Test Status Wrapper

File:

- `script\deploy\show-int-ruoyi-test-status.bat`

Example:

```bat
script\deploy\show-int-ruoyi-test-status.bat
```

### Production Status Wrapper

File:

- `script\deploy\show-int-ruoyi-prod-status.bat`

Example:

```bat
script\deploy\show-int-ruoyi-prod-status.bat
```

## Safety Notes

- Production publish and production restart are intentionally guarded by explicit confirmation.
- Use `cancel` when validating wrappers or launcher behavior.
- Use the status commands before publish or restart when you need a quick runtime check.
- The production publish path has already been run successfully on `2026-05-19` and the production runtime is live.

## Verified Current Runtime

### Test Runtime

- frontend `http://172.30.30.58:8081`
- backend health `http://172.30.30.58:48081/actuator/health`

### Production Runtime

- frontend `http://172.30.30.57:8081`
- backend health `http://172.30.30.57:48081/actuator/health`

## Related Evidence

Test release evidence:

- `docs\environments\ci-cd-evidence.md`

Production release evidence:

- `docs\environments\ci-cd-prod-evidence.md`
