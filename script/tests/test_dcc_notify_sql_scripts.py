from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]


def test_dcc_notify_template_seed_includes_distribution_training_and_obsolete() -> None:
    seed_path = REPO_ROOT / "sql" / "mysql" / "20260513_dcc_notify_template_seed.sql"
    text = seed_path.read_text(encoding="utf-8")

    required_snippets = [
        "dcc_controlled_file_approved",
        "dcc_controlled_file_rejected",
        "dcc_controlled_file_stamp_failed",
        "dcc_distribution",
        "dcc_training",
        "dcc_obsolete",
        "DCC下发通知",
        "DCC培训通知",
        "DCC作废通知",
        "请及时查阅",
        "请及时完成培训确认",
        "已作废，原因：{reason}",
    ]

    for snippet in required_snippets:
        assert snippet in text
