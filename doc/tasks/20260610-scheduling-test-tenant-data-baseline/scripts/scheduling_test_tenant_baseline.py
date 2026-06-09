import argparse
import datetime as dt
import hashlib
import json
import sys
from decimal import Decimal

import pymysql


DB = {
    "host": "127.0.0.2",
    "port": 23306,
    "user": "root",
    "password": "123456",
    "database": "ruoyi-vue-pro",
    "charset": "utf8mb4",
    "cursorclass": pymysql.cursors.DictCursor,
}

SOURCE_TENANT = 1
TARGET_TENANT = 122
CREATOR = "codex-scheduling-baseline"
SOURCE_WORK_ORDER_IDS = [903200, 903245]
SOURCE_IMPORT_RECORD_IDS = [5, 6, 7]


def json_default(value):
    if isinstance(value, (dt.datetime, dt.date)):
        return value.isoformat(sep=" ")
    if isinstance(value, Decimal):
        return str(value)
    if isinstance(value, (bytes, bytearray)):
        return value.hex()
    return str(value)


def connect():
    return pymysql.connect(**DB)


def fetchone(cur, sql, args=None):
    cur.execute(sql, args or ())
    return cur.fetchone()


def fetchall(cur, sql, args=None):
    cur.execute(sql, args or ())
    return cur.fetchall()


def columns(cur, table):
    rows = fetchall(
        cur,
        """
        SELECT COLUMN_NAME
        FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = %s
        ORDER BY ORDINAL_POSITION
        """,
        (table,),
    )
    if not rows:
        raise RuntimeError(f"missing table: {table}")
    return [row["COLUMN_NAME"] for row in rows]


def insert_row(cur, table, row, exclude=("id",), overrides=None):
    overrides = overrides or {}
    data = dict(row)
    for key in exclude:
        data.pop(key, None)
    data.update(overrides)
    cols = [col for col in columns(cur, table) if col in data]
    placeholders = ", ".join(["%s"] * len(cols))
    sql = f"INSERT INTO {table} ({', '.join(cols)}) VALUES ({placeholders})"
    cur.execute(sql, [data[col] for col in cols])
    return cur.lastrowid


def now():
    return dt.datetime.now().replace(microsecond=0)


def append_remark(remark, text):
    remark = remark or ""
    if remark:
        return f"{remark}; {text}"[:500]
    return text[:500]


def map_unit_measure_id(cur, source_id):
    if source_id is None:
        return None
    source = fetchone(
        cur,
        "SELECT code, name FROM mes_md_unit_measure WHERE id=%s AND tenant_id=%s AND deleted=b'0'",
        (source_id, SOURCE_TENANT),
    )
    if not source:
        raise RuntimeError(f"source unit missing: {source_id}")
    target = fetchone(
        cur,
        """
        SELECT id FROM mes_md_unit_measure
        WHERE tenant_id=%s AND deleted=b'0' AND code=%s AND name=%s
        """,
        (TARGET_TENANT, source["code"], source["name"]),
    )
    if not target:
        raise RuntimeError(f"target unit missing: {source['code']} / {source['name']}")
    return target["id"]


def map_item_type_id(cur, source_id):
    if source_id is None:
        return None
    source = fetchone(
        cur,
        "SELECT code, name FROM mes_md_item_type WHERE id=%s AND tenant_id=%s AND deleted=b'0'",
        (source_id, SOURCE_TENANT),
    )
    if not source:
        raise RuntimeError(f"source item type missing: {source_id}")
    target = fetchone(
        cur,
        """
        SELECT id FROM mes_md_item_type
        WHERE tenant_id=%s AND deleted=b'0' AND code=%s AND name=%s
        """,
        (TARGET_TENANT, source["code"], source["name"]),
    )
    if not target:
        raise RuntimeError(f"target item type missing: {source['code']} / {source['name']}")
    return target["id"]


