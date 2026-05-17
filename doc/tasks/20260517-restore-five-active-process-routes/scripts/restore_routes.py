from __future__ import annotations

import json
import sqlite3
from dataclasses import dataclass
from decimal import Decimal
from pathlib import Path
from typing import Any

import pymysql


INTGY_SQLITE = Path(r"D:\ProjectPackage\Int\IntGY\backend\.local\process_route_center.sqlite3")
MYSQL_CONFIG = dict(
    host="127.0.0.1",
    port=23306,
    user="root",
    password="123456",
    database="ruoyi-vue-pro",
    charset="utf8mb4",
    autocommit=False,
)
TARGET_ROUTE_CODES = [
    "PRD-TAB-STD-001",
    "PROD-CATH-6F-STD",
    "PRD-TAB-PKG-002",
    "ROUTE-YXN.044.02.1020",
    "ROUTE-YXN.069.001.1001",
]
DEMO_ROUTE_CODE = "AUTO-ROUTE-01"
DEFAULT_ITEM_TYPE_CODE = "KINGDEE_PRODUCT"
DEFAULT_ITEM_TYPE_NAME = "Kingdee Imported Product"
SEED_OPERATOR = "route-restore"


@dataclass
class RouteBinding:
    material_code: str
    material_spec: str
    owner_name: str | None
    binding_id: str
    route_version_id: str
    priority: int


@dataclass
class RouteStep:
    process_code: str
    process_name: str
    sort: int
    check_flag: bool
    key_flag: bool


@dataclass
class RouteSource:
    route_code: str
    route_name: str
    route_id: str
    status: str
    route_version_id: str | None
    version_no: int | None
    version_status: str | None
    steps: list[RouteStep]
    bindings: list[RouteBinding]


def main() -> None:
    if not INTGY_SQLITE.exists():
        raise FileNotFoundError(INTGY_SQLITE)

    routes = load_routes_from_intgy()
    if len(routes) != 5:
        raise RuntimeError(f"expected 5 active routes, got {len(routes)}")

    with sqlite3.connect(str(INTGY_SQLITE)) as sqlite_conn:
        sqlite_conn.row_factory = sqlite3.Row
        with pymysql.connect(**MYSQL_CONFIG) as mysql_conn:
            try:
                mysql_conn.begin()
                restore_routes(mysql_conn, routes)
                mysql_conn.commit()
            except Exception:
                mysql_conn.rollback()
                raise

    print(json.dumps({"restoredRoutes": [route.route_code for route in routes]}, ensure_ascii=False, indent=2))


def load_routes_from_intgy() -> list[RouteSource]:
    with sqlite3.connect(str(INTGY_SQLITE)) as conn:
        conn.row_factory = sqlite3.Row
        cur = conn.cursor()
        cur.execute(
            """
            SELECT r.route_id, r.route_code, r.route_name, r.status,
                   rv.route_version_id, rv.version_no, rv.version_status
            FROM prc_route r
            LEFT JOIN prc_route_version rv
              ON rv.route_id = r.route_id
             AND rv.version_status = 'published'
            WHERE r.status = 'active'
            ORDER BY r.route_code
            """
        )
        route_rows = cur.fetchall()

        routes: list[RouteSource] = []
        for row in route_rows:
            route_version_id = row["route_version_id"]
            steps: list[RouteStep] = []
            bindings: list[RouteBinding] = []
            if route_version_id:
                steps = load_steps(conn, route_version_id)
                bindings = load_bindings(conn, route_version_id)
            routes.append(
                RouteSource(
                    route_code=row["route_code"],
                    route_name=row["route_name"],
                    route_id=row["route_id"],
                    status=row["status"],
                    route_version_id=route_version_id,
                    version_no=row["version_no"],
                    version_status=row["version_status"],
                    steps=steps,
                    bindings=bindings,
                )
            )
        return routes


def load_steps(conn: sqlite3.Connection, route_version_id: str) -> list[RouteStep]:
    cur = conn.cursor()
    cur.execute(
        """
        SELECT node_code, node_name, display_order, config_json
        FROM prc_route_node
        WHERE route_version_id = ? AND node_type = 'operation'
        ORDER BY display_order ASC, node_id ASC
        """,
        (route_version_id,),
    )
    rows = cur.fetchall()
    steps: list[RouteStep] = []
    for index, row in enumerate(rows, start=1):
        config = json.loads(row[3]) if row[3] else {}
        checkpoints = config.get("qualityCheckpoints") if isinstance(config, dict) else None
        check_flag = bool(checkpoints)
        steps.append(
            RouteStep(
                process_code=str(row[0]),
                process_name=str(row[1] or row[0]),
                sort=int(row[2] or index),
                check_flag=check_flag,
                key_flag=index == 1,
            )
        )
    return steps


