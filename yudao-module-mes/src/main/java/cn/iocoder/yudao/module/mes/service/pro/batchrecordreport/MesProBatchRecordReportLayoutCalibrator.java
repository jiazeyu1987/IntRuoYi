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
        for (List<MesProBatchRecordParsedCell> originalRow : originalRows) {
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
}
