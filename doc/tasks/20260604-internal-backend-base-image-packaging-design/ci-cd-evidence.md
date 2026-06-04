# CI/CD Evidence：内部后端基础镜像打包方案设计

## Environments and Deployment Targets

- Source workspace: `D:\ProjectPackage\Int\IntRuoyi`
- Backend repository: `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro`
- Current daily release entrypoint: `script/deploy/publish-int-ruoyi.ps1 -Mode build-release`
- Current release artifact target: NAS release root such as `Backup/ReleasePackage`
- Current deploy target mechanism: release package image tar copied to target server, then `docker load`
- Proposed new base image target: internal registry or approved offline image tar storage, pending owner approval

## Build, Test, Lint, Package, Deploy, and Rollback Commands

Current daily package path:

- Backend jar build: Maven reactor/package as invoked by `publish-int-ruoyi.ps1`
- Frontend build: Vite build as invoked by `publish-int-ruoyi.ps1`
- Backend image build: current Dockerfile executes `apt-get update` and installs runtime tools during daily build
- Release package export: `docker save -o <releaseDir>\intruoyi-images_<tag>.tar intruoyi-backend:<tag> intruoyi-frontend:<tag>`
- Deploy: target server runs `docker load -i '<remoteImageTar>'`

Proposed target commands for implementation:

- Controlled base image build:
  `docker build -t <internal>/intruoyi-backend-runtime-base:<version> -f script/deploy/int-ruoyi-test/Dockerfile.backend-base .`
- Base self-check:
  `docker run --rm <internal>/intruoyi-backend-runtime-base:<version> sh -lc "java -version && python3 --version && docker --version && docker compose version"`
- Daily backend app image build:
  `docker build --build-arg BACKEND_RUNTIME_BASE_IMAGE=<internal-base>@sha256:<digest> -t intruoyi-backend:<releaseTag> -f script/deploy/int-ruoyi-test/Dockerfile.backend .`
- Daily release package:
  existing `docker save` and NAS upload path unchanged.
- Rollback:
  revert to a previously tested release package and image tag through existing rollback/release package selection; do not rebuild a missing base image during rollback.

## Pipeline Files Changed

This design-only task changes documentation only:

- `docs/system/internal-backend-base-image-packaging-design.md`
- `docs/adr/ADR-0001-internal-backend-runtime-base-image.md`
- `doc/tasks/20260604-internal-backend-base-image-packaging-design/*`
- `doc/tasks/20260604-backend-dockerfile-lts-base-repin/*` status updated to blocked/superseded

No publish script, Dockerfile, compose file, or runtime-control production code is changed in this design task.

## Required Secrets and Owners

Required before implementation:

- Internal registry read credentials for daily release operators, if registry mode is approved.
- Internal registry write credentials for base image maintainers, if registry mode is approved.
- NAS read/write access for offline base image tar storage, if offline mode is approved.
- Named base image maintenance owner.
- Named release operations owner for approving base image updates.

No secret values are stored in this repository.

## Artifact and Release Output

Proposed base image artifacts:

- `intruoyi-backend-runtime-base:<version>`
- immutable digest `sha256:<digest>`
- base image manifest containing:
  - upstream source image and digest,
  - OS release,
  - Java/Python/Docker/Compose versions,
  - build time,
  - builder identity,
  - verification result.

Proposed daily release output:

- Existing release image tar remains.
- `release-manifest.json` gains backend base image fields:
  - `backendRuntimeBaseImage`
  - `backendRuntimeBaseDigest`
  - `backendRuntimeBaseVersion`
  - `backendRuntimeBaseMode`

## RED Evidence for New Config Checks When Applicable

- RED: User-provided build log -> FAIL，daily backend image build used floating `eclipse-temurin:21-jre`, entered Ubuntu `resolute` apt sources, and failed fetching `resolute/universe`.
- RED: Verification build with LTS base -> FAIL，`noble` apt metadata resolved, but Docker/BuildKit network still failed while downloading `docker.io`; this proves daily builds still depend on external Ubuntu package availability if apt remains in `Dockerfile.backend`.
- RED: Existing design contract -> FAIL by inspection，current daily Dockerfile still performs `apt-get update` and `apt-get install` during business release package builds.

## GREEN Verification Evidence

- GREEN: System design document written with fail-fast behavior and implementation gates.
- GREEN: ADR written with context, options, decision, consequences, rejected options, verification impact, and revisit conditions.
- GREEN: Validators to be run before task closeout:
  - ADR validator.
  - CI/CD evidence validator.
  - UTF-8 readback.
  - `git diff --check`.

## Manual Approvals and Blockers

Manual approval already received:

- User approved the design direction to use an internal fixed backend runtime base image before implementation.

Remaining blockers before implementation:

- Internal registry or offline image tar storage location is not approved.
- Credential owners are not assigned.
- Base image versioning and retention policy are not approved.
- Decision is still `Proposed` until these implementation details are approved.

## Rollback Procedure and Validation

Design rollback:

- Revert the design docs and ADR from this task if the architecture direction is rejected.

Implementation rollback after future delivery:

- Keep the old daily release package path available only as an explicit, separately approved rollback plan.
- Do not silently fall back from missing internal base image to Docker Hub or local cache.
- Validate rollback by running daily release package contract tests and checking that the release manifest base-image fields match the selected behavior.
