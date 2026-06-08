#!/usr/bin/env python3
import argparse
import copy
import hashlib
import json
import os
import re
import shlex
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime
from pathlib import Path


SUPPORTED_MODES = {"backup-now", "backup-scheduled", "restore-data", "rollback-app", "rehearsal"}


class BackupOpsError(RuntimeError):
    def __init__(self, code: str, status: str, message: str) -> None:
        super().__init__(message)
        self.code = code
        self.status = status
        self.message = message


def now_sequence() -> str:
    return datetime.now().strftime("%Y%m%d_%H%M%S")


def backup_sequence() -> str:
    return datetime.now().strftime("%Y%m%d-%H%M%S")


def is_backup_point_name(name: str) -> bool:
    return re.fullmatch(r"\d{8}-\d{6}", name) is not None


def ensure_dir(path: Path) -> None:
    path.mkdir(parents=True, exist_ok=True)


def read_json(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def get_required(obj: dict, path: list, field_name: str) -> str:
    current = obj
    for segment in path:
        if not isinstance(current, dict) or segment not in current:
            raise BackupOpsError("INTBK-1003", "blocked", f"Required configuration is missing: {field_name}")
        current = current[segment]
    if current is None or (isinstance(current, str) and not current.strip()):
        raise BackupOpsError("INTBK-1003", "blocked", f"Required configuration is missing: {field_name}")
    return current


def read_env_lines(env_path: Path) -> list:
    return env_path.read_text(encoding="utf-8").splitlines()


def get_env_value(lines: list, key: str) -> str:
    prefix = key + "="
    for line in lines:
        if line.startswith(prefix):
            return line[len(prefix):]
    return ""


def get_required_runtime_port(lines: list, key: str, code: str) -> int:
    value = get_env_value(lines, key)
    if not value.strip():
        raise BackupOpsError(code, "blocked", f"Missing {key} in runtime .env")
    try:
        return int(value.strip())
    except ValueError as exc:
        raise BackupOpsError(code, "blocked", f"Invalid {key} in runtime .env: {value}") from exc


def assert_restore_recovery_set_scope(recovery_set: dict, current_image_tag: str) -> None:
    program = recovery_set.get("program")
    if not isinstance(program, dict) or not str(program.get("imageTag", "")).strip():
        raise BackupOpsError("INTBK-3002", "blocked", "Restore manifest recoverySet.program.imageTag is missing.")
    recovery_image_tag = str(program["imageTag"]).strip()
    current_image_tag = current_image_tag.strip()
    if not current_image_tag:
        raise BackupOpsError("INTBK-3002", "blocked", "Current runtime IMAGE_TAG is missing; restore-data cannot prove program compatibility.")
    if recovery_image_tag != current_image_tag:
        raise BackupOpsError(
            "INTBK-3002",
            "blocked",
            "Restore manifest recoverySet.program.imageTag {0} does not match current runtime IMAGE_TAG {1}.".format(
                recovery_image_tag,
                current_image_tag,
            ),
        )
    redis = recovery_set.get("redis")
    if not isinstance(redis, dict) or not str(redis.get("policy", "")).strip():
        raise BackupOpsError("INTBK-3002", "blocked", "Restore manifest recoverySet.redis.policy is missing.")
    configuration = recovery_set.get("configuration")
    if not isinstance(configuration, dict) or not str(configuration.get("manifestPath", "")).strip():
        raise BackupOpsError("INTBK-3002", "blocked", "Restore manifest recoverySet.configuration.manifestPath is missing.")
    if not str(configuration.get("composePath", "")).strip():
        raise BackupOpsError("INTBK-3002", "blocked", "Restore manifest recoverySet.configuration.composePath is missing.")


def set_env_value(lines: list, key: str, value: str) -> list:
    prefix = key + "="
    updated = []
    replaced = False
    for line in lines:
        if line.startswith(prefix):
            updated.append(prefix + value)
            replaced = True
        else:
            updated.append(line)
    if not replaced:
        updated.append(prefix + value)
    return updated


class Runner:
    def __init__(self, config: dict, mode: str) -> None:
        self.config = config
        self.mode = mode
        self.started_at = datetime.now()
        log_root = Path(get_required(config, ["console", "logRoot"], "console.logRoot"))
        ensure_dir(log_root / self.started_at.strftime("%Y%m"))
        self.sequence = now_sequence()
        self.log_path = log_root / self.started_at.strftime("%Y%m") / f"{self.sequence}_{mode}_running.log"
        self.report_path = log_root / self.started_at.strftime("%Y%m") / f"{self.sequence}_{mode}_running.report.md"
        self.report_json_path = log_root / self.started_at.strftime("%Y%m") / f"{self.sequence}_{mode}_running.report.json"
        self.log_path.write_text(
            "mode={0}\nstartedAt={1}\n".format(mode, self.started_at.isoformat()),
            encoding="utf-8",
        )

    def log(self, message: str) -> None:
        with self.log_path.open("a", encoding="utf-8") as fh:
            fh.write(f"[{datetime.now().isoformat()}] {message}\n")

    def run(self, command: str, code: str, failure: str) -> str:
        self.log("RUN " + command)
        result = subprocess.run(
            command,
            shell=True,
            executable="/bin/bash",
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            encoding="utf-8",
            universal_newlines=True,
        )
        output = result.stdout or ""
        if output:
            self.log(output.rstrip())
        if result.returncode != 0:
            raise BackupOpsError(code, "fail", f"{failure}\n{output.strip()}".strip())
        return output

    def finalize(self, status: str, code: str, message: str, context: dict) -> int:
        completed_at = datetime.now()
        final_log_path = self.log_path.with_name(self.log_path.name.replace("_running.", f"_{status}."))
        final_report_md = self.report_path.with_name(self.report_path.name.replace("_running.", f"_{status}."))
        final_report_json = self.report_json_path.with_name(self.report_json_path.name.replace("_running.", f"_{status}."))

        report = {
            "action": self.mode,
            "status": status,
            "code": code,
            "message": message,
            "startedAt": self.started_at.isoformat(),
            "completedAt": completed_at.isoformat(),
            "context": context,
            "logPath": str(final_log_path),
            "reportPath": str(final_report_md),
        }
        shutil.move(str(self.log_path), str(final_log_path))
        final_report_json.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
        final_report_md.write_text(
            "# Linux Backup Ops Report\n\n"
            f"- action: `{self.mode}`\n"
            f"- status: `{status}`\n"
            f"- code: `{code}`\n"
            f"- message: {message}\n",
            encoding="utf-8",
        )
        print(f"操作完成：{'成功' if status == 'success' else '失败'}")
        print(f"动作类型：{self.mode}")
        print(f"结果代码：{code}")
        print(f"结果说明：{message}")
        if context.get("backupId"):
            print(f"备份点：{context['backupId']}")
        if context.get("restorePoint"):
            print(f"恢复点：{context['restorePoint']}")
        print(f"日志路径：{final_log_path}")
        print(f"报告路径：{final_report_md}")
        return 0 if status == "success" else 1


def get_runtime_paths(config: dict) -> dict:
    app_dir = Path(get_required(config, ["servers", "production", "appDir"], "servers.production.appDir"))
    return {
        "app_dir": app_dir,
        "env": app_dir / ".env",
        "compose": app_dir / "docker-compose.yml",
    }


def get_minio_creds(container_name: str) -> tuple:
    output = subprocess.check_output(
        f"docker inspect --format '{{{{range .Config.Env}}}}{{{{println .}}}}{{{{end}}}}' {container_name}",
        shell=True,
        executable="/bin/bash",
        encoding="utf-8",
        universal_newlines=True,
    )
    access = ""
    secret = ""
    for line in output.splitlines():
        if line.startswith("MINIO_ROOT_USER="):
            access = line.split("=", 1)[1]
        elif line.startswith("MINIO_ROOT_PASSWORD="):
            secret = line.split("=", 1)[1]
    if not access or not secret:
        raise BackupOpsError("INTBK-4001", "blocked", "Unable to resolve local MinIO credentials from container environment.")
    return access, secret


def write_checksums(workspace: Path) -> None:
    lines = []
    for relative in [
        Path("mysql/ruoyi-vue-pro.sql.gz"),
        Path("deploy/docker-compose.yml"),
        Path("deploy/runtime.env"),
        Path("deploy/image-tag.txt"),
    ]:
        target = workspace / relative
        digest = hashlib.sha256(target.read_bytes()).hexdigest()
        lines.append(f"{digest}  {relative.as_posix()}")
    ensure_dir(workspace / "manifest")
    (workspace / "manifest" / "checksums.txt").write_text("\n".join(lines) + "\n", encoding="utf-8")


def write_manifest(workspace: Path, backup_id: str, backup_type: str, config: dict, image_tag: str, backend_port: int, frontend_port: int) -> None:
    db_name = get_required(config, ["backup", "mysqlDatabase"], "backup.mysqlDatabase")
    bucket = get_required(config, ["backup", "objectBucket"], "backup.objectBucket")
    target_environment = str(config.get("environment", ""))
    target_host = get_required(config, ["servers", "production", "host"], "servers.production.host")
    if target_environment != "test" or target_host != "172.30.30.58":
        raise BackupOpsError(
            "INTBK-1003",
            "blocked",
            "Cannot write success manifest: targetEnvironment=test and targetHost=172.30.30.58 are required; "
            f"current targetEnvironment={target_environment} targetHost={target_host}.",
        )
    checksums_path = workspace / "manifest" / "checksums.txt"
    required_files = [
        workspace / "mysql" / f"{db_name}.sql.gz",
        workspace / "objects" / "manifest-object-inventory.json",
        workspace / "deploy" / "docker-compose.yml",
        workspace / "deploy" / "runtime.env",
        checksums_path,
    ]
    recovery_set_complete = all(path.is_file() for path in required_files)
    checksums_hash = hashlib.sha256(checksums_path.read_bytes()).hexdigest() if checksums_path.is_file() else ""
    manifest = {
        "schemaVersion": "v2",
        "backupId": backup_id,
        "targetEnvironment": target_environment,
        "targetHost": target_host,
        "backupType": backup_type,
        "environment": target_environment,
        "status": "success",
        "source": {
            "serverHost": target_host,
            "appDir": get_required(config, ["servers", "production", "appDir"], "servers.production.appDir"),
            "minioBucket": get_required(config, ["backup", "objectBucket"], "backup.objectBucket"),
        },
        "operator": {"mode": "linux-local", "name": os.environ.get("USER", "linux-local")},
        "time": {"startedAt": datetime.now().isoformat(), "completedAt": datetime.now().isoformat()},
        "artifacts": {
            "mysqlDump": "mysql/ruoyi-vue-pro.sql.gz",
            "objectSnapshot": "objects/manifest-object-inventory.json",
            "composeFile": "deploy/docker-compose.yml",
            "runtimeEnv": "deploy/runtime.env",
            "imageTagFile": "deploy/image-tag.txt",
            "checksumsFile": "manifest/checksums.txt",
        },
        "deploy": {"imageTag": image_tag, "backendPort": backend_port, "frontendPort": frontend_port},
        "recoverySet": {
            "id": backup_id,
            "status": "COMPLETE" if recovery_set_complete else "BLOCKED",
            "program": {"imageTag": image_tag},
            "mysql": {"dumpPath": f"mysql/{db_name}.sql.gz"},
            "minio": {"bucket": bucket, "snapshotPath": "objects/manifest-object-inventory.json"},
            "businessFiles": {"snapshotPath": "objects/manifest-object-inventory.json"},
            "redis": {"policy": "CLEAR_AND_REBUILD"},
            "configuration": {"manifestPath": "deploy/runtime.env", "composePath": "deploy/docker-compose.yml"},
            "checksums": {"path": "manifest/checksums.txt", "sha256": checksums_hash},
        },
        "validation": {
            "mysqlDumpCreated": True,
            "objectBackupCreated": True,
            "checksumsGenerated": True,
            "syncedToTestServer": True,
            "rehearsalStatus": "unverified",
            "lastRehearsedAt": None,
        },
        "notes": [],
    }
    ensure_dir(workspace / "manifest")
    (workspace / "manifest" / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")


def write_rehearsal_evidence(backup_root: Path, backup_id: str, status: str, verified_at: str, checks: dict, error_message: str = "") -> None:
    if status not in {"PASSED", "FAILED"}:
        raise BackupOpsError("INTBK-7002", "fail", f"Unsupported rehearsal evidence status: {status}")

    manifest_dir = backup_root / "manifest"
    manifest_path = manifest_dir / "manifest.json"
    if not manifest_path.exists():
        raise BackupOpsError("INTBK-7002", "blocked", f"Backup manifest is missing: {manifest_path}")

    ensure_dir(manifest_dir)
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    validation = manifest.setdefault("validation", {})
    validation["rehearsalStatus"] = status
    validation["lastRehearsedAt"] = verified_at
    validation["rehearsalChecks"] = checks
    if error_message:
        validation["rehearsalError"] = error_message
    elif "rehearsalError" in validation:
        del validation["rehearsalError"]
    manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")

    report = {
        "status": status,
        "backupId": backup_id,
        "verifiedAt": verified_at,
        "checks": checks,
    }
    if error_message:
        report["error"] = error_message
    (manifest_dir / "rehearsal-report.json").write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")

    summary_lines = [
        "# 现场快照",
        "",
        f"- 演练对象: Linux backup-ops rehearsal",
        f"- 备份点: {backup_id}",
        f"- 时间: {verified_at}",
        f"- 结果: {status}",
        "- 关键校验摘要:",
    ]
    for name, result in checks.items():
        summary_lines.append(f"  - {name}: {result}")
    if error_message:
        summary_lines.append(f"- 失败原因: {error_message}")
    (manifest_dir / "现场快照.md").write_text("\n".join(summary_lines) + "\n", encoding="utf-8")


def pick_latest_backup(backup_root: Path) -> str:
    candidates = []
    for child in sorted(backup_root.iterdir(), reverse=True):
        if not child.is_dir() or not is_backup_point_name(child.name):
            continue
        manifest_path = child / "manifest" / "manifest.json"
        if not manifest_path.exists():
            continue
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
        validation = manifest.get("validation", {})
        if manifest.get("status") != "success":
            continue
        if not validation.get("mysqlDumpCreated") or not validation.get("objectBackupCreated") or not validation.get("checksumsGenerated"):
            continue
        candidates.append(child.name)
    if not candidates:
        raise BackupOpsError("INTBK-1004", "blocked", "No valid backup point exists for restore-data.")
    return candidates[0]


def is_scheduled_rehearsal_operator(operator_name: str) -> bool:
    return (operator_name or "").strip().lower() == "scheduler"


def get_rehearsal_config(config: dict) -> dict:
    return get_required(config, ["rehearsal"], "rehearsal")


def get_rehearsal_validation(config: dict) -> dict:
    return get_required(config, ["rehearsal", "validation"], "rehearsal.validation")


def get_rollback_candidates(config: dict) -> list:
    runtime = get_runtime_paths(config)
    current_image_tag = get_env_value(read_env_lines(runtime["env"]), "IMAGE_TAG")
    backup_root = Path(get_required(config, ["servers", "test", "backupPointsRoot"], "servers.test.backupPointsRoot"))
    candidates = []
    seen = set()
    for child in sorted(backup_root.iterdir(), reverse=True):
        if not child.is_dir() or not is_backup_point_name(child.name):
            continue
        image_tag_path = child / "deploy" / "image-tag.txt"
        if not image_tag_path.exists():
            continue
        tag = image_tag_path.read_text(encoding="utf-8").strip()
        if not tag or tag == current_image_tag or tag in seen:
            continue
        seen.add(tag)
        candidates.append(tag)
    return candidates


def wait_http_ok(url: str, timeout: int = 180) -> None:
    deadline = time.time() + timeout
    last_error = "unknown"
    while time.time() < deadline:
        try:
            with urllib.request.urlopen(url, timeout=5) as response:
                if 200 <= response.getcode() < 400:
                    return
                last_error = f"HTTP {response.getcode()}"
        except Exception as exc:  # noqa: BLE001
            last_error = str(exc)
        time.sleep(3)
    raise BackupOpsError("INTBK-5003", "fail", f"Health check timed out for {url}. Last error: {last_error}")


def backup_now(config: dict, runner: Runner) -> dict:
    runtime = get_runtime_paths(config)
    env_lines = read_env_lines(runtime["env"])
    image_tag = get_env_value(env_lines, "IMAGE_TAG")
    backend_port = get_required_runtime_port(env_lines, "BACKEND_HOST_PORT", "INTBK-5003")
    frontend_port = get_required_runtime_port(env_lines, "FRONTEND_HOST_PORT", "INTBK-5003")
    mysql_password = get_env_value(env_lines, "MYSQL_ROOT_PASSWORD")
    if not mysql_password:
        raise BackupOpsError("INTBK-3001", "blocked", "Missing MYSQL_ROOT_PASSWORD in runtime .env")

    backup_id = backup_sequence()
    backup_root = Path(get_required(config, ["servers", "test", "backupPointsRoot"], "servers.test.backupPointsRoot")) / backup_id
    ensure_dir(backup_root / "deploy")
    ensure_dir(backup_root / "mysql")
    ensure_dir(backup_root / "objects")

    shutil.copy2(str(runtime["compose"]), str(backup_root / "deploy" / "docker-compose.yml"))
    shutil.copy2(str(runtime["env"]), str(backup_root / "deploy" / "runtime.env"))
    (backup_root / "deploy" / "image-tag.txt").write_text(image_tag + "\n", encoding="utf-8")

    db_name = get_required(config, ["backup", "mysqlDatabase"], "backup.mysqlDatabase")
    mysql_container = get_required(config, ["containers", "mysql"], "containers.mysql")
    dump_path = backup_root / "mysql" / f"{db_name}.sql.gz"
    dump_command = "mysqldump --single-transaction --routines --triggers --hex-blob -uroot -p{0} {1} | gzip -c".format(
        shlex.quote(mysql_password),
        shlex.quote(db_name),
    )
    runner.run(
        "docker exec {0} sh -lc {1} > {2}".format(
            shlex.quote(mysql_container),
            shlex.quote(dump_command),
            shlex.quote(str(dump_path)),
        ),
        "INTBK-3001",
        "MySQL dump export failed.",
    )

    bucket = get_required(config, ["backup", "objectBucket"], "backup.objectBucket")
    minio_client_image = get_required(config, ["tools", "minioClientImage"], "tools.minioClientImage")
    minio_container = get_required(config, ["containers", "minio"], "containers.minio")
    access_key, secret_key = get_minio_creds(minio_container)
    objects_path = backup_root / "objects"
    ensure_dir(objects_path / bucket)
    object_command = "mc alias set src http://127.0.0.1:9000 {0} {1} && mc mirror --overwrite src/{2} /backup/{2}".format(
        shlex.quote(access_key),
        shlex.quote(secret_key),
        shlex.quote(bucket),
    )
    runner.run(
        "docker run --rm --network host --entrypoint /bin/sh -v {0}:/backup {1} -c {2}".format(
            shlex.quote(str(objects_path)),
            shlex.quote(minio_client_image),
            shlex.quote(object_command),
        ),
        "INTBK-4001",
        "Object bucket backup failed.",
    )

    write_checksums(backup_root)
    write_manifest(backup_root, backup_id, "manual", config, image_tag, backend_port, frontend_port)
    return {"backupId": backup_id, "imageTag": image_tag}


def restore_data(config: dict, runner: Runner, selected_backup_id: str) -> dict:
    if config.get("environment") not in {"test", "backup"}:
        raise BackupOpsError(
            "INTBK-3002",
            "blocked",
            "restore-data only supports --target-environment test or backup; production restore-data is forbidden.",
        )
    if not selected_backup_id:
        raise BackupOpsError("INTBK-3002", "blocked", "restore-data requires explicit selected_backup_id.")
    runtime = get_runtime_paths(config)
    env_lines = read_env_lines(runtime["env"])
    current_image_tag = get_env_value(env_lines, "IMAGE_TAG")
    mysql_password = get_env_value(env_lines, "MYSQL_ROOT_PASSWORD")
    if not mysql_password:
        raise BackupOpsError("INTBK-3002", "blocked", "Missing MYSQL_ROOT_PASSWORD in runtime .env")
    backend_port = get_required_runtime_port(env_lines, "BACKEND_HOST_PORT", "INTBK-5003")
    frontend_port = get_required_runtime_port(env_lines, "FRONTEND_HOST_PORT", "INTBK-5003")
    backup_points_root = Path(get_required(config, ["servers", "test", "backupPointsRoot"], "servers.test.backupPointsRoot"))
    backup_id = selected_backup_id
    backup_root = backup_points_root / backup_id
    manifest_path = backup_root / "manifest" / "manifest.json"
    if not manifest_path.is_file():
        raise BackupOpsError("INTBK-3002", "blocked", f"Restore manifest is missing: {manifest_path}")
    manifest = read_json(manifest_path)
    recovery_set = manifest.get("recoverySet")
    if not isinstance(recovery_set, dict):
        raise BackupOpsError("INTBK-3002", "blocked", "Restore manifest is missing recoverySet.")
    if recovery_set.get("id") != backup_id:
        raise BackupOpsError("INTBK-3002", "blocked", "Restore manifest recoverySet.id does not match selected backup id.")
    if recovery_set.get("status") != "COMPLETE":
        raise BackupOpsError("INTBK-3002", "blocked", f"Restore manifest recoverySet is not COMPLETE: {recovery_set.get('status')}")
    if not recovery_set.get("checksums", {}).get("sha256"):
        raise BackupOpsError("INTBK-3002", "blocked", "Restore manifest recoverySet.checksums.sha256 is missing.")
    assert_restore_recovery_set_scope(recovery_set, current_image_tag)
    db_name = get_required(config, ["backup", "mysqlDatabase"], "backup.mysqlDatabase")
    mysql_container = get_required(config, ["containers", "mysql"], "containers.mysql")
    dump_path = backup_root / "mysql" / f"{db_name}.sql.gz"
    if not dump_path.exists():
        raise BackupOpsError("INTBK-3002", "blocked", f"Restore dump is missing: {dump_path}")

    pre_restore_root = Path(get_required(config, ["servers", "production", "tmpRoot"], "servers.production.tmpRoot")) / backup_id / "pre-restore" / f"{now_sequence()}_pre-restore"
    ensure_dir(pre_restore_root)
    shutil.copy2(str(runtime["compose"]), str(pre_restore_root / "docker-compose.yml"))
    shutil.copy2(str(runtime["env"]), str(pre_restore_root / "runtime.env"))

    runner.run(
        "cd {0} && docker compose stop backend frontend".format(shlex.quote(str(runtime["app_dir"]))),
        "INTBK-5002",
        "Failed to stop backend/frontend before restore.",
    )

    reset_sql = pre_restore_root / "reset-db.sql"
    reset_sql.write_text(
        "DROP DATABASE IF EXISTS `{0}`;\nCREATE DATABASE `{0}` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;\n".format(db_name),
        encoding="utf-8",
    )
    runner.run(
        "docker exec -i {0} mysql -uroot -p{1} < {2}".format(
            shlex.quote(mysql_container),
            shlex.quote(mysql_password),
            shlex.quote(str(reset_sql)),
        ),
        "INTBK-3002",
        "Failed to reset target database before import.",
    )
    runner.run(
        "gunzip -c {0} | docker exec -i {1} mysql -uroot -p{2} {3}".format(
            shlex.quote(str(dump_path)),
            shlex.quote(mysql_container),
            shlex.quote(mysql_password),
            shlex.quote(db_name),
        ),
        "INTBK-3002",
        "MySQL restore failed.",
    )

    bucket = get_required(config, ["backup", "objectBucket"], "backup.objectBucket")
    minio_client_image = get_required(config, ["tools", "minioClientImage"], "tools.minioClientImage")
    minio_container = get_required(config, ["containers", "minio"], "containers.minio")
    access_key, secret_key = get_minio_creds(minio_container)
    objects_source = backup_root / "objects" / bucket
    restore_command = "mc alias set dst http://127.0.0.1:9000 {0} {1} && mc mb --ignore-existing dst/{2} && mc mirror --overwrite /restore dst/{2}".format(
        shlex.quote(access_key),
        shlex.quote(secret_key),
        shlex.quote(bucket),
    )
    runner.run(
        "docker run --rm --network host --entrypoint /bin/sh -v {0}:/restore {1} -c {2}".format(
            shlex.quote(str(objects_source)),
            shlex.quote(minio_client_image),
            shlex.quote(restore_command),
        ),
        "INTBK-4002",
        "Object restore failed.",
    )

    runner.run(
        "cd {0} && docker compose up -d backend frontend".format(shlex.quote(str(runtime["app_dir"]))),
        "INTBK-5002",
        "Failed to start backend/frontend after restore.",
    )
    wait_http_ok(f"http://127.0.0.1:{backend_port}/actuator/health")
    wait_http_ok(f"http://127.0.0.1:{frontend_port}/")
    return {"restorePoint": backup_id}


def rollback_app(config: dict, runner: Runner, selected_image_tag: str) -> dict:
    if not selected_image_tag:
        raise BackupOpsError("INTBK-5001", "blocked", "rollback-app requires explicit selected_image_tag.")
    target_environment = config.get("environment", "test")
    release_packages_root = Path(get_required(
        config,
        ["servers", target_environment, "releasePackagesRoot"],
        f"servers.{target_environment}.releasePackagesRoot",
    ))
    runtime = get_runtime_paths(config)
    env_path = runtime["env"]
    env_lines = read_env_lines(env_path)
    backend_port = get_required_runtime_port(env_lines, "BACKEND_HOST_PORT", "INTBK-5003")
    frontend_port = get_required_runtime_port(env_lines, "FRONTEND_HOST_PORT", "INTBK-5003")
    image_tag = selected_image_tag
    compatibility_path = release_packages_root / image_tag / "rollback-compatibility.json"
    if not compatibility_path.is_file():
        raise BackupOpsError("INTBK-5001", "blocked", f"rollback-compatibility.json is required for rollback image tag: {image_tag}")
    compatibility = read_json(compatibility_path)
    if compatibility.get("status") != "COMPATIBLE":
        raise BackupOpsError("INTBK-5001", "blocked", f"rollback compatibility status is not COMPATIBLE: {compatibility.get('status')}")

    tmp_root = Path(get_required(config, ["servers", "production", "tmpRoot"], "servers.production.tmpRoot"))
    backup_dir = tmp_root / "rollback-app" / now_sequence()
    ensure_dir(backup_dir)
    shutil.copy2(str(env_path), str(backup_dir / "runtime.env"))

    updated_lines = set_env_value(env_lines, "IMAGE_TAG", image_tag)
    env_path.write_text("\n".join(updated_lines) + "\n", encoding="utf-8")

    runner.run(
        "cd {0} && docker compose up -d backend frontend".format(shlex.quote(str(runtime["app_dir"]))),
        "INTBK-5002",
        "Failed to restart backend/frontend for rollback-app.",
    )
    wait_http_ok(f"http://127.0.0.1:{backend_port}/actuator/health")
    wait_http_ok(f"http://127.0.0.1:{frontend_port}/")
    return {"imageTag": image_tag}


def rehearsal(config: dict, runner: Runner, selected_backup_id: str, operator_name: str = "") -> dict:
    if not selected_backup_id and not is_scheduled_rehearsal_operator(operator_name):
        raise BackupOpsError(
            "INTBK-7001",
            "blocked",
            "rehearsal requires explicit selected_backup_id unless operator_name is scheduler.",
        )
    runtime = get_runtime_paths(config)
    env_lines = read_env_lines(runtime["env"])
    mysql_password = get_env_value(env_lines, "MYSQL_ROOT_PASSWORD")
    if not mysql_password:
        raise BackupOpsError("INTBK-7001", "blocked", "Missing MYSQL_ROOT_PASSWORD in runtime .env")

    rehearsal_cfg = get_rehearsal_config(config)
    validation = get_rehearsal_validation(config)
    backup_points_root = Path(get_required(config, ["servers", "test", "backupPointsRoot"], "servers.test.backupPointsRoot"))
    backup_id = selected_backup_id or pick_latest_backup(backup_points_root)
    backup_root = backup_points_root / backup_id
    rehearsal_root = Path(get_required(config, ["servers", "test", "rehearsalRoot"], "servers.test.rehearsalRoot"))
    backend_port = int(get_required(config, ["servers", "test", "rehearsalBackendPort"], "servers.test.rehearsalBackendPort"))
    frontend_port = int(get_required(config, ["servers", "test", "rehearsalFrontendPort"], "servers.test.rehearsalFrontendPort"))
    db_name = get_required(config, ["backup", "mysqlDatabase"], "backup.mysqlDatabase")
    bucket = get_required(config, ["backup", "objectBucket"], "backup.objectBucket")
    minio_client_image = get_required(config, ["tools", "minioClientImage"], "tools.minioClientImage")
    target_bucket = get_required(config, ["rehearsal", "bucket"], "rehearsal.bucket")
    runtime_name = get_required(config, ["rehearsal", "runtimeNamePrefix"], "rehearsal.runtimeNamePrefix")
    mysql_container = get_required(config, ["containers", "mysql"], "containers.mysql")
    minio_container = get_required(config, ["containers", "minio"], "containers.minio")

    if rehearsal_root.exists():
        shutil.rmtree(rehearsal_root)
    ensure_dir(rehearsal_root / "tmp")

    source_compose = backup_root / "deploy" / "docker-compose.yml"
    source_env = backup_root / "deploy" / "runtime.env"
    image_tag = (backup_root / "deploy" / "image-tag.txt").read_text(encoding="utf-8").strip()
    local_compose = rehearsal_root / "docker-compose.yml"
    local_env = rehearsal_root / ".env"
    shutil.copy2(str(source_compose), str(local_compose))
    shutil.copy2(str(source_env), str(local_env))

    env_lines = read_env_lines(local_env)
    env_lines = set_env_value(env_lines, "IMAGE_TAG", image_tag)
    env_lines = set_env_value(env_lines, "SERVER_HOST", get_required(config, ["servers", "test", "host"], "servers.test.host"))
    env_lines = set_env_value(env_lines, "BACKEND_HOST_PORT", str(backend_port))
    env_lines = set_env_value(env_lines, "FRONTEND_HOST_PORT", str(frontend_port))
    local_env.write_text("\n".join(env_lines) + "\n", encoding="utf-8")

    compose_text = local_compose.read_text(encoding="utf-8")
    compose_text = compose_text.replace("name: intruoyi-runtime", f"name: {runtime_name}")
    compose_text = compose_text.replace("container_name: intruoyi-mysql", f"container_name: {runtime_name}-mysql")
    compose_text = compose_text.replace("container_name: intruoyi-redis", f"container_name: {runtime_name}-redis")
    compose_text = compose_text.replace("container_name: intruoyi-backend", f"container_name: {runtime_name}-backend")
    compose_text = compose_text.replace("container_name: intruoyi-frontend", f"container_name: {runtime_name}-frontend")
    local_compose.write_text(compose_text, encoding="utf-8")

    runner.run(
        "cd {0} && docker compose down -v --remove-orphans || true".format(shlex.quote(str(rehearsal_root))),
        "INTBK-7001",
        "Failed to reset rehearsal runtime.",
    )
    runner.run(
        "cd {0} && docker compose up -d mysql redis".format(shlex.quote(str(rehearsal_root))),
        "INTBK-7001",
        "Failed to start rehearsal mysql/redis.",
    )
    wait_container = "{0}-mysql".format(runtime_name)
    deadline = time.time() + 180
    while time.time() < deadline:
        status = subprocess.run(
            "docker exec {0} mysqladmin -uroot -p{1} ping --silent".format(shlex.quote(wait_container), shlex.quote(mysql_password)),
            shell=True,
            executable="/bin/bash",
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            encoding="utf-8",
            universal_newlines=True,
        )
        if status.returncode == 0:
            break
        time.sleep(3)
    else:
        raise BackupOpsError("INTBK-7001", "fail", "Rehearsal MySQL did not become ready in time.")

    dump_path = backup_root / "mysql" / "{0}.sql.gz".format(db_name)
    reset_sql = rehearsal_root / "tmp" / "reset-db.sql"
    reset_sql.write_text(
        "DROP DATABASE IF EXISTS `{0}`;\nCREATE DATABASE `{0}` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;\n".format(db_name),
        encoding="utf-8",
    )
    rehearsal_mysql = "{0}-mysql".format(runtime_name)
    runner.run(
        "docker exec -i {0} mysql -uroot -p{1} < {2}".format(
            shlex.quote(rehearsal_mysql),
            shlex.quote(mysql_password),
            shlex.quote(str(reset_sql)),
        ),
        "INTBK-7001",
        "Failed to reset rehearsal database.",
    )
    runner.run(
        "gunzip -c {0} | docker exec -i {1} mysql -uroot -p{2} {3}".format(
            shlex.quote(str(dump_path)),
            shlex.quote(rehearsal_mysql),
            shlex.quote(mysql_password),
            shlex.quote(db_name),
        ),
        "INTBK-7001",
        "Failed to import rehearsal database.",
    )

    access_key, secret_key = get_minio_creds(minio_container)
    objects_source = backup_root / "objects" / bucket
    restore_command = "mc alias set dst http://127.0.0.1:9000 {0} {1} && mc mb --ignore-existing dst/{2} && mc mirror --overwrite /restore dst/{2}".format(
        shlex.quote(access_key),
        shlex.quote(secret_key),
        shlex.quote(target_bucket),
    )
    runner.run(
        "docker run --rm --network host --entrypoint /bin/sh -v {0}:/restore {1} -c {2}".format(
            shlex.quote(str(objects_source)),
            shlex.quote(minio_client_image),
            shlex.quote(restore_command),
        ),
        "INTBK-7001",
        "Failed to restore rehearsal object bucket.",
    )

    patch_sql = rehearsal_root / "tmp" / "rehearsal-post-import.sql"
    domain = "http://127.0.0.1:9000/{0}".format(target_bucket)
    patch_sql.write_text(
        (
            "UPDATE infra_file_config\n"
            "SET config = REPLACE(REPLACE(config, '\"bucket\":\"yudao\"', '\"bucket\":\"{bucket}\"'), '\"domain\":\"http:///yudao\"', '\"domain\":\"{domain}\"')\n"
            "WHERE id = {config_id};\n"
            "UPDATE infra_file SET url = CONCAT('{domain}/', path) WHERE config_id = {config_id};\n"
        ).format(bucket=target_bucket, domain=domain, config_id=validation["fileConfigId"]),
        encoding="utf-8",
    )
    runner.run(
        "docker exec -i {0} mysql -uroot -p{1} {2} < {3}".format(
            shlex.quote(rehearsal_mysql),
            shlex.quote(mysql_password),
            shlex.quote(db_name),
            shlex.quote(str(patch_sql)),
        ),
        "INTBK-7001",
        "Failed to patch rehearsal file metadata.",
    )

    runner.run(
        "cd {0} && docker compose up -d backend frontend".format(shlex.quote(str(rehearsal_root))),
        "INTBK-7001",
        "Failed to start rehearsal backend/frontend.",
    )
    wait_http_ok(f"http://127.0.0.1:{backend_port}/actuator/health")
    wait_http_ok(f"http://127.0.0.1:{frontend_port}/")

    login_body = json.dumps({"username": validation["username"], "password": validation["password"]}).encode("utf-8")
    request = urllib.request.Request(
        f"http://127.0.0.1:{backend_port}/admin-api/system/auth/login",
        data=login_body,
        headers={"Content-Type": "application/json", "tenant-id": str(validation["tenantId"])},
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=10) as response:
        payload = json.loads(response.read().decode("utf-8"))
    if payload.get("code") != 0 or not payload.get("data", {}).get("accessToken"):
        raise BackupOpsError("INTBK-7002", "fail", "Rehearsal login validation failed.")

    sample_request = urllib.request.Request(
        "http://127.0.0.1:{0}/admin-api/infra/file/{1}/get/{2}".format(
            backend_port,
            validation["fileConfigId"],
            validation["sampleFilePath"],
        ),
        headers={"Authorization": "Bearer " + payload["data"]["accessToken"]},
        method="HEAD",
    )
    with urllib.request.urlopen(sample_request, timeout=10) as response:
        if response.getcode() < 200 or response.getcode() >= 400:
            raise BackupOpsError("INTBK-7002", "fail", "Rehearsal sample file validation failed.")

    verified_at = datetime.now().isoformat()
    checks = {
        "backendHealth": "pass",
        "frontendHttp200": "pass",
        "loginReachable": "pass",
        "fileDownloadSample": "pass",
    }
    write_rehearsal_evidence(backup_root, backup_id, "PASSED", verified_at, checks)

    return {
        "backupId": backup_id,
        "verifiedAt": verified_at,
        "checks": checks,
    }


def validate_linux_local_config(config: dict) -> None:
    mode = get_required(config, ["execution", "mode"], "execution.mode")
    if mode != "linux-local":
        raise BackupOpsError("INTBK-1003", "blocked", f"Unsupported execution.mode for linux runtime: {mode}")


def project_target_environment(config: dict, mode: str, target_environment: str) -> dict:
    if mode in {"backup-now", "backup-scheduled"} and target_environment != "test":
        raise BackupOpsError(
            "INTBK-1003",
            "blocked",
            "backup-now and backup-scheduled require --target-environment test; production backup is forbidden.",
        )
    if mode == "restore-data" and target_environment == "prod":
        raise BackupOpsError(
            "INTBK-1003",
            "blocked",
            "restore-data only supports --target-environment test or backup; production restore-data is forbidden.",
        )
    if target_environment == "prod":
        return config
    if target_environment not in {"test", "backup"}:
        raise BackupOpsError("INTBK-1003", "blocked", "target-environment must be prod, test, or backup")
    if mode not in {"backup-now", "backup-scheduled", "rollback-app", "restore-data"}:
        raise BackupOpsError(
            "INTBK-1003",
            "blocked",
            "target-environment test/backup is only supported for backup-now, backup-scheduled, rollback-app and restore-data",
        )

    target_host = get_required(config, ["servers", target_environment, "host"], f"servers.{target_environment}.host")
    target_runtime_dir = get_required(
        config,
        ["servers", target_environment, "runtimeDir"],
        f"servers.{target_environment}.runtimeDir",
    )
    target_tmp_root = get_required(
        config,
        ["servers", target_environment, "tmpRoot"],
        f"servers.{target_environment}.tmpRoot",
    )
    target_minio_container = get_required(
        config,
        ["servers", target_environment, "minioContainer"],
        f"servers.{target_environment}.minioContainer",
    )
    projected = copy.deepcopy(config)
    projected["environment"] = target_environment
    projected["servers"]["production"]["host"] = target_host
    projected["servers"]["production"]["appDir"] = target_runtime_dir
    projected["servers"]["production"]["tmpRoot"] = target_tmp_root
    projected["containers"]["minio"] = target_minio_container
    return projected


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--mode", required=True)
    parser.add_argument("--config", required=True)
    parser.add_argument("--secrets", required=False, default="")
    parser.add_argument("--selected-backup-id", default="")
    parser.add_argument("--selected-image-tag", default="")
    parser.add_argument("--operator-name", default="")
    parser.add_argument("--target-environment", choices=["prod", "test", "backup"], default="prod")
    parser.add_argument("--non-interactive", action="store_true")
    args = parser.parse_args()

    if args.mode not in SUPPORTED_MODES:
        print(f"Unsupported linux-local mode: {args.mode}")
        return 2

    config = read_json(Path(args.config))
    validate_linux_local_config(config)
    runner = Runner(config, args.mode)
    try:
        config = project_target_environment(config, args.mode, args.target_environment)
        if args.mode in {"backup-now", "backup-scheduled"}:
            context = backup_now(config, runner)
            return runner.finalize("success", "INTBK-0000", "Linux local backup completed successfully.", context)
        if args.mode == "rollback-app":
            context = rollback_app(config, runner, args.selected_image_tag)
            return runner.finalize("success", "INTBK-0000", "Linux local rollback completed successfully.", context)
        if args.mode == "rehearsal":
            context = rehearsal(config, runner, args.selected_backup_id, args.operator_name)
            return runner.finalize("success", "INTBK-0000", "Linux local rehearsal completed successfully.", context)
        context = restore_data(config, runner, args.selected_backup_id)
        return runner.finalize("success", "INTBK-0000", "Linux local restore completed successfully.", context)
    except BackupOpsError as exc:
        return runner.finalize(exc.status, exc.code, exc.message, {})


if __name__ == "__main__":
    sys.exit(main())