def load_bindings(conn: sqlite3.Connection, route_version_id: str) -> list[RouteBinding]:
    cur = conn.cursor()
    cur.execute(
        """
        SELECT binding_id, binding_scope_json, owner_name, priority
        FROM prc_product_route_binding
        WHERE route_version_id = ? AND scenario_code = 'production_scheduling' AND enabled = 1
        ORDER BY priority DESC, binding_id ASC
        """,
        (route_version_id,),
    )
    rows = cur.fetchall()
    bindings: list[RouteBinding] = []
    for row in rows:
        scope = json.loads(row[1]) if row[1] else {}
        bindings.append(
            RouteBinding(
                material_code=str(scope.get("materialCode") or "").strip(),
                material_spec=str(scope.get("materialSpec") or "").strip(),
                owner_name=str(row[2]).strip() if row[2] is not None and str(row[2]).strip() else None,
                binding_id=str(row[0]),
                route_version_id=route_version_id,
                priority=int(row[3] or 0),
            )
        )
    return bindings


def restore_routes(mysql_conn: pymysql.connections.Connection, routes: list[RouteSource]) -> None:
    with mysql_conn.cursor() as cur:
        route_codes = [route.route_code for route in routes] + [DEMO_ROUTE_CODE]
        route_ids = []
        if route_codes:
            cur.execute(
                f"SELECT id, code FROM mes_pro_route WHERE deleted = 0 AND code IN ({','.join(['%s'] * len(route_codes))})",
                route_codes,
            )
            route_ids = [row[0] for row in cur.fetchall()]

        if route_ids:
            cur.execute(
                f"UPDATE mes_pro_route_process SET deleted = b'1' WHERE route_id IN ({','.join(['%s'] * len(route_ids))})",
                route_ids,
            )
            cur.execute(
                f"UPDATE mes_pro_route_product SET deleted = b'1' WHERE route_id IN ({','.join(['%s'] * len(route_ids))})",
                route_ids,
            )
            cur.execute(
                f"UPDATE mes_pro_route SET deleted = b'1' WHERE id IN ({','.join(['%s'] * len(route_ids))})",
                route_ids,
            )

        item_type_id = ensure_item_type(cur)
        process_cache = load_id_cache(cur, "mes_pro_process")
        item_cache = load_item_cache(cur)

        for route in routes:
            for binding in route.bindings:
                if binding.material_code:
                    ensure_item(cur, item_cache, binding.material_code, binding.material_spec, item_type_id)
            for step in route.steps:
                ensure_process(cur, process_cache, step.process_code, step.process_name)

        route_id_map: dict[str, int] = {}
        for route in routes:
            if route.route_code == DEMO_ROUTE_CODE:
                continue
            route_id = insert_route(cur, route)
            route_id_map[route.route_code] = route_id

        for route in routes:
            if route.route_code == DEMO_ROUTE_CODE or not route.route_version_id:
                continue
            route_id = route_id_map[route.route_code]
            insert_route_products(cur, route_id, route, item_cache)
            insert_route_processes(cur, route_id, route, process_cache)

        # keep the demo task processes intact but move the route shell out of the visible list.
        cur.execute(
            "UPDATE mes_pro_route SET deleted = b'1' WHERE code = %s",
            (DEMO_ROUTE_CODE,),
        )


def ensure_item_type(cur: pymysql.cursors.Cursor) -> int:
    cur.execute(
        "SELECT id FROM mes_md_item_type WHERE code = %s AND deleted = b'0' LIMIT 1",
        (DEFAULT_ITEM_TYPE_CODE,),
    )
    row = cur.fetchone()
    if row:
        return int(row[0])
    cur.execute(
        """
        INSERT INTO mes_md_item_type
            (parent_id, code, name, item_or_product, sort, status, remark, creator, updater, tenant_id)
        VALUES
            (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
        """,
        (0, DEFAULT_ITEM_TYPE_CODE, DEFAULT_ITEM_TYPE_NAME, "PRODUCT", 0, 0, "route restore", SEED_OPERATOR, SEED_OPERATOR, 1),
    )
    return int(cur.lastrowid)


def load_id_cache(cur: pymysql.cursors.Cursor, table_name: str) -> dict[str, int]:
    cur.execute(f"SELECT id, code FROM {table_name} WHERE deleted = b'0'")
    return {str(code): int(row_id) for row_id, code in cur.fetchall() if code}


def load_item_cache(cur: pymysql.cursors.Cursor) -> dict[str, int]:
    cur.execute("SELECT id, code FROM mes_md_item WHERE deleted = b'0'")
    return {str(code): int(row_id) for row_id, code in cur.fetchall() if code}


