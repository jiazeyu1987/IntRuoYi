from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
MIGRATION = ROOT / "sql/mysql/20260715_bpm_approval_signature_record.sql"
BPM_TEST_SCHEMA = ROOT / "yudao-module-bpm/src/test/resources/sql/create_tables.sql"
SIGNATURE_RECORD_MAPPER = ROOT / (
    "yudao-module-dcc/src/main/resources/mapper/signature/governance/"
    "SignatureGovernanceRecordMapper.xml"
)


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def test_bpm_approval_signature_record_migration_exists_and_is_append_only():
    assert MIGRATION.exists(), "approval signature migration must exist"
    text = read(MIGRATION)
    assert "CREATE TABLE IF NOT EXISTS `bpm_approval_signature_record`" in text
    assert "`module_code` varchar(64) NOT NULL" in text
    assert "`source_task_type` varchar(128) NOT NULL" in text
    assert "`source_task_id` varchar(128) DEFAULT NULL" in text
    assert "`signer_user_id` bigint NOT NULL" in text
    assert "`password_verified` bit(1) NOT NULL DEFAULT b'1'" in text
    assert "`signed_at` datetime NOT NULL" in text
    assert "DROP TABLE" not in text.upper()
    assert "DELETE FROM" not in text.upper()


def test_bpm_h2_fixture_contains_signature_record_table():
    text = read(BPM_TEST_SCHEMA)
    assert 'CREATE TABLE IF NOT EXISTS "bpm_approval_signature_record"' in text
    for column in [
        '"module_code" varchar(64) NOT NULL',
        '"source_task_type" varchar(128) NOT NULL',
        '"signer_user_id" bigint NOT NULL',
        '"password_verified" bit NOT NULL DEFAULT TRUE',
        '"signed_at" timestamp NOT NULL',
    ]:
        assert column in text


def test_unified_signature_record_mapper_includes_bpm_review_signatures():
    text = read(SIGNATURE_RECORD_MAPPER)
    assert "FROM bpm_approval_signature_record sig" in text
    assert "WHEN sig.module_code = 'BPM' THEN 'BPM审批'" in text
    assert "WHEN sig.module_code = 'MES_FEEDBACK' THEN '报工审批'" in text
    assert "CONVERT(sig.module_code USING utf8mb4) AS source_code" in text
    assert "PASSWORD_VERIFIED" in text