def get_target_item(cur, source_item_id, changes):
    source = fetchone(
        cur,
        "SELECT * FROM mes_md_item WHERE id=%s AND tenant_id=%s AND deleted=b'0'",
        (source_item_id, SOURCE_TENANT),
    )
    if not source:
        raise RuntimeError(f"source item missing: {source_item_id}")
    target = fetchone(
        cur,
        """
        SELECT id FROM mes_md_item
        WHERE tenant_id=%s AND deleted=b'0'
          AND code=%s AND COALESCE(specification, '')=COALESCE(%s, '')
        """,
        (TARGET_TENANT, source["code"], source["specification"]),
    )
    if target:
        return target["id"]
    created_at = now()
    target_id = insert_row(
        cur,
        "mes_md_item",
        source,
        overrides={
            "unit_measure_id": map_unit_measure_id(cur, source["unit_measure_id"]),
            "item_type_id": map_item_type_id(cur, source["item_type_id"]),
            "remark": append_remark(source["remark"], f"baseline copied from tenant=1 item_id={source_item_id}"),
            "creator": CREATOR,
            "create_time": created_at,
            "updater": CREATOR,
            "update_time": created_at,
            "deleted": b"\x00",
            "tenant_id": TARGET_TENANT,
        },
    )
    changes["items"].append({"source_id": source_item_id, "target_id": target_id, "code": source["code"]})
    return target_id


def get_route_by_code(cur, route_code):
    target = fetchone(
        cur,
        "SELECT id FROM mes_pro_route WHERE tenant_id=%s AND deleted=b'0' AND code=%s",
        (TARGET_TENANT, route_code),
    )
    if not target:
        raise RuntimeError(f"target route missing: {route_code}")
    return target["id"]


def get_process_by_code(cur, process_code):
    target = fetchone(
        cur,
        "SELECT id FROM mes_pro_process WHERE tenant_id=%s AND deleted=b'0' AND code=%s",
        (TARGET_TENANT, process_code),
    )
    if not target:
        raise RuntimeError(f"target process missing: {process_code}")
    return target["id"]


def get_workstation_by_code(cur, workstation_code):
    target = fetchone(
        cur,
        "SELECT id FROM mes_md_workstation WHERE tenant_id=%s AND deleted=b'0' AND code=%s",
        (TARGET_TENANT, workstation_code),
    )
    if not target:
        raise RuntimeError(f"target workstation missing: {workstation_code}")
    return target["id"]


def sync_route_products(cur, changes):
    rows = fetchall(
        cur,
        """
        SELECT rp.*, r.code AS route_code
        FROM mes_pro_route_product rp
        JOIN mes_pro_route r ON r.id=rp.route_id AND r.tenant_id=rp.tenant_id
        WHERE rp.tenant_id=%s AND rp.deleted=b'0'
        ORDER BY rp.id
        """,
        (SOURCE_TENANT,),
    )
    for row in rows:
        target_route_id = get_route_by_code(cur, row["route_code"])
        target_item_id = get_target_item(cur, row["item_id"], changes)
        exists = fetchone(
            cur,
            """
            SELECT id FROM mes_pro_route_product
            WHERE tenant_id=%s AND deleted=b'0' AND route_id=%s AND item_id=%s
            """,
            (TARGET_TENANT, target_route_id, target_item_id),
        )
        if exists:
            continue
        created_at = now()
        target_id = insert_row(
            cur,
            "mes_pro_route_product",
            row,
            overrides={
                "route_id": target_route_id,
                "item_id": target_item_id,
                "remark": append_remark(row["remark"], f"baseline copied from route_product_id={row['id']}"),
                "creator": CREATOR,
                "create_time": created_at,
                "updater": CREATOR,
                "update_time": created_at,
                "deleted": b"\x00",
                "tenant_id": TARGET_TENANT,
            },
        )
        changes["route_products"].append({"source_id": row["id"], "target_id": target_id})


