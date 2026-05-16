package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class MesProBatchRecordReportLayoutCalibrator {

    private static final String DOCUMENT_TITLE = "鐞冨泭鎵╁紶鍘嬪姏娉电敓浜ц褰?";
    private static final String DOCUMENT_RECORD_LABEL = "璁板綍缂栧彿";
    private static final String DOCUMENT_RECORD_CODE = "RE-PP-ID-01";
    private static final String DOCUMENT_VERSION_LABEL = "鐗堟湰";
    private static final String DOCUMENT_VERSION = "A/1";
    private static final String DOCUMENT_SUMMARY_TITLE = "鐢熶骇璁板綍姹囨€昏〃";
    private static final String DOCUMENT_EFFECTIVE_DATE = "鐢熸晥鏃ユ湡锛?026骞?2鏈?2鏃?";
    private static final int FOOTER_TARGET_ROW_INDEX = 92;
    private static final int TARGET_RENDER_WIDTH = 720;
    private static final int MIN_RENDER_CELL_WIDTH = 24;
    private static final int MIN_HEADER_CELL_WIDTH = 40;
    private static final String PROCESS_TEMPLATE_KEYWORD = "宸ュ簭鐢熶骇璁板綍";
    private static final int PROCESS_TEMPLATE_TOTAL_COL_SPAN = 20;

    public MesProBatchRecordParsedTable calibrate(MesProBatchRecordParsedTable parsedTable) {
        int columnCount = parsedTable.getColumnCount();
        int sourceWidth = resolveTableWidth(parsedTable.getRows());
        int renderWidth = resolveRenderWidth(sourceWidth);
        List<List<MesProBatchRecordParsedCell>> normalizedRows = normalizeImplicitMergedRows(parsedTable.getRows(),
                columnCount, sourceWidth, renderWidth);

        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        rows.addAll(buildDocumentHeaderRows(columnCount, renderWidth));
        if (parsedTable.getSourceTableIndex() != null && parsedTable.getSourceTableIndex() == 1) {
            rows.add(buildFullWidthRow(DOCUMENT_SUMMARY_TITLE, columnCount, renderWidth, true, 18, 40));
        }
        rows.addAll(normalizedRows);
        while (rows.size() < FOOTER_TARGET_ROW_INDEX - 1) {
            rows.add(List.of());
        }
        rows.add(buildFullWidthRow(DOCUMENT_EFFECTIVE_DATE, columnCount, renderWidth, false, 11, 28, "left"));

        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(parsedTable.getSourceTableIndex())
                .tableTitle(parsedTable.getTableTitle())
                .rowCount(rows.size())
                .columnCount(columnCount)
                .rows(rows)
                .build();
    }

    private List<List<MesProBatchRecordParsedCell>> buildDocumentHeaderRows(int columnCount, int tableWidth) {
        int leftColSpan = Math.max(1, Math.round(columnCount * 0.45f));
        int middleColSpan = Math.max(1, Math.round(columnCount * 0.20f));
        int rightColSpan = Math.max(1, columnCount - leftColSpan - middleColSpan);
        if (leftColSpan + middleColSpan + rightColSpan != columnCount) {
            rightColSpan = Math.max(1, columnCount - leftColSpan - middleColSpan);
            if (leftColSpan + middleColSpan + rightColSpan > columnCount) {
                leftColSpan = Math.max(1, columnCount - middleColSpan - rightColSpan);
            }
        }

        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        rows.add(List.of(
                buildCell(DOCUMENT_TITLE, 2, leftColSpan, true, 14, "center", tableWidth, columnCount, 30),
                buildCell(DOCUMENT_RECORD_LABEL, 1, middleColSpan, true, 12, "center", tableWidth, columnCount, 30),
                buildCell(DOCUMENT_RECORD_CODE, 1, rightColSpan, true, 12, "center", tableWidth, columnCount, 30)
        ));
        rows.add(List.of(
                buildCell(DOCUMENT_VERSION_LABEL, 1, middleColSpan, true, 12, "center", tableWidth, columnCount, 30),
                buildCell(DOCUMENT_VERSION, 1, rightColSpan, true, 12, "center", tableWidth, columnCount, 30)
        ));
        return rows;
    }

    private List<List<MesProBatchRecordParsedCell>> normalizeImplicitMergedRows(
            List<List<MesProBatchRecordParsedCell>> originalRows, int columnCount, int sourceWidth, int renderWidth) {
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        float scale = renderWidth / (float) sourceWidth;
        boolean processTemplate = originalRows.stream()
                .flatMap(List::stream)
                .map(MesProBatchRecordParsedCell::getText)
                .filter(text -> text != null && !text.isBlank())
                .findFirst()
                .map(text -> text.contains(PROCESS_TEMPLATE_KEYWORD))
                .orElse(false);
        for (int rowIndex = 0; rowIndex < originalRows.size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> originalRow = originalRows.get(rowIndex);
            if (processTemplate) {
                List<MesProBatchRecordParsedCell> specializedRow = normalizeProcessTemplateRow(
                        rowIndex, originalRow, columnCount, sourceWidth, renderWidth, scale);
                if (specializedRow != null) {
                    rows.add(specializedRow);
                    continue;
                }
            }
            List<MesProBatchRecordParsedCell> clonedRow = new ArrayList<>();
            for (MesProBatchRecordParsedCell originalCell : originalRow) {
                MesProBatchRecordParsedCell clonedCell = cloneCell(originalCell, scale);
                if (shouldExpandToFullWidth(originalRow, originalCell, columnCount, sourceWidth)) {
                    clonedCell.setColSpan(columnCount);
                    clonedCell.setWidthPx(renderWidth);
                    clonedCell.setHorizontalAlign("center");
                    clonedCell.setBold(true);
                    clonedCell.setFontSize(Math.max(clonedCell.getFontSize(), 12));
                }
                clonedRow.add(clonedCell);
            }
            rows.add(clonedRow);
        }
        return rows;
    }

    private List<MesProBatchRecordParsedCell> normalizeProcessTemplateRow(int rowIndex,
                                                                          List<MesProBatchRecordParsedCell> originalRow,
                                                                          int columnCount,
                                                                          int sourceWidth,
                                                                          int renderWidth,
                                                                          float scale) {
        if (originalRow.isEmpty()) {
            return null;
        }
        if (rowIndex == 0 && originalRow.size() == 1 && textOf(originalRow.get(0)).contains(PROCESS_TEMPLATE_KEYWORD)) {
            MesProBatchRecordParsedCell titleCell = cloneCell(originalRow.get(0), scale);
            titleCell.setColSpan(columnCount);
            titleCell.setWidthPx(renderWidth);
            titleCell.setHorizontalAlign("center");
            titleCell.setBold(true);
            titleCell.setFontSize(Math.max(titleCell.getFontSize(), 14));
            return List.of(titleCell);
        }
        if (rowIndex == 1 && originalRow.size() == 6) {
            return cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount,
                    new int[]{3, 3, 3, 3, 3, 4}, null);
        }
        if (rowIndex == 2 && originalRow.size() == 5) {
            return cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount,
                    new int[]{2, 9, 3, 3, 2}, null);
        }
        if (rowIndex == 3 && originalRow.size() == 4) {
            return cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount,
                    new int[]{10, 3, 3, 3}, null);
        }
        if (rowIndex == 4 && originalRow.size() == 1 && textOf(originalRow.get(0)).startsWith("澶囨敞")) {
            MesProBatchRecordParsedCell noteCell = cloneCell(originalRow.get(0), scale);
            noteCell.setColSpan(columnCount);
            noteCell.setWidthPx(renderWidth);
            noteCell.setHorizontalAlign("left");
            noteCell.setFontSize(Math.max(noteCell.getFontSize(), 11));
            return List.of(noteCell);
        }
        if (rowIndex == 5 && originalRow.size() == 5) {
            return cloneRowWithDistributedSpans(originalRow, scale, renderWidth, PROCESS_TEMPLATE_TOTAL_COL_SPAN,
                    new int[]{5, 5, 5, 3, 2}, null);
        }
        if (rowIndex == 6 && originalRow.size() == 14 && textOf(originalRow.get(0)).contains("鎿嶄綔")) {
            return cloneRowWithDistributedSpans(originalRow, scale, renderWidth, PROCESS_TEMPLATE_TOTAL_COL_SPAN,
                    new int[]{3, 3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 3},
                    new int[]{2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2});
        }
        if (rowIndex == 7 && originalRow.size() == 10 && textOf(originalRow.get(0)).contains("鍙傝€冨€?")) {
            return cloneRowWithDistributedSpans(originalRow, scale, renderWidth, PROCESS_TEMPLATE_TOTAL_COL_SPAN,
                    new int[]{1, 1, 1, 1, 2, 2, 2, 2, 2, 6}, null);
        }
        return null;
    }

    private List<MesProBatchRecordParsedCell> cloneRowWithDistributedSpans(List<MesProBatchRecordParsedCell> originalRow,
                                                                            float scale,
                                                                            int renderWidth,
                                                                            int totalColSpan,
                                                                            int[] colSpans,
                                                                            int[] rowSpans) {
        List<MesProBatchRecordParsedCell> row = new ArrayList<>();
        for (int index = 0; index < originalRow.size(); index++) {
            MesProBatchRecordParsedCell cloned = cloneCell(originalRow.get(index), scale);
            cloned.setColSpan(colSpans[index]);
            cloned.setWidthPx(Math.max(MIN_RENDER_CELL_WIDTH,
                    Math.round(renderWidth * (colSpans[index] / (float) totalColSpan))));
            if (rowSpans != null) {
                cloned.setRowSpan(rowSpans[index]);
            }
            row.add(cloned);
        }
        return row;
    }

    private boolean shouldExpandToFullWidth(List<MesProBatchRecordParsedCell> row, MesProBatchRecordParsedCell cell,
                                            int columnCount, int tableWidth) {
        return row.size() == 1
                && columnCount > 1
                && cell.getColSpan() == 1
                && cell.getWidthPx() >= Math.round(tableWidth * 0.85f);
    }

    private int resolveTableWidth(List<List<MesProBatchRecordParsedCell>> rows) {
        int width = 0;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            int rowWidth = row.stream().mapToInt(MesProBatchRecordParsedCell::getWidthPx).sum();
            width = Math.max(width, rowWidth);
        }
        return Math.max(width, 720);
    }

    private int resolveRenderWidth(int sourceWidth) {
        return Math.min(sourceWidth, TARGET_RENDER_WIDTH);
    }

    private List<MesProBatchRecordParsedCell> buildFullWidthRow(String text, int columnCount, int tableWidth,
                                                                boolean bold, int fontSize, int heightPx) {
        return buildFullWidthRow(text, columnCount, tableWidth, bold, fontSize, heightPx, "center");
    }

    private List<MesProBatchRecordParsedCell> buildFullWidthRow(String text, int columnCount, int tableWidth,
                                                                boolean bold, int fontSize, int heightPx,
                                                                String horizontalAlign) {
        return List.of(buildCell(text, 1, columnCount, bold, fontSize, horizontalAlign, tableWidth, columnCount, heightPx));
    }

    private MesProBatchRecordParsedCell buildCell(String text, int rowSpan, int colSpan, boolean bold, int fontSize,
                                                  String horizontalAlign, int tableWidth, int totalColSpan, int heightPx) {
        return MesProBatchRecordParsedCell.builder()
                .text(text)
                .rowSpan(rowSpan)
                .colSpan(colSpan)
                .bold(bold)
                .fontSize(fontSize)
                .horizontalAlign(horizontalAlign)
                .verticalAlign("middle")
                .widthPx(Math.max(MIN_HEADER_CELL_WIDTH, Math.round(tableWidth * (colSpan / (float) Math.max(totalColSpan, 1)))))
                .heightPx(heightPx)
                .build();
    }

    private MesProBatchRecordParsedCell cloneCell(MesProBatchRecordParsedCell source, float scale) {
        return MesProBatchRecordParsedCell.builder()
                .text(source.getText())
                .rowSpan(source.getRowSpan())
                .colSpan(source.getColSpan())
                .bold(source.isBold())
                .fontSize(source.getFontSize())
                .horizontalAlign(source.getHorizontalAlign())
                .verticalAlign(source.getVerticalAlign())
                .widthPx(Math.max(MIN_RENDER_CELL_WIDTH, Math.round(source.getWidthPx() * scale)))
                .heightPx(source.getHeightPx())
                .build();
    }

    private String textOf(MesProBatchRecordParsedCell cell) {
        return cell == null || cell.getText() == null ? "" : cell.getText().trim();
    }
}
