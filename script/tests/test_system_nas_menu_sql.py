from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]


def test_system_nas_management_menu_sql_declares_page_and_permissions() -> None:
    sql_path = REPO_ROOT / "sql" / "mysql" / "20260520_system_nas_management_menu.sql"
    text = sql_path.read_text(encoding="utf-8")

    required_snippets = [
        "SET NAMES utf8mb4;",
        "NAS管理",
        "system/nas/index",
        "SystemNasManagement",
        "infra:nas:query",
        "infra:nas:update",
        "infra:nas:test",
        "parent_id`, `path`",
        "ON DUPLICATE KEY UPDATE",
        "ensure_system_nas_management_tenant_package_menus",
        "system_tenant_package",
        "JSON_VALID(`package`.`menu_ids`)",
        "JSON_CONTAINS(`package`.`menu_ids`, CAST('1' AS JSON), '$')",
        "system_role_menu",
        "tenant_admin",
    ]

    for snippet in required_snippets:
        assert snippet in text
