import importlib.util
import json
from pathlib import Path

import pytest


def _backup_root() -> Path:
    return Path(__file__).resolve().parents[1] / "backup-ops"


def _load_linux_module():
    module_path = _backup_root() / "linux" / "backup_ops_linux.py"
    spec = importlib.util.spec_from_file_location("backup_ops_linux_ports", module_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


def _base_config(tmp_path: Path) -> tuple[dict, Path, Path]:
    app_dir = tmp_path / "runtime"
    app_dir.mkdir()
    (app_dir / "docker-compose.yml").write_text("services: {}\n", encoding="utf-8")
    backup_points_root = tmp_path / "backup-points"
    backup_points_root.mkdir()
    config = {
        "environment": "linux-local",
        "servers": {
            "production": {
                "host": "127.0.0.1",
                "appDir": str(app_dir),
                "tmpRoot": str(tmp_path / "tmp"),
            },
            "test": {
                "backupPointsRoot": str(backup_points_root),
            },
            "backup": {
                "host": "172.30.30.59",
                "runtimeDir": str(app_dir),
                "tmpRoot": str(tmp_path / "backup-tmp"),
                "backupPointsRoot": str(backup_points_root),
            },
        },
        "backup": {
            "mysqlDatabase": "ruoyi-vue-pro",
            "objectBucket": "yudao",
        },
        "containers": {
            "mysql": "intruoyi-mysql",
            "minio": "intruoyi-minio",
        },
        "tools": {
            "minioClientImage": "quay.io/minio/mc:latest",
        },
    }
    return config, app_dir, backup_points_root


def _write_runtime_env(app_dir: Path, *, backend_port: str = "49081", frontend_port: str = "18081") -> None:
    lines = [
        "IMAGE_TAG=release-current",
        "MYSQL_ROOT_PASSWORD=not-a-real-password",
    ]
    if backend_port:
        lines.append(f"BACKEND_HOST_PORT={backend_port}")
    if frontend_port:
        lines.append(f"FRONTEND_HOST_PORT={frontend_port}")
    (app_dir / ".env").write_text("\n".join(lines) + "\n", encoding="utf-8")


class _NoDockerRunner:
    def run(self, *_args, **_kwargs) -> str:
        raise AssertionError("runtime port validation must finish before Docker commands run")


class _NoHighRiskRunner:
    def __init__(self) -> None:
        self.calls = []

    def run(self, *args, **kwargs) -> str:
        self.calls.append((args, kwargs))
        raise AssertionError("high-risk action must be blocked before Docker or restore commands run")


class _NoopRunner:
    def run(self, *_args, **_kwargs) -> str:
        return ""


@pytest.mark.parametrize(
    ("mode", "missing_key"),
    [
        ("backup-now", "BACKEND_HOST_PORT"),
        ("backup-now", "FRONTEND_HOST_PORT"),
        ("restore-data", "BACKEND_HOST_PORT"),
        ("restore-data", "FRONTEND_HOST_PORT"),
        ("rollback-app", "BACKEND_HOST_PORT"),
        ("rollback-app", "FRONTEND_HOST_PORT"),
    ],
)
def test_linux_runtime_ports_are_required_before_mutating_actions(tmp_path: Path, mode: str, missing_key: str) -> None:
    module = _load_linux_module()
    config, app_dir, backup_points_root = _base_config(tmp_path)
    _write_runtime_env(
        app_dir,
        backend_port="" if missing_key == "BACKEND_HOST_PORT" else "49081",
        frontend_port="" if missing_key == "FRONTEND_HOST_PORT" else "18081",
    )

    if mode == "restore-data":
        config["environment"] = "test"
        backup_root = backup_points_root / "20260526-220000"
        (backup_root / "mysql").mkdir(parents=True)
        (backup_root / "mysql" / "ruoyi-vue-pro.sql.gz").write_bytes(b"not-a-real-dump")
    if mode == "rollback-app":
        backup_root = backup_points_root / "20260526-220000" / "deploy"
        backup_root.mkdir(parents=True)
        (backup_root / "image-tag.txt").write_text("release-previous\n", encoding="utf-8")

    with pytest.raises(module.BackupOpsError) as exc_info:
        if mode == "backup-now":
            module.backup_now(config, _NoDockerRunner())
        elif mode == "restore-data":
            module.restore_data(config, _NoDockerRunner(), "20260526-220000")
        else:
            module.rollback_app(config, _NoDockerRunner(), "release-previous")

    assert exc_info.value.status == "blocked"
    assert missing_key in exc_info.value.message
    assert "48081" not in exc_info.value.message
    assert "8081" not in exc_info.value.message


def test_linux_backup_manifest_uses_runtime_env_ports(tmp_path: Path, monkeypatch: pytest.MonkeyPatch) -> None:
    module = _load_linux_module()
    config, app_dir, backup_points_root = _base_config(tmp_path)
    _write_runtime_env(app_dir, backend_port="49123", frontend_port="18099")
    monkeypatch.setattr(module, "get_minio_creds", lambda _container_name: ("access", "secret"))
    monkeypatch.setattr(module, "write_checksums", lambda _workspace: None)

    module.backup_now(config, _NoopRunner())

    manifest_paths = list(backup_points_root.glob("*/manifest/manifest.json"))
    assert len(manifest_paths) == 1
    manifest = json.loads(manifest_paths[0].read_text(encoding="utf-8"))
    assert manifest["deploy"]["backendPort"] == 49123
    assert manifest["deploy"]["frontendPort"] == 18099
    assert manifest["deploy"]["backendPort"] != 48081
    assert manifest["deploy"]["frontendPort"] != 8081


def test_linux_target_environment_test_projects_restore_data_to_test_runtime(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, _app_dir, _backup_points_root = _base_config(tmp_path)
    config["servers"]["test"].update(
        {
            "host": "172.30.30.58",
            "runtimeDir": "/opt/intruoyi/runtime",
            "tmpRoot": "/opt/intruoyi/ops/backup/tmp",
        }
    )

    projected = module.project_target_environment(config, "restore-data", "test")

    assert projected["environment"] == "test"
    assert projected["servers"]["production"]["host"] == "172.30.30.58"
    assert projected["servers"]["production"]["appDir"] == "/opt/intruoyi/runtime"
    assert projected["servers"]["production"]["tmpRoot"] == "/opt/intruoyi/ops/backup/tmp"
    assert projected["servers"]["test"]["backupPointsRoot"] == config["servers"]["test"]["backupPointsRoot"]


def test_linux_target_environment_backup_projects_restore_data_to_backup_runtime(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, _app_dir, _backup_points_root = _base_config(tmp_path)
    config["servers"]["backup"].update(
        {
            "host": "172.30.30.59",
            "runtimeDir": "/opt/intruoyi/runtime",
            "tmpRoot": "/opt/intruoyi/ops/backup/tmp",
        }
    )

    projected = module.project_target_environment(config, "restore-data", "backup")

    assert projected["environment"] == "backup"
    assert projected["servers"]["production"]["host"] == "172.30.30.59"
    assert projected["servers"]["production"]["appDir"] == "/opt/intruoyi/runtime"
    assert projected["servers"]["production"]["tmpRoot"] == "/opt/intruoyi/ops/backup/tmp"
    assert projected["servers"]["test"]["backupPointsRoot"] == config["servers"]["test"]["backupPointsRoot"]


def test_linux_restore_data_forbids_production_target_environment(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, _app_dir, _backup_points_root = _base_config(tmp_path)

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.project_target_environment(config, "restore-data", "prod")

    assert exc_info.value.status == "blocked"
    assert "restore-data only supports --target-environment test or backup" in exc_info.value.message


def test_linux_target_environment_projects_rollback_app(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, _app_dir, _backup_points_root = _base_config(tmp_path)
    config["servers"]["test"].update(
        {
            "host": "172.30.30.58",
            "runtimeDir": "/opt/intruoyi/runtime",
            "tmpRoot": "/opt/intruoyi/ops/backup/tmp",
        }
    )

    projected = module.project_target_environment(config, "rollback-app", "test")

    assert projected["environment"] == "test"
    assert projected["servers"]["production"]["host"] == "172.30.30.58"
    assert projected["servers"]["production"]["appDir"] == "/opt/intruoyi/runtime"
    assert projected["servers"]["production"]["tmpRoot"] == "/opt/intruoyi/ops/backup/tmp"


def test_linux_restore_data_requires_explicit_selected_backup_id_before_restore_actions(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, app_dir, backup_points_root = _base_config(tmp_path)
    config["environment"] = "test"
    _write_runtime_env(app_dir, backend_port="49123", frontend_port="18099")
    backup_root = backup_points_root / "20260526-220000"
    (backup_root / "mysql").mkdir(parents=True)
    (backup_root / "mysql" / "ruoyi-vue-pro.sql.gz").write_bytes(b"not-a-real-dump")
    (backup_root / "manifest").mkdir()
    (backup_root / "manifest" / "manifest.json").write_text(
        json.dumps(
            {
                "status": "success",
                "validation": {
                    "mysqlDumpCreated": True,
                    "objectBackupCreated": True,
                    "checksumsGenerated": True,
                },
            }
        ),
        encoding="utf-8",
    )
    runner = _NoHighRiskRunner()

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.restore_data(config, runner, "")

    assert exc_info.value.status == "blocked"
    assert "selected_backup_id" in exc_info.value.message
    assert runner.calls == []


def test_linux_restore_data_use_case_forbids_non_test_environment_before_actions(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, app_dir, backup_points_root = _base_config(tmp_path)
    _write_runtime_env(app_dir, backend_port="49123", frontend_port="18099")
    backup_root = backup_points_root / "20260526-220000"
    (backup_root / "mysql").mkdir(parents=True)
    (backup_root / "mysql" / "ruoyi-vue-pro.sql.gz").write_bytes(b"not-a-real-dump")
    runner = _NoHighRiskRunner()

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.restore_data(config, runner, "20260526-220000")

    assert exc_info.value.status == "blocked"
    assert "test" in exc_info.value.message
    assert runner.calls == []


def test_linux_rollback_app_requires_explicit_selected_image_tag_before_rollback_actions(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, app_dir, backup_points_root = _base_config(tmp_path)
    _write_runtime_env(app_dir, backend_port="49123", frontend_port="18099")
    backup_root = backup_points_root / "20260526-220000" / "deploy"
    backup_root.mkdir(parents=True)
    (backup_root / "image-tag.txt").write_text("release-previous\n", encoding="utf-8")
    runner = _NoHighRiskRunner()
    env_before = (app_dir / ".env").read_text(encoding="utf-8")

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.rollback_app(config, runner, "")

    assert exc_info.value.status == "blocked"
    assert "selected_image_tag" in exc_info.value.message
    assert (app_dir / ".env").read_text(encoding="utf-8") == env_before
    assert runner.calls == []


def test_linux_rehearsal_requires_explicit_selected_backup_id_for_manual_operator(tmp_path: Path, monkeypatch: pytest.MonkeyPatch) -> None:
    module = _load_linux_module()
    config, _app_dir, _backup_points_root = _base_config(tmp_path)
    runner = _NoHighRiskRunner()

    def fail_if_latest_is_selected(_backup_points_root: Path) -> str:
        raise AssertionError("manual rehearsal must not auto-select the latest backup point")

    monkeypatch.setattr(module, "pick_latest_backup", fail_if_latest_is_selected)

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.rehearsal(config, runner, "", "worker-a")

    assert exc_info.value.status == "blocked"
    assert "selected_backup_id" in exc_info.value.message
    assert "scheduler" in exc_info.value.message
    assert runner.calls == []
