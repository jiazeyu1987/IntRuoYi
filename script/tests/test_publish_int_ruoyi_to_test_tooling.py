from pathlib import Path
import re

import yaml


def _extract_nginx_block(text: str, marker: str) -> str:
    start = text.index(marker)
    open_brace = text.index("{", start)
    depth = 0
    for index in range(open_brace, len(text)):
        char = text[index]
        if char == "{":
            depth += 1
        elif char == "}":
            depth -= 1
            if depth == 0:
                return text[open_brace : index + 1]
    raise AssertionError(f"Unable to find complete nginx block for {marker}")


def test_publish_script_reads_runtime_credentials_instead_of_hardcoding() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "Get-LocalContainerEnvValue" in text, (
        "publish script should read local container environment values at runtime"
    )
    assert "Get-RemoteContainerEnvValue" in text, (
        "publish script should read remote container environment values at runtime"
    )
    assert "MYSQL_ROOT_PASSWORD=123456" not in text, (
        "publish script must not store the MySQL root password directly in the repository"
    )
    assert "infini_rag_flow" not in text, (
        "publish script must not store MinIO secret values directly in the repository"
    )
    assert "rag_flow" not in text, (
        "publish script must not store MinIO access key values directly in the repository"
    )
    assert "--add-host host.docker.internal:host-gateway" in text or "host.docker.internal:host-gateway" in text, (
        "publish script should map host.docker.internal to the host gateway for MinIO sync containers"
    )
    assert "mc anonymous set download dst/yudao" in text, (
        "publish script should set the destination bucket to downloadable public access"
    )
    assert "DROP DATABASE IF EXISTS `ruoyi-vue-pro`;" in text
    assert "CREATE DATABASE `ruoyi-vue-pro` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;" in text
    assert "http://${ServerHost}:9000" in text, (
        "publish script should use ${ServerHost} interpolation when composing post-import URLs"
    )
    assert "http://${ServerHost}:9000/yudao" in text, (
        "publish script should preserve the server host in the post-import file-domain rewrite"
    )
    assert "http://$ServerHost:9000" not in text, (
        "publish script must not use the ambiguous $ServerHost: form because PowerShell drops the host"
    )
    assert "docker exec -i intruoyi-mysql mysql -uroot -p$mySqlRootPassword -D ruoyi-vue-pro" in text, (
        "post-import SQL should target the intended database explicitly instead of relying on a generated USE statement"
    )
    assert "ChangeExtension($resolvedSource, '.cmd')" in text, (
        "publish script should prefer a sibling .cmd launcher when a PowerShell tool shim also exposes one"
    )
    assert "docker rm -f intruoyi-mysql 2>/dev/null || true" in text
    assert "rm -rf '$RemoteAppDir/data/mysql' && mkdir -p '$RemoteAppDir/data/mysql'" in text, (
        "full database sync should rebuild the remote MySQL data directory to avoid stale password/data drift"
    )
    assert "docker exec intruoyi-mysql mysqladmin -uroot -p$mySqlRootPassword ping --silent" in text, (
        "publish script should wait for remote MySQL to accept client connections before importing data"
    )


def test_code_only_publish_preserves_existing_remote_database_password() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "Resolve-MySqlRootPassword -UseRemoteExistingDatabase:$SkipDatabaseSync" in text
    assert "Get-RemoteContainerEnvValue -ContainerName 'intruoyi-mysql' -Key 'MYSQL_ROOT_PASSWORD'" in text
    assert "Missing MYSQL_ROOT_PASSWORD in remote container intruoyi-mysql" in text
    assert "Get-LocalContainerEnvValue -ContainerName $LocalMySqlContainer -Key 'MYSQL_ROOT_PASSWORD'" in text
    assert text.index("Resolve-MySqlRootPassword -UseRemoteExistingDatabase:$SkipDatabaseSync") < text.index(
        "MYSQL_ROOT_PASSWORD=$mySqlRootPassword"
    )
    assert "code-only publish with -SkipDatabaseSync cannot rewrite .env with a local database password" in text


def test_skip_minio_publish_does_not_probe_minio_credentials() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.ps1"
    text = script_path.read_text(encoding="utf-8")

    minio_guard = text.index("if (-not $SkipMinioSync) {")
    assert minio_guard < text.index("$localMinioAccessKey = Get-LocalContainerEnvValue")
    assert minio_guard < text.index("$remoteMinioAccessKey = Get-RemoteContainerEnvValue")
    assert "Info 'Skipping MinIO credential discovery for code-only publish'" in text


def test_publish_script_sets_backend_heap_for_showroom_release_publish() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "JAVA_OPTS=-Xms1g -Xmx2g -Djava.security.egd=file:/dev/./urandom" in text
    assert "JAVA_OPTS=-Xms512m -Xmx512m -Djava.security.egd=file:/dev/./urandom" not in text


