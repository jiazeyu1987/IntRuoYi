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
                "releasePackagesRoot": str(tmp_path / "release-packages"),
                "minioContainer": "ragflow_compose-minio-1",
            },
            "backup": {
                "host": "172.30.30.59",
                "runtimeDir": str(app_dir),
                "tmpRoot": str(tmp_path / "backup-tmp"),
                "backupPointsRoot": str(backup_points_root),
                "releasePackagesRoot": str(tmp_path / "release-packages"),
                "minioContainer": "intruoyi-minio",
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


def _write_restore_backup(
    backup_root: Path,
    *,
    backup_id: str = "20260526-220000",
    image_tag: str = "release-current",
    include_redis: bool = True,
    include_configuration: bool = True,
    include_checksums: bool = True,
) -> None:
    (backup_root / "mysql").mkdir(parents=True)
    (backup_root / "objects" / "yudao").mkdir(parents=True)
    (backup_root / "manifest").mkdir(parents=True)
    (backup_root / "mysql" / "ruoyi-vue-pro.sql.gz").write_bytes(b"not-a-real-dump")
    recovery_set = {
        "id": backup_id,
        "status": "COMPLETE",
        "program": {"imageTag": image_tag},
    }
    if include_redis:
        recovery_set["redis"] = {"policy": "CLEAR_AND_REBUILD"}
    if include_configuration:
        recovery_set["configuration"] = {
            "manifestPath": "deploy/runtime.env",
            "composePath": "deploy/docker-compose.yml",
        }
    if include_checksums:
        recovery_set["checksums"] = {"sha256": "abc"}
    (backup_root / "manifest" / "manifest.json").write_text(
        json.dumps({"schemaVersion": "v2", "status": "success", "recoverySet": recovery_set}),
        encoding="utf-8",
    )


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
        config["environment"] = "test"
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
    config["servers"]["test"].update(
        {
            "host": "172.30.30.58",
            "runtimeDir": str(app_dir),
            "tmpRoot": str(tmp_path / "test-tmp"),
            "backupPointsRoot": str(backup_points_root),
        }
    )
    config = module.project_target_environment(config, "backup-now", "test")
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


def test_linux_backup_manifest_declares_complete_recovery_set(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, _app_dir, backup_points_root = _base_config(tmp_path)
    config["environment"] = "test"
    config["servers"]["production"]["host"] = "172.30.30.58"
    backup_root = backup_points_root / "20260526-220000"
    for relative in [
        "deploy",
        "mysql",
        "objects",
    ]:
        (backup_root / relative).mkdir(parents=True)
    (backup_root / "deploy" / "docker-compose.yml").write_text("services: {}\n", encoding="utf-8")
    (backup_root / "deploy" / "runtime.env").write_text(
        "IMAGE_TAG=release-v2\nBACKEND_HOST_PORT=49123\nFRONTEND_HOST_PORT=18099\n",
        encoding="utf-8",
    )
    (backup_root / "deploy" / "image-tag.txt").write_text("release-v2\n", encoding="utf-8")
    (backup_root / "mysql" / "ruoyi-vue-pro.sql.gz").write_bytes(b"dump")
    (backup_root / "objects" / "manifest-object-inventory.json").write_text(
        '{"mode":"incremental-manifest","objects":[]}', encoding="utf-8"
    )
    module.write_checksums(backup_root)

    module.write_manifest(backup_root, "20260526-220000", "manual", config, "release-v2", 49123, 18099)

    manifest = json.loads((backup_root / "manifest" / "manifest.json").read_text(encoding="utf-8"))
    recovery_set = manifest["recoverySet"]
    assert manifest["schemaVersion"] == "v2"
    assert manifest["targetEnvironment"] == "test"
    assert manifest["targetHost"] == "172.30.30.58"
    assert manifest["artifacts"]["objectSnapshot"] == "objects/manifest-object-inventory.json"
    assert recovery_set["id"] == "20260526-220000"
    assert recovery_set["status"] == "COMPLETE"
    assert recovery_set["program"]["imageTag"] == "release-v2"
    assert recovery_set["minio"]["snapshotPath"] == "objects/manifest-object-inventory.json"
    assert recovery_set["businessFiles"]["snapshotPath"] == "objects/manifest-object-inventory.json"
    assert recovery_set["redis"]["policy"] == "CLEAR_AND_REBUILD"
    assert recovery_set["configuration"]["manifestPath"] == "deploy/runtime.env"
    assert recovery_set["checksums"]["sha256"]


def test_linux_backup_manifest_blocks_success_without_test_target_proof(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, _app_dir, backup_points_root = _base_config(tmp_path)
    config["environment"] = "prod"
    config["servers"]["production"]["host"] = "172.30.30.57"
    backup_root = backup_points_root / "20260526-220000"
    for relative in [
        "deploy",
        "mysql",
        "objects",
    ]:
        (backup_root / relative).mkdir(parents=True)
    (backup_root / "deploy" / "docker-compose.yml").write_text("services: {}\n", encoding="utf-8")
    (backup_root / "deploy" / "runtime.env").write_text(
        "IMAGE_TAG=release-v2\nBACKEND_HOST_PORT=49123\nFRONTEND_HOST_PORT=18099\n",
        encoding="utf-8",
    )
    (backup_root / "deploy" / "image-tag.txt").write_text("release-v2\n", encoding="utf-8")
    (backup_root / "mysql" / "ruoyi-vue-pro.sql.gz").write_bytes(b"dump")
    (backup_root / "objects" / "manifest-object-inventory.json").write_text(
        '{"mode":"incremental-manifest","bucket":"yudao","objectStoreRoot":"/mnt/nas/Backup/BackupPackage/object-store","objects":[]}',
        encoding="utf-8",
    )
    module.write_checksums(backup_root)

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.write_manifest(backup_root, "20260526-220000", "manual", config, "release-v2", 49123, 18099)

    assert exc_info.value.code == "INTBK-1003"
    assert "targetEnvironment=test" in exc_info.value.message
    assert "172.30.30.58" in exc_info.value.message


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
    assert projected["containers"]["minio"] == "ragflow_compose-minio-1"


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
    assert projected["containers"]["minio"] == "intruoyi-minio"


def test_linux_restore_data_forbids_production_target_environment(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, _app_dir, _backup_points_root = _base_config(tmp_path)

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.project_target_environment(config, "restore-data", "prod")

    assert exc_info.value.status == "blocked"
    assert "restore-data only supports --target-environment test or backup" in exc_info.value.message


@pytest.mark.parametrize("mode", ["backup-now", "backup-scheduled"])
def test_linux_backup_modes_require_test_target_environment(tmp_path: Path, mode: str) -> None:
    module = _load_linux_module()
    config, _app_dir, _backup_points_root = _base_config(tmp_path)

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.project_target_environment(config, mode, "prod")

    assert exc_info.value.status == "blocked"
    assert "backup-now and backup-scheduled require --target-environment test" in exc_info.value.message


def test_linux_backup_scheduled_projects_to_test_runtime(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, _app_dir, _backup_points_root = _base_config(tmp_path)
    config["servers"]["test"].update(
        {
            "host": "172.30.30.58",
            "runtimeDir": "/opt/intruoyi/runtime",
            "tmpRoot": "/opt/intruoyi/ops/backup/tmp",
        }
    )

    projected = module.project_target_environment(config, "backup-scheduled", "test")

    assert projected["environment"] == "test"
    assert projected["servers"]["production"]["host"] == "172.30.30.58"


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


def test_linux_restore_data_blocks_manifest_without_recovery_set_before_actions(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, app_dir, backup_points_root = _base_config(tmp_path)
    config["environment"] = "test"
    config["containers"]["redis"] = "intruoyi-redis"
    _write_runtime_env(app_dir, backend_port="49123", frontend_port="18099")
    backup_root = backup_points_root / "20260526-220000"
    (backup_root / "mysql").mkdir(parents=True)
    (backup_root / "objects" / "yudao").mkdir(parents=True)
    (backup_root / "manifest").mkdir(parents=True)
    (backup_root / "mysql" / "ruoyi-vue-pro.sql.gz").write_bytes(b"not-a-real-dump")
    (backup_root / "manifest" / "manifest.json").write_text(
        json.dumps({"schemaVersion": "v1", "status": "success"}),
        encoding="utf-8",
    )
    (backup_root / "manifest" / "checksums.txt").write_text("abc  deploy/runtime.env\n", encoding="utf-8")
    runner = _NoHighRiskRunner()

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.restore_data(config, runner, "20260526-220000")

    assert exc_info.value.status == "blocked"
    assert "recoverySet" in exc_info.value.message
    assert runner.calls == []


def test_linux_restore_data_blocks_program_image_mismatch_before_actions(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, app_dir, backup_points_root = _base_config(tmp_path)
    config["environment"] = "test"
    _write_runtime_env(app_dir, backend_port="49123", frontend_port="18099")
    backup_id = "20260526-220000"
    _write_restore_backup(backup_points_root / backup_id, backup_id=backup_id, image_tag="release-from-backup")
    runner = _NoHighRiskRunner()

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.restore_data(config, runner, backup_id)

    assert exc_info.value.status == "blocked"
    assert "recoverySet.program.imageTag" in exc_info.value.message
    assert "release-from-backup" in exc_info.value.message
    assert "release-current" in exc_info.value.message
    assert runner.calls == []
    assert not (tmp_path / "tmp" / backup_id / "pre-restore").exists()


@pytest.mark.parametrize(
    ("missing_scope", "expected_message"),
    [
        ("redis", "recoverySet.redis.policy"),
        ("configuration", "recoverySet.configuration.manifestPath"),
        ("checksums", "recoverySet.checksums.sha256"),
    ],
)
def test_linux_restore_data_requires_recovery_scope_before_actions(
    tmp_path: Path,
    missing_scope: str,
    expected_message: str,
) -> None:
    module = _load_linux_module()
    config, app_dir, backup_points_root = _base_config(tmp_path)
    config["environment"] = "test"
    _write_runtime_env(app_dir, backend_port="49123", frontend_port="18099")
    backup_id = "20260526-220000"
    _write_restore_backup(
        backup_points_root / backup_id,
        backup_id=backup_id,
        image_tag="release-current",
        include_redis=missing_scope != "redis",
        include_configuration=missing_scope != "configuration",
        include_checksums=missing_scope != "checksums",
    )
    runner = _NoHighRiskRunner()

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.restore_data(config, runner, backup_id)

    assert exc_info.value.status == "blocked"
    assert expected_message in exc_info.value.message
    assert runner.calls == []
    assert not (tmp_path / "tmp" / backup_id / "pre-restore").exists()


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


def test_linux_rollback_app_requires_release_package_root_before_mutation(tmp_path: Path) -> None:
    module = _load_linux_module()
    config, app_dir, _backup_points_root = _base_config(tmp_path)
    config["environment"] = "test"
    config["servers"]["test"].pop("releasePackagesRoot", None)
    _write_runtime_env(app_dir, backend_port="49123", frontend_port="18099")
    runner = _NoHighRiskRunner()
    env_before = (app_dir / ".env").read_text(encoding="utf-8")

    with pytest.raises(module.BackupOpsError) as exc_info:
        module.rollback_app(config, runner, "release-previous")

    assert exc_info.value.status == "blocked"
    assert "releasePackagesRoot" in exc_info.value.message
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
