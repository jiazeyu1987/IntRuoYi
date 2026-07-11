from pathlib import Path

from script.release.release_migration_policy_gate import run_migration_policy_gate


ROOT = Path(__file__).resolve().parents[2]
SQL_ROOT = ROOT / "sql" / "mysql"

FENBEITONG_MIGRATIONS = [
    SQL_ROOT / "20260711_erp_fenbeitong_voucher_config.sql",
    SQL_ROOT / "20260711_erp_fenbeitong_voucher_process.sql",
    SQL_ROOT / "20260711_erp_fenbeitong_voucher_mock_job.sql",
    SQL_ROOT / "20260711_erp_fenbeitong_voucher_pull_job.sql",
    SQL_ROOT / "20260711_erp_fenbeitong_voucher_menu.sql",
]


def readable_copy(*codepoints: int) -> str:
    return "".join(chr(codepoint) for codepoint in codepoints)


def read_sql(name: str) -> str:
    return (SQL_ROOT / name).read_text(encoding="utf-8")


def test_fenbeitong_migration_contract_test_itself_has_readable_expected_copy():
    text = Path(__file__).read_text(encoding="utf-8")

    for expected in [
        readable_copy(0x5206, 0x8d1d, 0x901a, 0x51ed, 0x8bc1),
        readable_copy(0x5206, 0x8d1d, 0x901a, 0x56fa, 0x5b9a, 0x004a, 0x0053, 0x004f, 0x004e, 0x51ed, 0x8bc1, 0x4fdd, 0x5b58, 0x004a, 0x006f, 0x0062),
    ]:
        assert expected in text

    assert "\ufffd" not in text


def test_fenbeitong_migrations_pass_release_policy_gate_in_isolation():
    report = run_migration_policy_gate(SQL_ROOT, sql_paths=FENBEITONG_MIGRATIONS)

    assert report["status"] == "passed"
    assert [entry["migrationId"] for entry in report["migrations"]] == [
        "20260711_erp_fenbeitong_voucher_config",
        "20260711_erp_fenbeitong_voucher_menu",
        "20260711_erp_fenbeitong_voucher_mock_job",
        "20260711_erp_fenbeitong_voucher_process",
        "20260711_erp_fenbeitong_voucher_pull_job",
    ]
    entries = {entry["migrationId"]: entry for entry in report["migrations"]}
    assert entries["20260711_erp_fenbeitong_voucher_config"]["type"] == "schema"
    assert entries["20260711_erp_fenbeitong_voucher_process"]["type"] == "schema"
    assert entries["20260711_erp_fenbeitong_voucher_menu"]["type"] == "menu"
    assert entries["20260711_erp_fenbeitong_voucher_mock_job"]["type"] == "seed"
    assert entries["20260711_erp_fenbeitong_voucher_pull_job"]["type"] == "seed"


def test_fenbeitong_schema_migrations_create_required_tables_and_indexes():
    config_sql = read_sql("20260711_erp_fenbeitong_voucher_config.sql")
    process_sql = read_sql("20260711_erp_fenbeitong_voucher_process.sql")

    assert "CREATE TABLE IF NOT EXISTS `erp_fenbeitong_voucher_config`" in config_sql
    assert "`config_json` longtext NOT NULL" in config_sql
    assert "UNIQUE KEY `uk_erp_fbt_voucher_config_key`" in config_sql
    assert "(`tenant_id`, `config_key`, `deleted`)" in config_sql

    assert "CREATE TABLE IF NOT EXISTS `erp_fenbeitong_voucher_process`" in process_sql
    assert "`voucher_payload` longtext NOT NULL" in process_sql
    assert "UNIQUE KEY `uk_erp_fbt_voucher_process_idem`" in process_sql
    assert "(`tenant_id`, `idempotency_key`, `deleted`)" in process_sql
    assert "KEY `idx_erp_fbt_voucher_process_source`" in process_sql


def test_fenbeitong_scheduled_jobs_are_seeded_paused_and_without_retry():
    mock_sql = read_sql("20260711_erp_fenbeitong_voucher_mock_job.sql")
    pull_sql = read_sql("20260711_erp_fenbeitong_voucher_pull_job.sql")

    assert "fenbeitongVoucherMockSaveJob" in mock_sql
    assert "SELECT 991210, '分贝通固定JSON凭证保存Job', 2" in mock_sql
    assert "'0 0/30 * * * ?', 0, 0, 0" in mock_sql

    assert "fenbeitongVoucherPullJob" in pull_sql
    assert "SELECT 991211, 'Fenbeitong reimbursement voucher pull job', 2" in pull_sql
    assert "'0 0/30 * * * ?', 0, 0, 0" in pull_sql


def test_fenbeitong_menu_seed_has_permissions_and_replay_safe_package_updates():
    menu_sql = read_sql("20260711_erp_fenbeitong_voucher_menu.sql")

    for menu_id, permission in [
        ("991200", "erp:fenbeitong-voucher:query"),
        ("991201", "erp:fenbeitong-voucher:query"),
        ("991202", "erp:fenbeitong-voucher:config"),
        ("991203", "erp:fenbeitong-voucher:save"),
    ]:
        assert f"SELECT {menu_id}," in menu_sql
        assert permission in menu_sql
        assert f"ex.menu_id = {menu_id}" in menu_sql
        assert f"CAST('{menu_id}' AS JSON)" in menu_sql

    assert "CAST(JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 991200) AS CHAR)" in menu_sql
    assert "CAST(JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 991201) AS CHAR)" in menu_sql
    assert "CAST(JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 991202) AS CHAR)" in menu_sql
    assert "CAST(JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 991203) AS CHAR)" in menu_sql
    assert menu_sql.count("UPDATE `system_tenant_package`") == 4


def test_fenbeitong_migration_copy_is_readable_and_has_no_replacement_character():
    combined = "\n".join(path.read_text(encoding="utf-8") for path in FENBEITONG_MIGRATIONS)

    for expected in [
        "分贝通凭证",
        "分贝通凭证查询",
        "分贝通凭证配置",
        "分贝通凭证保存",
        "分贝通固定JSON凭证保存Job",
    ]:
        assert expected in combined

    assert "\ufffd" not in combined
