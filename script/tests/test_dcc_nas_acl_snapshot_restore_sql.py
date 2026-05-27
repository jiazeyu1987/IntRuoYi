from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]

TABLES = [
    "dcc_nas_acl_snapshot",
    "dcc_nas_acl_directory_snapshot",
    "dcc_nas_acl_descriptor",
    "dcc_nas_acl_ace",
    "dcc_nas_acl_identity_mapping",
    "dcc_nas_acl_restore_plan",
    "dcc_nas_acl_restore_plan_item",
    "dcc_nas_acl_restore_log",
]

UNIQUE_KEYS = [
    "uk_dcc_nas_acl_snapshot_key",
    "uk_dcc_nas_acl_dir_snapshot_path",
    "uk_dcc_nas_acl_descriptor_hash",
    "uk_dcc_nas_acl_ace_order",
    "uk_dcc_nas_acl_identity_sid",
    "uk_dcc_nas_acl_restore_plan_key",
    "uk_dcc_nas_acl_restore_item_dir",
    "uk_dcc_nas_acl_restore_log_attempt",
]

RESTORE_PLAN_VERSION_COLUMNS = [
    "`semantic_policy_version` varchar(64) DEFAULT NULL",
    "`identity_mapping_version` varchar(64) DEFAULT NULL",
]

CANONICAL_HASH_COLUMNS = [
    "`expected_after_hash` varchar(128) DEFAULT NULL",
    "`actual_after_hash` varchar(128) DEFAULT NULL",
    "`before_hash` varchar(128) DEFAULT NULL",
]


def test_dcc_nas_acl_snapshot_restore_migration_is_idempotent_and_complete() -> None:
    migration = (REPO_ROOT / "sql/mysql/20260527_dcc_nas_acl_snapshot_restore.sql").read_text(
        encoding="utf-8"
    )

    assert "DROP TABLE" not in migration.upper()
    assert "TRUNCATE TABLE" not in migration.upper()
    assert "DELETE FROM `DCC_" not in migration.upper()
    for table in TABLES:
        assert f"CREATE TABLE IF NOT EXISTS `{table}`" in migration
    for unique_key in UNIQUE_KEYS:
        assert f"`{unique_key}`" in migration
    assert "`tenant_id` bigint NOT NULL DEFAULT 0" in migration
    assert "`normalized_descriptor_json` longtext NOT NULL" in migration
    assert "`raw_descriptor_blob` longblob DEFAULT NULL" in migration
    for column in RESTORE_PLAN_VERSION_COLUMNS:
        assert column in migration
    for column in CANONICAL_HASH_COLUMNS:
        assert column in migration


def test_dcc_base_schema_includes_nas_acl_snapshot_restore_tables() -> None:
    base_schema = (REPO_ROOT / "sql/mysql/20260513_dcc_base_schema.sql").read_text(
        encoding="utf-8"
    )

    for table in TABLES:
        assert f"CREATE TABLE IF NOT EXISTS `{table}`" in base_schema
    for unique_key in UNIQUE_KEYS:
        assert f"`{unique_key}`" in base_schema
    for column in RESTORE_PLAN_VERSION_COLUMNS:
        assert column in base_schema
    for column in CANONICAL_HASH_COLUMNS:
        assert column in base_schema