def test_publish_runtime_requires_dcc_signature_evidence_secret() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.ps1"
    compose_path = (
        Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test" / "docker-compose.yml"
    )
    text = script_path.read_text(encoding="utf-8")
    compose = compose_path.read_text(encoding="utf-8")

    assert "[string]$DccSignatureEvidenceHmacSecret = $env:DCC_SIGNATURE_EVIDENCE_HMAC_SECRET" in text
    assert "[string]$DccSignatureEvidenceKeyVersion = $env:DCC_SIGNATURE_EVIDENCE_KEY_VERSION" in text
    assert "Missing DCC_SIGNATURE_EVIDENCE_HMAC_SECRET" in text
    assert "Missing DCC_SIGNATURE_EVIDENCE_KEY_VERSION" in text
    assert "DCC_SIGNATURE_EVIDENCE_HMAC_SECRET=$DccSignatureEvidenceHmacSecret" in text
    assert "DCC_SIGNATURE_EVIDENCE_KEY_VERSION=$DccSignatureEvidenceKeyVersion" in text
    assert "--dcc.signature.evidence.hmac-secret=${DCC_SIGNATURE_EVIDENCE_HMAC_SECRET}" in compose
    assert "--dcc.signature.evidence.key-version=${DCC_SIGNATURE_EVIDENCE_KEY_VERSION}" in compose
    assert "DCC_SIGNATURE_EVIDENCE_HMAC_SECRET=changeme" not in text
    assert "DCC_SIGNATURE_EVIDENCE_HMAC_SECRET=test" not in text


def test_publish_runtime_requires_onlyoffice_configuration_for_real_preview_validation() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.ps1"
    compose_path = (
        Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test" / "docker-compose.yml"
    )
    status_path = Path(__file__).resolve().parents[1] / "deploy" / "show-int-ruoyi-remote-status.ps1"
    text = script_path.read_text(encoding="utf-8")
    compose = compose_path.read_text(encoding="utf-8")
    status = status_path.read_text(encoding="utf-8")

    assert "[string]$DccOnlyOfficeJwtSecret = $env:DCC_ONLYOFFICE_JWT_SECRET" in text
    assert "[string]$DccOnlyOfficeBaseUrl = $env:DCC_ONLYOFFICE_BASE_URL" in text
    assert "[string]$DccOnlyOfficePublicFileBaseUrl = $env:DCC_ONLYOFFICE_PUBLIC_FILE_BASE_URL" in text
    assert "Missing DCC_ONLYOFFICE_JWT_SECRET" in text
    assert "Missing DCC_ONLYOFFICE_BASE_URL" in text
    assert "Missing DCC_ONLYOFFICE_PUBLIC_FILE_BASE_URL" in text
    assert "DCC_ONLYOFFICE_JWT_SECRET=$DccOnlyOfficeJwtSecret" in text
    assert "DCC_ONLYOFFICE_BASE_URL=$DccOnlyOfficeBaseUrl" in text
    assert "DCC_ONLYOFFICE_PUBLIC_FILE_BASE_URL=$DccOnlyOfficePublicFileBaseUrl" in text
    assert "$onlyOfficeImage = 'onlyoffice/documentserver:latest'" in text
    assert "onlyoffice/documentserver:latest" in text
    assert "--yudao.dcc.preview.onlyoffice.base-url=${DCC_ONLYOFFICE_BASE_URL}" in compose
    assert "--yudao.dcc.preview.onlyoffice.jwt-secret=${DCC_ONLYOFFICE_JWT_SECRET}" in compose
    assert "--yudao.dcc.preview.onlyoffice.public-file-base-url=${DCC_ONLYOFFICE_PUBLIC_FILE_BASE_URL}" in compose
    assert "onlyoffice:" in compose
    assert "onlyoffice/documentserver:latest" in compose
    assert "OnlyOffice" in status
    assert "8080" in status


def test_publish_runtime_requires_dcc_viewer_token_secret_for_preview_gate() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.ps1"
    compose_path = (
        Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test" / "docker-compose.yml"
    )
    text = script_path.read_text(encoding="utf-8")
    compose = compose_path.read_text(encoding="utf-8")

    assert "[string]$DccViewerTokenHmacSecret = $env:DCC_VIEWER_TOKEN_HMAC_SECRET" in text
    assert "Missing DCC_VIEWER_TOKEN_HMAC_SECRET" in text
    assert "DCC_VIEWER_TOKEN_HMAC_SECRET=$DccViewerTokenHmacSecret" in text
    assert "--yudao.dcc.viewer-token.hmac-secret=${DCC_VIEWER_TOKEN_HMAC_SECRET}" in compose
    assert "DCC_VIEWER_TOKEN_HMAC_SECRET=changeme" not in text
    assert "DCC_VIEWER_TOKEN_HMAC_SECRET=test" not in text


