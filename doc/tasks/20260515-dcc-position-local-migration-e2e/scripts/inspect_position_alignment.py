from __future__ import annotations

import json
import sqlite3
from pathlib import Path

import pymysql


INTAUTH_DB = Path(r"D:\ProjectPackage\Int\IntAuth\data\auth.db")
MYSQL_CONFIG = {
    "host": "127.0.0.1",
    "port": 23306,
    "user": "root",
    "password": "123456",
    "database": "ruoyi-vue-pro",
    "charset": "utf8mb4",
}


def load_intauth_positions() -> list[dict[str, object]]:
    conn = sqlite3.connect(INTAUTH_DB)
    conn.row_factory = sqlite3.Row
    try:
        rows = conn.execute(
            """
            select id, name
            from quality_system_positions
            order by id asc
            """
        ).fetchall()
        return [{"id": int(row["id"]), "name": str(row["name"])} for row in rows]
    finally:
        conn.close()


def load_local_positions() -> list[dict[str, object]]:
    conn = pymysql.connect(**MYSQL_CONFIG)
    try:
        with conn.cursor() as cur:
            cur.execute(
                """
                select id, code, name, active, source, remark
                from dcc_approval_position
                order by id asc
                """
            )
            rows = cur.fetchall()
        return [
            {
                "id": int(row[0]),
                "code": row[1],
                "name": row[2],
                "active": bool(row[3]),
                "source": row[4],
                "remark": row[5],
            }
            for row in rows
        ]
    finally:
        conn.close()


def load_local_assignments() -> list[dict[str, object]]:
    conn = pymysql.connect(**MYSQL_CONFIG)
    try:
        with conn.cursor() as cur:
            cur.execute(
                """
                select id, position_id, assignment_type, system_post_id, user_id, active, change_reason
                from dcc_position_assignment
                order by id asc
                """
            )
            rows = cur.fetchall()
        return [
            {
                "id": int(row[0]),
                "positionId": int(row[1]),
                "assignmentType": row[2],
                "systemPostId": row[3],
                "userId": row[4],
                "active": bool(row[5]),
                "changeReason": row[6],
            }
            for row in rows
        ]
    finally:
        conn.close()


def build_summary() -> dict[str, object]:
    intauth_positions = load_intauth_positions()
    local_positions = load_local_positions()
    local_assignments = load_local_assignments()

    intauth_names = {item["name"] for item in intauth_positions}
    local_intauth_names = {
        item["name"]
        for item in local_positions
        if item["active"] and isinstance(item["source"], str) and item["source"].startswith("INTAUTH:")
    }
    e2e_rows = [
        item for item in local_positions if str(item.get("source") or "").strip() == "E2E"
    ]

    return {
        "intauthCount": len(intauth_positions),
        "localPositionCount": len(local_positions),
        "localAssignmentCount": len(local_assignments),
        "localIntAuthActiveCount": len(local_intauth_names),
        "missingInLocal": sorted(intauth_names - local_intauth_names),
        "extraInLocal": sorted(local_intauth_names - intauth_names),
        "e2eRows": e2e_rows,
        "intauthPositions": intauth_positions,
        "localPositions": local_positions,
        "localAssignments": local_assignments,
    }


if __name__ == "__main__":
    print(json.dumps(build_summary(), ensure_ascii=False, indent=2))
