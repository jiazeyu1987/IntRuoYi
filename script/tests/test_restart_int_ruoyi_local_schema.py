from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]


def test_local_restart_applies_dcc_tenant_scoped_code_index_migration() -> None:
    script_path = REPO_ROOT / "script" / "deploy" / "restart-int-ruoyi-local.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "20260530_dcc_tenant_scoped_code_indexes.sql" in text
    assert "uk_dcc_file_category_tenant_code" in text
    assert "uk_dcc_approval_position_tenant_code" in text
    assert "ProbeSql" in text


def test_local_restart_repairs_system_nas_menu_titles() -> None:
    script_path = REPO_ROOT / "script" / "deploy" / "restart-int-ruoyi-local.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "20260520_system_nas_management_menu.sql" in text
    assert "System NAS management menu titles" in text
    assert "`name` = 'NAS 管理'" in text
    assert "`name` = 'NAS 配置查询'" in text
    assert "`name` = 'NAS 配置保存'" in text
    assert "`name` = 'NAS 连接测试'" in text
    assert "`id` IN (5900, 5901, 5902, 5903)" in text


def test_local_restart_reads_persistent_dcc_download_encryption_env() -> None:
    script_path = REPO_ROOT / "script" / "deploy" / "restart-int-ruoyi-local.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "function Import-PersistentEnvironmentVariable" in text
    assert "[System.EnvironmentVariableTarget]::User" in text
    assert "[System.EnvironmentVariableTarget]::Machine" in text
    assert "Import-PersistentEnvironmentVariable $Name" in text