def test_publish_onlyoffice_compose_contract_is_structural_and_backend_token_owned() -> None:
    compose_path = (
        Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test" / "docker-compose.yml"
    )
    compose = yaml.safe_load(compose_path.read_text(encoding="utf-8"))
    services = compose["services"]

    backend = services["backend"]
    onlyoffice = services["onlyoffice"]
    backend_args = backend["environment"]["ARGS"]
    onlyoffice_environment = onlyoffice["environment"]

    assert backend["depends_on"]["onlyoffice"]["condition"] == "service_healthy"
    assert onlyoffice["image"] == "onlyoffice/documentserver:latest"
    assert onlyoffice["container_name"] == "intruoyi-onlyoffice"
    assert "${ONLYOFFICE_HOST_PORT}:80" in onlyoffice["ports"]
    assert onlyoffice_environment["JWT_ENABLED"] == "false"
    assert "JWT_SECRET" not in onlyoffice_environment, (
        "DCC_ONLYOFFICE_JWT_SECRET signs backend URL tokens; it must not be wired as a disabled "
        "OnlyOffice Document Server JWT secret."
    )
    assert onlyoffice["healthcheck"]["test"] == [
        "CMD-SHELL",
        "curl -fsS http://127.0.0.1/healthcheck >/dev/null || exit 1",
    ]
    assert "--yudao.dcc.preview.onlyoffice.base-url=${DCC_ONLYOFFICE_BASE_URL}" in backend_args
    assert "--yudao.dcc.preview.onlyoffice.jwt-secret=${DCC_ONLYOFFICE_JWT_SECRET}" in backend_args
    assert (
        "--yudao.dcc.preview.onlyoffice.public-file-base-url="
        "${DCC_ONLYOFFICE_PUBLIC_FILE_BASE_URL}"
    ) in backend_args
    assert "--yudao.dcc.viewer-token.hmac-secret=${DCC_VIEWER_TOKEN_HMAC_SECRET}" in backend_args
    assert "--yudao.dcc.download.encryption.base64-key=${DCC_DOWNLOAD_ENCRYPTION_BASE64_KEY}" in backend_args


def test_publish_onlyoffice_script_flow_uses_real_image_startup_and_health_gates() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.ps1"
    text = script_path.read_text(encoding="utf-8")
    compact = re.sub(r"\s+", " ", text)

    assert "$onlyOfficeImage = 'onlyoffice/documentserver:latest'" in text
    assert "Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @( 'image', 'inspect', $onlyOfficeImage )" in compact
    assert (
        'Invoke-CheckedCommand -FilePath \'docker\' -ArgumentList @( \'save\', \'-o\', $imageTar, '
        '"intruoyi-backend:$Tag", "intruoyi-frontend:$Tag", $onlyOfficeImage )'
    ) in compact
    assert "ONLYOFFICE_HOST_PORT=$OnlyOfficeHostPort" in text
    assert "DCC_ONLYOFFICE_JWT_SECRET=$DccOnlyOfficeJwtSecret" in text
    assert "DCC_ONLYOFFICE_BASE_URL=$DccOnlyOfficeBaseUrl" in text
    assert "DCC_ONLYOFFICE_PUBLIC_FILE_BASE_URL=$DccOnlyOfficePublicFileBaseUrl" in text
    assert "docker compose up -d onlyoffice backend frontend website" in text
    assert 'Wait-RemoteHttpOk -Url "http://127.0.0.1:$OnlyOfficeHostPort/healthcheck"' in text
    assert 'Wait-HttpOk -Url "http://${ServerHost}:$OnlyOfficeHostPort/healthcheck"' in text
    assert 'Write-Host "OnlyOffice health: http://${ServerHost}:$OnlyOfficeHostPort/healthcheck"' in text


def test_status_script_reports_onlyoffice_in_component_and_full_modes() -> None:
    status_path = Path(__file__).resolve().parents[1] / "deploy" / "show-int-ruoyi-remote-status.ps1"
    text = status_path.read_text(encoding="utf-8")

    assert "[ValidateSet('backend', 'frontend', 'full', 'website', 'onlyoffice')]" in text
    assert "[int]$OnlyOfficeHostPort = 8080" in text
    assert "'onlyoffice' {" in text
    assert "http://${ServerHost}:$OnlyOfficeHostPort/healthcheck" in text
    assert "onlyoffice=$(Get-ContainerRuntimeState -Name 'onlyoffice')" in text
    assert "OnlyOffice=$onlyOfficeProbe" in text
    assert 'Write-Host "OnlyOffice status: $onlyOfficeProbe"' in text


def test_status_script_checks_frontend_pdf_worker_module_mime_type() -> None:
    status_path = Path(__file__).resolve().parents[1] / "deploy" / "show-int-ruoyi-remote-status.ps1"
    text = status_path.read_text(encoding="utf-8")

    assert "function Probe-HttpContentType" in text
    assert "function Probe-FrontendPdfWorker" in text
    assert "pdfjs/pdf.worker.mjs" in text
    assert "ExpectedContentType 'application/javascript'" in text
    assert "$pdfWorkerProbe -like 'HTTP 2* application/javascript*'" in text
    assert "Frontend PDF.js worker: $pdfWorkerProbe" in text


