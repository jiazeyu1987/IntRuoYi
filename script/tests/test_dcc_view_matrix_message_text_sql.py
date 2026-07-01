from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MIGRATION = ROOT / "sql" / "mysql" / "20260613_dcc_file_view_matrix_seed.sql"


def read_sql() -> str:
    return MIGRATION.read_text(encoding="utf-8")


def test_dynamic_signal_message_text_is_bounded_for_mysql_condition_item():
    sql = read_sql()

    assert "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = LEFT(@dcc_fvm_missing_dept, 128);" in sql
    assert "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = LEFT(@dcc_fvm_missing_role, 128);" in sql
    assert "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = LEFT(@dcc_fvm_ambiguous_category, 128);" in sql
    assert "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = LEFT(@dcc_fvm_missing_category, 128);" in sql


def test_dynamic_signal_message_text_no_long_variables_unbounded():
    sql = read_sql()

    forbidden = [
        "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @dcc_fvm_missing_dept;",
        "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @dcc_fvm_missing_role;",
        "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @dcc_fvm_ambiguous_category;",
        "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @dcc_fvm_missing_category;",
    ]
    for snippet in forbidden:
        assert snippet not in sql
