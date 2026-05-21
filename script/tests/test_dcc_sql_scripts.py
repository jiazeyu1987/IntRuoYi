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
