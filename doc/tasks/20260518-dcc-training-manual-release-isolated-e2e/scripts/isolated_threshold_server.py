import json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse

import pymysql


MYSQL_CONFIG = {
    "host": "127.0.0.1",
    "port": 23306,
    "user": "root",
    "password": "123456",
    "charset": "utf8mb4",
    "autocommit": True,
}


class Handler(BaseHTTPRequestHandler):
    def _write_json(self, status_code, payload):
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(status_code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "*")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_OPTIONS(self):
        self.send_response(204)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "*")
        self.end_headers()

    def do_GET(self):
        parsed = urlparse(self.path)
        if parsed.path == "/health":
            return self._write_json(200, {"ok": True})
        if parsed.path != "/set-training-threshold":
            return self._write_json(404, {"ok": False, "error": "not_found"})

        params = parse_qs(parsed.query)
        database = (params.get("database") or [None])[0]
        controlled_file_id = (params.get("controlled_file_id") or [None])[0]
        seconds = int((params.get("seconds") or ["1"])[0])

        if not database or not controlled_file_id:
            return self._write_json(400, {"ok": False, "error": "missing_database_or_controlled_file_id"})
        if seconds < 1:
            return self._write_json(400, {"ok": False, "error": "seconds_must_be_positive"})

        conn = pymysql.connect(database=database, **MYSQL_CONFIG)
        try:
            with conn.cursor() as cur:
                cur.execute(
                    """
                    UPDATE dcc_controlled_file_training_progress
                    SET required_view_seconds = %s,
                        update_time = NOW(),
                        updater = 'codex'
                    WHERE controlled_file_id = %s
                    """,
                    (seconds, controlled_file_id),
                )
                updated_rows = cur.rowcount
                cur.execute(
                    """
                    SELECT COUNT(*)
                    FROM dcc_controlled_file_training_progress
                    WHERE controlled_file_id = %s
                    """,
                    (controlled_file_id,),
                )
                progress_row_count = cur.fetchone()[0]
        finally:
            conn.close()

        return self._write_json(
            200,
            {
                "ok": True,
                "database": database,
                "controlled_file_id": int(controlled_file_id),
                "seconds": seconds,
                "updated_rows": updated_rows,
                "progress_row_count": progress_row_count,
            },
        )

    def log_message(self, format, *args):
        return


def main():
    server = ThreadingHTTPServer(("127.0.0.1", 19999), Handler)
    try:
        server.serve_forever()
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
