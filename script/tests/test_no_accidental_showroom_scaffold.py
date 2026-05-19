from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]


def test_repository_does_not_keep_accidental_showroom_scaffold() -> None:
    root_pom = (REPO_ROOT / "pom.xml").read_text(encoding="utf-8")
    server_pom = (REPO_ROOT / "yudao-server" / "pom.xml").read_text(encoding="utf-8")

    assert "yudao-module-showroom" not in root_pom, (
        "root pom should not keep the accidentally mixed showroom module"
    )
    assert "yudao-module-showroom" not in server_pom, (
        "server pom should not depend on the accidentally mixed showroom module"
    )
    assert not (REPO_ROOT / "yudao-module-showroom").exists(), (
        "repository should not keep the accidentally mixed showroom module directory"
    )
    assert not (REPO_ROOT / "sql" / "showroom" / "20260519_showroom_v1_schema.sql").exists(), (
        "repository should not keep the accidentally mixed showroom schema"
    )
    assert not (REPO_ROOT / "script" / "tests" / "test_showroom_sql_scripts.py").exists(), (
        "repository should not keep the accidentally mixed showroom SQL test"
    )
