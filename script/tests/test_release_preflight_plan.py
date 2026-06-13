from script.release.release_preflight_plan import build_preflight_plan


def migration(**overrides: object) -> dict[str, object]:
    base: dict[str, object] = {
        "migrationId": "m1",
        "file": "sql/mysql/m1.sql",
        "sha256": "a" * 64,
        "allowedEnvironments": ["test", "backup"],
        "dependsOn": [],
    }
    base.update(overrides)
    return base


def test_preflight_skips_already_applied_checksum_match() -> None:
    plan = build_preflight_plan(
        [migration()],
        {"m1": {"sha256": "a" * 64, "status": "APPLIED"}},
        target_environment="test",
    )

    assert plan["status"] == "passed"
    assert plan["items"][0]["action"] == "SKIP_ALREADY_APPLIED"


def test_preflight_blocks_checksum_mismatch() -> None:
    plan = build_preflight_plan(
        [migration()],
        {"m1": {"sha256": "b" * 64, "status": "APPLIED"}},
        target_environment="test",
    )

    assert plan["status"] == "blocked"
    assert plan["items"][0]["action"] == "BLOCKED_CHECKSUM_MISMATCH"


def test_preflight_blocks_environment_not_allowed() -> None:
    plan = build_preflight_plan([migration()], {}, target_environment="prod")

    assert plan["status"] == "blocked"
    assert plan["items"][0]["action"] == "BLOCKED_ENV_NOT_ALLOWED"


def test_preflight_blocks_missing_dependency() -> None:
    plan = build_preflight_plan(
        [migration(migrationId="child", dependsOn=["parent"])],
        {},
        target_environment="test",
    )

    assert plan["status"] == "blocked"
    assert plan["items"][0]["action"] == "BLOCKED_DEPENDENCY_MISSING"


def test_preflight_outputs_apply_when_safe() -> None:
    plan = build_preflight_plan([migration()], {}, target_environment="test")

    assert plan["status"] == "passed"
    assert plan["items"][0]["action"] == "APPLY"
