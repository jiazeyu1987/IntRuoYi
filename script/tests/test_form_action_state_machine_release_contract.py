from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]


REQUIRED_RELEASE_ARTIFACTS = {
    "bpm form-center base contract": [
        "sql/mysql/20260717_bpm_form_center.sql",
        "script/tests/test_bpm_form_center_sql.py",
    ],
    "business approval policy contract": [
        "sql/mysql/20260719_business_approval_policy.sql",
        "sql/mysql/20260719_business_approval_policy_menu.sql",
        "script/tests/test_business_approval_policy_sql_contract.py",
        "script/tests/test_business_approval_policy_menu_sql.py",
    ],
    "dcc obsolete form policy contract": [
        "sql/mysql/20260719_dcc_obsolete_form_policy_seed.sql",
        "script/tests/test_dcc_obsolete_form_policy_seed_sql.py",
    ],
    "dcc obsolete bpm seed contract": [
        "sql/mysql/20260720_dcc_obsolete_approval_bpm_seed.sql",
        "script/tests/test_dcc_obsolete_approval_bpm_seed.py",
    ],
    "dcc publish form policy contract": [
        "sql/mysql/20260720_dcc_publish_form_policy_seed.sql",
        "script/tests/test_dcc_publish_form_policy_seed_sql.py",
    ],
    "edhr release void form policy contract": [
        "sql/mysql/20260720_edhr_release_void_form_policy_seed.sql",
        "script/tests/test_edhr_form_policy_seed_sql.py",
    ],
    "mes schedule replan form policy contract": [
        "sql/mysql/20260720_mes_schedule_replan_form_policy_seed.sql",
        "script/tests/test_mes_schedule_replan_form_policy_seed_sql.py",
    ],
    "mes schedule replan bpm seed contract": [
        "sql/mysql/20260720_mes_schedule_replan_approval_bpm_seed.sql",
        "script/tests/test_mes_schedule_replan_approval_bpm_seed.py",
    ],
}


EXPECTED_POLICY_TOKENS = {
    "sql/mysql/20260719_dcc_obsolete_form_policy_seed.sql": [
        "DCC_OBSOLETE",
        "DCC",
        "CONTROLLED_FILE",
        "OBSOLETE",
    ],
    "sql/mysql/20260720_dcc_obsolete_approval_bpm_seed.sql": [
        "dcc-controlled-file-obsolete-approval",
        "DCC_OBSOLETE",
        "tenant-122",
    ],
    "sql/mysql/20260720_dcc_publish_form_policy_seed.sql": [
        "DCC_PUBLISH",
        "DCC",
        "CONTROLLED_FILE",
        "PUBLISH",
    ],
    "sql/mysql/20260720_edhr_release_void_form_policy_seed.sql": [
        "EDHR_RELEASE",
        "EDHR_BATCH_VOID",
        "BATCH_EXECUTION",
        "RELEASE",
        "VOID",
        "mes-edhr-approval-v1",
        "mes-edhr-batch-execution-void-v1",
    ],
    "sql/mysql/20260720_mes_schedule_replan_form_policy_seed.sql": [
        "MES_SCHEDULE_REPLAN",
        "SCHEDULE_REPLAN_SCOPE",
        "REPLAN",
        "mes-schedule-replan-approval-v1",
    ],
    "sql/mysql/20260720_mes_schedule_replan_approval_bpm_seed.sql": [
        "mes-schedule-replan-approval-v1",
        "tenant-122",
    ],
}


def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")


def test_all_state_machine_release_artifacts_are_present() -> None:
    missing = []
    for label, paths in REQUIRED_RELEASE_ARTIFACTS.items():
        for path in paths:
            if not (ROOT / path).exists():
                missing.append(f"{label}: {path}")
    assert not missing, "Missing release contract artifacts:\n" + "\n".join(missing)


def test_release_policy_artifacts_keep_expected_action_contracts() -> None:
    for path, tokens in EXPECTED_POLICY_TOKENS.items():
        sql = read(path)
        for token in tokens:
            assert token in sql, f"{path} must contain {token}"


def test_release_sql_files_declare_migration_metadata_and_no_direct_fallback() -> None:
    for path in EXPECTED_POLICY_TOKENS:
        sql = read(path).lower()
        assert "release-migration:" in sql, f"{path} must declare release migration metadata"
        assert "direct" not in sql, f"{path} must not encode direct approval fallback"
