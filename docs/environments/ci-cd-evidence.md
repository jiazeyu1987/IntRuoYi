# IntRuoyi Test Publish Evidence

## Environment

Current delivery target is the isolated IntRuoyi test runtime on `172.30.30.58`.

## Environments And Targets

- Source workspace:
  `D:\ProjectPackage\Int\IntRuoyi`
- Owning backend repository:
  `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro`
- Frontend source repository:
  `D:\ProjectPackage\Int\IntRuoyi\yudao-ui-admin-vue3`
- Target environment:
  test server `172.30.30.58`
- Remote application directory:
  `/opt/intruoyi/runtime`
- Remote exposed ports:
  frontend `8081`, backend `48081`
- Remote runtime units:
  `intruoyi-mysql`, `intruoyi-redis`, `intruoyi-backend`, `intruoyi-frontend`

## Files Changed

- `script/deploy/int-ruoyi-test/docker-compose.yml`
- `script/deploy/int-ruoyi-test/Dockerfile.backend`
- `script/deploy/int-ruoyi-test/Dockerfile.frontend`
- `script/deploy/int-ruoyi-test/nginx.conf`
- `script/deploy/publish-int-ruoyi.ps1`

## Commands

This release used local build, image packaging, remote transfer, remote compose start, database import, and MinIO mirror commands.

## Build And Package Commands

- Backend package:
  `mvn -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -DskipTests package`
- Frontend package:
  `pnpm exec vite build --mode test`
  Runtime overrides used during build:
  `VITE_BASE_URL=http://172.30.30.58:48081`
  `VITE_BASE_PATH=/`
  `VITE_OUT_DIR=dist-intruoyi-test`
- Compose render validation:
  `docker compose -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\deploy\int-ruoyi-test\docker-compose.yml --env-file <temp-env> config`
- Release image export:
  `docker save -o <release-dir>\intruoyi-images_<tag>.tar intruoyi-backend:<tag> intruoyi-frontend:<tag>`

## Deploy Flow

1. Package the current backend jar and build the current Vue3 frontend static assets.
2. Build `intruoyi-backend:<tag>` and `intruoyi-frontend:<tag>` locally.
3. Dump the current local MySQL `ruoyi-vue-pro` database from `int-ruoyi-mysql`.
4. Copy the compose file, runtime `.env`, image tar, database dump, and post-import SQL into `/opt/intruoyi/releases/<tag>` on the test server.
5. Load the image tar on the test server.
6. Mirror the local MinIO bucket `yudao` into the test-server MinIO and set the destination bucket to public download.
7. Start remote MySQL and Redis with `docker compose up -d mysql redis`.
8. Import the current database dump into `intruoyi-mysql`.
9. Rewrite imported file URLs and the master MinIO config so the test runtime points to `172.30.30.58:9000` externally and `host.docker.internal:9000` internally.
10. Start `intruoyi-backend` and `intruoyi-frontend`.

## Secrets

This release requires runtime-only SSH, MySQL, and MinIO credentials. The repository stores no credential values; the publish script reads them from running containers or operator access at execution time.

## Required Secrets And Owners

- SSH access to `root@172.30.30.58`.
  Owner: current operator / server administrator.
- Local MySQL root password from the running `int-ruoyi-mysql` container.
  The publish script reads it from container environment at runtime and does not store it in the repository.
- Local MinIO access key / secret from the running `docker-minio-1` container.
  The publish script reads them from container environment at runtime and does not store them in the repository.
- Remote MinIO access key / secret from the running `ragflow_compose-minio-1` container.
  The publish script reads them from remote container environment at runtime and does not store them in the repository.

## Pipeline

The effective release pipeline for this task is:
local package -> local image build -> image tar export -> remote transfer -> remote image load -> remote data sync -> remote compose start -> remote verification.

## RED Evidence

- Remote precheck initially failed because the test server had no existing IntRuoyi runtime slot; the deployment proceeded only after a new isolated slot was defined at `/opt/intruoyi/runtime` with ports `8081 / 48081`.
- The first end-to-end publish attempt failed because Docker could not fetch `eclipse-temurin:21-jre` from Docker Hub on the current machine.
- The second end-to-end publish attempt failed at MinIO sync because the `minio/mc` image entrypoint is `mc`, not `sh`.

## Verification

