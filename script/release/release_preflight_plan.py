from __future__ import annotations


BLOCKED_ACTIONS = {
    "BLOCKED_CHECKSUM_MISMATCH",
    "BLOCKED_ENV_NOT_ALLOWED",
    "BLOCKED_DEPENDENCY_MISSING",
    "BLOCKED_PREREQUISITE_MISSING",
}


def _state_for(target_state: dict[str, dict[str, object]], migration_id: str) -> dict[str, object] | None:
    value = target_state.get(migration_id)
    return value if isinstance(value, dict) else None


def _dependency_satisfied(target_state: dict[str, dict[str, object]], dependency: str) -> bool:
    state = _state_for(target_state, dependency)
    return bool(state and state.get("status") == "APPLIED")


def _item(migration: dict[str, object], action: str, reason: str) -> dict[str, object]:
    return {
        "migrationId": migration["migrationId"],
        "file": migration.get("file"),
        "sha256": migration.get("sha256"),
        "action": action,
        "reason": reason,
    }


def build_preflight_plan(
    migrations: list[dict[str, object]],
    target_state: dict[str, dict[str, object]],
    *,
    target_environment: str,
) -> dict[str, object]:
    items: list[dict[str, object]] = []
    for migration in migrations:
        migration_id = str(migration["migrationId"])
        allowed = [str(item) for item in migration.get("allowedEnvironments", [])]
        if target_environment not in allowed:
            items.append(_item(migration, "BLOCKED_ENV_NOT_ALLOWED", f"{target_environment} is not allowed"))
            continue

        state = _state_for(target_state, migration_id)
        if state and state.get("status") == "APPLIED":
            if str(state.get("sha256")) == str(migration.get("sha256")):
                items.append(_item(migration, "SKIP_ALREADY_APPLIED", "migration already applied with matching checksum"))
            else:
                items.append(_item(migration, "BLOCKED_CHECKSUM_MISMATCH", "target checksum differs from manifest"))
            continue

        missing_dependencies = [
            str(dependency)
            for dependency in migration.get("dependsOn", [])
            if not _dependency_satisfied(target_state, str(dependency))
        ]
        if missing_dependencies:
            items.append(
                _item(
                    migration,
                    "BLOCKED_DEPENDENCY_MISSING",
                    "missing applied dependencies: " + ", ".join(missing_dependencies),
                )
            )
            continue

        items.append(_item(migration, "APPLY", "migration is pending and prerequisites are satisfied"))

    return {
        "status": "blocked" if any(item["action"] in BLOCKED_ACTIONS for item in items) else "passed",
        "targetEnvironment": target_environment,
        "items": items,
    }
