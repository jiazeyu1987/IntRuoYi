from __future__ import annotations

import argparse
import json
import subprocess
import sys
from collections import OrderedDict
from dataclasses import dataclass
from pathlib import Path

from openpyxl import load_workbook


EXCEL_SHEET_NAME = "产品明细"
EXPECTED_HEADERS = [
    "展厅ID",
    "展厅名称",
    "排序",
    "产品ID",
    "产品名称",
    "英文名称",
    "产品描述",
    "注册证名称",
    "注册证号",
    "生效时间",
    "所属公司",
    "产品来源",
]
CREATOR = "showroom-excel-restore"


@dataclass(frozen=True)
class ExpectedMapping:
    hall_code: str
    hall_name: str
    display_order: int
    product_code: str


def repo_root() -> Path:
    return Path(__file__).resolve().parents[4]


def project_root() -> Path:
    return repo_root().parent


def excel_path() -> Path:
    return project_root() / "resource" / "展厅产品与描述清单.xlsx"


def normalize_text(value: object) -> str:
    if value is None:
        return ""
    return str(value).strip()


def load_expected_mappings(path: Path) -> list[ExpectedMapping]:
    workbook = load_workbook(path, data_only=True)
    if EXCEL_SHEET_NAME not in workbook.sheetnames:
        raise RuntimeError(f"SHOWROOM_EXCEL_INVALID: missing sheet {EXCEL_SHEET_NAME}")
    sheet = workbook[EXCEL_SHEET_NAME]
    headers = [normalize_text(cell.value) for cell in sheet[1]]
    if headers != EXPECTED_HEADERS:
        raise RuntimeError(f"SHOWROOM_EXCEL_INVALID: unexpected headers {headers}")

    mappings: list[ExpectedMapping] = []
    hall_sort_guard: dict[str, set[int]] = {}
    for row_index, row in enumerate(sheet.iter_rows(min_row=2, values_only=True), start=2):
        if not any(row):
            continue
        hall_code = normalize_text(row[0])
        hall_name = normalize_text(row[1])
        sort_text = normalize_text(row[2])
        product_code = normalize_text(row[3])
        if not hall_code or not hall_name or not sort_text or not product_code:
            raise RuntimeError(f"SHOWROOM_EXCEL_INVALID: required column missing at row {row_index}")
        try:
            display_order = int(float(sort_text))
        except ValueError as exc:
            raise RuntimeError(
                f"SHOWROOM_EXCEL_INVALID: display order is not numeric at row {row_index}"
            ) from exc
        hall_sort_guard.setdefault(hall_code, set())
        if display_order in hall_sort_guard[hall_code]:
            raise RuntimeError(
                f"SHOWROOM_EXCEL_INVALID: duplicate display order {display_order} in hall {hall_code}"
            )
        hall_sort_guard[hall_code].add(display_order)
        mappings.append(
            ExpectedMapping(
                hall_code=hall_code,
                hall_name=hall_name,
                display_order=display_order,
                product_code=product_code,
            )
        )
    return mappings


def docker_mysql(query: str, *, stdin_sql: str | None = None) -> str:
    command = [
        "docker",
        "exec",
        *([] if stdin_sql is None else ["-i"]),
        "int-ruoyi-mysql",
        "mysql",
        "--default-character-set=utf8mb4",
        "-uroot",
        "-p123456",
        "-D",
        "ruoyi-vue-pro",
        "-N",
    ]
    if stdin_sql is None:
        command.extend(["-e", query])
    completed = subprocess.run(
        command,
        input=stdin_sql,
        capture_output=True,
        text=True,
        encoding="utf-8",
    )
    if completed.returncode != 0:
        stderr = "\n".join(
            line for line in completed.stderr.splitlines() if "Using a password" not in line
        ).strip()
        raise RuntimeError(stderr or completed.stdout.strip() or "mysql command failed")
    return completed.stdout


