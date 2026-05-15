from __future__ import annotations

import json

import pymysql
import requests


MYSQL_CONFIG = {
    "host": "127.0.0.1",
    "port": 23306,
    "user": "root",
    "password": "123456",
    "database": "ruoyi-vue-pro",
    "charset": "utf8mb4",
    "autocommit": True,
}

BASE_URL = "http://127.0.0.1:48081/admin-api"
LOGIN_HEADERS = {"tenant-id": "1"}
LOGIN_PAYLOAD = {"username": "admin", "password": "admin123"}


def login() -> str:
    response = requests.post(
        f"{BASE_URL}/system/auth/login",
        headers=LOGIN_HEADERS,
        json=LOGIN_PAYLOAD,
        timeout=30,
    )
    response.raise_for_status()
    body = response.json()
    if body.get("code") != 0 or not isinstance(body.get("data"), dict):
        raise RuntimeError(f"login failed: {body}")
    token = body["data"].get("accessToken")
    if not token:
        raise RuntimeError(f"missing access token: {body}")
    return str(token)


def trigger_import(token: str) -> dict[str, object]:
    response = requests.post(
        f"{BASE_URL}/dcc/approval-positions/import-intauth",
        headers={
            "Authorization": f"Bearer {token}",
            "tenant-id": "1",
        },
        timeout=60,
    )
    response.raise_for_status()
    body = response.json()
    if body.get("code") != 0:
        raise RuntimeError(f"import failed: {body}")
    return body


def delete_e2e_rows() -> list[int]:
    conn = pymysql.connect(**MYSQL_CONFIG)
    try:
        with conn.cursor() as cur:
            cur.execute("select id from dcc_approval_position where source = 'E2E'")
            position_ids = [int(row[0]) for row in cur.fetchall()]
            if position_ids:
                placeholders = ",".join(["%s"] * len(position_ids))
                cur.execute(
                    f"delete from dcc_position_assignment where position_id in ({placeholders})",
                    position_ids,
                )
                cur.execute(
                    f"delete from dcc_approval_position where id in ({placeholders})",
                    position_ids,
                )
            return position_ids
    finally:
        conn.close()


if __name__ == "__main__":
    token = login()
    import_result = trigger_import(token)
    deleted_ids = delete_e2e_rows()
    print(
        json.dumps(
            {
                "importResult": import_result,
                "deletedE2EPositionIds": deleted_ids,
            },
            ensure_ascii=False,
            indent=2,
        )
    )