def test_publish_compose_uses_isolated_test_runtime_names_and_ports() -> None:
    compose_path = (
        Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test" / "docker-compose.yml"
    )
    text = compose_path.read_text(encoding="utf-8")

    assert "name: intruoyi-runtime" in text
    assert "container_name: intruoyi-backend" in text
    assert "container_name: intruoyi-frontend" in text
    assert "container_name: intruoyi-website" in text
    assert "container_name: intruoyi-mysql" in text
    assert "container_name: intruoyi-redis" in text
    assert "${BACKEND_HOST_PORT}:48080" in text
    assert "${FRONTEND_HOST_PORT}:80" in text
    assert "${WEBSITE_HOST_PORT}:80" in text
    assert "./website/dist:/usr/share/nginx/html:ro" in text
    assert "./website/nginx.conf:/etc/nginx/conf.d/default.conf:ro" in text
    assert "host.docker.internal:host-gateway" in text, (
        "backend container should expose the host gateway alias for remote MinIO access"
    )
    assert "--dcc.signature.evidence.hmac-secret=${DCC_SIGNATURE_EVIDENCE_HMAC_SECRET}" in text
    assert "--dcc.signature.evidence.key-version=${DCC_SIGNATURE_EVIDENCE_KEY_VERSION}" in text


def test_publish_frontend_nginx_proxies_admin_file_assets_to_backend() -> None:
    nginx_path = Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test" / "nginx.conf"
    text = nginx_path.read_text(encoding="utf-8")

    assert "location /admin-api/infra/file/" in text
    assert "location /admin-api/" in text
    assert "proxy_pass http://backend:48080;" in text
    assert "try_files $uri $uri/ /index.html;" in text


def test_publish_frontend_nginx_serves_module_workers_as_javascript() -> None:
    nginx_path = Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test" / "nginx.conf"
    text = nginx_path.read_text(encoding="utf-8")

    assert "application/javascript" in text
    assert re.search(r"\bmjs\b", text), (
        "PDF.js worker is an ES module; Nginx must not serve .mjs as application/octet-stream."
    )


def test_publish_frontend_nginx_pdfjs_location_serves_module_worker_as_javascript() -> None:
    nginx_path = Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test" / "nginx.conf"
    text = nginx_path.read_text(encoding="utf-8")
    pdfjs_location = _extract_nginx_block(text, "location ^~ /pdfjs/")

    assert "application/javascript mjs;" in pdfjs_location, (
        "The ^~ /pdfjs/ location wins over the .mjs regex location, so it must define the mjs MIME type."
    )
    assert "default_type application/javascript;" in pdfjs_location, (
        "PDF.js worker requests under /pdfjs/ must never fall back to application/octet-stream."
    )


def test_publish_frontend_nginx_fails_fast_for_missing_static_assets() -> None:
    nginx_path = Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test" / "nginx.conf"
    text = nginx_path.read_text(encoding="utf-8")

    assert "location ^~ /assets/" in text
    assert "location ^~ /pdfjs/" in text
    assert "location ^~ /admin-ui-vue3/assets/" in text
    assert "try_files $uri =404;" in text, (
        "static assets must not fall through to /index.html because browsers reject JS/CSS served as text/html."
    )


def test_publish_scripts_validate_frontend_build_static_asset_contract() -> None:
    deploy_root = Path(__file__).resolve().parents[1] / "deploy"
    scripts = [
        deploy_root / "publish-int-ruoyi-to-test.ps1",
        deploy_root / "promote-int-ruoyi-test-to-prod.ps1",
        deploy_root / "publish-int-ruoyi-frontend-only-to-prod.ps1",
    ]

    for script_path in scripts:
        text = script_path.read_text(encoding="utf-8")
        assert "function Assert-FrontendBuildStaticAssetContract" in text
        assert "Frontend build index must use VITE_BASE_PATH=/ for this Nginx root deployment" in text
        assert "Referenced frontend static asset missing" in text
        assert "Assert-FrontendBuildStaticAssetContract -FrontendDir $frontendDir" in text


def test_publish_website_nginx_config_supports_spa_showroom_route() -> None:
    nginx_path = Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test" / "website.nginx.conf"
    text = nginx_path.read_text(encoding="utf-8")

    assert "listen 80;" in text
    assert "root /usr/share/nginx/html;" in text
    assert "location /showroom/release/" in text
    assert "location /showroom/assets/" in text
    assert "proxy_pass http://__BACKEND_ORIGIN__;" in text
    assert "try_files $uri $uri/ /index.html;" in text


