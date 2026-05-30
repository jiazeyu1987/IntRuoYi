from pathlib import Path


DEPLOY_ROOT = Path(__file__).resolve().parents[1] / "deploy"

REQUIRED_EDHR_ENV = [
    "EDHR_S3_ENDPOINT",
    "EDHR_S3_BUCKET",
    "EDHR_S3_REGION",
    "EDHR_S3_ACCESS_KEY",
    "EDHR_S3_SECRET_KEY",
    "EDHR_S3_RETENTION_MODE",
    "EDHR_S3_RETAIN_UNTIL_DAYS",
    "EDHR_S3_REQUIRE_LEGAL_HOLD",
]


def _read_deploy_file(name: str) -> str:
    return (DEPLOY_ROOT / name).read_text(encoding="utf-8")


def test_publish_runtime_requires_edhr_protected_storage_env() -> None:
    script = _read_deploy_file("publish-int-ruoyi-to-test.ps1")
    compose = _read_deploy_file("int-ruoyi-test/docker-compose.yml")

    assert "Invoke-EdhrStorageRetentionVerifier -BackendRepo $backendRepo" in script
    assert "Assert-EdhrProtectedStorageConfig -Context 'target publish environment'" in script
    assert "Set-EdhrStorageVerifierEnvironment" in script
    assert "Update-EdhrProtectedStorageSql" in script
    assert "objectLockRequired" in script

    for key in REQUIRED_EDHR_ENV:
        assert f"$env:{key}" in script, f"publish script must read {key} from operator environment"
        assert f"{key}=$" in script, f"publish script must write {key} to remote runtime .env"
        assert f"{key}: ${{{key}}}" in compose, f"backend runtime must receive {key}"

    assert 'Fail "Missing $key for $Context; eDHR protected storage/Object Lock is fail-fast' in script
    assert "--edhr.s3" not in compose, (
        "compose must not pretend Spring properties exist; runtime DB config is updated by post-import SQL"
    )
    assert "EDHR_S3_SECRET_KEY=changeme" not in script
    assert "EDHR_S3_SECRET_KEY=test" not in script
    assert "EDHR_S3_SECRET_KEY=dummy" not in script
    assert "EDHR_S3_SECRET_KEY=password" not in script


def test_publish_script_does_not_allow_skip_minio_to_bypass_edhr_gate() -> None:
    script = _read_deploy_file("publish-int-ruoyi-to-test.ps1")

    gate = script.index("Assert-EdhrProtectedStorageConfig -Context 'target publish environment'")
    verifier = script.index("Invoke-EdhrStorageRetentionVerifier -BackendRepo $backendRepo")
    build = script.index("Info 'Building backend jar'")
    minio_branch = script.index("if (-not $SkipMinioSync) {")
    db_reset = script.index("Info 'Resetting remote MySQL container and data directory before import'")

    assert gate < build
    assert verifier < build
    assert gate < minio_branch
    assert verifier < minio_branch
    assert gate < db_reset
    assert verifier < db_reset


def test_promote_script_requires_target_edhr_protected_storage_env() -> None:
    script = _read_deploy_file("promote-int-ruoyi-test-to-prod.ps1")

    assert "Assert-EdhrProtectedStorageConfig -Context 'target production environment'" in script
    assert "Invoke-EdhrStorageRetentionVerifier -BackendRepo $backendRepo" in script
    assert "Set-EdhrStorageVerifierEnvironment" in script
    assert "Update-EdhrProtectedStorageSql" in script

    for key in REQUIRED_EDHR_ENV:
        assert f"$env:{key}" in script, f"promote script must read target {key} from operator environment"
        assert f"Set-DotEnvValue -Lines $targetEnvLines -Key '{key}'" in script, (
            f"promote script must write target {key} into production .env"
        )

    assert 'Fail "Missing $key for $Context; eDHR protected storage/Object Lock is fail-fast' in script
    assert "EDHR_S3_SECRET_KEY=changeme" not in script
    assert "EDHR_S3_SECRET_KEY=test" not in script
    assert "EDHR_S3_SECRET_KEY=dummy" not in script
    assert "EDHR_S3_SECRET_KEY=password" not in script


def test_promote_script_does_not_allow_skip_minio_to_bypass_edhr_gate() -> None:
    script = _read_deploy_file("promote-int-ruoyi-test-to-prod.ps1")

    gate = script.index("Assert-EdhrProtectedStorageConfig -Context 'target production environment'")
    verifier = script.index("Invoke-EdhrStorageRetentionVerifier -BackendRepo $backendRepo")
    source_live = script.index("Info \"Checking that the tested release is live on $SourceServerHost\"")
    minio_branch = script.index("if (-not $SkipMinioSync) {")
    target_reset = script.index("Info \"Resetting target MySQL container and data directory on $TargetServerHost\"")

    assert gate < source_live
    assert verifier < source_live
    assert gate < minio_branch
    assert verifier < minio_branch
    assert gate < target_reset
    assert verifier < target_reset


def test_direct_prod_publish_inherits_edhr_protected_storage_fail_fast_gate() -> None:
    wrapper = _read_deploy_file("publish-int-ruoyi-direct-to-prod.bat")

    assert 'set "PS1=%SCRIPT_DIR%publish-int-ruoyi-to-test.ps1"' in wrapper
    assert '-ServerHost "%SERVER_HOST%"' in wrapper
    assert "EDHR_S3_SECRET_KEY" not in wrapper
    assert "EDHR_S3_ACCESS_KEY" not in wrapper
