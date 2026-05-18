import argparse
import json
from datetime import datetime

import pymysql


SOURCE_DB = "ruoyi-vue-pro"
DEFAULT_TARGET_DB = "ruoyi_vue_pro_dcc_manual_release_e2e"
MYSQL_CONFIG = {
    "host": "127.0.0.1",
    "port": 23306,
    "user": "root",
    "password": "123456",
    "charset": "utf8mb4",
    "autocommit": True,
}
ADMIN_USERNAME = "admin"
CATEGORY_NAME = "产品技术要求"
CATEGORY_CODE = "INTAUTH-1"
FALLBACK_DEPT_ID = 101
PERMISSION_ACTIONS = [
    "VIEW",
    "UPLOAD",
    "DOWNLOAD",
    "OBSOLETE",
    "REVIEW",
    "APPROVE",
    "DISTRIBUTE",
]


def qname(name: str) -> str:
    return "`" + name.replace("`", "``") + "`"


def clone_database(connection, target_db: str) -> None:
    with connection.cursor() as cur:
        cur.execute(
            """
            SELECT DEFAULT_CHARACTER_SET_NAME, DEFAULT_COLLATION_NAME
            FROM information_schema.SCHEMATA
            WHERE SCHEMA_NAME = %s
            """,
            (SOURCE_DB,),
        )
        source_schema = cur.fetchone()
        if not source_schema:
            raise RuntimeError(f"Source database not found: {SOURCE_DB}")
        charset_name, collation_name = source_schema

        cur.execute(f"DROP DATABASE IF EXISTS {qname(target_db)}")
        cur.execute(
            f"CREATE DATABASE {qname(target_db)} CHARACTER SET {charset_name} COLLATE {collation_name}"
        )
        cur.execute(
            """
            SELECT TABLE_NAME
            FROM information_schema.TABLES
            WHERE TABLE_SCHEMA = %s AND TABLE_TYPE = 'BASE TABLE'
            ORDER BY TABLE_NAME
            """,
            (SOURCE_DB,),
        )
        tables = [row[0] for row in cur.fetchall()]
        if not tables:
            raise RuntimeError(f"No base tables found in source database: {SOURCE_DB}")

        cur.execute("SET FOREIGN_KEY_CHECKS = 0")
        try:
            for table_name in tables:
                cur.execute(
                    f"CREATE TABLE {qname(target_db)}.{qname(table_name)} LIKE {qname(SOURCE_DB)}.{qname(table_name)}"
                )
                cur.execute(
                    f"INSERT INTO {qname(target_db)}.{qname(table_name)} SELECT * FROM {qname(SOURCE_DB)}.{qname(table_name)}"
                )
        finally:
            cur.execute("SET FOREIGN_KEY_CHECKS = 1")


