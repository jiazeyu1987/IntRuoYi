from __future__ import annotations

from collections import Counter, OrderedDict
from dataclasses import dataclass, field
from decimal import Decimal
from pathlib import Path
import json

import openpyxl
import pymysql


EXCEL_PATH = Path(r"D:\ocr2\resource\球囊扩张导管工序(1).xlsx")
SHEET_NAME = "Sheet1"
DB_CONFIG = {
    "host": "127.0.0.1",
    "port": 23306,
    "user": "root",
    "password": "123456",
    "database": "ruoyi-vue-pro",
    "charset": "utf8mb4",
    "autocommit": True,
}
TENANT_ID = 1
PLACEHOLDER_CODE = "/"
DAY_HOURS = Decimal("10.5")
EXPECTED_HEADERS = [
    "产品名称",
    "物料编码",
    "设备编码",
    "工序名称",
    "设备名称",
    "设备数量",
    "10.5小时日产能",
    "人工",
]


def text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def to_decimal(value, field_name: str, row_no: int) -> Decimal:
    raw = text(value)
    if not raw:
        raise ValueError(f"Excel 第 {row_no} 行{field_name}不能为空")
    parsed = Decimal(raw)
    if parsed <= 0:
        raise ValueError(f"Excel 第 {row_no} 行{field_name}必须大于 0")
    return parsed


def normalize_decimal(value: Decimal | str | None) -> str | None:
    if value is None:
        return None
    if not isinstance(value, Decimal):
        value = Decimal(str(value))
    return str(value.quantize(Decimal("0.000001")))


@dataclass
class ExcelDetailRow:
    source_row_no: int
    line_name: str
    machinery_code: str
    process_name: str
    device_name: str
    device_quantity: Decimal
    ten_half_hour_daily_capacity: Decimal
    standard_hourly_capacity: Decimal


@dataclass
class DeviceAggregate:
    code: str
    names: set[str] = field(default_factory=set)
    processes: set[str] = field(default_factory=set)
    capacities: set[str] = field(default_factory=set)

    def add(self, row: ExcelDetailRow) -> None:
        self.names.add(row.device_name)
        self.processes.add(row.process_name)
        self.capacities.add(normalize_decimal(row.standard_hourly_capacity))
        if len(self.names) > 1:
            raise ValueError(f"设备编码 {self.code} 对应多个设备名称: {sorted(self.names)}")

    @property
    def device_name(self) -> str:
        return next(iter(self.names))

    @property
    def summary_process_name(self) -> str | None:
        if len(self.processes) == 1 and len(self.capacities) == 1:
            return next(iter(self.processes))
        return None

    @property
    def summary_capacity(self) -> str | None:
        if len(self.processes) == 1 and len(self.capacities) == 1:
            return next(iter(self.capacities))
        return None


def parse_excel() -> tuple[list[ExcelDetailRow], OrderedDict[str, DeviceAggregate], int]:
    workbook = openpyxl.load_workbook(EXCEL_PATH, data_only=True)
    sheet = workbook[SHEET_NAME]

    headers = [text(sheet.cell(row=1, column=column).value) for column in range(1, len(EXPECTED_HEADERS) + 1)]
    if headers != EXPECTED_HEADERS:
        raise ValueError(f"Excel 表头不符合预期: {headers}")

    details: list[ExcelDetailRow] = []
    aggregates: OrderedDict[str, DeviceAggregate] = OrderedDict()
    current_line_name = ""
    ignored_placeholder_rows = 0

    for row_no in range(2, sheet.max_row + 1):
        line_name_raw = text(sheet.cell(row=row_no, column=1).value)
        if line_name_raw:
            current_line_name = line_name_raw

        machinery_code = text(sheet.cell(row=row_no, column=3).value)
        process_name = text(sheet.cell(row=row_no, column=4).value)
        device_name = text(sheet.cell(row=row_no, column=5).value)

        if not any(
            [
                line_name_raw,
                machinery_code,
                process_name,
                device_name,
                text(sheet.cell(row=row_no, column=6).value),
                text(sheet.cell(row=row_no, column=7).value),
            ]
        ):
            continue
        if not machinery_code:
            continue
        if machinery_code == PLACEHOLDER_CODE:
            ignored_placeholder_rows += 1
            continue

        device_quantity = to_decimal(sheet.cell(row=row_no, column=6).value, "设备数量", row_no)
        daily_capacity = to_decimal(sheet.cell(row=row_no, column=7).value, "10.5小时日产能", row_no)
        standard_capacity = (daily_capacity / DAY_HOURS / device_quantity).quantize(Decimal("0.000001"))
        row = ExcelDetailRow(
            source_row_no=row_no,
            line_name=current_line_name,
            machinery_code=machinery_code,
            process_name=process_name,
            device_name=device_name,
            device_quantity=device_quantity,
            ten_half_hour_daily_capacity=daily_capacity,
            standard_hourly_capacity=standard_capacity,
        )
        details.append(row)
        aggregate = aggregates.setdefault(machinery_code, DeviceAggregate(machinery_code))
        aggregate.add(row)

    return details, aggregates, ignored_placeholder_rows


