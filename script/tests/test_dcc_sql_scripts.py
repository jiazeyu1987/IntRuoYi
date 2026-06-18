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


def test_dcc_controlled_file_product_name_schema_is_migrated_everywhere() -> None:
    base_schema = (REPO_ROOT / "sql" / "mysql" / "20260513_dcc_base_schema.sql").read_text(
        encoding="utf-8"
    )
    repair_schema = (
        REPO_ROOT / "sql" / "mysql" / "20260515_dcc_runtime_schema_repair.sql"
    ).read_text(encoding="utf-8")
    standalone_migration = (
        REPO_ROOT / "sql" / "mysql" / "20260604_dcc_controlled_file_product_name.sql"
    ).read_text(encoding="utf-8")
    test_schema = (
        REPO_ROOT / "yudao-module-dcc" / "src" / "test" / "resources" / "sql" / "create_tables.sql"
    ).read_text(encoding="utf-8")

    assert "`product_name` varchar(255) DEFAULT NULL" in base_schema
    assert "'product_name'" in repair_schema
    assert "AFTER `product_code`" in repair_schema
    assert "ADD COLUMN `product_name` varchar(255) DEFAULT NULL AFTER `product_code`" in standalone_migration
    assert "information_schema.COLUMNS" in standalone_migration
    assert "COLUMN_NAME = 'product_name'" in standalone_migration
    assert "PREPARE dcc_product_name_stmt" in standalone_migration
    assert "`product_name` VARCHAR(255) NULL" in test_schema


def test_dcc_base_schema_seeds_controlled_file_menu_entries() -> None:
    schema_path = REPO_ROOT / "sql" / "mysql" / "20260513_dcc_base_schema.sql"
    text = schema_path.read_text(encoding="utf-8")

    assert "controlled-file/mine" in text
    assert "controlled-file/approval-tasks" in text
    assert "controlled-file/training-mine" in text
    assert "dcc/controlled-file/mine/index" in text


def test_dcc_base_schema_defines_project_code_basic_data_contract() -> None:
    schema_path = REPO_ROOT / "sql" / "mysql" / "20260513_dcc_base_schema.sql"
    text = schema_path.read_text(encoding="utf-8")

    required_snippets = [
        "CREATE TABLE IF NOT EXISTS `dcc_project_code`",
        "CREATE TABLE IF NOT EXISTS `dcc_project_code_import_batch`",
        "CREATE TABLE IF NOT EXISTS `dcc_project_code_import_row`",
        "`doc_control_no` varchar(64) DEFAULT NULL",
        "`project_name` varchar(255) NOT NULL",
        "`project_code` varchar(64) NOT NULL DEFAULT ''",
        "`storage_location` varchar(128) DEFAULT NULL",
        "UNIQUE KEY `uk_dcc_project_code_tenant_project` (`tenant_id`, `project_name`, `project_code`)",
        "KEY `idx_dcc_project_code_import_row_batch` (`tenant_id`, `batch_id`, `row_no`)",
        "'DCC基础数据'",
        "'controlled-file/basic-data'",
        "'dcc/controlled-file/basic-data/index'",
        "'dcc:project-code:query'",
        "'dcc:project-code:import'",
        "'dcc:project-code:export'",
        "SET @dcc_project_code_menu_id := (",
        "`parent_id` = @dcc_project_code_menu_id",
        "`path` = 'controlled-file/categories'",
    ]
    for snippet in required_snippets:
        assert snippet in text

    assert "SELECT 6818, 'DCC基础数据'" not in text
    assert "SELECT 990210, 'DCC基础数据'" in text
    assert "TRUNCATE `dcc_project_code`" not in text


def test_dcc_base_schema_scopes_auto_synced_code_uniqueness_by_tenant() -> None:
    base_schema = (REPO_ROOT / "sql" / "mysql" / "20260513_dcc_base_schema.sql").read_text(
        encoding="utf-8"
    )
    migration = (
        REPO_ROOT / "sql" / "mysql" / "20260530_dcc_tenant_scoped_code_indexes.sql"
    ).read_text(encoding="utf-8")

    assert "UNIQUE KEY `uk_dcc_file_category_tenant_code` (`tenant_id`, `code`)" in base_schema
    assert "UNIQUE KEY `uk_dcc_approval_position_tenant_code` (`tenant_id`, `code`)" in base_schema
    assert "UNIQUE KEY `uk_dcc_file_category_code` (`code`)" not in base_schema
    assert "UNIQUE KEY `uk_dcc_approval_position_code` (`code`)" not in base_schema

    assert "DROP INDEX `uk_dcc_file_category_code`" in migration
    assert "ADD UNIQUE KEY `uk_dcc_file_category_tenant_code` (`tenant_id`, `code`)" in migration
    assert "DROP INDEX `uk_dcc_approval_position_code`" in migration
    assert "ADD UNIQUE KEY `uk_dcc_approval_position_tenant_code` (`tenant_id`, `code`)" in migration


def test_dcc_training_mine_menu_sql_stays_readable_and_path_scoped() -> None:
    base_schema_path = REPO_ROOT / "sql" / "mysql" / "20260513_dcc_base_schema.sql"
    closed_loop_path = REPO_ROOT / "sql" / "mysql" / "20260516_dcc_training_closed_loop_menu.sql"
    restore_path = REPO_ROOT / "sql" / "mysql" / "20260529_dcc_training_mine_menu_restore.sql"
    base_text = base_schema_path.read_text(encoding="utf-8")
    closed_loop_text = closed_loop_path.read_text(encoding="utf-8")
    restore_text = restore_path.read_text(encoding="utf-8")

    assert "DCC我的培训" in base_text
    assert "DCC鎴戠殑鍩硅" not in base_text
    assert "id, name, permission, type, sort, parent_id, path, icon" not in base_text
    assert "controlled-file/training-mine" in closed_loop_text
    assert "id, name, permission, type, sort, parent_id, path, icon" not in closed_loop_text
    assert "dcc:controlled-file:training:mine" in restore_text
    assert "WHERE `path` = 'controlled-file/training-mine'" in restore_text
    assert "training_menu.`path` = 'controlled-file/training'" in restore_text
    assert "src.`menu_id` = training_menu.`id`" in restore_text
    assert "src.`menu_id` = 6809" not in restore_text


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