def parse_tsv(output: str, expected_columns: int) -> list[list[str]]:
    rows: list[list[str]] = []
    for raw_line in output.splitlines():
        line = raw_line.strip()
        if not line:
            continue
        parts = line.split("\t")
        if len(parts) != expected_columns:
            raise RuntimeError(f"Unexpected mysql row shape: {parts}")
        rows.append(parts)
    return rows


def load_db_halls() -> OrderedDict[str, tuple[int, str]]:
    query = (
        "SELECT id, hall_code, name "
        "FROM showroom_hall WHERE deleted = 0 ORDER BY display_order, id;"
    )
    halls = OrderedDict()
    for row in parse_tsv(docker_mysql(query), 3):
        hall_id, hall_code, hall_name = row
        halls[hall_code] = (int(hall_id), hall_name)
    return halls


def load_db_products() -> dict[str, int]:
    query = "SELECT product_code, id FROM showroom_product WHERE deleted = 0 ORDER BY id;"
    return {product_code: int(product_id) for product_code, product_id in parse_tsv(docker_mysql(query), 2)}


def load_current_mappings() -> list[tuple[str, str, int, int]]:
    query = (
        "SELECT h.hall_code, p.product_code, hp.display_order, p.id "
        "FROM showroom_hall_product hp "
        "JOIN showroom_hall h ON h.id = hp.hall_id "
        "JOIN showroom_product p ON p.id = hp.product_id "
        "WHERE hp.deleted = 0 AND h.deleted = 0 AND p.deleted = 0 "
        "ORDER BY h.display_order, hp.display_order, hp.id;"
    )
    rows = []
    for hall_code, product_code, display_order, product_id in parse_tsv(docker_mysql(query), 4):
        rows.append((hall_code, product_code, int(display_order), int(product_id)))
    return rows


def build_expected_rows(
    expected_mappings: list[ExpectedMapping],
    halls: OrderedDict[str, tuple[int, str]],
    products: dict[str, int],
) -> list[tuple[int, int, int]]:
    missing_halls: list[str] = []
    hall_name_mismatches: list[str] = []
    missing_products: list[str] = []
    rows: list[tuple[int, int, int]] = []
    for mapping in expected_mappings:
        hall = halls.get(mapping.hall_code)
        if hall is None:
            missing_halls.append(mapping.hall_code)
            continue
        hall_id, hall_name = hall
        if hall_name != mapping.hall_name:
            hall_name_mismatches.append(
                f"{mapping.hall_code}: excel={mapping.hall_name}, db={hall_name}"
            )
        product_id = products.get(mapping.product_code)
        if product_id is None:
            missing_products.append(mapping.product_code)
            continue
        rows.append((hall_id, product_id, mapping.display_order))
    if missing_halls:
        raise RuntimeError(
            "SHOWROOM_DB_BLOCKED: missing hall codes in db -> " + ", ".join(sorted(set(missing_halls)))
        )
    if hall_name_mismatches:
        raise RuntimeError(
            "SHOWROOM_DB_BLOCKED: hall name mismatches -> " + "; ".join(sorted(set(hall_name_mismatches)))
        )
    if missing_products:
        raise RuntimeError(
            "SHOWROOM_DB_BLOCKED: missing product codes in db -> "
            + ", ".join(sorted(set(missing_products)))
        )
    return rows


def summarize_by_hall(rows: list[tuple[str, str, int, int]] | list[ExpectedMapping]) -> OrderedDict[str, int]:
    summary: OrderedDict[str, int] = OrderedDict()
    if not rows:
        return summary
    first = rows[0]
    if isinstance(first, ExpectedMapping):
        for row in rows:  # type: ignore[assignment]
            summary[row.hall_code] = summary.get(row.hall_code, 0) + 1
        return summary
    for hall_code, _product_code, _display_order, _product_id in rows:  # type: ignore[misc]
        summary[hall_code] = summary.get(hall_code, 0) + 1
    return summary


