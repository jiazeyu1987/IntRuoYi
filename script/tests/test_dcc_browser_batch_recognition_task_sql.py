from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
MIGRATION_SQL = REPO_ROOT / "sql/mysql/20260623_dcc_browser_batch_recognition_task.sql"
REPAIR_SQL = REPO_ROOT / "sql/mysql/20260629_dcc_batch_recognition_task_schema_repair.sql"
TEST_SCHEMA_SQL = REPO_ROOT / "yudao-module-dcc/src/test/resources/sql/create_tables.sql"


def _read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def test_batch_recognition_migration_has_release_metadata_and_table_definition():
    sql = _read(MIGRATION_SQL)

    assert sql.startswith(
        "-- release-migration: allowedEnvironments=test,backup,prod; "
        "dependsOn=20260513_dcc_base_schema; type=schema; riskLevel=medium"
    )
    assert "CREATE TABLE IF NOT EXISTS `dcc_controlled_file_batch_recognition_task`" in sql
    assert "`candidate_ids_json` longtext NOT NULL" in sql
    assert "`sync_file_name_title` bit(1) NOT NULL DEFAULT b'1'" in sql
    assert "`status` varchar(16) NOT NULL" in sql


def test_batch_recognition_task_table_exists_in_test_schema():
    sql = _read(TEST_SCHEMA_SQL)

    assert "CREATE TABLE IF NOT EXISTS `dcc_controlled_file_batch_recognition_task`" in sql
    assert "`candidate_ids_json` longtext NOT NULL" in sql
    assert "`skipped_existing_count` bigint NOT NULL DEFAULT 0" in sql
    assert "`completed_at` datetime DEFAULT NULL" in sql


def test_batch_recognition_task_schema_repair_adds_missing_recognition_version_snapshot_column():
    sql = _read(REPAIR_SQL)

    assert sql.startswith(
        "-- release-migration: allowedEnvironments=test,backup,prod; "
        "dependsOn=20260623_dcc_browser_batch_recognition_task; type=schema; riskLevel=medium"
    )
    assert "information_schema.COLUMNS" in sql
    assert "TABLE_NAME = 'dcc_controlled_file_batch_recognition_task'" in sql
    assert "COLUMN_NAME = 'recognition_version_snapshot'" in sql
    assert "ALTER TABLE `dcc_controlled_file_batch_recognition_task` ADD COLUMN `recognition_version_snapshot`" in sql
    assert "varchar(64) NOT NULL DEFAULT ''v1''" in sql