def apply_isolated_dcc_setup(connection, target_db: str) -> dict:
    result = {
        "target_db": target_db,
        "category_name": CATEGORY_NAME,
        "permission_actions": PERMISSION_ACTIONS,
        "updated_at": datetime.now().isoformat(timespec="seconds"),
    }

    with connection.cursor() as cur:
        cur.execute(f"USE {qname(target_db)}")

        cur.execute(
            "SELECT id, dept_id, tenant_id FROM system_users WHERE username = %s",
            (ADMIN_USERNAME,),
        )
        admin_row = cur.fetchone()
        if not admin_row:
            raise RuntimeError(f"Admin user not found in target database: {ADMIN_USERNAME}")
        admin_user_id, admin_dept_id, admin_tenant_id = admin_row

        cur.execute("SELECT parent_id FROM system_dept WHERE id = %s", (admin_dept_id,))
        dept_row = cur.fetchone()
        fallback_dept_id = dept_row[0] if dept_row and dept_row[0] else FALLBACK_DEPT_ID

        cur.execute(
            """
            UPDATE system_users
            SET dept_id = %s, update_time = NOW(), updater = 'codex'
            WHERE dept_id = %s AND username <> %s
            """,
            (fallback_dept_id, admin_dept_id, ADMIN_USERNAME),
        )
        moved_users = cur.rowcount

        cur.execute(
            "SELECT id, tenant_id, name, code FROM dcc_file_category WHERE code = %s ORDER BY id LIMIT 1",
            (CATEGORY_CODE,),
        )
        category_row = cur.fetchone()
        if not category_row:
            raise RuntimeError(f"Controlled file category not found: {CATEGORY_CODE}")
        category_id, category_tenant_id, resolved_category_name, resolved_category_code = category_row

        cur.execute(
            "SELECT id, directory_id FROM dcc_category_directory_binding WHERE category_id = %s AND active = 1 AND deleted = 0 ORDER BY id LIMIT 1",
            (category_id,),
        )
        binding_row = cur.fetchone()
        if not binding_row:
            raise RuntimeError(f"Category directory binding not found for category id {category_id}")
        binding_id, binding_directory_id = binding_row

        cur.execute(
            "SELECT id, parent_id, active, deleted FROM dcc_file_directory WHERE deleted = 0 AND active = 1 ORDER BY id"
        )
        directory_rows = cur.fetchall()
        children_by_parent = {}
        for directory_id, parent_id, active, deleted in directory_rows:
            children_by_parent.setdefault(parent_id, []).append(directory_id)

        leaf_binding_directory_id = binding_directory_id
        stack = list(children_by_parent.get(binding_directory_id, []))
        if stack:
            discovered_leaves = []
            while stack:
                current_id = stack.pop(0)
                current_children = children_by_parent.get(current_id, [])
                if current_children:
                    stack.extend(current_children)
                else:
                    discovered_leaves.append(current_id)
            if discovered_leaves:
                leaf_binding_directory_id = discovered_leaves[0]

        cur.execute(
            """
            UPDATE dcc_category_directory_binding
            SET directory_id = %s,
                update_time = NOW(),
                updater = 'codex'
            WHERE id = %s
            """,
            (leaf_binding_directory_id, binding_id),
        )

        cur.execute(
            """
            UPDATE dcc_file_category
            SET distribution_required = 1,
                training_required = 1,
                update_time = NOW(),
                updater = 'codex'
            WHERE id = %s
            """,
            (category_id,),
        )

        cur.execute(
            "DELETE FROM dcc_file_category_permission_rule WHERE category_id = %s",
            (category_id,),
        )
        for action_type in PERMISSION_ACTIONS:
            cur.execute(
                """
                INSERT INTO dcc_file_category_permission_rule
                (category_id, action_type, subject_type, subject_id, active, remark, tenant_id, create_time, update_time, creator, updater, deleted)
                VALUES (%s, %s, %s, %s, %s, %s, %s, NOW(), NOW(), %s, %s, 0)
                """,
                (
                    category_id,
                    action_type,
                    "USER",
                    admin_user_id,
                    1,
                    "isolated manual-release e2e",
                    category_tenant_id,
                    "codex",
                    "codex",
                ),
            )

        cur.execute(
            "DELETE FROM dcc_file_category_distribution_rule WHERE category_id = %s",
            (category_id,),
        )
        cur.execute(
            """
            INSERT INTO dcc_file_category_distribution_rule
            (category_id, department_id, distribution_medium, active, tenant_id, create_time, update_time, creator, updater, deleted)
            VALUES (%s, %s, %s, %s, %s, NOW(), NOW(), %s, %s, 0)
            """,
            (
                category_id,
                admin_dept_id,
                "PUBLIC_FOLDER",
                1,
                category_tenant_id,
                "codex",
                "codex",
            ),
        )

        cur.execute(
            "DELETE FROM dcc_file_category_training_rule WHERE category_id = %s",
            (category_id,),
        )
        cur.execute(
            """
            INSERT INTO dcc_file_category_training_rule
            (category_id, department_id, active, tenant_id, create_time, update_time, creator, updater, deleted)
            VALUES (%s, %s, %s, %s, NOW(), NOW(), %s, %s, 0)
            """,
            (
                category_id,
                admin_dept_id,
                1,
                category_tenant_id,
                "codex",
                "codex",
            ),
        )

        result.update(
            {
                "admin_user_id": admin_user_id,
                "admin_dept_id": admin_dept_id,
                "admin_tenant_id": admin_tenant_id,
                "fallback_dept_id": fallback_dept_id,
                "moved_users_from_admin_dept": moved_users,
                "category_id": category_id,
                "resolved_category_name": resolved_category_name,
                "resolved_category_code": resolved_category_code,
                "leaf_binding_directory_id": leaf_binding_directory_id,
            }
        )

    return result


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--target-db", default=DEFAULT_TARGET_DB)
    args = parser.parse_args()

    target_db = args.target_db.strip()
    if not target_db:
        raise RuntimeError("Target database name must not be empty")
    if target_db == SOURCE_DB:
        raise RuntimeError("Target database must differ from source database")

    connection = pymysql.connect(**MYSQL_CONFIG)
    try:
        clone_database(connection, target_db)
        result = apply_isolated_dcc_setup(connection, target_db)
    finally:
        connection.close()

    print(json.dumps(result, ensure_ascii=False))


if __name__ == "__main__":
    main()
