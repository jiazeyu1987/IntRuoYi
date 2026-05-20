from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]


def test_showroom_v1_schema_declares_required_business_tables_only() -> None:
    schema_path = REPO_ROOT / "sql" / "showroom" / "20260519_showroom_v1_schema.sql"
    text = schema_path.read_text(encoding="utf-8")

    required_tables = [
        "showroom_company",
        "showroom_company_revision",
        "showroom_product",
        "showroom_product_revision",
        "showroom_product_revision_relation",
        "showroom_hall",
        "showroom_hall_product",
        "showroom_change_request",
        "showroom_change_request_item",
        "showroom_version_audit",
        "showroom_field_assignment",
        "showroom_product_comment",
        "showroom_narration_version",
        "showroom_preview_asset_version",
    ]

    for table in required_tables:
        assert f"CREATE TABLE IF NOT EXISTS `{table}`" in text

    assert "CREATE TABLE IF NOT EXISTS `system_notify_" not in text
    assert "CREATE TABLE IF NOT EXISTS `bpm_" not in text
    assert "CREATE TABLE IF NOT EXISTS `infra_file" not in text
    assert "CREATE TABLE IF NOT EXISTS `ai_knowledge" not in text


def test_showroom_v1_schema_keeps_foundation_constraints() -> None:
    schema_path = REPO_ROOT / "sql" / "showroom" / "20260519_showroom_v1_schema.sql"
    text = schema_path.read_text(encoding="utf-8")

    assert "UNIQUE KEY `uk_showroom_hall_product` (`hall_id`, `product_id`)" in text
    assert "KEY `idx_showroom_change_request_process` (`process_instance_id`)" in text
    assert "`notify_message_id` bigint NOT NULL" in text
    assert "`name_cn` varchar(255) DEFAULT NULL" in text
    assert "`name_en` varchar(255) DEFAULT NULL" in text
    assert "`cover_image` text DEFAULT NULL" in text
    assert "`registration_certificate` text DEFAULT NULL" in text
    assert "`clinical_effect` text DEFAULT NULL" in text
    assert "`fim_status` varchar(64) DEFAULT NULL" in text
    assert "`voice` varchar(64) DEFAULT NULL" in text
    assert "`submitter_dept_id` bigint DEFAULT NULL" in text


def test_showroom_menu_seed_declares_manageable_backoffice_tabs() -> None:
    seed_path = REPO_ROOT / "sql" / "showroom" / "20260519_showroom_menu_seed.sql"
    text = seed_path.read_text(encoding="utf-8")

    required_snippets = [
        "INSERT INTO `system_menu`",
        "'展厅'",
        "'showroom'",
        "'展厅公司'",
        "'产品管理'",
        "'展厅管理'",
        "'审批中心'",
        "'版本历史'",
        "'补充指派'",
        "'产品讨论'",
        "'讲解工作台'",
        "'showroom-admin/index'",
        "'ShowroomAdminCompany'",
        "'ShowroomAdminProduct'",
        "'ShowroomAdminHall'",
        "'ShowroomAdminApproval'",
        "'ShowroomAdminHistory'",
        "'ShowroomAdminAssignment'",
        "'ShowroomAdminDiscussion'",
        "'ShowroomAdminNarration'",
    ]

    for snippet in required_snippets:
        assert snippet in text

    assert "INSERT INTO system_role_menu" not in text
    assert "'display/screen/home'" not in text
