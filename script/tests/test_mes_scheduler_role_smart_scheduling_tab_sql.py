import re
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SQL_PATH = REPO_ROOT / "sql" / "mysql" / "20260617_mes_scheduler_role_smart_scheduling_tab.sql"


def _read_sql() -> str:
    assert SQL_PATH.exists(), "missing scheduler role smart scheduling tab migration"
    return SQL_PATH.read_text(encoding="utf-8")


def test_scheduler_role_smart_scheduling_sql_targets_existing_scheduler_roles() -> None:
    text = _read_sql()

    required_snippets = [
        "SET NAMES utf8mb4;",
        "ensure_mes_scheduler_role_smart_scheduling_tab",
        "SIGNAL SQLSTATE '45000'",
        "Missing enabled MES scheduler/planner role",
        "`role`.`name` IN ('排产员', '计划员', '生产计划员', '排产员/计划员')",
        "`role`.`code` IN ('planner', 'scheduler', 'mes_planner', 'mes_scheduler', 'production_planner', 'production_scheduler')",
        "`smart_menu`.`id` IN (900120, 5590, 5580, 5262, 5540)",
    ]

    for snippet in required_snippets:
        assert snippet in text


def test_scheduler_role_smart_scheduling_sql_grants_parent_and_core_tabs_idempotently() -> None:
    text = _read_sql()

    assert re.search(
        r"INSERT INTO `system_role_menu`[\s\S]*?FROM `tmp_mes_scheduler_role_targets` AS `target_role`[\s\S]*?"
        r"JOIN `system_menu` AS `smart_menu`[\s\S]*?`smart_menu`\.`id` IN \(900120, 5590, 5580, 5262, 5540\)",
        text,
    )
    assert re.search(
        r"NOT EXISTS \([\s\S]*?FROM `system_role_menu` AS `existing`[\s\S]*?"
        r"`existing`\.`role_id` = `target_role`\.`role_id`[\s\S]*?"
        r"`existing`\.`menu_id` = `smart_menu`\.`id`[\s\S]*?"
        r"`existing`\.`tenant_id` = `target_role`\.`tenant_id`[\s\S]*?"
        r"`existing`\.`deleted` = b'0'",
        text,
    )
    assert "DELETE FROM `system_role_menu`" not in text
    assert "UPDATE `system_role_menu`" not in text


def test_scheduler_role_smart_scheduling_sql_keeps_tenant_package_gate() -> None:
    text = _read_sql()

    assert "JSON_VALID(`tenant_package`.`menu_ids`)" in text
    assert "JSON_CONTAINS(CAST(`tenant_package`.`menu_ids` AS JSON), CAST('900120' AS JSON), '$')" in text
    assert "JSON_CONTAINS(CAST(`tenant_package`.`menu_ids` AS JSON), CAST(CONCAT('', `smart_menu`.`id`) AS JSON), '$')" in text
    assert "Missing MES smart scheduling core menu ids 900120/5590/5580/5262/5540" in text
