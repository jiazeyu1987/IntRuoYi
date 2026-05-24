from __future__ import annotations

import json
from dataclasses import dataclass

import pymysql


DB_CONFIG = {
    "host": "127.0.0.1",
    "port": 23306,
    "user": "root",
    "password": "123456",
    "database": "ruoyi-vue-pro",
    "charset": "utf8mb4",
    "autocommit": False,
}

PRODUCT_ID = 1
TEMPLATE_REVISION_ID = 2551
TEMPLATE_PREVIEW_ID = 462
TEMPLATE_ZH_NARRATION_ID = 1692
TEMPLATE_EN_NARRATION_ID = 1693
FALLBACK_CREATOR = "fallback-version-center-backfill-20260524"


@dataclass
class RevisionRow:
    revision_id: int
    revision_no: int
    published_at: str
    tenant_id: int
    approved_by: int | None


def fetch_template(cur: pymysql.cursors.Cursor) -> tuple[tuple, tuple, tuple]:
    cur.execute(
        """
        select id, target_type, target_id, source_revision_id, version_no, image_file_id, status,
               generated_by_ai, generated_at, published_at, tenant_id
        from showroom_preview_asset_version
        where id = %s
        """,
        (TEMPLATE_PREVIEW_ID,),
    )
    preview = cur.fetchone()
    if preview is None:
        raise RuntimeError(f"missing template preview version {TEMPLATE_PREVIEW_ID}")

    cur.execute(
        """
        select id, target_type, target_id, source_revision_id, audience_type, language, version_no,
               script_text, audio_file_id, audio_duration_seconds, voice, generation_status, status,
               generated_by_ai, generated_at, published_at, tenant_id
        from showroom_narration_version
        where id = %s
        """,
        (TEMPLATE_ZH_NARRATION_ID,),
    )
    zh = cur.fetchone()
    if zh is None:
        raise RuntimeError(f"missing template zh narration version {TEMPLATE_ZH_NARRATION_ID}")

    cur.execute(
        """
        select id, target_type, target_id, source_revision_id, audience_type, language, version_no,
               script_text, audio_file_id, audio_duration_seconds, voice, generation_status, status,
               generated_by_ai, generated_at, published_at, tenant_id
        from showroom_narration_version
        where id = %s
        """,
        (TEMPLATE_EN_NARRATION_ID,),
    )
    en = cur.fetchone()
    if en is None:
        raise RuntimeError(f"missing template en narration version {TEMPLATE_EN_NARRATION_ID}")

    return preview, zh, en


def fetch_missing_revisions(cur: pymysql.cursors.Cursor) -> list[RevisionRow]:
    cur.execute(
        """
        select r.id, r.revision_no, r.published_at, r.tenant_id, r.approved_by
        from showroom_product_revision r
        left join showroom_version_bundle b
          on b.deleted = b'0'
         and b.target_type = 'PRODUCT'
         and b.target_id = r.product_id
         and b.revision_id = r.id
        where r.deleted = b'0'
          and r.product_id = %s
          and r.status = 'PUBLISHED'
          and b.id is null
        order by r.revision_no
        """,
        (PRODUCT_ID,),
    )
    rows = [RevisionRow(*row) for row in cur.fetchall()]
    return [row for row in rows if row.revision_id != TEMPLATE_REVISION_ID]


def assert_no_existing_media(cur: pymysql.cursors.Cursor, revision_id: int) -> None:
    cur.execute(
        """
        select count(*)
        from showroom_preview_asset_version
        where deleted = b'0'
          and target_type = 'PRODUCT'
          and target_id = %s
          and source_revision_id = %s
        """,
        (PRODUCT_ID, revision_id),
    )
    if cur.fetchone()[0] != 0:
        raise RuntimeError(f"revision {revision_id} already has preview versions; abort fallback backfill")

    cur.execute(
        """
        select count(*)
        from showroom_narration_version
        where deleted = b'0'
          and target_type = 'PRODUCT'
          and target_id = %s
          and source_revision_id = %s
          and audience_type = 'PUBLIC'
        """,
        (PRODUCT_ID, revision_id),
    )
    if cur.fetchone()[0] != 0:
        raise RuntimeError(f"revision {revision_id} already has narration versions; abort fallback backfill")


def next_version_no(cur: pymysql.cursors.Cursor, table: str, extra_where: str, params: tuple) -> int:
    cur.execute(f"select coalesce(max(version_no), 0) from {table} where {extra_where}", params)
    return int(cur.fetchone()[0]) + 1


