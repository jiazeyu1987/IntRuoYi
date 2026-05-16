from pathlib import Path


def test_auto_schedule_demo_ps1_defaults_to_active_backend_port() -> None:
    script_path = Path(__file__).resolve().parents[1] / "shell" / "mes-auto-schedule-first-loop-demo.ps1"
    text = script_path.read_text(encoding="utf-8")

    assert "[string]$BaseUrl = 'http://127.0.0.1:48081/admin-api'" in text, (
        "demo replay script should default to the active local backend port 48081"
    )
    assert "Resolve-PreviewStartTime" in text, (
        "demo replay script should derive preview start time dynamically instead of relying only on a stale hard-coded timestamp"
    )
    assert "[string]$DbHost = '127.0.0.1'" in text
    assert "[int]$DbPort = 23306" in text
    assert "Invoke-MySqlViaPython" in text, (
        "demo replay script should support direct TCP MySQL access when docker is unavailable"
    )


def test_auto_schedule_demo_seed_sql_uses_dynamic_simulation_date() -> None:
    sql_path = (
        Path(__file__).resolve().parents[2] / "sql" / "mysql" / "mes-auto-schedule-first-loop-demo-data.sql"
    )
    text = sql_path.read_text(encoding="utf-8")

    assert "SET @sim_date = (" in text, "seed SQL should derive the schedule date from the current simulation date"
    assert "date_shift_mode_by_date_json" in text, (
        "seed SQL should update the calendar rule override so weekend simulation dates still expose a schedulable day"
    )
    assert "@sim_date_start" in text, "seed SQL should reuse a computed datetime value instead of hard-coding a historical date"
