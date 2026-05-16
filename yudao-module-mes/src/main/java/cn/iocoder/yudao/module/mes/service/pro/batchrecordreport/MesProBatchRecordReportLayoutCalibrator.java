package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class MesProBatchRecordReportLayoutCalibrator {

    private static final String DOCUMENT_TITLE = "球囊扩张压力泵生产记录";
    private static final String DOCUMENT_RECORD_LABEL = "记录编号";
    private static final String DOCUMENT_RECORD_CODE = "RE-PP-ID-01";
    private static final String DOCUMENT_VERSION_LABEL = "版本";
    private static final String DOCUMENT_VERSION = "A/1";
    private static final String DOCUMENT_SUMMARY_TITLE = "生产记录汇总表";
    private static final String DOCUMENT_EFFECTIVE_DATE = "生效日期：2026年02月02日";
    private static final int FOOTER_TARGET_ROW_INDEX = 92;
    private static final int TARGET_RENDER_WIDTH = 720;
    private static final int MIN_RENDER_CELL_WIDTH = 24;
    private static final int MIN_HEADER_CELL_WIDTH = 40;
    private static final String PROCESS_TEMPLATE_KEYWORD = "工序生产记录";
    private static final int PROCESS_TEMPLATE_TOTAL_COL_SPAN = 20;
    private static final int PROCESS_BODY_FONT_SIZE = 10;
    private static final int PROCESS_HEADER_FONT_SIZE = 11;

    public MesProBatchRecordParsedTable calibrate(MesProBatchRecordParsedTable parsedTable) {
        int columnCount = parsedTable.getColumnCount();
        int sourceWidth = resolveTableWidth(parsedTable.getRows());
        int renderWidth = resolveRenderWidth(sourceWidth);
        List<List<MesProBatchRecordParsedCell>> normalizedRows = normalizeImplicitMergedRows(
                parsedTable.getRows(), columnCount, sourceWidth, renderWidth);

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
            titleCell.setFontSize(14);
            titleCell.setHeightPx(32);
            return List.of(titleCell);
        }
        if (rowIndex == 1 && originalRow.size() == 6) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount,
                    new int[]{3, 3, 3, 3, 3, 4}, null), PROCESS_BODY_FONT_SIZE, 28, false);
        }
        if (rowIndex == 2 && originalRow.size() == 5) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount,
                    new int[]{2, 9, 3, 3, 2}, null), PROCESS_HEADER_FONT_SIZE, 32, true);
        }
        if (rowIndex == 3 && originalRow.size() == 4) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount,
                    new int[]{10, 3, 3, 3}, null), PROCESS_BODY_FONT_SIZE, 32, false);
        }
        if (rowIndex == 4 && textOf(originalRow.get(0)).startsWith("备注")) {
            MesProBatchRecordParsedCell noteCell = cloneCell(originalRow.get(0), scale);
            noteCell.setColSpan(columnCount);
            noteCell.setWidthPx(renderWidth);
            noteCell.setHorizontalAlign("left");
            noteCell.setFontSize(PROCESS_BODY_FONT_SIZE);
            noteCell.setHeightPx(28);
            return List.of(noteCell);
        }
        if (rowIndex == 5 && originalRow.size() == 5) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, PROCESS_TEMPLATE_TOTAL_COL_SPAN,
                    new int[]{5, 5, 5, 3, 2}, null), PROCESS_HEADER_FONT_SIZE, 30, true);
        }
        if (rowIndex == 6 && originalRow.size() == 14 && textOf(originalRow.get(0)).contains("操作")) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, PROCESS_TEMPLATE_TOTAL_COL_SPAN,
                    new int[]{3, 3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 3},
                    new int[]{2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2}), PROCESS_BODY_FONT_SIZE, 28, true);
        }
        if (rowIndex == 7 && originalRow.size() == 10 && textOf(originalRow.get(0)).contains("参考值")) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, PROCESS_TEMPLATE_TOTAL_COL_SPAN,
                    new int[]{1, 1, 1, 1, 2, 2, 2, 2, 2, 6}, null), PROCESS_BODY_FONT_SIZE, 26, false);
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

    private List<MesProBatchRecordParsedCell> tuneProcessRow(List<MesProBatchRecordParsedCell> row,
                                                             int fontSize,
                                                             int heightPx,
                                                             boolean bold) {
        for (MesProBatchRecordParsedCell cell : row) {
            cell.setFontSize(Math.min(cell.getFontSize(), fontSize));
            cell.setHeightPx(heightPx);
            if (bold) {
                cell.setBold(true);
            }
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
                .widthPx(Math.max(MIN_HEADER_CELL_WIDTH,
                        Math.round(tableWidth * (colSpan / (float) Math.max(totalColSpan, 1)))))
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
