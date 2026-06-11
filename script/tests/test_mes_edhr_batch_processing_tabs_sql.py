import re
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]


def test_mes_edhr_batch_processing_tabs_sql_declares_group_and_children() -> None:
    sql_path = REPO_ROOT / "sql" / "mysql" / "20260611_mes_edhr_batch_processing_tabs.sql"
    assert sql_path.exists(), "missing eDHR batch processing tabs migration"
    text = sql_path.read_text(encoding="utf-8")

    required_snippets = [
        "SET NAMES utf8mb4;",
        "ensure_mes_edhr_batch_processing_tabs",
        "SIGNAL SQLSTATE '45000'",
        "900220, 'eDHR批处理', 'mes:pro-edhr-batch-processing:query'",
        "`name` = '电子批记录'",
        "`name` = 'eDHR执行列表'",
        "`name` = 'eDHR审批'",
        "`name` = 'eDHR追踪'",
        "`name` = 'eDHR签名记录'",
        "`name` = 'eDHR批次执行'",
        "`path` = '/mes/pro/batch-record-template'",
        "`path` = '/mes/pro/feedback/edhr-execution'",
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
        (900023, 1),
        (900024, 2),
        (900025, 3),
        (900026, 4),
        (900033, 5),
    ):
        assert re.search(
            rf"UPDATE `system_menu`[\s\S]*?`sort` = {sort}[\s\S]*?`parent_id` = 900220[\s\S]*?WHERE `id` = {menu_id};",
            text,
        )


def test_mes_edhr_batch_processing_tabs_sql_rejects_uncontrolled_visibility() -> None:
    sql_path = REPO_ROOT / "sql" / "mysql" / "20260611_mes_edhr_batch_processing_tabs.sql"
    assert sql_path.exists(), "missing eDHR batch processing tabs migration"
    text = sql_path.read_text(encoding="utf-8")

    assert re.search(
        r"`id` IN \(900002, 900023, 900024, 900025, 900026, 900033\)[\s\S]*?`permission` = ''[\s\S]*?SIGNAL SQLSTATE '45000'",
        text,
    )
    assert "Missing MES system parent menu 5100" in text
    assert "Missing eDHR batch processing target menus" in text
    assert "Invalid system_tenant_package.menu_ids JSON" in text
