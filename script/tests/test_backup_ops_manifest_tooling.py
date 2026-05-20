from pathlib import Path


def _backup_root() -> Path:
    return Path(__file__).resolve().parents[1] / "backup-ops"


def test_manifest_model_carries_rehearsal_verification_state() -> None:
    text = (_backup_root() / "scripts" / "modules" / "Infra" / "ReportOps.psm1").read_text(encoding="utf-8")

    assert "rehearsalStatus" in text
    assert "lastRehearsedAt" in text


def test_restore_candidates_require_manifest_validation_and_no_longer_fallback_to_broken_manifest() -> None:
    text = (_backup_root() / "scripts" / "modules" / "Infra" / "DockerOps.psm1").read_text(encoding="utf-8")

    assert "mysqlDumpCreated" in text
    assert "objectBackupCreated" in text
    assert "checksumsGenerated" in text
    assert "pending-review" in text
    assert "Fallback to artifact metadata" not in text