def insert_preview(cur: pymysql.cursors.Cursor, revision: RevisionRow, preview_template: tuple, version_no: int) -> int:
    cur.execute(
        """
        insert into showroom_preview_asset_version (
            target_type, target_id, source_revision_id, version_no, image_file_id, status,
            generated_by_ai, generated_at, published_at, creator, updater, tenant_id
        ) values (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
        """,
        (
            preview_template[1],
            preview_template[2],
            revision.revision_id,
            version_no,
            preview_template[5],
            preview_template[6],
            preview_template[7],
            preview_template[8],
            revision.published_at,
            FALLBACK_CREATOR,
            FALLBACK_CREATOR,
            revision.tenant_id,
        ),
    )
    return int(cur.lastrowid)


def insert_narration(cur: pymysql.cursors.Cursor, revision: RevisionRow, template: tuple, version_no: int) -> int:
    cur.execute(
        """
        insert into showroom_narration_version (
            target_type, target_id, source_revision_id, audience_type, language, version_no,
            script_text, audio_file_id, audio_duration_seconds, voice, generation_status, status,
            generated_by_ai, generated_at, published_at, creator, updater, tenant_id
        ) values (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
        """,
        (
            template[1],
            template[2],
            revision.revision_id,
            template[4],
            template[5],
            version_no,
            template[7],
            template[8],
            template[9],
            template[10],
            template[11],
            template[12],
            template[13],
            template[14],
            revision.published_at,
            FALLBACK_CREATOR,
            FALLBACK_CREATOR,
            revision.tenant_id,
        ),
    )
    return int(cur.lastrowid)


def insert_bundle(
    cur: pymysql.cursors.Cursor,
    revision: RevisionRow,
    preview_id: int,
    zh_id: int,
    en_id: int,
) -> int:
    cur.execute(
        """
        insert into showroom_version_bundle (
            target_type, target_id, revision_id, revision_no, release_preview_asset_version_id,
            narration_zh_version_id, narration_en_version_id, copied_from_revision_id,
            published_by, published_at, creator, updater, tenant_id
        ) values (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
        """,
        (
            "PRODUCT",
            PRODUCT_ID,
            revision.revision_id,
            revision.revision_no,
            preview_id,
            zh_id,
            en_id,
            TEMPLATE_REVISION_ID,
            revision.approved_by,
            revision.published_at,
            FALLBACK_CREATOR,
            FALLBACK_CREATOR,
            revision.tenant_id,
        ),
    )
    return int(cur.lastrowid)


def main() -> None:
    conn = pymysql.connect(**DB_CONFIG)
    try:
        with conn.cursor() as cur:
            preview_template, zh_template, en_template = fetch_template(cur)
            revisions = fetch_missing_revisions(cur)
            if not revisions:
                print("No missing revisions to backfill.")
                conn.rollback()
                return

            zh_version_no = next_version_no(
                cur,
                "showroom_narration_version",
                "target_type=%s and target_id=%s and audience_type=%s and language=%s",
                ("PRODUCT", PRODUCT_ID, "PUBLIC", "ZH"),
            )
            en_version_no = next_version_no(
                cur,
                "showroom_narration_version",
                "target_type=%s and target_id=%s and audience_type=%s and language=%s",
                ("PRODUCT", PRODUCT_ID, "PUBLIC", "EN"),
            )
            preview_version_no = next_version_no(
                cur,
                "showroom_preview_asset_version",
                "target_type=%s and target_id=%s",
                ("PRODUCT", PRODUCT_ID),
            )

            inserted = []
            for revision in revisions:
                assert_no_existing_media(cur, revision.revision_id)
                new_preview_id = insert_preview(cur, revision, preview_template, preview_version_no)
                preview_version_no += 1
                new_zh_id = insert_narration(cur, revision, zh_template, zh_version_no)
                zh_version_no += 1
                new_en_id = insert_narration(cur, revision, en_template, en_version_no)
                en_version_no += 1
                new_bundle_id = insert_bundle(cur, revision, new_preview_id, new_zh_id, new_en_id)
                inserted.append(
                    {
                        "revision_id": revision.revision_id,
                        "revision_no": revision.revision_no,
                        "preview_version_id": new_preview_id,
                        "zh_narration_version_id": new_zh_id,
                        "en_narration_version_id": new_en_id,
                        "bundle_id": new_bundle_id,
                    }
                )

            conn.commit()
            print(json.dumps({"creator": FALLBACK_CREATOR, "inserted": inserted}, ensure_ascii=False, indent=2))
    except Exception:
        conn.rollback()
        raise
    finally:
        conn.close()


if __name__ == "__main__":
    main()