def sync_workstation_workers(cur, changes):
    rows = fetchall(
        cur,
        """
        SELECT ww.*, ws.code AS workstation_code
        FROM mes_md_workstation_worker ww
        JOIN mes_md_workstation ws ON ws.id=ww.workstation_id AND ws.tenant_id=ww.tenant_id
        WHERE ww.tenant_id=%s AND ww.deleted=b'0'
        ORDER BY ww.id
        """,
        (SOURCE_TENANT,),
    )
    for row in rows:
        if row["post_id"] is not None:
            raise RuntimeError(f"post_id mapping is not implemented for worker row {row['id']}")
        target_workstation_id = get_workstation_by_code(cur, row["workstation_code"])
        exists = fetchone(
            cur,
            """
            SELECT id FROM mes_md_workstation_worker
            WHERE tenant_id=%s AND deleted=b'0' AND workstation_id=%s AND post_id <=> %s
            """,
            (TARGET_TENANT, target_workstation_id, row["post_id"]),
        )
        if exists:
            continue
        created_at = now()
        target_id = insert_row(
            cur,
            "mes_md_workstation_worker",
            row,
            overrides={
                "workstation_id": target_workstation_id,
                "remark": append_remark(row["remark"], f"baseline copied from workstation_worker_id={row['id']}"),
                "creator": CREATOR,
                "create_time": created_at,
                "updater": CREATOR,
                "update_time": created_at,
                "deleted": b"\x00",
                "tenant_id": TARGET_TENANT,
            },
        )
        changes["workstation_workers"].append({"source_id": row["id"], "target_id": target_id})


def sync_work_orders_and_bom(cur, changes):
    for source_work_order_id in SOURCE_WORK_ORDER_IDS:
        source = fetchone(
            cur,
            "SELECT * FROM mes_pro_work_order WHERE id=%s AND tenant_id=%s AND deleted=b'0'",
            (source_work_order_id, SOURCE_TENANT),
        )
        if not source:
            raise RuntimeError(f"source work order missing: {source_work_order_id}")
        if source["client_id"] is not None or source["vendor_id"] is not None:
            raise RuntimeError(f"client/vendor mapping required for work order {source['code']}")
        target_product_id = get_target_item(cur, source["product_id"], changes)
        target = fetchone(
            cur,
            "SELECT id FROM mes_pro_work_order WHERE tenant_id=%s AND deleted=b'0' AND code=%s",
            (TARGET_TENANT, source["code"]),
        )
        if target:
            target_work_order_id = target["id"]
        else:
            created_at = now()
            target_work_order_id = insert_row(
                cur,
                "mes_pro_work_order",
                source,
                overrides={
                    "product_id": target_product_id,
                    "remark": append_remark(source["remark"], f"baseline copied from tenant=1 work_order_id={source_work_order_id}"),
                    "creator": CREATOR,
                    "create_time": created_at,
                    "updater": CREATOR,
                    "update_time": created_at,
                    "deleted": b"\x00",
                    "tenant_id": TARGET_TENANT,
                },
            )
            changes["work_orders"].append({"source_id": source_work_order_id, "target_id": target_work_order_id, "code": source["code"]})
        bom_rows = fetchall(
            cur,
            """
            SELECT * FROM mes_pro_work_order_bom
            WHERE tenant_id=%s AND deleted=b'0' AND work_order_id=%s
            ORDER BY id
            """,
            (SOURCE_TENANT, source_work_order_id),
        )
        if not bom_rows:
            raise RuntimeError(f"source BOM missing for work order {source['code']}")
        for bom in bom_rows:
            target_item_id = get_target_item(cur, bom["item_id"], changes)
            exists = fetchone(
                cur,
                """
                SELECT id FROM mes_pro_work_order_bom
                WHERE tenant_id=%s AND deleted=b'0'
                  AND work_order_id=%s AND item_id=%s AND quantity=%s
                """,
                (TARGET_TENANT, target_work_order_id, target_item_id, bom["quantity"]),
            )
            if exists:
                continue
            created_at = now()
            target_bom_id = insert_row(
                cur,
                "mes_pro_work_order_bom",
                bom,
                overrides={
                    "work_order_id": target_work_order_id,
                    "item_id": target_item_id,
                    "remark": append_remark(bom["remark"], f"baseline copied from work_order_bom_id={bom['id']}"),
                    "creator": CREATOR,
                    "create_time": created_at,
                    "updater": CREATOR,
                    "update_time": created_at,
                    "deleted": b"\x00",
                    "tenant_id": TARGET_TENANT,
                },
            )
            changes["work_order_boms"].append({"source_id": bom["id"], "target_id": target_bom_id})