def ensure_item(
    cur: pymysql.cursors.Cursor,
    item_cache: dict[str, int],
    code: str,
    specification: str,
    item_type_id: int,
) -> int:
    normalized_code = code.strip()
    if not normalized_code:
        raise ValueError("item code is blank")
    existing = item_cache.get(normalized_code)
    if existing:
        return existing
    cur.execute(
        """
        INSERT INTO mes_md_item
            (code, name, specification, unit_measure_id, item_type_id, status,
             safe_stock_flag, min_stock, max_stock, high_value, batch_flag, remark,
             creator, updater, tenant_id)
        VALUES
            (%s, %s, %s, NULL, %s, %s,
             b'0', 0, 0, b'0', b'0', %s,
             %s, %s, %s)
        """,
        (
            normalized_code,
            normalized_code,
            specification or None,
            item_type_id,
            0,
            "route restore",
            SEED_OPERATOR,
            SEED_OPERATOR,
            1,
        ),
    )
    item_id = int(cur.lastrowid)
    item_cache[normalized_code] = item_id
    return item_id


def ensure_process(cur: pymysql.cursors.Cursor, process_cache: dict[str, int], code: str, name: str) -> int:
    normalized_code = code.strip()
    if not normalized_code:
        raise ValueError("process code is blank")
    existing = process_cache.get(normalized_code)
    if existing:
        return existing
    cur.execute(
        """
        INSERT INTO mes_pro_process
            (code, name, attention, status, remark, creator, updater, tenant_id)
        VALUES
            (%s, %s, %s, %s, %s, %s, %s, %s)
        """,
        (
            normalized_code,
            name,
            "RESTORE",
            0,
            "route restore",
            SEED_OPERATOR,
            SEED_OPERATOR,
            1,
        ),
    )
    process_id = int(cur.lastrowid)
    process_cache[normalized_code] = process_id
    return process_id


def insert_route(cur: pymysql.cursors.Cursor, route: RouteSource) -> int:
    cur.execute(
        """
        INSERT INTO mes_pro_route
            (code, name, description, status, remark, creator, updater, tenant_id)
        VALUES
            (%s, %s, %s, %s, %s, %s, %s, %s)
        """,
        (
            route.route_code,
            route.route_name,
            route.route_name,
            0 if route.status == "active" else 1,
            f"restored from IntGY sqlite route {route.route_id}",
            SEED_OPERATOR,
            SEED_OPERATOR,
            1,
        ),
    )
    return int(cur.lastrowid)


def insert_route_products(
    cur: pymysql.cursors.Cursor,
    route_id: int,
    route: RouteSource,
    item_cache: dict[str, int],
) -> None:
    for binding in route.bindings:
        item_id = item_cache.get(binding.material_code)
        if item_id is None:
            raise RuntimeError(f"missing item for {binding.material_code}")
        cur.execute(
            """
            INSERT INTO mes_pro_route_product
                (route_id, item_id, quantity, production_time, time_unit_type, remark,
                 creator, updater, tenant_id)
            VALUES
                (%s, %s, %s, %s, %s, %s,
                 %s, %s, %s)
            """,
            (
                route_id,
                item_id,
                1,
                Decimal(len(route.steps)) if route.steps else None,
                "HOUR" if route.steps else None,
                f"binding {binding.binding_id} / owner {binding.owner_name or ''}".strip(),
                SEED_OPERATOR,
                SEED_OPERATOR,
                1,
            ),
        )


def insert_route_processes(
    cur: pymysql.cursors.Cursor,
    route_id: int,
    route: RouteSource,
    process_cache: dict[str, int],
) -> None:
    operation_process_ids: list[int] = []
    for step in route.steps:
        operation_process_ids.append(process_cache[step.process_code])
    for index, step in enumerate(route.steps):
        process_id = operation_process_ids[index]
        next_process_id = operation_process_ids[index + 1] if index + 1 < len(operation_process_ids) else None
        cur.execute(
            """
            INSERT INTO mes_pro_route_process
                (route_id, process_id, sort, next_process_id, link_type, prepare_time,
                 wait_time, color_code, key_flag, check_flag, remark, creator, updater, tenant_id)
            VALUES
                (%s, %s, %s, %s, %s, %s,
                 %s, %s, %s, %s, %s, %s, %s, %s)
            """,
            (
                route_id,
                process_id,
                step.sort,
                next_process_id,
                1,
                0,
                0,
                None,
                1 if step.key_flag else 0,
                1 if step.check_flag else 0,
                f"restored from {route.route_code}",
                SEED_OPERATOR,
                SEED_OPERATOR,
                1,
            ),
        )


if __name__ == "__main__":
    main()
