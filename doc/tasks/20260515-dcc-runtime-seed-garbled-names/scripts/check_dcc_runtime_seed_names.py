import argparse
import sys

import pymysql


DIRECTORY_CODES = ("DCC_RUNTIME_ROOT", "DCC_RUNTIME_PDF")
CATEGORY_CODES = ("DCC_RUNTIME_CATEGORY",)


def fetch_rows(connection):
    with connection.cursor() as cursor:
        cursor.execute(
            """
            SELECT 'directory' AS kind, code, name
            FROM dcc_file_directory
            WHERE deleted = 0 AND code IN %s
            UNION ALL
            SELECT 'category' AS kind, code, name
            FROM dcc_file_category
            WHERE deleted = 0 AND code IN %s
            ORDER BY kind, code
            """,
            (DIRECTORY_CODES, CATEGORY_CODES),
        )
        return cursor.fetchall()


def main():
    parser = argparse.ArgumentParser(
        description="Fail when DCC runtime seed names still contain garbled question-mark placeholders."
    )
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=23306)
    parser.add_argument("--user", default="root")
    parser.add_argument("--password", default="123456")
    parser.add_argument("--database", default="ruoyi-vue-pro")
    args = parser.parse_args()

    connection = pymysql.connect(
        host=args.host,
        port=args.port,
        user=args.user,
        password=args.password,
        database=args.database,
        charset="utf8mb4",
    )
    try:
        rows = fetch_rows(connection)
    finally:
        connection.close()

    expected_count = len(DIRECTORY_CODES) + len(CATEGORY_CODES)
    if len(rows) != expected_count:
        print(f"FAIL: expected {expected_count} runtime seed rows but found {len(rows)}")
        for row in rows:
            print(f"  {row[0]} {row[1]} -> {row[2]}")
        sys.exit(1)

    bad_rows = [row for row in rows if not row[2] or "?" in row[2]]
    if bad_rows:
        print("FAIL: found garbled runtime seed names")
        for kind, code, name in bad_rows:
            print(f"  {kind} {code} -> {name}")
        sys.exit(1)

    print("PASS: runtime seed names are readable")
    for kind, code, name in rows:
        print(f"  {kind} {code} -> {name}")


if __name__ == "__main__":
    main()