def get_route_process_samples(cur):
    rows = fetchall(
        cur,
        """
        SELECT rp.sort, r.id AS route_id, r.code AS route_code, p.id AS process_id, p.code AS process_code,
               ws.id AS workstation_id, ws.code AS workstation_code
        FROM mes_pro_route_process rp
        JOIN mes_pro_route r ON r.id=rp.route_id AND r.tenant_id=rp.tenant_id
        JOIN mes_pro_process p ON p.id=rp.process_id AND p.tenant_id=rp.tenant_id
        LEFT JOIN mes_md_workstation ws ON ws.process_id=p.id AND ws.tenant_id=rp.tenant_id AND ws.deleted=b'0'
        WHERE rp.tenant_id=%s AND rp.deleted=b'0' AND r.code='ROUTE-XLSX-00001'
        ORDER BY rp.sort
        LIMIT 3
        """,
        (TARGET_TENANT,),
    )
    if len(rows) < 3:
        raise RuntimeError("target route ROUTE-XLSX-00001 needs at least 3 process samples")
    for row in rows:
        if row["workstation_id"] is None:
            raise RuntimeError(f"target workstation missing for process {row['process_code']}")
    return rows


def sync_feedback_samples(cur, changes):
    target_work_order = fetchone(
        cur,
        "SELECT * FROM mes_pro_work_order WHERE tenant_id=%s AND deleted=b'0' AND code='881MO090880'",
        (TARGET_TENANT,),
    )
    if not target_work_order:
        raise RuntimeError("target work order 881MO090880 missing")
    process_samples = get_route_process_samples(cur)
    source_rows = fetchall(
        cur,
        """
        SELECT ir.*, f.feedback_time, f.feedback_quantity, f.qualified_quantity, f.unqualified_quantity,
               f.uncheck_quantity, f.labor_scrap_quantity, f.material_scrap_quantity, f.other_scrap_quantity
        FROM mes_pro_feedback_import_record ir
        JOIN mes_pro_feedback f ON f.id=ir.feedback_id AND f.tenant_id=ir.tenant_id AND f.deleted=b'0'
        WHERE ir.tenant_id=%s AND ir.deleted=b'0' AND ir.id IN (%s, %s, %s)
        ORDER BY ir.id
        """,
        (SOURCE_TENANT, *SOURCE_IMPORT_RECORD_IDS),
    )
    if len(source_rows) != len(SOURCE_IMPORT_RECORD_IDS):
        raise RuntimeError("source feedback import sample rows missing")
    for index, source in enumerate(source_rows, start=1):
        code = f"FB-SCHED-BL-{index:03d}"
        existing_feedback = fetchone(
            cur,
            "SELECT id FROM mes_pro_feedback WHERE tenant_id=%s AND deleted=b'0' AND code=%s",
            (TARGET_TENANT, code),
        )
        if existing_feedback:
            target_feedback_id = existing_feedback["id"]
        else:
            process = process_samples[index - 1]
            created_at = now()
            feedback_row = {
                "code": code,
                "type": 1,
                "channel": None,
                "feedback_time": source["feedback_time"],
                "workstation_id": process["workstation_id"],
                "route_id": process["route_id"],
                "process_id": process["process_id"],
                "work_order_id": target_work_order["id"],
                "task_id": None,
                "item_id": target_work_order["product_id"],
                "expire_date": None,
                "lot_number": target_work_order["batch_code"],
                "scheduled_quantity": target_work_order["quantity"],
                "feedback_quantity": source["feedback_quantity"],
                "qualified_quantity": source["qualified_quantity"],
                "unqualified_quantity": source["unqualified_quantity"],
                "uncheck_quantity": source["uncheck_quantity"],
                "labor_scrap_quantity": source["labor_scrap_quantity"],
                "material_scrap_quantity": source["material_scrap_quantity"],
                "other_scrap_quantity": source["other_scrap_quantity"],
                "feedback_user_id": None,
                "approve_user_id": None,
                "status": 2,
                "remark": append_remark(None, f"baseline feedback from import_record_id={source['id']} source_task_code={source['task_code']}"),
                "creator": CREATOR,
                "create_time": created_at,
                "updater": CREATOR,
                "update_time": created_at,
                "deleted": b"\x00",
                "tenant_id": TARGET_TENANT,
            }
            target_feedback_id = insert_row(cur, "mes_pro_feedback", feedback_row, exclude=())
            changes["feedbacks"].append({"source_import_id": source["id"], "target_id": target_feedback_id, "code": code})
        target_hash = hashlib.sha256(
            f"{source['source_file_sha256']}|tenant={TARGET_TENANT}|baseline={source['id']}".encode("utf-8")
        ).hexdigest()
        existing_import = fetchone(
            cur,
            """
            SELECT id FROM mes_pro_feedback_import_record
            WHERE tenant_id=%s AND deleted=b'0' AND source_file_sha256=%s AND sheet_name=%s AND row_no=%s
            """,
            (TARGET_TENANT, target_hash, source["sheet_name"], source["row_no"]),
        )
        if existing_import:
            continue
        created_at = now()
        import_row = dict(source)
        target_import_id = insert_row(
            cur,
            "mes_pro_feedback_import_record",
            import_row,
            overrides={
                "source_file_name": source["source_file_name"],
                "source_file_sha256": target_hash,
                "feedback_id": target_feedback_id,
                "task_code": source["task_code"],
                "remark": append_remark(source["remark"], f"baseline copied from import_record_id={source['id']}"),
                "creator": CREATOR,
                "create_time": created_at,
                "updater": CREATOR,
                "update_time": created_at,
                "deleted": b"\x00",
                "tenant_id": TARGET_TENANT,
            },
        )
        changes["feedback_import_records"].append({"source_id": source["id"], "target_id": target_import_id})