def test_publish_script_streams_local_frontend_build() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "$env:NODE_OPTIONS = '--max-old-space-size=8192'" in text
    assert "Invoke-FrontendViteBuild -FrontendDir $frontendDir" in text
    assert "node_modules\\vite\\bin\\vite.js" in text
    assert "Missing frontend Vite CLI" in text
    assert "pnpm exec vite build --mode test" not in text
    assert "Invoke-CheckedCommand -FilePath 'pnpm' -ArgumentList @('exec', 'vite', 'build', '--mode', 'test') -WorkingDirectory $frontendDir" not in text


def test_publish_dockerfiles_point_at_current_workspace_artifacts() -> None:
    deploy_root = Path(__file__).resolve().parents[1] / "deploy" / "int-ruoyi-test"
    backend_dockerfile = (deploy_root / "Dockerfile.backend").read_text(encoding="utf-8")
    frontend_dockerfile = (deploy_root / "Dockerfile.frontend").read_text(encoding="utf-8")

    assert "COPY ruoyi-vue-pro/yudao-server/target/yudao-server.jar app.jar" in backend_dockerfile
    assert "FROM maven:3.9.9-eclipse-temurin-21" in backend_dockerfile
    assert "COPY yudao-ui-admin-vue3/dist-intruoyi-test/ /usr/share/nginx/html/" in frontend_dockerfile
    assert "COPY ruoyi-vue-pro/script/deploy/int-ruoyi-test/nginx.conf" in frontend_dockerfile


def test_publish_script_builds_and_deploys_website_runtime_and_reports_urls() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "Join-Path $workspaceRoot '..\\..\\Website'" in text or "D:\\ProjectPackage\\Website" in text
    assert "Building Website static assets" in text
    assert "Join-Path $frontendDir 'node_modules\\.vite'" in text
    assert 'Info "Clearing frontend Vite cache: $viteCacheDir"' in text
    assert "Remove-Item -LiteralPath $viteCacheDir -Recurse -Force" in text
    assert "npm" in text
    assert "run', 'build" in text or '"run", "build"' in text or "'run', 'build'" in text
    assert "WEBSITE_HOST_PORT=$WebsiteHostPort" in text
    assert "Join-Path $websiteRepo 'dist'" in text or "website/dist" in text
    assert "website.nginx.conf" in text or "Join-Path $websiteRuntimeLocal 'nginx.conf'" in text
    assert "mkdir -p '$remoteWebsiteDir'" in text, (
        "publish script should recreate the remote website runtime directory before copying website assets"
    )
    assert "docker compose up -d onlyoffice backend frontend website" in text
    assert "http://${ServerHost}:$WebsiteHostPort/" in text
    assert "http://${ServerHost}:$WebsiteHostPort/showroom" in text


def test_publish_bat_wrapper_delegates_to_verified_powershell_script() -> None:
    bat_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.bat"
    text = bat_path.read_text(encoding="utf-8")

    assert 'set "PS1=%SCRIPT_DIR%publish-int-ruoyi-to-test.ps1"' in text
    assert 'if not exist "%PS1%"' in text
    assert 'powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" %*' in text
    assert 'exit /b %EXIT_CODE%' in text


def test_publish_bat_wrapper_exposes_menu_and_preset_modes() -> None:
    bat_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-test.bat"
    text = bat_path.read_text(encoding="utf-8")

    assert "set /p CHOICE=" in text, "bat wrapper should prompt for a menu choice when no arguments are provided"
    assert "1. Default publish" in text
    assert "2. Skip database sync" in text
    assert "3. Skip MinIO sync" in text
    assert "4. Skip database and MinIO" in text
    assert "5. Cancel" in text
    assert 'if /i "%~1"=="default"' in text
    assert 'if /i "%~1"=="skip-db"' in text
    assert 'if /i "%~1"=="skip-minio"' in text
    assert 'if /i "%~1"=="skip-data"' in text


def test_publish_prod_bat_wrapper_targets_production_and_requires_confirmation() -> None:
    bat_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-to-prod.bat"
    text = bat_path.read_text(encoding="utf-8")

    assert 'set "PS1=%SCRIPT_DIR%promote-int-ruoyi-test-to-prod.ps1"' in text
    assert 'if /i "%~1"=="cancel"' in text
    assert 'set /p PROD_CONFIRM=Type PROD to continue:' in text
    assert 'if /i not "%PROD_CONFIRM%"=="PROD"' in text
    assert 'powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%"' in text
    assert "Source test server: 172.30.30.58" in text
    assert "Target production server: 172.30.30.57" in text


