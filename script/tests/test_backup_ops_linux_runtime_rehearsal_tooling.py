from pathlib import Path


def _backup_root() -> Path:
    return Path(__file__).resolve().parents[1] / "backup-ops"


def test_linux_runtime_entry_supports_rehearsal_mode() -> None:
    text = (_backup_root() / "linux" / "backup_ops_linux.py").read_text(encoding="utf-8")

    assert "rehearsal" in text


def test_linux_runtime_rehearsal_uses_isolated_runtime_and_validation_settings() -> None:
    config_text = (_backup_root() / "config" / "backup-ops.linux-local.example.json").read_text(encoding="utf-8")
    code_text = (_backup_root() / "linux" / "backup_ops_linux.py").read_text(encoding="utf-8")

    assert '"rehearsalRoot"' in config_text
    assert '"rehearsalBackendPort"' in config_text
    assert '"rehearsalFrontendPort"' in config_text
    assert '"bucket"' in config_text
    assert '"validation"' in config_text
    assert "admin-api/system/auth/login" in code_text
    assert "fileDownloadSample" in code_text or "sampleFilePath" in code_text
