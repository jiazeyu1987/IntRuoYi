from __future__ import annotations

import shutil
import sys
import tempfile
from pathlib import Path

import fitz
import win32com.client


SOURCE_DOC = Path(r"C:\Users\BJB110\Desktop\2\2\RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc")
TASK_DIR = Path(r"D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260516-six-route-report-doc-consistency-review")
OUTPUT_DIR = TASK_DIR / "artifacts" / "source-pages"


def export_pdf(source_doc: Path, target_pdf: Path) -> None:
    word = win32com.client.DispatchEx("Word.Application")
    word.Visible = False
    word.DisplayAlerts = 0
    doc = None
    try:
        doc = word.Documents.Open(str(source_doc), ReadOnly=True, AddToRecentFiles=False)
        doc.ExportAsFixedFormat(str(target_pdf), 17)
    finally:
        if doc is not None:
            try:
                doc.Close(False)
            except Exception:
                pass
        try:
            word.Quit()
        except Exception:
            pass


def render_pages(pdf_path: Path, output_dir: Path) -> None:
    output_dir.mkdir(parents=True, exist_ok=True)
    pdf = fitz.open(pdf_path)
    try:
        for page_index in range(pdf.page_count):
            page = pdf.load_page(page_index)
            pix = page.get_pixmap(matrix=fitz.Matrix(2, 2), alpha=False)
            out_path = output_dir / f"page-{page_index + 1:02d}.png"
            pix.save(out_path)
    finally:
        pdf.close()


def main() -> int:
    if not SOURCE_DOC.exists():
        print(f"missing source doc: {SOURCE_DOC}", file=sys.stderr)
        return 1
    temp_dir = Path(tempfile.mkdtemp(prefix="source-doc-render-"))
    temp_doc = temp_dir / "source.doc"
    temp_pdf = temp_dir / "source.pdf"
    try:
        shutil.copyfile(SOURCE_DOC, temp_doc)
        export_pdf(temp_doc, temp_pdf)
        render_pages(temp_pdf, OUTPUT_DIR)
        print(OUTPUT_DIR)
        return 0
    finally:
        shutil.rmtree(temp_dir, ignore_errors=True)


if __name__ == "__main__":
    raise SystemExit(main())
