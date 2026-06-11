import re
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
BATCH_TABS_SQL = REPO_ROOT / "sql" / "mysql" / "20260611_mes_edhr_batch_processing_tabs.sql"
HIDE_EXECUTION_LIST_SQL = REPO_ROOT / "sql" / "mysql" / "20260611_mes_edhr_execution_list_hide_menu.sql"


def test_mes_edhr_batch_processing_tabs_sql_declares_group_and_children() -> None:
    assert BATCH_TABS_SQL.exists(), "missing eDHR batch processing tabs migration"
    assert HIDE_EXECUTION_LIST_SQL.exists(), "missing eDHR execution list hide menu migration"
    text = BATCH_TABS_SQL.read_text(encoding="utf-8") + "\n" + HIDE_EXECUTION_LIST_SQL.read_text(encoding="utf-8")

    required_snippets = [
        "SET NAMES utf8mb4;",
        "ensure_mes_edhr_batch_processing_tabs",
        "SIGNAL SQLSTATE '45000'",
        "900220, 'eDHR批处理', 'mes:pro-edhr-batch-processing:query'",
        "`name` = '电子批记录'",
        "`name` = 'eDHR审批'",
        "`name` = 'eDHR追踪'",
        "`name` = 'eDHR签名记录'",
        "`name` = 'eDHR批次执行'",
        "`path` = '/mes/pro/batch-record-template'",
        "`path` = '/mes/pro/feedback/edhr-approval'",
        "`path` = '/mes/pro/feedback/edhr-tracking'",
        "`path` = '/mes/pro/feedback/edhr-signatures'",
        "`path` = '/mes/pro/feedback/edhr-batch-execution'",
        "CREATE TEMPORARY TABLE `tmp_mes_edhr_batch_processing_target_packages`",
        "JOIN `system_menu` m ON m.`id` IN (900220, 900002, 900023, 900024, 900025, 900026, 900033)",
    ]

    for snippet in required_snippets:
        assert snippet in text

    for menu_id, sort in (
        (900002, 0),
        (900024, 1),
        (900025, 2),
        (900026, 3),
        (900033, 4),
    ):
        assert re.search(
            rf"UPDATE `system_menu`[\s\S]*?`sort` = {sort}[\s\S]*?`parent_id` = 900220[\s\S]*?WHERE `id` = {menu_id};",
            text,
        )


def test_mes_edhr_batch_processing_tabs_sql_rejects_uncontrolled_visibility() -> None:
    assert BATCH_TABS_SQL.exists(), "missing eDHR batch processing tabs migration"
    text = BATCH_TABS_SQL.read_text(encoding="utf-8")

    assert re.search(
        r"`id` IN \(900002, 900023, 900024, 900025, 900026, 900033\)[\s\S]*?`permission` = ''[\s\S]*?SIGNAL SQLSTATE '45000'",
        text,
    )
    assert "Missing MES system parent menu 5100" in text
    assert "Missing eDHR batch processing target menus" in text
    assert "Invalid system_tenant_package.menu_ids JSON" in text


def test_mes_edhr_execution_list_hide_menu_preserves_route_contract() -> None:
    assert HIDE_EXECUTION_LIST_SQL.exists(), "missing eDHR execution list hide menu migration"
    text = HIDE_EXECUTION_LIST_SQL.read_text(encoding="utf-8")

    required_snippets = [
        "SET NAMES utf8mb4;",
        "ensure_mes_edhr_execution_list_hide_menu",
        "SIGNAL SQLSTATE '45000'",
        "Missing eDHR batch processing parent menu 900220",
        "Missing eDHR execution list menu 900023",
        "`name` = 'eDHR执行列表'",
        "`permission` = 'mes:pro-batch-record-execution:query'",
        "`parent_id` = 900220",
        "`path` = '/mes/pro/feedback/edhr-execution'",
        "`component` = 'mes/pro/edhr/ExecutionListPage'",
        "`component_name` = 'MesProFeedbackEdhrExecutionListPage'",
        "`visible` = b'0'",
    ]

    for snippet in required_snippets:
        assert snippet in text

    assert re.search(
        r"WHERE `id` = 900023[\s\S]*?`name` = 'eDHR执行列表'[\s\S]*?`path` = '/mes/pro/feedback/edhr-execution'",
        text,
    )
    assert re.search(
        r"UPDATE `system_menu`[\s\S]*?`permission` = 'mes:pro-batch-record-execution:query'[\s\S]*?`component` = 'mes/pro/edhr/ExecutionListPage'[\s\S]*?`visible` = b'0'[\s\S]*?WHERE `id` = 900023",
        text,
    )
    assert not re.search(r"DELETE\s+FROM\s+`?system_(menu|role_menu|tenant_package)`?", text, re.IGNORECASE)
