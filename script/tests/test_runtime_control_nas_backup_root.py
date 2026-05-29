from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]


def read_text(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def test_runtime_control_uses_nas_backup_points_root_config():
    compose_text = read_text(REPO_ROOT / "script" / "deploy" / "int-ruoyi-test" / "docker-compose.yml")
    local_yaml = read_text(REPO_ROOT / "yudao-server" / "src" / "main" / "resources" / "application-local.yaml")

    assert (
        "--yudao.runtime-control.backup-ops.nas-backup-points-root="
        "${RUNTIME_CONTROL_NAS_BACKUP_POINTS_ROOT:-Backup}"
    ) in compose_text
    assert (
        "nas-backup-points-root: ${INTRUOYI_RUNTIME_CONTROL_NAS_BACKUP_POINTS_ROOT:Backup}"
    ) in local_yaml