def test_direct_prod_bat_wrapper_targets_production_and_requires_confirmation() -> None:
    bat_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-direct-to-prod.bat"
    text = bat_path.read_text(encoding="utf-8")

    assert 'set "PS1=%SCRIPT_DIR%publish-int-ruoyi-to-test.ps1"' in text
    assert 'set "SERVER_HOST=172.30.30.57"' in text
    assert 'set "REMOTE_APP_DIR=/opt/intruoyi/runtime"' in text
    assert 'if /i "%~1"=="cancel"' in text
    assert 'set /p PROD_CONFIRM=Type PROD to continue:' in text
    assert 'if /i not "%PROD_CONFIRM%"=="PROD"' in text
    assert 'powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%"' in text
    assert '-ServerHost "%SERVER_HOST%"' in text
    assert '-RemoteAppDir "%REMOTE_APP_DIR%"' in text
    assert "Current local workspace" in text
    assert "production server: 172.30.30.57" in text


def test_frontend_only_prod_publish_script_preserves_runtime_data_and_requires_explicit_confirmation() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-frontend-only-to-prod.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "[string]$ConfirmText = ''" in text
    assert "$ConfirmText -ne 'FRONTEND-ONLY PROD'" in text
    assert "grep '^IMAGE_TAG='" in text
    assert '$env:VITE_BASE_URL = "http://${ServerHost}:$BackendPort"' in text
    assert "$env:VITE_OUT_DIR = 'dist-intruoyi-test'" in text
    assert "Invoke-FrontendViteBuild -FrontendDir $frontendDir" in text
    assert "node_modules\\vite\\bin\\vite.js" in text
    assert "pnpm exec vite build --mode test" not in text
    assert "Invoke-CheckedCommand -FilePath 'pnpm' -ArgumentList @('exec', 'vite', 'build', '--mode', 'test') -WorkingDirectory $frontendDir" not in text
    assert "Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('build', '-t', \"intruoyi-frontend:$imageTag\", '-f', $frontendDockerfile, $workspaceRoot)" in text
    assert "Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('save', '-o', $imageTar, \"intruoyi-frontend:$imageTag\")" in text
    assert "Invoke-SshCommand \"docker load -i '$remoteImageTar'\"" in text
    assert "docker compose up -d --no-deps --force-recreate frontend" in text
    assert "MYSQL_ROOT_PASSWORD" not in text
    assert "mysqldump" not in text
    assert "mc mirror" not in text
    assert "docker compose up -d backend" not in text
    assert "docker compose up -d mysql" not in text


def test_frontend_only_prod_bat_wrapper_targets_production_and_requires_phrase() -> None:
    bat_path = Path(__file__).resolve().parents[1] / "deploy" / "publish-int-ruoyi-frontend-only-to-prod.bat"
    text = bat_path.read_text(encoding="utf-8")

    assert 'set "PS1=%SCRIPT_DIR%publish-int-ruoyi-frontend-only-to-prod.ps1"' in text
    assert 'set "SERVER_HOST=172.30.30.57"' in text
    assert 'set /p PROD_CONFIRM=Type FRONTEND-ONLY PROD to continue:' in text
    assert 'if /i not "%PROD_CONFIRM%"=="FRONTEND-ONLY PROD"' in text
    assert '-ConfirmText "FRONTEND-ONLY PROD"' in text


def test_promote_test_to_prod_script_reads_test_release_and_targets_prod() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "promote-int-ruoyi-test-to-prod.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "[string]$SourceServerHost = '172.30.30.58'" in text
    assert "[string]$TargetServerHost = '172.30.30.57'" in text
    assert "[string]$SourceRemoteAppDir = '/opt/intruoyi/runtime'" in text
    assert "[string]$TargetRemoteAppDir = '/opt/intruoyi/runtime'" in text
    assert "docker save" in text
    assert "mysqldump" in text
    assert "mc mirror --overwrite" in text
    assert "http://${SourceServerHost}:9000" in text
    assert "http://${TargetServerHost}:9000" in text
    assert "Copy-FromServer -ServerHost $SourceServerHost" in text
    assert "Copy-ToServer -ServerHost $TargetServerHost" in text


def test_promote_script_supports_code_only_without_data_sync() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "promote-int-ruoyi-test-to-prod.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "[switch]$SkipDatabaseSync" in text
    assert "[switch]$SkipMinioSync" in text
    assert "if (-not $SkipDatabaseSync)" in text
    assert "if (-not $SkipMinioSync)" in text
    assert "Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $sourceDbDumpLocal -RemotePath $targetDbDumpRemote" in text
    assert "Invoke-SshCommand -ServerHost $TargetServerHost -ServerUser $TargetServerUser -Command \"cat '$targetDbDumpRemote' | docker exec -i intruoyi-mysql mysql -uroot -p$mySqlRootPassword\"" in text
    assert "Info 'Skipping database sync for code-only promotion'" in text
    assert "Info 'Skipping MinIO sync for code-only promotion'" in text


