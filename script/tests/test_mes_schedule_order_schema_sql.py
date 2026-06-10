from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SQL_PATH = REPO_ROOT / "sql" / "mysql" / "20260610_mes_schedule_order_schema.sql"


def _sql_text() -> str:
    return SQL_PATH.read_text(encoding="utf-8")


def test_schedule_order_schema_creates_required_tables() -> None:
    sql = _sql_text()

    for token in [
        "CREATE TABLE IF NOT EXISTS mes_pro_schedule_order",
        "CREATE TABLE IF NOT EXISTS mes_pro_schedule_order_process",
        "CREATE TABLE IF NOT EXISTS mes_pro_schedule_order_diff",
        "source_work_order_id",
        "promised_delivery_date",
        "planned_quantity",
        "reported_quantity",
        "capacity_snapshot",
    ]:
        assert token in sql


def test_schedule_order_schema_has_tenant_scoped_unique_work_order_constraint() -> None:
    sql = _sql_text()

    for token in [
        "uk_mes_schedule_order_work_order_active",
        "tenant_id, source_work_order_id, active_flag",
        "active_flag tinyint NOT NULL DEFAULT 1",
        "status tinyint NOT NULL DEFAULT 0",
    ]:
        assert token in sql


def test_schedule_order_schema_seeds_menu_permissions() -> None:
    sql = _sql_text()

    for token in [
        "排产工单池",
        "mes:pro-schedule-order:query",
        "mes:pro-schedule-order:create",
        "/mes/pro/schedule-order",
        "mes/pro/schedule-order/index",
    ]:
        assert token in sql


def test_schedule_order_schema_has_no_destructive_operations() -> None:
    sql = _sql_text().lower()

    for forbidden in [
        "drop table",
        "truncate table",
        "delete from mes_pro_work_order",
        "delete from mes_pro_task",
    ]:
        assert forbidden not in sql