Verification covered local package/build success, remote service startup, remote HTTP health, synchronized MinIO file access, and rewritten database file URLs.

## GREEN Evidence

- Backend package completed successfully.
- Frontend build completed successfully.
- Compose render validation completed successfully.
- Remote image load completed successfully.
- Remote MySQL and Redis started successfully.
- Current local database dump imported successfully.
- Current local `yudao` MinIO bucket objects were mirrored successfully.
- Backend health endpoint returned `{"status":"UP"}` on the test server.
- Frontend returned HTTP `200` on the test server.
- A synchronized file object URL returned HTTP `200`.
- Remote MySQL verification showed `48` rows in `infra_file` and `48` rows already rewritten to `http://172.30.30.58:9000/...`.
- The current canonical test publish entrypoint is `script/deploy/publish-int-ruoyi.ps1 -Environment test`; it retains the verified local build, data sync, remote compose start, and HTTP readiness flow.

## Release Package NAS Cleanup Evidence

Environment: local release package build mode uses `script/deploy/publish-int-ruoyi.ps1 -Mode build-release` and uploads the package to the configured NAS release root.

Commands: targeted regression commands are `mvn --% -pl yudao-server -Dtest=PublishIntRuoyiScriptTest -Dsurefire.failIfNoSpecifiedTests=false test` and `python -X utf8 -m pytest script\tests\test_publish_int_ruoyi_to_test_tooling.py -k "disconnects_nas_mapping_idempotently or frontend_nginx_allows_large_showroom_product_import_requests" -q`.

Pipeline: after `Release package uploaded to NAS`, `Disconnect-NasReleaseShare` now routes SMB cleanup through `Invoke-NasReleaseShareDisconnect`; only `net use /delete` exit code `2` with `NET HELPMSG 2250` is treated as an already-absent mapping, while all other non-zero cleanup results still fail the release.

Secrets: NAS server, share, username, and password still come from `NasConfigPath`; no credential values are stored in the repository or test code.

Verification: `PublishIntRuoyiScriptTest` verifies the guarded NAS cleanup helper exists and explicitly recognizes `NET HELPMSG 2250`; the script-level pytest also verifies the publish script keeps the 2250 cleanup rule and the frontend Nginx package keeps `client_max_body_size 300m;`.

Rollback: revert `script/deploy/publish-int-ruoyi.ps1` and `yudao-server/src/test/java/cn/iocoder/yudao/server/PublishIntRuoyiScriptTest.java`, then rerun the targeted Maven test before rebuilding a release package.

Blockers: none for the local script fix. Actual NAS availability and credentials remain runtime prerequisites for `build-release`.

## Artifacts And Release Output

- Remote backend image tag used in the successful release:
  `intruoyi-backend:20260518_202708`
- Remote frontend image tag used in the successful release:
  `intruoyi-frontend:20260518_202708`
- Remote access URLs:
  frontend `http://172.30.30.58:8081`
  backend health `http://172.30.30.58:48081/actuator/health`

## Blockers

All blockers are currently resolved. The initial missing deployment slot, local Docker Hub base-image pull failure, and `minio/mc` entrypoint mismatch were resolved during this task.

## Manual Gates And Blockers

- Manual decision gate:
  the operator approved a new isolated deployment slot instead of reusing unrelated `ragint-*` containers on the same test server.
- Resolved blocker:
  local base image download was unavailable, so the deployment-specific backend runtime image was changed to a locally cached Temurin 21 image family member without changing the application Java major version.
- Resolved blocker:
  remote MinIO bucket permission had to be updated to public download to match the imported file-config expectation `enablePublicAccess=true`.

## Rollback

1. Check the previous image tag if a rollback is needed:
   `ssh root@172.30.30.58 "docker images --format '{{.Repository}}:{{.Tag}}' | grep '^intruoyi-'"`
2. Edit `/opt/intruoyi/runtime/.env` and replace `IMAGE_TAG=<current>` with the previous known-good tag.
3. Recreate only the app containers:
   `ssh root@172.30.30.58 "cd /opt/intruoyi/runtime && docker compose up -d backend frontend"`
4. If the rollback must also restore data, import a known-good MySQL dump before recreating the backend.
5. Re-verify:
   `ssh root@172.30.30.58 "curl -fsS http://127.0.0.1:48081/actuator/health"`
   `ssh root@172.30.30.58 "curl -I -s http://127.0.0.1:8081/"`