def test_promote_script_fails_fast_when_dcc_signature_evidence_secret_is_missing() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "promote-int-ruoyi-test-to-prod.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "Get-DotEnvValue -Lines $sourceEnvLines -Key 'DCC_SIGNATURE_EVIDENCE_HMAC_SECRET'" in text
    assert "Get-DotEnvValue -Lines $sourceEnvLines -Key 'DCC_SIGNATURE_EVIDENCE_KEY_VERSION'" in text
    assert "Missing DCC_SIGNATURE_EVIDENCE_HMAC_SECRET in source env" in text
    assert "Missing DCC_SIGNATURE_EVIDENCE_KEY_VERSION in source env" in text


def test_promote_script_rebuilds_frontend_for_target_backend_before_uploading_images() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "promote-int-ruoyi-test-to-prod.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "Require-Command 'node'" in text
    assert "$frontendDir = Join-Path $workspaceRoot 'yudao-ui-admin-vue3'" in text
    assert "$frontendDockerfile = Join-Path $backendRepo 'script\\deploy\\int-ruoyi-test\\Dockerfile.frontend'" in text
    assert '$targetImageTarLocal = Join-Path $releaseDir "intruoyi-images_${imageTag}_target.tar"' in text
    assert '$env:VITE_BASE_URL = "http://${TargetServerHost}:$TargetBackendPort"' in text
    assert "$env:VITE_OUT_DIR = 'dist-intruoyi-test'" in text
    assert "Invoke-FrontendViteBuild -FrontendDir $frontendDir" in text
    assert "node_modules\\vite\\bin\\vite.js" in text
    assert "pnpm exec vite build --mode test" not in text
    assert "Invoke-CheckedCommand -FilePath 'pnpm' -ArgumentList @('exec', 'vite', 'build', '--mode', 'test') -WorkingDirectory $frontendDir" not in text
    assert "Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('load', '-i', $sourceImageTarLocal)" in text
    assert "Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('build', '-t', \"intruoyi-frontend:$imageTag\", '-f', $frontendDockerfile, $workspaceRoot)" in text
    assert "Invoke-CheckedCommand -FilePath 'docker' -ArgumentList @('save', '-o', $targetImageTarLocal, \"intruoyi-backend:$imageTag\", \"intruoyi-frontend:$imageTag\")" in text
    assert "Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $targetImageTarLocal -RemotePath $targetImageTarRemote" in text
    assert "docker save -o '$sourceImageTarRemote' intruoyi-backend:$imageTag" in text
    assert "docker save -o '$sourceImageTarRemote' intruoyi-backend:$imageTag intruoyi-frontend:$imageTag" not in text
    assert "Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $sourceImageTarLocal -RemotePath $targetImageTarRemote" not in text


def test_promote_script_copies_website_runtime_and_reports_urls() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "promote-int-ruoyi-test-to-prod.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "WEBSITE_HOST_PORT" in text
    assert "website" in text
    assert "mkdir -p '$targetWebsiteRemote'" in text
    assert "mkdir -p '$targetWebsiteRemote/dist'" in text
    assert "Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $websiteDistLocal -RemotePath $targetWebsiteRemote -Recursive" in text
    assert 'Copy-ToServer -ServerHost $TargetServerHost -ServerUser $TargetServerUser -LocalPath $websiteNginxLocal -RemotePath "$targetWebsiteRemote/nginx.conf"' in text
    assert "docker compose up -d backend frontend" in text
    assert "docker compose up -d --force-recreate website" in text
    assert "http://${TargetServerHost}:$TargetWebsitePort/" in text
    assert "http://${TargetServerHost}:$TargetWebsitePort/showroom" in text


def test_promote_script_uses_docker_data_disk_for_remote_release_bundles() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "promote-int-ruoyi-test-to-prod.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "[string]$SourceReleaseRoot = '/var/lib/docker/intruoyi-releases'" in text
    assert "[string]$TargetReleaseRoot = '/var/lib/docker/intruoyi-releases'" in text
    assert '$sourceReleaseDir = "$SourceReleaseRoot/$imageTag"' in text
    assert '$targetReleaseDir = "$TargetReleaseRoot/$imageTag"' in text
    assert '$sourceReleaseDir = "/opt/intruoyi/releases/$imageTag"' not in text
    assert '$targetReleaseDir = "/opt/intruoyi/releases/$imageTag"' not in text


