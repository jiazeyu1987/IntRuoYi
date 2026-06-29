from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SQL_PATH = REPO_ROOT / "sql" / "mysql" / "20260629_mes_smart_scheduling_role_scope.sql"


def _read_sql() -> str:
    assert SQL_PATH.exists(), "missing MES smart scheduling role scope migration"
    return SQL_PATH.read_text(encoding="utf-8")


def test_role_scope_sql_declares_expected_roles_and_targets() -> None:
    text = _read_sql()

    required = [
        "SET NAMES utf8mb4;",
        "ensure_mes_smart_scheduling_role_scope",
        "排产员",
        "车间主任",
        "班组长",
        "mes_scheduler",
        "mes_workshop_director",
        "mes_team_leader",
        "900120",
        "900104",
        "5550",
        "5580",
        "900121",
    ]

    for snippet in required:
        assert snippet in text


def test_role_scope_sql_contains_three_distinct_allowed_menu_sets() -> None:
    text = _read_sql()

    assert "tmp_mes_role_scope_allowed_menu" in text
    assert "scheduler" in text
    assert "workshop_director" in text
    assert "team_leader" in text
    for menu_id in ["900120", "5590", "5580", "5550", "5262", "900121", "5540", "5985"]:
        assert f"UNION ALL SELECT {menu_id}" in text or f"SELECT {menu_id} AS `menu_id`" in text
    for menu_id in ["900120", "5580", "5550", "900121"]:
        assert f"UNION ALL SELECT {menu_id}" in text or f"SELECT {menu_id} AS `menu_id`" in text
    for menu_id in ["900120", "5550", "5551", "5552", "5553"]:
        assert f"UNION ALL SELECT {menu_id}" in text or f"SELECT {menu_id} AS `menu_id`" in text
    assert "900104" in text


def test_role_scope_sql_excludes_puhui_from_scheduler_and_workbench_from_workshop_director() -> None:
    text = _read_sql()

    scheduler_block = text.split("INSERT INTO `tmp_mes_role_scope_allowed_menu` (`scope_key`, `menu_id`)\n  SELECT 'scheduler'")[1].split(
        "INSERT INTO `tmp_mes_role_scope_allowed_menu` (`scope_key`, `menu_id`)\n  SELECT 'workshop_director'"
    )[0]
    workshop_block = text.split("INSERT INTO `tmp_mes_role_scope_allowed_menu` (`scope_key`, `menu_id`)\n  SELECT 'workshop_director'")[1].split(
        "INSERT INTO `tmp_mes_role_scope_allowed_menu` (`scope_key`, `menu_id`)\n  SELECT 'team_leader'"
    )[0]

    assert "900104" not in scheduler_block
    assert "5590" not in workshop_block


def test_role_scope_sql_soft_deletes_out_of_scope_role_menus_instead_of_deleting() -> None:
    text = _read_sql()

    assert "UPDATE `system_role_menu` AS `role_menu`" in text
    assert "`role_menu`.`deleted` = b'1'" in text
    assert "`allowed_menu`.`menu_id` IS NULL" in text
    assert "DELETE FROM `system_role_menu`" not in text


def test_role_scope_sql_restores_or_inserts_missing_bindings_idempotently() -> None:
    text = _read_sql()

    assert "SET `role_menu`.`deleted` = b'0'" in text
    assert "INSERT INTO `system_role_menu`" in text
    assert "NOT EXISTS (" in text
    assert "FROM `system_role_menu` AS `existing`" in text


def test_role_scope_sql_creates_team_leader_role_when_missing() -> None:
    text = _read_sql()

    assert "INSERT INTO `system_role`" in text
    assert "'mes_team_leader'" in text
    assert "'班组长'" in text
    assert "SELECT COALESCE(MAX(`existing_role`.`id`), 910238) + 1" in text
    assert "WHERE NOT EXISTS (" in text


def test_role_scope_sql_creates_workshop_director_role_when_missing() -> None:
    text = _read_sql()

    assert "'车间主任', 'mes_workshop_director'" in text
    assert "'MES 智能排产车间主任'" in text
    assert "SELECT COALESCE(MAX(`existing_role`.`id`), 910237) + 1" in text
    assert "WHERE NOT EXISTS (" in text
    assert "Missing enabled MES workshop director role in tenant 1" not in text


def test_role_scope_sql_recovers_disabled_or_deleted_director_and_team_leader_roles() -> None:
    text = _read_sql()

    assert "UPDATE `system_role`" in text
    assert "SET `name` = '车间主任'," in text
    assert "`code` = 'mes_workshop_director'" in text
    assert "SET `name` = '班组长'," in text
    assert "`code` = 'mes_team_leader'" in text
    assert "`status` = 0," in text
    assert "`deleted` = b'0'," in text
    assert "WHERE `tenant_id` = 1\n    AND (`name` = '车间主任' OR `code` = 'mes_workshop_director');" in text
    assert "WHERE `tenant_id` = 1\n    AND (`name` = '班组长' OR `code` = 'mes_team_leader');" in text


def test_role_scope_sql_uses_insert_select_where_false_safe_pattern_for_role_creation() -> None:
    text = _read_sql()

    assert "FROM DUAL" in text
    assert "WHERE NOT EXISTS (\n    SELECT 1\n    FROM `system_role`\n    WHERE `deleted` = b'0'\n      AND `tenant_id` = 1\n      AND (`name` = '车间主任' OR `code` = 'mes_workshop_director')\n  );" in text
    assert "WHERE NOT EXISTS (\n    SELECT 1\n    FROM `system_role`\n    WHERE `deleted` = b'0'\n      AND `tenant_id` = 1\n      AND (`name` = '班组长' OR `code` = 'mes_team_leader')\n  );" in text


def test_role_scope_sql_resolves_single_enabled_target_role_ids_for_followup_assignment() -> None:
    text = _read_sql()

    assert "DECLARE v_workshop_director_role_id BIGINT DEFAULT NULL;" in text
    assert "SELECT `id`\n  INTO v_workshop_director_role_id" in text
    assert "ORDER BY CASE WHEN `code` = 'mes_workshop_director' THEN 0 ELSE 1 END, `id`" in text
    assert "SELECT 'workshop_director', v_workshop_director_role_id, 1" in text
    assert "SELECT `id`\n  INTO v_team_leader_role_id" in text
