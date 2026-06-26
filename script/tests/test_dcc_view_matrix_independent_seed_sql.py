from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
MIGRATION = ROOT / "sql" / "mysql" / "20260624_dcc_view_matrix_independent_seed.sql"


def read_sql() -> str:
    return MIGRATION.read_text(encoding="utf-8")


def test_view_matrix_seed_declares_release_contract():
    sql = read_sql()

    assert sql.startswith(
        "-- release-migration: allowedEnvironments=test,backup,prod; "
        "dependsOn=20260623_dcc_view_matrix_independent_source; type=seed; riskLevel=low\n"
    )
