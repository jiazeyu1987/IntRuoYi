from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]


def test_dcc_runtime_repair_schema_keeps_idempotent_patch_helpers() -> None:
    schema_path = REPO_ROOT / "sql" / "mysql" / "20260515_dcc_runtime_schema_repair.sql"
    text = schema_path.read_text(encoding="utf-8")

    assert "CREATE PROCEDURE ensure_dcc_column" in text
    assert "CALL ensure_dcc_column(" in text
    assert "'dcc_controlled_file'" in text
    assert "'master_id'" in text
    assert "'distribution_medium'" in text


def test_dcc_base_schema_seeds_controlled_file_menu_entries() -> None:
    schema_path = REPO_ROOT / "sql" / "mysql" / "20260513_dcc_base_schema.sql"
    text = schema_path.read_text(encoding="utf-8")

    assert "controlled-file/mine" in text
    assert "controlled-file/approval-tasks" in text
    assert "controlled-file/training-mine" in text
    assert "dcc/controlled-file/mine/index" in text


def test_dcc_signature_menu_restore_script_keeps_signature_management_entry() -> None:
    schema_path = REPO_ROOT / "sql" / "mysql" / "20260520_dcc_signature_menu_restore.sql"
    text = schema_path.read_text(encoding="utf-8")

    assert "DCC电子签名管理" in text
    assert "controlled-file/signatures" in text
    assert "dcc:controlled-file:signature:manage" in text
    assert "DccControlledFileSignatures" in text


def test_dcc_audit_menu_permission_restore_script_exposes_audit_query_permission() -> None:
    schema_path = REPO_ROOT / "sql" / "mysql" / "20260529_dcc_audit_menu_permission.sql"
    text = schema_path.read_text(encoding="utf-8")

    assert "DCC受控文件审计" in text
    assert "controlled-file/audit" in text
    assert "dcc/controlled-file/audit/index" in text
    assert "dcc:controlled-file:audit:query" in text
    assert "INSERT INTO `system_role_menu`" in text
    assert "src.`menu_id` = 6807" in text
    assert "WHERE NOT EXISTS" in text
    assert "DELETE FROM `system_role_menu`" not in text


def test_dcc_electronic_signature_hardening_migration_is_fail_closed_and_tenant_scoped() -> None:
    schema_path = REPO_ROOT / "sql" / "mysql" / "20260526_dcc_electronic_signature_hardening.sql"
    text = schema_path.read_text(encoding="utf-8")

    required_snippets = [
        "CREATE PROCEDURE ensure_dcc_column",
        "CREATE PROCEDURE ensure_dcc_index",
        "CREATE TABLE IF NOT EXISTS `dcc_electronic_signature_authorization_audit`",
        "CREATE TABLE IF NOT EXISTS `dcc_electronic_signature_failure_audit`",
        "CREATE TABLE IF NOT EXISTS `dcc_electronic_signature_policy`",
        "`authorization_state` varchar(32) NOT NULL DEFAULT ''UNAUTHORIZED''",
        "`evidence_status` varchar(32) NOT NULL DEFAULT ''HISTORICAL_UNBOUND''",
        "'PHASE1_FAIL_CLOSED_INITIALIZATION'",
        "SELECT 15, 5, 30, 'v1', 'HMAC_SHA256', 0, tenant.`id`",
        "FROM `system_tenant` tenant",
        "CALL ensure_dcc_index('dcc_controlled_file_signature', 'idx_dcc_signature_evidence_status'",
        "DROP PROCEDURE IF EXISTS ensure_dcc_index",
        "DROP PROCEDURE IF EXISTS ensure_dcc_column",
    ]

    for snippet in required_snippets:
        assert snippet in text

    assert "VALUES (15, 5, 30, 'v1', 'HMAC_SHA256', 0, 0" not in text