def check_baseline(cur):
    result = {}
    result["route_product_source"] = fetchone(
        cur,
        "SELECT COUNT(*) c FROM mes_pro_route_product WHERE tenant_id=%s AND deleted=b'0'",
        (SOURCE_TENANT,),
    )["c"]
    result["route_product_target"] = fetchone(
        cur,
        "SELECT COUNT(*) c FROM mes_pro_route_product WHERE tenant_id=%s AND deleted=b'0'",
        (TARGET_TENANT,),
    )["c"]
    result["worker_ws_b040"] = fetchone(
        cur,
        """
        SELECT COUNT(*) c
        FROM mes_md_workstation_worker ww
        JOIN mes_md_workstation ws ON ws.id=ww.workstation_id AND ws.tenant_id=ww.tenant_id
        WHERE ww.tenant_id=%s AND ww.deleted=b'0' AND ws.code='WS-B040'
        """,
        (TARGET_TENANT,),
    )["c"]
    result["selected_work_orders"] = fetchone(
        cur,
        """
        SELECT COUNT(*) c
        FROM mes_pro_work_order
        WHERE tenant_id=%s AND deleted=b'0' AND code IN ('881MO090880', '881MO090863')
        """,
        (TARGET_TENANT,),
    )["c"]
    result["selected_work_order_bom"] = fetchone(
        cur,
        """
        SELECT COUNT(*) c
        FROM mes_pro_work_order_bom b
        JOIN mes_pro_work_order wo ON wo.id=b.work_order_id AND wo.tenant_id=b.tenant_id
        WHERE b.tenant_id=%s AND b.deleted=b'0' AND wo.code IN ('881MO090880', '881MO090863')
        """,
        (TARGET_TENANT,),
    )["c"]
    result["baseline_feedback"] = fetchone(
        cur,
        "SELECT COUNT(*) c FROM mes_pro_feedback WHERE tenant_id=%s AND deleted=b'0' AND creator=%s",
        (TARGET_TENANT, CREATOR),
    )["c"]
    result["baseline_feedback_import_record"] = fetchone(
        cur,
        "SELECT COUNT(*) c FROM mes_pro_feedback_import_record WHERE tenant_id=%s AND deleted=b'0' AND creator=%s",
        (TARGET_TENANT, CREATOR),
    )["c"]
    result["complete"] = (
        result["route_product_target"] >= result["route_product_source"]
        and result["worker_ws_b040"] >= 1
        and result["selected_work_orders"] == 2
        and result["selected_work_order_bom"] >= 54
        and result["baseline_feedback"] >= 3
        and result["baseline_feedback_import_record"] >= 3
    )
    return result


