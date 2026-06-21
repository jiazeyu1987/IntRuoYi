from __future__ import annotations

import subprocess
import sys
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "script" / "srm" / "check_srm_w0_freeze_gate.py"
FREEZE_PACK = REPO_ROOT / "docs" / "srm" / "srm9-w0-freeze-pack.md"
LANDING_PLAN = REPO_ROOT / "docs" / "srm" / "srm9-landing-plan.md"


def run_gate(*args: str) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        [sys.executable, str(SCRIPT), *args],
        cwd=REPO_ROOT,
        text=True,
        encoding="utf-8",
        capture_output=True,
        check=False,
    )


def test_w1_is_blocked_until_master_data_freeze() -> None:
    result = run_gate("--freeze-pack", str(FREEZE_PACK), "--wave", "W1")

    assert result.returncode == 1
    assert "W1" in result.stdout
    assert "W0-01" in result.stdout
    assert "BLOCKED" in result.stdout


def test_w0_check_passes_when_freeze_pack_is_readable() -> None:
    result = run_gate("--freeze-pack", str(FREEZE_PACK), "--wave", "W0")

    assert result.returncode == 0
    assert "W0 freeze pack readable" in result.stdout


def test_w0_06_regression_baseline_is_frozen() -> None:
    result = run_gate("--freeze-pack", str(FREEZE_PACK), "--wave", "W0-06")

    assert result.returncode == 0
    assert "W0-06" in result.stdout
    assert "FROZEN" in result.stdout


def test_w3_dashboard_wave_is_blocked() -> None:
    result = run_gate("--freeze-pack", str(FREEZE_PACK), "--wave", "W3")

    assert result.returncode == 1
    assert "W3" in result.stdout
    assert "W0-03" in result.stdout
    assert "BLOCKED" in result.stdout


def test_missing_freeze_pack_fails_fast(tmp_path: Path) -> None:
    missing = tmp_path / "missing-freeze-pack.md"

    result = run_gate("--freeze-pack", str(missing), "--wave", "W1")

    assert result.returncode == 2
    assert "Freeze pack not found" in result.stderr


def test_landing_plan_ranks_all_waves_and_excel_items() -> None:
    text = LANDING_PLAN.read_text(encoding="utf-8")

    expected_wave_levels = {
        "W0": "`L4`",
        "W1": "`L1`",
        "W2": "`L2`",
        "W3": "`L1`",
        "W4": "`L1`",
        "W5": "`L1`",
        "W6": "`L0`",
    }
    for wave, level in expected_wave_levels.items():
        assert f"| {wave} " in text
        assert level in text

    for item in range(1, 13):
        assert f"`{item}`" in text

    assert "不得重复开发 `5/6`" in text
    assert "不得把受控模拟改名为真实联通" in text
