# IntRuoyi Production Publish Evidence

## Environment

Current delivery target is the isolated IntRuoyi production runtime on `172.30.30.57`.

## Commands

This production release used the dedicated production `.bat` wrapper, the shared PowerShell publish script, local build and image packaging, remote transfer, remote compose start, database import, and MinIO mirror commands.

## Secrets

This release requires runtime-only SSH, MySQL, and MinIO credentials. The repository stores no credential values; the shared publish script reads them from running containers or operator access at execution time.

## Pipeline

The effective production release pipeline is:
local package -> local image build -> image tar export -> remote transfer -> remote image load -> remote data sync -> remote compose start -> remote verification.

## Verification

Verification covered wrapper execution success, remote service startup, remote HTTP health, synchronized MinIO file access, and live production container state.

## Rollback

1. Check the previous production image tags:
   `ssh root@172.30.30.57 "docker images --format '{{.Repository}}:{{.Tag}}' | grep '^intruoyi-'"`.
2. Edit `/opt/intruoyi/runtime/.env` and replace `IMAGE_TAG=<current>` with the previous known-good tag.
3. Recreate only the app containers:
   `ssh root@172.30.30.57 "cd /opt/intruoyi/runtime && docker compose up -d backend frontend"`.
4. If data rollback is required, restore a known-good database dump before recreating the backend.
5. Re-verify:
   `ssh root@172.30.30.57 "curl -fsS http://127.0.0.1:48081/actuator/health"`.

## Blockers

All blockers are currently resolved. The wrapper-driven production path required script hardening for Windows launcher resolution and remote MySQL import readiness before the final successful release.

## Production Target

- Source workspace:
  `D:\ProjectPackage\Int\IntRuoyi`
- Owning backend repository:
  `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro`
- Frontend source repository:
  `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3`
- Target environment:
  production server `172.30.30.57`
- Remote application directory:
  `/opt/intruoyi/runtime`
- Remote exposed ports:
  frontend `8081`, backend `48081`
- Remote runtime units:
  `intruoyi-mysql`, `intruoyi-redis`, `intruoyi-backend`, `intruoyi-frontend`

## Green Evidence

- `cmd /c D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\deploy\publish-int-ruoyi-to-prod.bat default --yes` completed successfully.
- Production backend health:
  `http://172.30.30.57:48081/actuator/health` -> `{"status":"UP"}`
- Production frontend:
  `http://172.30.30.57:8081/` -> HTTP `200`
- Production file-object proof:
  `http://172.30.30.57:9000/yudao/dcc/original/20260518/审核会签.pdf` -> HTTP `200`
- Production container state:
  - `intruoyi-backend:20260518_225505`
  - `intruoyi-frontend:20260518_225505`
  - `intruoyi-mysql` healthy
  - `intruoyi-redis` healthy
