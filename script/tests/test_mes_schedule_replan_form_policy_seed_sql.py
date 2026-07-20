from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
SQL_PATH = ROOT / "sql" / "mysql" / "20260720_mes_schedule_replan_form_policy_seed.sql"


def read_sql() -> str:
    assert SQL_PATH.exists(), "missing MES schedule replan form policy seed"
    return SQL_PATH.read_text(encoding="utf-8")


def test_mes_schedule_replan_form_policy_seed_declares_release_metadata_and_fail_fast_guards() -> None:
    sql = read_sql()

    assert sql.startswith(
        "-- release-migration: allowedEnvironments=test,backup,prod; "
        "dependsOn=20260717_bpm_form_center,20260720_mes_schedule_replan_approval_bpm_seed; "
        "type=data; riskLevel=medium"
    )
    assert "SET NAMES utf8mb4;" in sql
    assert "ensure_mes_schedule_replan_form_policy" in sql
    assert "SIGNAL SQLSTATE '45000'" in sql
    assert "bpm_form_action_policy" in sql
    assert "ACT_RE_PROCDEF" in sql

    upper_sql = sql.upper()
    assert "DROP TABLE" not in upper_sql
    assert "TRUNCATE TABLE" not in upper_sql
    assert "DELETE FROM" not in upper_sql


def test_mes_schedule_replan_form_policy_seed_binds_form_center_replan_effect_contract() -> None:
    sql = read_sql()

    assert "'MES'" in sql
    assert "'SCHEDULE_REPLAN_SCOPE'" in sql
    assert "'REPLAN'" in sql
    assert "'READY'" in sql
    assert "'MES_SCHEDULE_REPLAN'" in sql
    assert "'mes-schedule-replan-approval-v1'" in sql
    assert "'NONE'" in sql
    assert "'[]'" in sql


def test_mes_schedule_replan_form_policy_seed_derives_tenants_from_replan_process_definition() -> None:
    sql = read_sql()

    assert "CREATE TEMPORARY TABLE `tmp_schedule_replan_policy_source`" in sql
    assert "CAST(`proc`.`TENANT_ID_` AS UNSIGNED) AS `tenant_id`" in sql
    assert "`proc`.`KEY_` = 'mes-schedule-replan-approval-v1'" in sql
    assert "`proc`.`SUSPENSION_STATE_` = 1" in sql
    assert "`proc`.`TENANT_ID_` REGEXP '^[0-9]+$'" in sql
    assert "MES schedule replan form policy requires process definition" in sql


def test_mes_schedule_replan_form_policy_seed_is_idempotent_and_non_destructive() -> None:
    sql = read_sql()

    assert "DROP PROCEDURE IF EXISTS ensure_mes_schedule_replan_form_policy" in sql
    assert "CALL ensure_mes_schedule_replan_form_policy();" in sql
    assert "DROP TEMPORARY TABLE IF EXISTS `tmp_schedule_replan_policy_source`" in sql
    assert "WHERE NOT EXISTS (" in sql
    assert "HAVING COUNT(*) > 1" in sql
