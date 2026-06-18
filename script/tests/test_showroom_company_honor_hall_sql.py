from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SQL_PATH = REPO_ROOT / "sql" / "showroom" / "20260616_showroom_company_honor_hall.sql"


def read_sql() -> str:
    assert SQL_PATH.exists()
    return SQL_PATH.read_text(encoding="utf-8")


def test_company_honor_hall_script_has_target_tenant_guard() -> None:
    text = read_sql()

    assert text.startswith(
        "-- release-migration: allowedEnvironments=test,backup,prod; "
        "dependsOn=20260613_showroom_award_and_hall_item_schema; type=data; riskLevel=medium"
    )
    assert "SET @showroom_company_honor_target_tenant_id = IFNULL(@showroom_company_honor_target_tenant_id, 0);" in text
    assert text.count("@showroom_company_honor_target_tenant_id = 0") >= 4
    assert text.count("`tenant_id` = @showroom_company_honor_target_tenant_id") >= 3
    assert "FROM `showroom_award`" in text
    assert "`current_revision_id` IS NOT NULL" in text
    assert "SIGNAL SQLSTATE '45000'" in text
    assert "SHOWROOM_ENTERPRISE_HONOR_AWARD_MISSING" in text


def test_company_honor_hall_script_upserts_canonical_hall() -> None:
    text = read_sql()

    required_snippets = [
        "UPDATE `showroom_hall` h",
        "WHERE h.`hall_code` = 'company_honor'",
        "INSERT INTO `showroom_hall`",
        "SELECT 'company_honor'",
        "'企业荣誉展柜'",
        "'Corporate Honors Showcase'",
        "'集中呈现企业在产品创新、质量管理、品牌影响力、行业认可和社会责任等方面获得的荣誉奖项，完整承载从 Excel 奖项页签导入的奖项信息，展示公司长期积累的专业实力、合规能力与市场信任。'",
        "'A curated showcase of the company''s honors across product innovation, quality management, brand influence, industry recognition, and social responsibility. It presents every award imported from the Excel Awards sheet, highlighting sustained expertise, compliance strength, and market trust.'",
        "LEFT JOIN `showroom_hall` h",
        "AND h.`hall_code` = 'company_honor'",
        "WHERE h.`id` IS NULL",
    ]
    for snippet in required_snippets:
        assert snippet in text


def test_company_honor_hall_script_keeps_awards_only_in_honor_hall() -> None:
    text = read_sql()

    required_snippets = [
        "DELETE hp",
        "FROM `showroom_hall_product` hp",
        "DELETE hi",
        "FROM `showroom_hall_item` hi",
        "WHERE hi.`item_type` = 'AWARD'",
        "AND h.`hall_code` <> 'company_honor'",
        "INSERT INTO `showroom_hall_item`",
        "'AWARD'",
        "ROW_NUMBER() OVER (PARTITION BY h.`tenant_id` ORDER BY a.`id`) AS `display_order`",
    ]
    for snippet in required_snippets:
        assert snippet in text


def test_company_honor_hall_script_rebuilds_complete_layout_with_temp_tables() -> None:
    text = read_sql()

    required_snippets = [
        "DROP TEMPORARY TABLE IF EXISTS `tmp_showroom_company_honor_awards`",
        "CREATE TEMPORARY TABLE `tmp_showroom_company_honor_awards` AS",
        "DROP TEMPORARY TABLE IF EXISTS `tmp_showroom_company_honor_layout`",
        "CREATE TEMPORARY TABLE `tmp_showroom_company_honor_layout` AS",
        "`layout_x`",
        "`layout_y`",
        "`layout_width`",
        "`layout_height`",
        "DROP TEMPORARY TABLE IF EXISTS `tmp_showroom_company_honor_layout`;",
        "DROP TEMPORARY TABLE IF EXISTS `tmp_showroom_company_honor_awards`;",
    ]
    for snippet in required_snippets:
        assert snippet in text


def test_company_honor_hall_script_does_not_touch_system_or_file_tables() -> None:
    text = read_sql()

    forbidden_snippets = [
        "`system_",
        "`infra_file",
        "`bpm_",
        "`ai_",
        "TRUNCATE",
        "DROP TABLE `showroom_",
    ]
    for snippet in forbidden_snippets:
        assert snippet not in text