def format_summary(expected_mappings: list[ExpectedMapping], current_rows: list[tuple[str, str, int, int]], products: dict[str, int]) -> str:
    expected_summary = summarize_by_hall(expected_mappings)
    current_summary = summarize_by_hall(current_rows)
    current_extra_codes = sorted(set(products) - {mapping.product_code for mapping in expected_mappings})
    current_mapped_product_codes = [product_code for _hall_code, product_code, _order, _product_id in current_rows]
    payload = {
        "excel_count": len(expected_mappings),
        "excel_hall_distribution": expected_summary,
        "db_product_count": len(products),
        "db_hall_mapping_count": len(current_rows),
        "db_hall_distribution": current_summary,
        "db_mapped_product_codes_sample": current_mapped_product_codes[:12],
        "db_extra_product_code_count": len(current_extra_codes),
        "db_extra_product_code_sample": current_extra_codes[:12],
    }
    return json.dumps(payload, ensure_ascii=False, indent=2)


def compare_rows(
    expected_mappings: list[ExpectedMapping],
    expected_rows: list[tuple[int, int, int]],
    current_rows: list[tuple[str, str, int, int]],
    halls: OrderedDict[str, tuple[int, str]],
    products: dict[str, int],
) -> tuple[bool, str]:
    expected_keys = {
        (mapping.hall_code, mapping.product_code, mapping.display_order)
        for mapping in expected_mappings
    }
    current_keys = {
        (hall_code, product_code, display_order)
        for hall_code, product_code, display_order, _product_id in current_rows
    }
    if expected_keys == current_keys and len(expected_rows) == len(current_rows):
        return True, format_summary(expected_mappings, current_rows, products)
    extra = sorted(current_keys - expected_keys)[:10]
    missing = sorted(expected_keys - current_keys)[:10]
    detail = {
        "summary": json.loads(format_summary(expected_mappings, current_rows, products)),
        "missing_sample": missing,
        "extra_sample": extra,
    }
    return False, json.dumps(detail, ensure_ascii=False, indent=2)


def build_apply_sql(expected_rows: list[tuple[int, int, int]]) -> str:
    values = ",\n".join(
        f"  ({hall_id}, {product_id}, {display_order}, '{CREATOR}', NOW(), '{CREATOR}', NOW(), b'0', 0)"
        for hall_id, product_id, display_order in expected_rows
    )
    return (
        "START TRANSACTION;\n"
        "DELETE FROM showroom_hall_product;\n"
        "INSERT INTO showroom_hall_product "
        "(hall_id, product_id, display_order, creator, create_time, updater, update_time, deleted, tenant_id)\n"
        "VALUES\n"
        f"{values}\n"
        ";\n"
        "COMMIT;\n"
    )


def run_verify(expected_mappings: list[ExpectedMapping]) -> int:
    halls = load_db_halls()
    products = load_db_products()
    expected_rows = build_expected_rows(expected_mappings, halls, products)
    current_rows = load_current_mappings()
    match, detail = compare_rows(expected_mappings, expected_rows, current_rows, halls, products)
    print(detail)
    return 0 if match else 1


def run_apply(expected_mappings: list[ExpectedMapping]) -> int:
    halls = load_db_halls()
    products = load_db_products()
    expected_rows = build_expected_rows(expected_mappings, halls, products)
    sql = build_apply_sql(expected_rows)
    docker_mysql("", stdin_sql=sql)
    current_rows = load_current_mappings()
    match, detail = compare_rows(expected_mappings, expected_rows, current_rows, halls, products)
    print(detail)
    return 0 if match else 1


def main() -> int:
    parser = argparse.ArgumentParser(description="Verify or restore showroom hall-product mappings from Excel.")
    parser.add_argument("--mode", choices=("verify", "apply"), required=True)
    args = parser.parse_args()

    expected_mappings = load_expected_mappings(excel_path())
    if args.mode == "verify":
        return run_verify(expected_mappings)
    return run_apply(expected_mappings)


if __name__ == "__main__":
    sys.exit(main())
