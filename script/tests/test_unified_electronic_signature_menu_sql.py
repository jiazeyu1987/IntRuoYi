from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
SQL_PATH = ROOT / "sql" / "mysql" / "20260624_unified_electronic_signature_menu.sql"


def test_unified_electronic_signature_menu_sql_exists_and_declares_first_level_menu():
    assert SQL_PATH.exists(), f"{SQL_PATH} must exist"
    sql = SQL_PATH.read_text(encoding="utf-8")

    assert "900218" in sql
    assert "'电子签名'" in sql
    assert "'/signature-governance'" in sql
    assert "'signature-governance/index'" in sql
    assert "'SignatureGovernanceWorkbench'" in sql
    assert "`parent_id` = 0" in sql


def test_legacy_signature_menus_become_permission_items_under_unified_menu():
    sql = SQL_PATH.read_text(encoding="utf-8")

    for menu_id in ("6815", "900026"):
        assert f"`id` = {menu_id}" in sql
    assert "`type` = 3" in sql
    assert "`parent_id` = 900218" in sql
    assert "`permission` = 'dcc:controlled-file:signature:manage'" in sql
    assert "`permission` = 'mes:pro-batch-record-execution:signature-query'" in sql
    assert "`path` = ''" in sql
    assert "`component` = ''" in sql


def test_signature_governance_permissions_are_moved_to_unified_parent():
    sql = SQL_PATH.read_text(encoding="utf-8")

    for permission in (
        "signature-governance:policy:query",
        "signature-governance:policy:manage",
        "signature-governance:retention:query",
        "signature-governance:retention:manage",
        "signature-governance:periodic-review:query",
        "signature-governance:periodic-review:manage",
        "signature-governance:csv-package:query",
        "signature-governance:csv-package:manage",
    ):
        assert permission in sql
    assert "UPDATE `system_menu`" in sql
    assert "WHERE `permission` IN" in sql
    assert "`id` <> @unified_signature_menu_id" in sql
