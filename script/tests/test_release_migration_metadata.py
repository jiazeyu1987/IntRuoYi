from pathlib import Path


def test_batch_record_cell_link_rule_has_release_metadata():
    repo_root = Path(__file__).resolve().parents[2]
    migration = repo_root / "sql" / "mysql" / "20260711_mes_batch_record_cell_link_rule.sql"

    first_line = migration.read_text(encoding="utf-8").splitlines()[0].strip()

    assert first_line == (
        "-- release-migration: allowedEnvironments=test,backup,prod; "
        "dependsOn=; type=schema; riskLevel=medium"
    )
