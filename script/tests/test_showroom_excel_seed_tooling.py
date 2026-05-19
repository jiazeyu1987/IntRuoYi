from __future__ import annotations

import subprocess
import sys
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]


def find_showroom_workbook() -> Path:
    resource_dir = REPO_ROOT.parent / "resource"
    candidates = [path for path in resource_dir.iterdir() if path.suffix.lower() == ".xlsx"]
    for candidate in candidates:
        if candidate.stat().st_size == 35013:
            return candidate
    raise FileNotFoundError("showroom workbook not found")


def test_showroom_excel_seed_script_matches_committed_sql() -> None:
    workbook = find_showroom_workbook()
    script = REPO_ROOT / "sql" / "showroom" / "scripts" / "generate_showroom_excel_seed.py"
    committed_sql = REPO_ROOT / "sql" / "showroom" / "20260519_showroom_excel_seed.sql"

    temp_sql = Path(__file__).with_name("tmp_showroom_seed.sql")
    try:
        subprocess.run(
            [sys.executable, "-X", "utf8", str(script), "--input", str(workbook), "--output", str(temp_sql)],
            check=True,
            cwd=REPO_ROOT,
        )
        assert temp_sql.read_text(encoding="utf-8") == committed_sql.read_text(encoding="utf-8")
    finally:
        if temp_sql.exists():
            temp_sql.unlink()

