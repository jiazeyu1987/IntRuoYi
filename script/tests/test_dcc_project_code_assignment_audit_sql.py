from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SQL_PATH = REPO_ROOT / "sql" / "mysql" / "20260712_dcc_project_code_assignment_audit.sql"


def read_sql() -> str:
    assert SQL_PATH.exists(), "DCC project-code assignment audit migration must exist"
    return SQL_PATH.read_text(encoding="utf-8")


def test_dcc_project_code_assignment_audit_migration_has_release_metadata() -> None:
    sql = read_sql()

    assert sql.splitlines()[0] == (
        "-- release-migration: allowedEnvironments=test,backup,prod; "
        "dependsOn=20260710_dcc_product_catalog_database; type=schema; riskLevel=medium"
    )


def test_dcc_project_code_assignment_audit_migration_creates_required_tables() -> None:
    sql = read_sql()

    for table in [
        "`dcc_project_code_assignment`",
        "`dcc_project_code_assignment_file`",
        "`dcc_controlled_file_metadata_change`",
        "`dcc_controlled_file_metadata_change_item`",
    ]:
        assert f"CREATE TABLE IF NOT EXISTS {table}" in sql, f"migration must create {table}"


def test_dcc_project_code_assignment_audit_migration_scopes_permissions() -> None:
    sql = read_sql()

    for token in [
        "'dcc:project-code-assignment:assign'",
        "'dcc:project-code-assignment:query'",
        "'dcc:project-code-assignment:revoke'",
        "'dcc:project-code-assignment:execute'",
        "'dcc:project-code-assignment:audit:query'",
        "target_menu.`path` = 'controlled-file/project-code-assignments/mine'",
        "role_admin.`code` IN ('super_admin', 'doc_control', 'wenkong')",
        "target_menu.`path` = 'controlled-file/project-code-assignment-audit'",
    ]:
        assert token in sql, f"migration must include scoped permission contract {token}"


def test_dcc_project_code_assignment_audit_migration_is_non_destructive() -> None:
    sql = read_sql().upper()

    for forbidden in [
        "TRUNCATE TABLE",
        "DROP TABLE",
        "DELETE FROM `DCC_CONTROLLED_FILE`",
        "DELETE FROM `SYSTEM_MENU`",
        "DELETE FROM `SYSTEM_ROLE_MENU`",
    ]:
        assert forbidden not in sql, f"migration must not contain destructive SQL: {forbidden}"