def rollback(cur):
    tables = [
        "mes_pro_feedback_import_record",
        "mes_pro_feedback",
        "mes_pro_work_order_bom",
        "mes_pro_work_order",
        "mes_md_workstation_worker",
        "mes_pro_route_product",
        "mes_md_item",
    ]
    changed = {}
    for table in tables:
        cur.execute(
            f"UPDATE {table} SET deleted=b'1', updater=%s, update_time=%s WHERE tenant_id=%s AND creator=%s AND deleted=b'0'",
            (CREATOR, now(), TARGET_TENANT, CREATOR),
        )
        changed[table] = cur.rowcount
    return changed


def apply_baseline(cur):
    changes = {
        "items": [],
        "route_products": [],
        "workstation_workers": [],
        "work_orders": [],
        "work_order_boms": [],
        "feedbacks": [],
        "feedback_import_records": [],
    }
    sync_route_products(cur, changes)
    sync_workstation_workers(cur, changes)
    sync_work_orders_and_bom(cur, changes)
    sync_feedback_samples(cur, changes)
    return changes


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--mode", choices=["check", "apply", "rollback"], default="check")
    args = parser.parse_args()
    conn = connect()
    try:
        with conn.cursor() as cur:
            if args.mode == "check":
                result = check_baseline(cur)
                print(json.dumps(result, ensure_ascii=False, indent=2, default=json_default))
                return 0 if result["complete"] else 1
            if args.mode == "rollback":
                conn.begin()
                changed = rollback(cur)
                after = check_baseline(cur)
                conn.commit()
                print(json.dumps({"rollback": changed, "after": after}, ensure_ascii=False, indent=2, default=json_default))
                return 0
            conn.begin()
            before = check_baseline(cur)
            changes = apply_baseline(cur)
            after = check_baseline(cur)
            if not after["complete"]:
                raise RuntimeError(f"baseline incomplete after apply: {after}")
            conn.commit()
            print(json.dumps({"before": before, "changes": changes, "after": after}, ensure_ascii=False, indent=2, default=json_default))
            return 0
    except Exception as exc:
        conn.rollback()
        print(json.dumps({"error": str(exc)}, ensure_ascii=False, indent=2, default=json_default), file=sys.stderr)
        return 2
    finally:
        conn.close()


if __name__ == "__main__":
    sys.exit(main())