def test_unified_ops_bat_routes_to_test_and_prod_wrappers() -> None:
    bat_path = Path(__file__).resolve().parents[2] / "运维工具.bat"
    text = bat_path.read_text(encoding="utf-8")

    assert 'set "TEST_BAT=%ROOT%script\\deploy\\publish-int-ruoyi-to-test.bat"' in text
    assert 'set "PROD_BAT=%ROOT%script\\deploy\\publish-int-ruoyi-to-prod.bat"' in text
    assert 'set "DIRECT_PROD_BAT=%ROOT%script\\deploy\\publish-int-ruoyi-direct-to-prod.bat"' in text
    assert 'if /i "%~1"=="test"' in text
    assert 'if /i "%~1"=="prod"' in text
    assert 'if /i "%~1"=="prod-direct"' in text
    assert 'if /i "%~1"=="help"' in text
    assert 'if /i "%~1"=="/?"' in text
    assert 'if /i "%~1"=="cancel"' in text
    assert "1. Publish" in text
    assert "2. Restart" in text
    assert "3. Status" in text
    assert "4. Help" in text
    assert "5. Cancel" in text
    assert "Choose publish target:" in text
    assert "Choose restart target:" in text
    assert "Choose status target:" in text
    assert "1. Test publish" in text
    assert "2. Promote test release to production" in text
    assert "3. Direct publish current local workspace to production" in text
    assert "4. Cancel" in text


def test_restart_remote_script_waits_for_live_runtime() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "restart-int-ruoyi-remote.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "[string]$ServerHost" in text
    assert "[string]$RemoteAppDir" in text
    assert "$serviceNames = switch ($Component)" in text
    assert "docker compose restart $serviceNames" in text
    assert "http://${ServerHost}:$BackendPort/actuator/health" in text
    assert "http://${ServerHost}:$FrontendPort/" in text


def test_restart_bat_wrappers_target_test_and_production() -> None:
    deploy_root = Path(__file__).resolve().parents[1] / "deploy"
    test_text = (deploy_root / "restart-int-ruoyi-to-test.bat").read_text(encoding="utf-8")
    prod_text = (deploy_root / "restart-int-ruoyi-to-prod.bat").read_text(encoding="utf-8")

    assert 'set "PS1=%SCRIPT_DIR%restart-int-ruoyi-remote.ps1"' in test_text
    assert 'set "SERVER_HOST=172.30.30.58"' in test_text
    assert 'set "PS1=%SCRIPT_DIR%restart-int-ruoyi-remote.ps1"' in prod_text
    assert 'set "SERVER_HOST=172.30.30.57"' in prod_text
    assert 'if /i "%~1"=="cancel"' in prod_text


def test_status_remote_script_reports_runtime_dir_health_and_containers() -> None:
    script_path = Path(__file__).resolve().parents[1] / "deploy" / "show-int-ruoyi-remote-status.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "[string]$ServerHost" in text
    assert "[string]$RemoteAppDir" in text
    assert "docker ps -a --format" in text
    assert "/actuator/health" in text
    assert "Runtime directory:" in text
    assert "Container status:" in text


def test_status_bat_wrappers_target_test_and_production() -> None:
    deploy_root = Path(__file__).resolve().parents[1] / "deploy"
    test_text = (deploy_root / "show-int-ruoyi-test-status.bat").read_text(encoding="utf-8")
    prod_text = (deploy_root / "show-int-ruoyi-prod-status.bat").read_text(encoding="utf-8")

    assert 'set "PS1=%SCRIPT_DIR%show-int-ruoyi-remote-status.ps1"' in test_text
    assert 'set "SERVER_HOST=172.30.30.58"' in test_text
    assert 'set "PS1=%SCRIPT_DIR%show-int-ruoyi-remote-status.ps1"' in prod_text
    assert 'set "SERVER_HOST=172.30.30.57"' in prod_text


def test_unified_ops_bat_exposes_status_routes() -> None:
    bat_path = Path(__file__).resolve().parents[2] / "运维工具.bat"
    text = bat_path.read_text(encoding="utf-8")

    assert 'set "TEST_STATUS_BAT=%ROOT%script\\deploy\\show-int-ruoyi-test-status.bat"' in text
    assert 'set "PROD_STATUS_BAT=%ROOT%script\\deploy\\show-int-ruoyi-prod-status.bat"' in text
    assert 'if /i "%~1"=="test-status"' in text
    assert 'if /i "%~1"=="prod-status"' in text
    assert "Publish" in text
    assert "Restart" in text
    assert "Status" in text
    assert "Help" in text
    assert "1. Publish" in text
    assert "2. Restart" in text
    assert "3. Status" in text
    assert "4. Help" in text
    assert "5. Cancel" in text


def test_unified_ops_bat_exposes_command_quick_reference() -> None:
    bat_path = Path(__file__).resolve().parents[2] / "运维工具.bat"
    text = bat_path.read_text(encoding="utf-8")

    assert "Direct commands:" in text
    assert "%~nx0 test" in text
    assert "%~nx0 prod" in text
    assert "%~nx0 prod-direct" in text
    assert "%~nx0 test-restart" in text
    assert "%~nx0 prod-restart" in text
    assert "%~nx0 test-status" in text
    assert "%~nx0 prod-status" in text
    assert "%~nx0 cancel" in text
    assert " test" in text
    assert " prod" in text
    assert " prod-direct" in text
    assert " test-restart" in text
    assert " prod-restart" in text
    assert " test-status" in text
    assert " prod-status" in text
    assert " cancel" in text
