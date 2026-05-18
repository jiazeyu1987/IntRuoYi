# IntRuoyi OPS Guide

## Purpose

This guide summarizes the currently verified operations toolkit for IntRuoyi.

## Main Entry

| Item | Value |
|---|---|
| Unified launcher | `运维工具.bat` |
| Absolute path | `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\运维工具.bat` |
| Recommended `cmd` invocation | `cmd /c "D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\运维工具.bat help"` |
| Repository-root invocation | `运维工具.bat help` |

## Unified Menu

| Menu Level | Options |
|---|---|
| Root menu | `Publish`, `Restart`, `Status`, `Help`, `Cancel` |
| Publish submenu | `Test`, `Production`, `Cancel` |
| Restart submenu | `Test`, `Production`, `Cancel` |
| Status submenu | `Test`, `Production`, `Cancel` |

## Direct Commands

| Command | Meaning |
|---|---|
| `运维工具.bat test` | Test publish |
| `运维工具.bat prod` | Production publish |
| `运维工具.bat test-restart` | Test restart |
| `运维工具.bat prod-restart` | Production restart |
| `运维工具.bat test-status` | Test status |
| `运维工具.bat prod-status` | Production status |
| `运维工具.bat help` | Help page |
| `运维工具.bat cancel` | Safe cancel |

## Environment Targets

| Environment | Host | Runtime Dir | Frontend | Backend Health |
|---|---|---|---|---|
| Test | `172.30.30.58` | `/opt/intruoyi/runtime` | `http://172.30.30.58:8081` | `http://172.30.30.58:48081/actuator/health` |
| Production | `172.30.30.57` | `/opt/intruoyi/runtime` | `http://172.30.30.57:8081` | `http://172.30.30.57:48081/actuator/health` |

## Publish Toolkit

| Script | Purpose | Modes / Notes |
|---|---|---|
| `script\deploy\publish-int-ruoyi-to-test.bat` | Test publish wrapper | `default`, `skip-db`, `skip-minio`, `skip-data`, `cancel` |
| `script\deploy\publish-int-ruoyi-to-prod.bat` | Production publish wrapper | Same modes as test, but targets `172.30.30.57` and requires `PROD` confirmation unless `default --yes` is used |
| `script\deploy\publish-int-ruoyi-to-test.ps1` | Shared publish implementation | Builds backend/frontend, exports images, syncs MinIO, resets/imports MySQL, starts backend/frontend, verifies readiness |

## Restart Toolkit

| Script | Purpose | Modes / Notes |
|---|---|---|
| `script\deploy\restart-int-ruoyi-remote.ps1` | Shared restart implementation | Restarts only remote `backend` and `frontend`, no rebuild or data sync, waits for readiness |
| `script\deploy\restart-int-ruoyi-to-test.bat` | Test restart wrapper | Direct restart or `cancel` |
| `script\deploy\restart-int-ruoyi-to-prod.bat` | Production restart wrapper | Targets `172.30.30.57`, requires `PROD` confirmation, supports `cancel` |

## Status Toolkit

| Script | Purpose | Output |
|---|---|---|
| `script\deploy\show-int-ruoyi-remote-status.ps1` | Shared status implementation | Runtime directory presence, `intruoyi-*` container state, backend health, frontend status |
| `script\deploy\show-int-ruoyi-test-status.bat` | Test status wrapper | Current test runtime state |
| `script\deploy\show-int-ruoyi-prod-status.bat` | Production status wrapper | Current production runtime state |

## Safety Notes

| Rule | Explanation |
|---|---|
| Production publish is guarded | `publish-int-ruoyi-to-prod.bat` requires explicit `PROD` confirmation unless `--yes` is supplied |
| Production restart is guarded | `restart-int-ruoyi-to-prod.bat` requires explicit `PROD` confirmation unless `cancel` is used |
| Use `cancel` for dry navigation | Wrappers and the unified launcher expose `cancel` for safe validation |
| Use status before mutation | `test-status` and `prod-status` provide quick read-only checks before publish or restart |

## Verified Current Runtime

| Environment | Verified State |
|---|---|
| Test | `frontend 172.30.30.58:8081` and `backend 172.30.30.58:48081` are live |
| Production | `frontend 172.30.30.57:8081` and `backend 172.30.30.57:48081` are live |

## Related Evidence

| Evidence | File |
|---|---|
| Test publish evidence | `docs\environments\ci-cd-evidence.md` |
| Production publish evidence | `docs\environments\ci-cd-prod-evidence.md` |