def read_db() -> tuple[list[dict], list[dict]]:
    connection = pymysql.connect(**DB_CONFIG)
    try:
        with connection.cursor() as cursor:
            cursor.execute(
                """
                SELECT code, name, process_name, standard_hourly_capacity
                FROM mes_dv_machinery
                WHERE tenant_id = %s AND deleted = b'0'
                ORDER BY code
                """,
                (TENANT_ID,),
            )
            machinery_rows = [
                {
                    "code": row[0],
                    "name": row[1],
                    "process_name": row[2],
                    "standard_hourly_capacity": normalize_decimal(row[3]) if row[3] is not None else None,
                }
                for row in cursor.fetchall()
            ]

            cursor.execute(
                """
                SELECT machinery_code, line_name, process_name, device_name,
                       device_quantity, ten_half_hour_daily_capacity, standard_hourly_capacity, source_row_no
                FROM mes_dv_machinery_process
                WHERE tenant_id = %s AND deleted = b'0'
                ORDER BY machinery_code, source_row_no, id
                """,
                (TENANT_ID,),
            )
            process_rows = [
                {
                    "machinery_code": row[0],
                    "line_name": row[1],
                    "process_name": row[2],
                    "device_name": row[3],
                    "device_quantity": normalize_decimal(row[4]),
                    "ten_half_hour_daily_capacity": normalize_decimal(row[5]),
                    "standard_hourly_capacity": normalize_decimal(row[6]),
                    "source_row_no": int(row[7]) if row[7] is not None else None,
                }
                for row in cursor.fetchall()
            ]
    finally:
        connection.close()
    return machinery_rows, process_rows


def build_excel_machinery_rows(aggregates: OrderedDict[str, DeviceAggregate]) -> list[dict]:
    rows = []
    for code, aggregate in aggregates.items():
        rows.append(
            {
                "code": code,
                "name": aggregate.device_name,
                "process_name": aggregate.summary_process_name,
                "standard_hourly_capacity": aggregate.summary_capacity,
            }
        )
    return sorted(rows, key=lambda item: item["code"])


def build_excel_detail_counter(details: list[ExcelDetailRow]) -> Counter:
    return Counter(
        (
            row.machinery_code,
            row.line_name,
            row.process_name,
            row.device_name,
            normalize_decimal(row.device_quantity),
            normalize_decimal(row.ten_half_hour_daily_capacity),
            normalize_decimal(row.standard_hourly_capacity),
            row.source_row_no,
        )
        for row in details
    )


def build_db_detail_counter(rows: list[dict]) -> Counter:
    return Counter(
        (
            row["machinery_code"],
            row["line_name"],
            row["process_name"],
            row["device_name"],
            row["device_quantity"],
            row["ten_half_hour_daily_capacity"],
            row["standard_hourly_capacity"],
            row["source_row_no"],
        )
        for row in rows
    )


def main() -> None:
    excel_details, excel_aggregates, ignored_placeholder_rows = parse_excel()
    db_machinery_rows, db_process_rows = read_db()
    excel_machinery_rows = build_excel_machinery_rows(excel_aggregates)

    excel_code_set = {row["code"] for row in excel_machinery_rows}
    db_code_set = {row["code"] for row in db_machinery_rows}
    missing_codes = sorted(excel_code_set - db_code_set)
    extra_codes = sorted(db_code_set - excel_code_set)

    machinery_row_differences = []
    db_machinery_by_code = {row["code"]: row for row in db_machinery_rows}
    for excel_row in excel_machinery_rows:
        db_row = db_machinery_by_code.get(excel_row["code"])
        if db_row is None:
            continue
        if db_row != excel_row:
            machinery_row_differences.append(
                {
                    "code": excel_row["code"],
                    "excel": excel_row,
                    "db": db_row,
                }
            )

    excel_detail_counter = build_excel_detail_counter(excel_details)
    db_detail_counter = build_db_detail_counter(db_process_rows)
    detail_missing = []
    detail_extra = []
    for row_key, count in (excel_detail_counter - db_detail_counter).items():
        detail_missing.append({"row": row_key, "count": count})
    for row_key, count in (db_detail_counter - excel_detail_counter).items():
        detail_extra.append({"row": row_key, "count": count})

    result = {
        "excel": {
            "ignored_placeholder_rows": ignored_placeholder_rows,
            "unique_machinery_count": len(excel_machinery_rows),
            "detail_count": len(excel_details),
        },
        "database": {
            "unique_machinery_count": len(db_machinery_rows),
            "detail_count": len(db_process_rows),
        },
        "machinery_code_set_equal": excel_code_set == db_code_set,
        "machinery_row_equal": not machinery_row_differences and excel_code_set == db_code_set,
        "detail_row_equal": not detail_missing and not detail_extra,
        "all_equal": excel_code_set == db_code_set and not machinery_row_differences and not detail_missing and not detail_extra,
        "missing_codes": missing_codes,
        "extra_codes": extra_codes,
        "machinery_row_differences": machinery_row_differences[:20],
        "detail_missing_sample": detail_missing[:20],
        "detail_extra_sample": detail_extra[:20],
    }
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
