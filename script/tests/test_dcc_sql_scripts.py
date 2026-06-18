from pathlib import Path
import re


ROOT = Path(__file__).resolve().parents[2]
BASE_SCHEMA = ROOT / "sql" / "mysql" / "20260513_dcc_base_schema.sql"
MIGRATION = ROOT / "sql" / "mysql" / "20260618_dcc_project_code_recognition_link.sql"
TEST_SCHEMA = ROOT / "yudao-module-dcc" / "src" / "test" / "resources" / "sql" / "create_tables.sql"

PROJECT_CODE_LINK_COLUMNS = [
    "dcc_project_code_id",
    "project_code_recognition_type",
    "project_code_recognition_text",
    "project_code_recognized_by",
    "project_code_recognized_time",
]


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def assert_non_destructive(sql: str) -> None:
    assert not re.search(r"\b(DROP\s+TABLE|TRUNCATE\s+TABLE)\b", sql, re.I)
    assert not re.search(r"\bDELETE\s+FROM\s+`?dcc_", sql, re.I)


def test_dcc_project_code_recognition_migration_is_idempotent_and_tenant_scoped():
    assert MIGRATION.exists(), "project-code recognition link migration must exist"
    sql = read(MIGRATION)

    assert_non_destructive(sql)
    assert "CREATE PROCEDURE ensure_dcc_column" in sql
    assert "CREATE PROCEDURE ensure_dcc_index" in sql
    for column in PROJECT_CODE_LINK_COLUMNS:
        assert re.search(
            rf"ensure_dcc_column\s*\(\s*'dcc_controlled_file'\s*,\s*'{column}'",
            sql,
            re.I | re.S,
        ), f"missing idempotent column patch for {column}"
    assert re.search(
        r"ensure_dcc_index\s*\(\s*'dcc_controlled_file'\s*,\s*'idx_dcc_controlled_file_project_code'",
        sql,
        re.I | re.S,
    )
    assert "`tenant_id`, `dcc_project_code_id`" in sql


def test_dcc_base_and_test_schema_cover_project_code_recognition_columns():
    base_schema = read(BASE_SCHEMA)
    test_schema = read(TEST_SCHEMA)
    for schema in (base_schema, test_schema):
        for column in PROJECT_CODE_LINK_COLUMNS:
            assert re.search(rf"`{column}`\s+", schema, re.I), f"missing {column}"
        assert "idx_dcc_controlled_file_project_code" in schema
