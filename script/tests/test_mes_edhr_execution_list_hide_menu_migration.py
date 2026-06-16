from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SQL = (REPO_ROOT / "sql/mysql/20260611_mes_edhr_execution_list_hide_menu.sql").read_text(encoding="utf-8")


def test_execution_list_hide_menu_accepts_known_replayed_menu_names() -> None:
    assert "`name` NOT IN ('eDHR执行列表', '电子批记录执行查询')" in SQL
    assert "`path` <> '/mes/pro/feedback/edhr-execution'" in SQL
    assert "`permission` <> 'mes:pro-batch-record-execution:query'" in SQL
    assert "`component` <> 'mes/pro/edhr/ExecutionListPage'" in SQL
    assert "`component_name` <> 'MesProFeedbackEdhrExecutionListPage'" in SQL
