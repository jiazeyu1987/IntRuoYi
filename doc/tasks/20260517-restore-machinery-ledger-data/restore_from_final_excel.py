from __future__ import annotations

from collections import OrderedDict
from dataclasses import dataclass, field
from datetime import datetime
from decimal import Decimal
from pathlib import Path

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
    "autocommit": False,
}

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
DEFAULT_WORKSHOP_CODE = "AUTO-WSHOP"
DEFAULT_TYPE_CODE = "DEFAULT-MACHINERY-TYPE"
DEFAULT_TYPE_NAME = "默认设备类型"
DEFAULT_TYPE_PARENT_ID = 0
DEFAULT_STATUS = 2
ENABLE_STATUS = 0
TENANT_ID = 1
DAY_HOURS = Decimal("10.5")
PLACEHOLDER_CODE = "/"
OPERATOR = "codex"
RESTORE_PROCESS_CODE_PREFIX = "RESTORE-PROC-20260517-"


def cell_text(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def decimal_text(value, field_name: str, row_no: int) -> Decimal:
    raw = cell_text(value)
    if not raw:
        raise ValueError(f"Excel 第 {row_no} 行{field_name}不能为空")
    try:
        parsed = Decimal(raw)
    except Exception as exc:  # noqa: BLE001
        raise ValueError(f"Excel 第 {row_no} 行{field_name}不是有效数值: {raw}") from exc
    if parsed <= 0:
        raise ValueError(f"Excel 第 {row_no} 行{field_name}必须大于 0")
    return parsed


@dataclass
class DeviceRow:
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
    device_names: set[str] = field(default_factory=set)
    process_names: set[str] = field(default_factory=set)
    standard_capacities: set[Decimal] = field(default_factory=set)

    def add(self, row: DeviceRow) -> None:
        self.device_names.add(row.device_name)
        self.process_names.add(row.process_name)
        self.standard_capacities.add(row.standard_hourly_capacity)
        if len(self.device_names) > 1:
            raise ValueError(
                f"设备编码 {self.code} 在 Excel 中对应多个设备名称: {', '.join(sorted(self.device_names))}"
            )

    @property
    def device_name(self) -> str:
        return next(iter(self.device_names))

    @property
    def has_single_process_and_capacity(self) -> bool:
        return len(self.process_names) == 1 and len(self.standard_capacities) == 1

    @property
    def summary_process_name(self) -> str | None:
        if not self.has_single_process_and_capacity:
            return None
        return next(iter(self.process_names))

    @property
    def summary_capacity(self) -> Decimal | None:
        if not self.has_single_process_and_capacity:
            return None
        return next(iter(self.standard_capacities))


def parse_excel() -> tuple[list[DeviceRow], OrderedDict[str, DeviceAggregate], int]:
    workbook = openpyxl.load_workbook(EXCEL_PATH, data_only=True)
    sheet = workbook[SHEET_NAME]

    headers = [cell_text(sheet.cell(row=1, column=index).value) for index in range(1, len(EXPECTED_HEADERS) + 1)]
    if headers != EXPECTED_HEADERS:
        raise ValueError(f"Excel 表头不符合预期: {headers}")

    rows: list[DeviceRow] = []
    aggregates: OrderedDict[str, DeviceAggregate] = OrderedDict()
    current_line_name = ""
    ignored_placeholder_rows = 0

    for row_no in range(2, sheet.max_row + 1):
        line_name_raw = cell_text(sheet.cell(row=row_no, column=1).value)
        if line_name_raw:
            current_line_name = line_name_raw

        machinery_code = cell_text(sheet.cell(row=row_no, column=3).value)
        process_name = cell_text(sheet.cell(row=row_no, column=4).value)
        device_name = cell_text(sheet.cell(row=row_no, column=5).value)

        if not any(
            [
                line_name_raw,
                machinery_code,
                process_name,
                device_name,
                cell_text(sheet.cell(row=row_no, column=6).value),
                cell_text(sheet.cell(row=row_no, column=7).value),
            ]
        ):
            continue

        if not machinery_code:
            continue
        if machinery_code == PLACEHOLDER_CODE:
            ignored_placeholder_rows += 1
            continue
        if not current_line_name:
            raise ValueError(f"Excel 第 {row_no} 行缺少产线名称分组值")
        if not process_name:
            raise ValueError(f"Excel 第 {row_no} 行工序名称不能为空")
        if not device_name:
            raise ValueError(f"Excel 第 {row_no} 行设备名称不能为空")

        device_quantity = decimal_text(sheet.cell(row=row_no, column=6).value, "设备数量", row_no)
        daily_capacity = decimal_text(sheet.cell(row=row_no, column=7).value, "10.5小时日产能", row_no)
        standard_capacity = (daily_capacity / DAY_HOURS / device_quantity).quantize(Decimal("0.000001"))

        device_row = DeviceRow(
            source_row_no=row_no,
            line_name=current_line_name,
            machinery_code=machinery_code,
            process_name=process_name,
            device_name=device_name,
            device_quantity=device_quantity,
            ten_half_hour_daily_capacity=daily_capacity,
            standard_hourly_capacity=standard_capacity,
        )
        rows.append(device_row)
        aggregate = aggregates.setdefault(machinery_code, DeviceAggregate(machinery_code))
        aggregate.add(device_row)

    return rows, aggregates, ignored_placeholder_rows


def restore() -> dict:
    rows, aggregates, ignored_placeholder_rows = parse_excel()
    process_names = sorted({row.process_name for row in rows})
    now = datetime.now().strftime("%Y-%m-%d %H:%M:%S")

    connection = pymysql.connect(**DB_CONFIG)
    try:
        with connection.cursor() as cursor:
            cursor.execute("SELECT id FROM mes_md_workshop WHERE code = %s AND deleted = b'0' LIMIT 1", (DEFAULT_WORKSHOP_CODE,))
            workshop_row = cursor.fetchone()
            if workshop_row is None:
                raise ValueError(f"默认车间 {DEFAULT_WORKSHOP_CODE} 不存在")
            workshop_id = workshop_row[0]

            cursor.execute(
                "SELECT id FROM mes_dv_machinery_type WHERE code = %s AND deleted = b'0' LIMIT 1",
                (DEFAULT_TYPE_CODE,),
            )
            machinery_type_row = cursor.fetchone()
            if machinery_type_row is None:
                cursor.execute(
                    """
                    INSERT INTO mes_dv_machinery_type
                    (code, name, parent_id, status, sort, remark, creator, create_time, updater, update_time, deleted, tenant_id)
                    VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, b'0', %s)
                    """,
                    (
                        DEFAULT_TYPE_CODE,
                        DEFAULT_TYPE_NAME,
                        DEFAULT_TYPE_PARENT_ID,
                        ENABLE_STATUS,
                        1,
                        "Restored from final balloon machinery sheet",
                        OPERATOR,
                        now,
                        OPERATOR,
                        now,
                        TENANT_ID,
                    ),
                )
                machinery_type_id = cursor.lastrowid
            else:
                machinery_type_id = machinery_type_row[0]

            if process_names:
                placeholders = ", ".join(["%s"] * len(process_names))
                cursor.execute(
                    f"""
                    SELECT id, name FROM mes_pro_process
                    WHERE deleted = b'0' AND status = %s AND name IN ({placeholders})
                    """,
                    [ENABLE_STATUS, *process_names],
                )
                process_rows = cursor.fetchall()
            else:
                process_rows = []

            process_id_by_name: dict[str, int] = {}
            for process_id, process_name in process_rows:
                if process_name in process_id_by_name:
                    raise ValueError(f"启用工序中存在重名记录: {process_name}")
                process_id_by_name[process_name] = process_id

            missing_process_names = sorted(set(process_names) - set(process_id_by_name))
            created_processes: list[tuple[str, str]] = []
            for index, process_name in enumerate(missing_process_names, start=1):
                process_code = f"{RESTORE_PROCESS_CODE_PREFIX}{index:02d}"
                cursor.execute(
                    """
                    INSERT INTO mes_pro_process
                    (code, name, attention, status, remark, creator, create_time, updater, update_time, deleted, tenant_id)
                    VALUES (%s, %s, NULL, %s, %s, %s, %s, %s, %s, b'0', %s)
                    """,
                    (
                        process_code,
                        process_name,
                        ENABLE_STATUS,
                        "Restored for machinery ledger data recovery",
                        OPERATOR,
                        now,
                        OPERATOR,
                        now,
                        TENANT_ID,
                    ),
                )
                process_id_by_name[process_name] = cursor.lastrowid
                created_processes.append((process_code, process_name))

            cursor.execute("DELETE FROM mes_dv_machinery_process WHERE tenant_id = %s", (TENANT_ID,))
            deleted_process_count = cursor.rowcount
            cursor.execute("DELETE FROM mes_dv_machinery WHERE tenant_id = %s", (TENANT_ID,))
            deleted_machinery_count = cursor.rowcount

            machinery_id_by_code: dict[str, int] = {}
            for code, aggregate in aggregates.items():
                cursor.execute(
                    """
                    INSERT INTO mes_dv_machinery
                    (code, name, brand, specification, machinery_type_id, workshop_id, process_name,
                     standard_hourly_capacity, status, last_mainten_time, last_check_time, remark,
                     creator, create_time, updater, update_time, deleted, tenant_id)
                    VALUES (%s, %s, NULL, NULL, %s, %s, %s, %s, %s, NULL, NULL, NULL,
                            %s, %s, %s, %s, b'0', %s)
                    """,
                    (
                        code,
                        aggregate.device_name,
                        machinery_type_id,
                        workshop_id,
                        aggregate.summary_process_name,
                        str(aggregate.summary_capacity) if aggregate.summary_capacity is not None else None,
                        DEFAULT_STATUS,
                        OPERATOR,
                        now,
                        OPERATOR,
                        now,
                        TENANT_ID,
                    ),
                )
                machinery_id_by_code[code] = cursor.lastrowid

            for row in rows:
                cursor.execute(
                    """
                    INSERT INTO mes_dv_machinery_process
                    (machinery_id, process_id, machinery_code, line_name, process_name, device_name,
                     device_quantity, ten_half_hour_daily_capacity, standard_hourly_capacity, source_row_no,
                     remark, creator, create_time, updater, update_time, deleted, tenant_id)
                    VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s,
                            NULL, %s, %s, %s, %s, b'0', %s)
                    """,
                    (
                        machinery_id_by_code[row.machinery_code],
                        process_id_by_name[row.process_name],
                        row.machinery_code,
                        row.line_name,
                        row.process_name,
                        row.device_name,
                        str(row.device_quantity),
                        str(row.ten_half_hour_daily_capacity),
                        str(row.standard_hourly_capacity),
                        row.source_row_no,
                        OPERATOR,
                        now,
                        OPERATOR,
                        now,
                        TENANT_ID,
                    ),
                )

        connection.commit()
    except Exception:
        connection.rollback()
        raise
    finally:
        connection.close()

    return {
        "excel_path": str(EXCEL_PATH),
        "ignored_placeholder_rows": ignored_placeholder_rows,
        "machinery_count": len(aggregates),
        "process_detail_count": len(rows),
        "deleted_machinery_count": deleted_machinery_count,
        "deleted_process_count": deleted_process_count,
        "created_process_count": len(created_processes),
    }


if __name__ == "__main__":
    result = restore()
    for key, value in result.items():
        print(f"{key}={value}")
