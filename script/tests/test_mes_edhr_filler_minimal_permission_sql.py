from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SQL = (REPO_ROOT / "sql/mysql/20260717_mes_edhr_filler_minimal_permissions.sql").read_text(
    encoding="utf-8"
)


def test_filler_permission_sql_has_release_metadata() -> None:
    assert SQL.startswith(
        "-- release-migration: allowedEnvironments=test,backup,prod; "
        "dependsOn=20260614_mes_edhr_work_task_candidate_pool; type=permission; riskLevel=low\n"
    )


def test_filler_permission_sql_grants_only_minimal_fill_permissions() -> None:
    required_permissions = {
        "mes:pro-edhr-batch-execution:query",
        "mes:pro-edhr-batch-execution:update",
        "mes:pro-batch-record-execution:query",
        "mes:pro-batch-record-execution:update",
    }
    for permission in required_permissions:
        assert permission in SQL

    forbidden_permissions = {
        "mes:pro-edhr-batch-execution:create",
        "mes:pro-edhr-batch-execution:close",
        "mes:pro-edhr-batch-execution:quality-reject",
        "mes:pro-edhr-batch-execution-archive:create",
        "mes:pro-batch-record-execution:approve",
        "system:menu:update",
    }
    for permission in forbidden_permissions:
        assert permission not in SQL


def test_filler_permission_sql_handles_user_and_role_group_sources_without_menu_mutation() -> None:
    assert "CANDIDATE_SOURCE_TYPE_USER" in SQL
    assert "CANDIDATE_SOURCE_TYPE_ROLE_GROUP" in SQL
    assert "system_role_menu" in SQL
    assert "system_user_role" in SQL
    assert "INSERT INTO `system_menu`" not in SQL
    assert "UPDATE `system_menu`" not in SQL
