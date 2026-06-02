# CI/CD Evidence

## Environments And Deployment Targets

- Local workspace: `D:\ProjectPackage\Int\IntRuoyi`
- Backend repository: `D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro`
- Target flow: test server release package build for IntRuoyi.
- Remote deploy target: not reached in this task; this task restored the local backend image build gate only.

## Commands Observed

- Maven reactor build: completed successfully before the Docker failure.
- Admin frontend build: `node ...\vite.js build --mode test`, completed successfully.
- Website build: `npm run build -- --outDir ...\website\dist --emptyOutDir`, completed successfully.
- Backend image build before fix: `docker build --no-cache -t intruoyi-backend:26-06-02_18-46-04 -f ...\Dockerfile.backend D:\ProjectPackage\Int\IntRuoyi`, failed at apt source access.
- Backend image build after fix: `docker build --progress=plain --no-cache -t intruoyi-backend:codex-dns-verify -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\deploy\int-ruoyi-test\Dockerfile.backend D:\ProjectPackage\Int\IntRuoyi`, passed.

## Pipeline

- Pipeline file changed: none.
- Build package flow: local PowerShell publish script builds backend jar, admin frontend assets, Website assets, backend image, frontend image, then exports image tar for deployment.
- Current restored gate: backend Docker image build.

## Secrets

- No secret values were read, created, changed, or committed.
- No remote credentials were used in this diagnosis.

## Required Runtime Prerequisites

- Docker Desktop local builder must be able to resolve and access Ubuntu apt sources.
- `Dockerfile.backend` requires installation of `python3`, `docker.io`, and `docker-compose-v2`.
- Docker Desktop must be able to access Docker Hub metadata if a future official-tool-image refactor is chosen.

## Blockers

Resolved. Docker Desktop daemon DNS did not match the host's working DNS and prevented build/run containers from resolving Ubuntu apt domains. Updating `C:\Users\BJB110\.docker\daemon.json` to `223.5.5.5` and `114.114.114.114`, then restarting Docker Desktop, restored Docker run and BuildKit DNS.

## Rollback

No production code, deployment target, database, MinIO, or server state was changed. Local Docker Desktop daemon DNS was changed from `192.168.101.1, 1.1.1.1` to `223.5.5.5, 114.114.114.114`.

## Recovery Verification

After Docker Desktop networking repair, the following passed:

```powershell
docker run --rm eclipse-temurin:21-jre sh -lc "getent hosts archive.ubuntu.com && getent hosts security.ubuntu.com"
```

Additional verification:

```powershell
docker build --progress=plain --no-cache -t intruoyi-backend:codex-dns-verify -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\script\deploy\int-ruoyi-test\Dockerfile.backend D:\ProjectPackage\Int\IntRuoyi
```

The backend image build completed successfully. The remaining `JSONArgsRecommended` message is a non-blocking Dockerfile warning.
