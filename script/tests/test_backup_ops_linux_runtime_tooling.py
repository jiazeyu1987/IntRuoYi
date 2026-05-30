from pathlib import Path


def _backup_root() -> Path:
    return Path(__file__).resolve().parents[1] / "backup-ops"


def test_linux_runtime_entry_and_launcher_exist() -> None:
    root = _backup_root()
    python_entry = root / "linux" / "backup_ops_linux.py"
    shell_launcher = root / "linux" / "backup-ops-linux.sh"

    assert python_entry.exists()
    assert shell_launcher.exists()


def test_linux_runtime_config_example_exists_with_linux_paths() -> None:
    text = (_backup_root() / "config" / "backup-ops.linux-local.example.json").read_text(encoding="utf-8")

    assert '"/opt/intruoyi/runtime"' in text
    assert '"/mnt/nas/Backup/BackupPackage"' in text
    assert '"/mnt/nas/int-ruoyi/backups"' not in text
    assert '"/opt/intruoyi/ops/backup/logs"' in text
    assert '"mode": "linux-local"' in text


def test_linux_runtime_entry_declares_backup_and_restore_modes_without_powershell_dependency() -> None:
    text = (_backup_root() / "linux" / "backup_ops_linux.py").read_text(encoding="utf-8")

    assert "backup-now" in text
    assert "restore-data" in text
    assert "subprocess" in text
    assert "docker exec" in text
    assert "PowerShell" not in text
