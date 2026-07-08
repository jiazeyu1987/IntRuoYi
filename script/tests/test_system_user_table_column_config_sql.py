from pathlib import Path


SQL_PATH = Path("sql/mysql/20260708_system_user_table_column_config.sql")


def test_user_table_column_config_sql_creates_expected_table_and_unique_key():
    sql = SQL_PATH.read_text(encoding="utf-8")

    assert "CREATE TABLE IF NOT EXISTS `system_user_table_column_config`" in sql
    assert "`tenant_id` bigint NOT NULL" in sql
    assert "`user_id` bigint NOT NULL" in sql
    assert "`table_key` varchar(160) NOT NULL" in sql
    assert "`config_json` json NOT NULL" in sql
    assert "UNIQUE KEY `uk_system_user_table_column_config` (`tenant_id`, `user_id`, `table_key`)" in sql


def test_user_table_column_config_sql_is_additive_and_non_destructive():
    sql = SQL_PATH.read_text(encoding="utf-8")
    upper_sql = sql.upper()

    assert "DROP TABLE" not in upper_sql
    assert "TRUNCATE" not in upper_sql
    assert "DELETE FROM" not in upper_sql
    assert "\nUPDATE " not in upper_sql


def test_user_table_column_config_sql_contains_audit_and_tenant_columns():
    sql = SQL_PATH.read_text(encoding="utf-8")

    for column in [
        "`creator`",
        "`create_time`",
        "`updater`",
        "`update_time`",
        "`deleted`",
        "`tenant_id`",
    ]:
        assert column in sql


def test_user_table_column_config_sql_declares_utf8mb4_table_comment():
    sql = SQL_PATH.read_text(encoding="utf-8")

    assert "ENGINE=InnoDB" in sql
    assert "DEFAULT CHARSET=utf8mb4" in sql
    assert "COLLATE=utf8mb4_unicode_ci" in sql
    assert "COMMENT='用户列表列配置表'" in sql
