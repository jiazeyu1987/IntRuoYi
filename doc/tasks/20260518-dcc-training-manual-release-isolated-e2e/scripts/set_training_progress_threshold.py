import argparse
import json

import pymysql


MYSQL_CONFIG = {
    "host": "127.0.0.1",
    "port": 23306,
    "user": "root",
    "password": "123456",
    "charset": "utf8mb4",
    "autocommit": True,
}


def qname(name: str) -> str:
    return "`" + name.replace("`", "``") + "`"


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--database", required=True)
    parser.add_argument("--controlled-file-id", type=int, required=True)
    parser.add_argument("--seconds", type=int, default=1)
    args = parser.parse_args()

    if args.seconds < 1:
        raise RuntimeError("seconds must be >= 1")

    connection = pymysql.connect(database=args.database, **MYSQL_CONFIG)
    try:
        with connection.cursor() as cur:
            cur.execute(
                """
                UPDATE dcc_controlled_file_training_progress
                SET required_view_seconds = %s,
                    update_time = NOW(),
                    updater = 'codex'
                WHERE controlled_file_id = %s
                """,
                (args.seconds, args.controlled_file_id),
            )
            updated = cur.rowcount
            cur.execute(
                """
                SELECT COUNT(*)
                FROM dcc_controlled_file_training_progress
                WHERE controlled_file_id = %s
                """,
                (args.controlled_file_id,),
            )
            count = cur.fetchone()[0]
    finally:
        connection.close()

    print(
        json.dumps(
            {
                "database": args.database,
                "controlled_file_id": args.controlled_file_id,
                "seconds": args.seconds,
                "updated_rows": updated,
                "progress_row_count": count,
            },
            ensure_ascii=False,
        )
    )


if __name__ == "__main__":
    main()
