from pathlib import Path
import runpy


REPO_ROOT = Path(__file__).resolve().parents[4]
SCRIPT_PATH = REPO_ROOT / "script" / "tests" / "check_dcc_approval_task_names.py"

runpy.run_path(str(SCRIPT_PATH), run_name="__main__")
