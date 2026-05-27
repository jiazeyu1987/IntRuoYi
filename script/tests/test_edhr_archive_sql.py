from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SCHEMA_SQL_PATH = REPO_ROOT / "sql" / "mysql" / "20260525_edhr_archive_schema.sql"
PERMISSION_SQL_PATH = REPO_ROOT / "sql" / "mysql" / "20260525_edhr_archive_permission.sql"


def test_edhr_archive_schema_sql_declares_archive_tables() -> None:
    text = SCHEMA_SQL_PATH.read_text(encoding="utf-8")

    assert "CREATE TABLE IF NOT EXISTS `mes_pro_batch_record_execution_archive`" in text
    assert "CREATE TABLE IF NOT EXISTS `mes_pro_batch_record_execution_archive_event`" in text
    assert "`approval_snapshot_id` bigint DEFAULT NULL" in text
    assert "`approval_snapshot_hash` char(64) DEFAULT NULL" in text
    assert "UNIQUE KEY `uk_archive_code` (`tenant_id`, `archive_code`)" in text
    assert "KEY `idx_execution_type_version` (`tenant_id`, `execution_id`, `artifact_type`, `archive_version`)" in text
    assert "KEY `idx_archive_event_execution_type` (`tenant_id`, `execution_id`, `event_type`)" in text


def test_edhr_archive_permission_sql_restores_archive_permissions() -> None:
    text = PERMISSION_SQL_PATH.read_text(encoding="utf-8")

    for permission in [
        "mes:pro-batch-record-execution-archive:query",
        "mes:pro-batch-record-execution-archive:create",
        "mes:pro-batch-record-execution-archive:download",
    ]:
        assert permission in text

    assert "mes:pro-batch-record-execution-archive:delete" not in text
    assert "UPDATE `system_tenant_package`" in text
    assert "INSERT INTO `system_role_menu`" in text
