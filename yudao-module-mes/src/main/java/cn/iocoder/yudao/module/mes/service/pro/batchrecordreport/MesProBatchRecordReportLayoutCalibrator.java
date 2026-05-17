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
    private static final int FOOTER_SPACER_ROW_COUNT = 0;
    private static final int PROCESS_TEMPLATE_TOTAL_COL_SPAN = 20;
    private static final int PROCESS_BODY_FONT_SIZE = 9;
    private static final int PROCESS_HEADER_FONT_SIZE = 10;
    private static final String PROCESS_TEMPLATE_KEYWORD = "工序生产记录";
    private static final String ROUGH_WASH_TEMPLATE_KEYWORD = "粗洗工序生产记录";
    private static final List<Integer> ROUGH_WASH_COLUMN_WIDTHS = List.of(
            34, 62, 72, 45, 65, 40, 40, 45, 45, 42,
            42, 42, 42, 45, 45, 65, 65, 65, 65, 65);
    private static final int ROUGH_WASH_COLUMN_COUNT = 20;

    public MesProBatchRecordParsedTable calibrate(MesProBatchRecordParsedTable parsedTable) {
        if (isRoughWashTemplate(parsedTable)) {
            return calibrateRoughWashFixedLayout(parsedTable);
        }

        int columnCount = Math.max(parsedTable.getColumnCount(), 1);
        int sourceWidth = resolveTableWidth(parsedTable.getRows(), columnCount);
        int renderWidth = resolveRenderWidth(sourceWidth, columnCount);
        List<List<MesProBatchRecordParsedCell>> normalizedRows = normalizeImplicitMergedRows(
                parsedTable.getRows(), columnCount, sourceWidth, renderWidth);

        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        rows.addAll(buildDocumentHeaderRows(columnCount, renderWidth));
        if (parsedTable.getSourceTableIndex() != null && parsedTable.getSourceTableIndex() == 1) {
            rows.add(buildFullWidthRow(DOCUMENT_SUMMARY_TITLE, columnCount, renderWidth, true, 10, 32));
        }
        rows.addAll(normalizedRows);
        for (int index = 0; index < FOOTER_SPACER_ROW_COUNT; index++) {
            rows.add(List.of());
        }
        rows.add(buildFullWidthRow(DOCUMENT_EFFECTIVE_DATE, columnCount, renderWidth, false, 8, 20, "left"));

        applySinglePageCompression(rows);

        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(parsedTable.getSourceTableIndex())
                .tableTitle(parsedTable.getTableTitle())
                .rowCount(rows.size())
                .columnCount(columnCount)
                .rows(rows)
                .build();
    }

    private MesProBatchRecordParsedTable calibrateRoughWashFixedLayout(MesProBatchRecordParsedTable parsedTable) {
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        rows.addAll(buildDocumentHeaderRows(ROUGH_WASH_COLUMN_COUNT, roughTableWidth()));
        rows.add(List.of(roughCell(0, "粗洗工序生产记录\n□关键/特殊工序   ☑非关键/特殊工序",
                1, 20, true, 10, 36, "center")));
        rows.add(List.of(
                roughCell(0, "生产批号", 1, 3, true, 10, 24, "center"),
                roughFillableBlank(3, 3, 24),
                roughCell(6, "产品规格", 1, 3, true, 10, 24, "center"),
                roughFillableBlank(9, 4, 24),
                roughCell(13, "生产依据", 1, 3, true, 10, 24, "center"),
                roughCell(16, "PP-ID-1-04（    /    ）", 1, 4, false, 10, 24, "center")
        ));
        rows.add(List.of(
                roughCell(0, vertical("生产前检查记录"), 3, 1, true, 10, 28, "center"),
                roughCell(1, "检查要求", 1, 12, true, 10, 24, "center"),
                roughCell(13, "结果", 1, 3, true, 10, 24, "center"),
                roughCell(16, "操作人/日期", 1, 2, true, 10, 24, "center"),
                roughCell(18, "复核人/日期", 1, 2, true, 10, 24, "center")
        ));
        rows.add(List.of(
                roughCell(1,
                        "1、工作场所无上批遗留的产品、文件或与本批产品生产无关的物料、工具；\n"
                                + "2、墙面、地面、天花板、灯具等环境清洁应符合《INT/PD/6.4 工作环境控制程序》。\n"
                                + "具体清场标准及内容依据《INT/GL/7.5.8-03 清场管理制度》执行。",
                        1, 12, false, 9, 36, "left"),
                roughCell(13, "□符合要求\n□不符合要求", 1, 3, false, 10, 36, "left"),
                roughFillableBlank(16, 2, 36),
                roughFillableBlank(18, 2, 36)
        ));
        rows.add(List.of(roughCell(1, "备注：检查结果符合要求后进行以下生产操作",
                1, 19, false, 10, 22, "left")));
        rows.add(List.of(
                roughCell(0, vertical("粗洗生产操作及自检记录"), 10, 1, true, 10, 28, "center"),
                roughCell(1, "设备编码", 1, 5, true, 10, 24, "center"),
                roughCell(6, "超声波清洗机： B09393", 1, 5, false, 10, 24, "center"),
                roughCell(11, "是否在计量效期内", 1, 5, true, 10, 24, "center"),
                roughCell(16, "□是  □否", 1, 4, false, 10, 24, "center")
        ));
        rows.add(List.of(
                roughCell(1, "操作\n日期", 2, 1, true, 10, 32, "center"),
                roughCell(2, "物料编码", 2, 1, true, 10, 32, "center"),
                roughCell(3, "物料\n名称", 2, 1, true, 10, 32, "center"),
                roughCell(4, "批号", 2, 1, true, 10, 32, "center"),
                roughCell(5, "清洗次数", 1, 2, true, 10, 24, "center"),
                roughCell(7, "清洗介质", 1, 2, true, 10, 24, "center"),
                roughCell(9, "清洗功率", 1, 2, true, 10, 24, "center"),
                roughCell(11, "清洗温度", 1, 2, true, 10, 24, "center"),
                roughCell(13, "清洗时间", 1, 2, true, 10, 24, "center"),
                roughCell(15, "生产\n数量/pcs", 2, 1, true, 10, 32, "center"),
                roughCell(16, "自检合格\n数量/pcs", 2, 1, true, 10, 32, "center"),
                roughCell(17, "不合格\n数量/pcs", 2, 1, true, 10, 32, "center"),
                roughCell(18, "操作人", 2, 1, true, 10, 32, "center"),
                roughCell(19, "复核人", 2, 1, true, 10, 32, "center")
        ));
        rows.add(List.of(
                roughCell(5, "参考值", 1, 1, true, 10, 22, "center"),
                roughCell(6, "实际", 1, 1, true, 10, 22, "center"),
                roughCell(7, "参考值", 1, 1, true, 10, 22, "center"),
                roughCell(8, "实际", 1, 1, true, 10, 22, "center"),
                roughCell(9, "参考值", 1, 1, true, 10, 22, "center"),
                roughCell(10, "实际", 1, 1, true, 10, 22, "center"),
                roughCell(11, "参考值", 1, 1, true, 10, 22, "center"),
                roughCell(12, "实际", 1, 1, true, 10, 22, "center"),
                roughCell(13, "参考值", 1, 1, true, 10, 22, "center"),
                roughCell(14, "实际", 1, 1, true, 10, 22, "center")
        ));
        for (int index = 0; index < 6; index++) {
            rows.add(buildRoughWashDetailRow());
        }
        rows.add(List.of(
                roughCell(1, "生产自检", 1, 3, true, 10, 28, "center"),
                roughCell(4, "合格标准：产品表面无油污、杂质或异物。\n检验方法：目测，洁净无尘布擦拭配件表面，应合格。",
                        1, 16, false, 9, 28, "left")
        ));
        rows.add(List.of(
                roughVisualBlank(0, 1, 24),
                roughCell(1, "生产批量汇总", 1, 13, true, 10, 24, "center"),
                roughVisualBlank(14, 1, 24),
                roughVisualBlank(15, 1, 24),
                roughVisualBlank(16, 1, 24),
                roughVisualBlank(17, 1, 24),
                roughVisualBlank(18, 1, 24),
                roughVisualBlank(19, 1, 24)
        ));
        rows.add(List.of(
                roughCell(0, vertical("生产后清场记录"), 3, 1, true, 10, 28, "center"),
                roughCell(1, "项目", 1, 3, true, 10, 24, "center"),
                roughCell(4, "要求", 1, 9, true, 10, 24, "center"),
                roughCell(13, "结果", 1, 3, true, 10, 24, "center"),
                roughCell(16, "操作人/日期", 1, 2, true, 10, 24, "center"),
                roughCell(18, "复核人/日期", 1, 2, true, 10, 24, "center")
        ));
        rows.add(List.of(
                roughCell(1, "物料", 1, 3, false, 10, 34, "center"),
                roughCell(4, "所有的物料转移到指定的区域存放并标识。", 1, 9, false, 9, 34, "center"),
                roughCell(13, "□是  □否", 1, 3, false, 10, 34, "center"),
                roughFillableBlank(16, 2, 34),
                roughFillableBlank(18, 2, 34)
        ));
        rows.add(List.of(
                roughCell(1, "清洁卫生", 1, 3, false, 10, 34, "center"),
                roughCell(4, "按《INT/GL/7.5.8-03 清场管理制度》、《INT/PD/6.4 工作环境控制程序》规程执行清洁设备、工器具及环境。",
                        1, 9, false, 9, 34, "center"),
                roughCell(13, "□是  □否", 1, 3, false, 10, 34, "center"),
                roughFillableBlank(16, 2, 34),
                roughFillableBlank(18, 2, 34)
        ));
        rows.add(List.of(roughCell(0, DOCUMENT_EFFECTIVE_DATE, 1, 20, false, 8, 20, "left")));

        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(parsedTable.getSourceTableIndex())
                .tableTitle(parsedTable.getTableTitle())
                .rowCount(rows.size())
                .columnCount(ROUGH_WASH_COLUMN_COUNT)
                .columnWidths(ROUGH_WASH_COLUMN_WIDTHS)
                .rows(rows)
                .build();
    }

    private List<MesProBatchRecordParsedCell> buildRoughWashDetailRow() {
        return List.of(
                roughFillableBlank(1, 1, 28),
                roughCell(2, "/", 1, 1, false, 10, 28, "center"),
                roughCell(3, "弹簧", 1, 1, false, 10, 28, "center"),
                roughFillableBlank(4, 1, 28),
                roughCell(5, "2", 1, 1, false, 10, 28, "center"),
                roughFillableBlank(6, 1, 28),
                roughCell(7, "自来\n水", 1, 1, false, 10, 28, "center"),
                roughFillableBlank(8, 1, 28),
                roughCell(9, "20-30\n%", 1, 1, false, 10, 28, "center"),
                roughFillableBlank(10, 1, 28),
                roughCell(11, "室温", 1, 1, false, 10, 28, "center"),
                roughFillableBlank(12, 1, 28),
                roughCell(13, "30min", 1, 1, false, 10, 28, "center"),
                roughFillableBlank(14, 1, 28),
                roughFillableBlank(15, 1, 28),
                roughFillableBlank(16, 1, 28),
                roughFillableBlank(17, 1, 28),
                roughFillableBlank(18, 1, 28),
                roughFillableBlank(19, 1, 28)
        );
    }

    private boolean isRoughWashTemplate(MesProBatchRecordParsedTable parsedTable) {
        if (parsedTable == null || parsedTable.getRows() == null) {
            return false;
        }
        if (parsedTable.getTableTitle() != null && parsedTable.getTableTitle().contains(ROUGH_WASH_TEMPLATE_KEYWORD)) {
            return true;
        }
        return parsedTable.getRows().stream()
                .flatMap(List::stream)
                .map(MesProBatchRecordParsedCell::getText)
                .filter(text -> text != null && !text.isBlank())
                .anyMatch(text -> text.contains(ROUGH_WASH_TEMPLATE_KEYWORD));
    }

    private MesProBatchRecordParsedCell roughCell(int startColumn, String text, int rowSpan, int colSpan,
                                                  boolean bold, int fontSize, int heightPx, String horizontalAlign) {
        return MesProBatchRecordParsedCell.builder()
                .text(text)
                .rowSpan(rowSpan)
                .colSpan(colSpan)
                .bold(bold)
                .fontSize(MesProBatchRecordReportShapeRules.clampFontSize(fontSize, bold))
                .horizontalAlign(horizontalAlign)
                .verticalAlign(MesProBatchRecordReportShapeRules.DEFAULT_VERTICAL_ALIGN)
                .widthPx(roughSpanWidth(startColumn, colSpan))
                .heightPx(MesProBatchRecordReportShapeRules.clampRowHeight(heightPx))
                .fillable(false)
                .visualBlank(false)
                .borderless(text != null && text.startsWith("生效日期"))
                .build();
    }

    private MesProBatchRecordParsedCell roughBlank(int startColumn, int colSpan, int heightPx) {
        return roughVisualBlank(startColumn, colSpan, heightPx);
    }

    private MesProBatchRecordParsedCell roughVisualBlank(int startColumn, int colSpan, int heightPx) {
        return MesProBatchRecordParsedCell.builder()
                .text(MesProBatchRecordReportShapeRules.normalizePaddingText())
                .rowSpan(1)
                .colSpan(colSpan)
                .bold(false)
                .fontSize(MesProBatchRecordReportShapeRules.DEFAULT_FONT_SIZE)
                .horizontalAlign(MesProBatchRecordReportShapeRules.DEFAULT_HORIZONTAL_ALIGN)
                .verticalAlign(MesProBatchRecordReportShapeRules.DEFAULT_VERTICAL_ALIGN)
                .widthPx(roughSpanWidth(startColumn, colSpan))
                .heightPx(MesProBatchRecordReportShapeRules.clampRowHeight(heightPx))
                .fillable(false)
                .visualBlank(true)
                .build();
    }

    private MesProBatchRecordParsedCell roughFillableBlank(int startColumn, int colSpan, int heightPx) {
        return MesProBatchRecordParsedCell.builder()
                .text(MesProBatchRecordReportShapeRules.normalizePaddingText())
                .rowSpan(1)
                .colSpan(colSpan)
                .bold(false)
                .fontSize(MesProBatchRecordReportShapeRules.DEFAULT_FONT_SIZE)
                .horizontalAlign("center")
                .verticalAlign(MesProBatchRecordReportShapeRules.DEFAULT_VERTICAL_ALIGN)
                .widthPx(roughSpanWidth(startColumn, colSpan))
                .heightPx(MesProBatchRecordReportShapeRules.clampRowHeight(heightPx))
                .fillable(false)
                .visualBlank(true)
                .build();
    }

    private int roughSpanWidth(int startColumn, int colSpan) {
        int width = 0;
        for (int offset = 0; offset < Math.max(colSpan, 1); offset++) {
            int columnIndex = startColumn + offset;
            if (columnIndex < 0 || columnIndex >= ROUGH_WASH_COLUMN_WIDTHS.size()) {
                throw new IllegalArgumentException("Rough wash fixed layout column span exceeds table width");
            }
            width += ROUGH_WASH_COLUMN_WIDTHS.get(columnIndex);
        }
        return width;
    }

    private int roughTableWidth() {
        return ROUGH_WASH_COLUMN_WIDTHS.stream().reduce(0, Integer::sum);
    }

    private String vertical(String text) {
        StringBuilder builder = new StringBuilder();
        for (int offset = 0; offset < text.length(); ) {
            if (!builder.isEmpty()) {
                builder.append("\n");
            }
            int codePoint = text.codePointAt(offset);
            builder.appendCodePoint(codePoint);
            offset += Character.charCount(codePoint);
        }
        return builder.toString();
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
                buildCell(DOCUMENT_TITLE, 2, leftColSpan, true, 10, "center", tableWidth, columnCount, 30),
                buildCell(DOCUMENT_RECORD_LABEL, 1, middleColSpan, true, 9, "center", tableWidth, columnCount, 26),
                buildCell(DOCUMENT_RECORD_CODE, 1, rightColSpan, true, 9, "center", tableWidth, columnCount, 26)
        ));
        rows.add(List.of(
                buildCell(DOCUMENT_VERSION_LABEL, 1, middleColSpan, true, 9, "center", tableWidth, columnCount, 26),
                buildCell(DOCUMENT_VERSION, 1, rightColSpan, true, 9, "center", tableWidth, columnCount, 26)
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
                    clonedCell.setFontSize(10);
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
            titleCell.setFontSize(10);
            titleCell.setHeightPx(30);
            return List.of(titleCell);
        }
        if (rowIndex == 1 && originalRow.size() == 6) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount,
                    new int[]{3, 3, 3, 3, 3, 4}, null), PROCESS_BODY_FONT_SIZE, 26, false);
        }
        if (rowIndex == 2 && originalRow.size() == 5) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount,
                    new int[]{2, 9, 3, 3, 2}, null), PROCESS_HEADER_FONT_SIZE, 28, true);
        }
        if (rowIndex == 3 && originalRow.size() == 4) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount,
                    new int[]{10, 3, 3, 3}, null), PROCESS_BODY_FONT_SIZE, 28, false);
        }
        if (rowIndex == 4 && textOf(originalRow.get(0)).startsWith("备注")) {
            MesProBatchRecordParsedCell noteCell = cloneCell(originalRow.get(0), scale);
            noteCell.setColSpan(columnCount);
            noteCell.setWidthPx(renderWidth);
            noteCell.setHorizontalAlign("left");
            noteCell.setFontSize(PROCESS_BODY_FONT_SIZE);
            noteCell.setHeightPx(24);
            return List.of(noteCell);
        }
        if (rowIndex == 5 && originalRow.size() == 5) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, PROCESS_TEMPLATE_TOTAL_COL_SPAN,
                    new int[]{5, 5, 5, 3, 2}, null), PROCESS_HEADER_FONT_SIZE, 28, true);
        }
        if (rowIndex == 6 && originalRow.size() == 14 && textOf(originalRow.get(0)).contains("操作")) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, PROCESS_TEMPLATE_TOTAL_COL_SPAN,
                    new int[]{3, 3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 3},
                    new int[]{2, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2}), PROCESS_BODY_FONT_SIZE, 26, true);
        }
        if (rowIndex == 7 && originalRow.size() == 10 && textOf(originalRow.get(0)).contains("参考值")) {
            return tuneProcessRow(cloneRowWithDistributedSpans(originalRow, scale, renderWidth, PROCESS_TEMPLATE_TOTAL_COL_SPAN,
                    new int[]{1, 1, 1, 1, 2, 2, 2, 2, 2, 6}, null), PROCESS_BODY_FONT_SIZE, 24, false);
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
            cloned.setWidthPx(Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX,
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
            cell.setFontSize(fontSize);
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

    private int resolveTableWidth(List<List<MesProBatchRecordParsedCell>> rows, int columnCount) {
        int width = columnCount * MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            int rowWidth = row.stream().mapToInt(MesProBatchRecordParsedCell::getWidthPx).sum();
            width = Math.max(width, rowWidth);
        }
        return Math.max(width, MesProBatchRecordReportShapeRules.TARGET_RENDER_WIDTH_PX);
    }

    private int resolveRenderWidth(int sourceWidth, int columnCount) {
        int minRequiredWidth = columnCount * MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX;
        int candidate = Math.min(sourceWidth, MesProBatchRecordReportShapeRules.TARGET_RENDER_WIDTH_PX);
        return Math.min(MesProBatchRecordReportShapeRules.TARGET_RENDER_WIDTH_PX,
                Math.max(minRequiredWidth, candidate));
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
        int width = Math.round(tableWidth * (colSpan / (float) Math.max(totalColSpan, 1)));
        return MesProBatchRecordParsedCell.builder()
                .text(text)
                .rowSpan(rowSpan)
                .colSpan(colSpan)
                .bold(bold)
                .fontSize(MesProBatchRecordReportShapeRules.clampFontSize(fontSize, bold))
                .horizontalAlign(horizontalAlign)
                .verticalAlign("middle")
                .widthPx(resolveSpanWidth(width, colSpan))
                .heightPx(MesProBatchRecordReportShapeRules.clampRowHeight(heightPx))
                .fillable(false)
                .borderless(text != null && text.startsWith("生效日期"))
                .build();
    }

    private MesProBatchRecordParsedCell cloneCell(MesProBatchRecordParsedCell source, float scale) {
        String text = source.getText();
        boolean fillable = MesProBatchRecordReportShapeRules.isFillable(source);
        String placeholder = MesProBatchRecordReportShapeRules.resolvePlaceholder(source);
        String inputType = MesProBatchRecordReportShapeRules.resolveInputType(source);
        return MesProBatchRecordParsedCell.builder()
                .text(text)
                .rowSpan(source.getRowSpan())
                .colSpan(source.getColSpan())
                .bold(source.isBold())
                .fontSize(MesProBatchRecordReportShapeRules.clampFontSize(source.getFontSize(), source.isBold()))
                .horizontalAlign(source.getHorizontalAlign())
                .verticalAlign(source.getVerticalAlign())
                .widthPx(resolveSpanWidth(Math.round(source.getWidthPx() * scale), Math.max(source.getColSpan(), 1)))
                .heightPx(MesProBatchRecordReportShapeRules.clampRowHeight(source.getHeightPx()))
                .fillable(fillable)
                .visualBlank(source.isVisualBlank())
                .borderless(source.isBorderless())
                .placeholder(placeholder)
                .inputType(inputType)
                .build();
    }

    private void applySinglePageCompression(List<List<MesProBatchRecordParsedCell>> rows) {
        normalizeCellWidths(rows);
        List<Integer> rowHeights = resolveRowHeights(rows);
        while (sumHeights(rowHeights) > MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX
                && shrinkFonts(rows)) {
            rowHeights = resolveRowHeights(rows);
        }
        if (sumHeights(rowHeights) > MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX) {
            rowHeights = shrinkRowHeights(rowHeights);
        }
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            int height = rowHeights.get(rowIndex);
            for (MesProBatchRecordParsedCell cell : rows.get(rowIndex)) {
                cell.setHeightPx(height);
            }
        }
    }

    private void normalizeCellWidths(List<List<MesProBatchRecordParsedCell>> rows) {
        for (List<MesProBatchRecordParsedCell> row : rows) {
            for (MesProBatchRecordParsedCell cell : row) {
                cell.setWidthPx(resolveSpanWidth(cell.getWidthPx(), Math.max(cell.getColSpan(), 1)));
            }
        }
    }

    private List<Integer> resolveRowHeights(List<List<MesProBatchRecordParsedCell>> rows) {
        List<Integer> rowHeights = new ArrayList<>(rows.size());
        for (List<MesProBatchRecordParsedCell> row : rows) {
            if (row.isEmpty()) {
                rowHeights.add(MesProBatchRecordReportShapeRules.MIN_ROW_HEIGHT_PX);
                continue;
            }
            int rowHeight = MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT;
            for (MesProBatchRecordParsedCell cell : row) {
                int fontSize = MesProBatchRecordReportShapeRules.clampFontSize(cell.getFontSize(), cell.isBold());
                String visibleText = cell.isFillable()
                        ? MesProBatchRecordReportShapeRules.resolvePlaceholder(cell)
                        : MesProBatchRecordReportShapeRules.normalizeRecognizedText(cell.getText());
                int estimatedHeight = MesProBatchRecordReportShapeRules.estimateRowHeight(
                        visibleText, Math.max(cell.getWidthPx(), MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX), fontSize);
                rowHeight = Math.max(rowHeight, Math.max(cell.getHeightPx(), estimatedHeight));
            }
            rowHeights.add(MesProBatchRecordReportShapeRules.clampRowHeight(rowHeight));
        }
        return rowHeights;
    }

    private boolean shrinkFonts(List<List<MesProBatchRecordParsedCell>> rows) {
        boolean changed = false;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            for (MesProBatchRecordParsedCell cell : row) {
                int current = MesProBatchRecordReportShapeRules.clampFontSize(cell.getFontSize(), cell.isBold());
                int next = MesProBatchRecordReportShapeRules.shrinkFontSize(current, cell.isBold());
                if (next < current) {
                    cell.setFontSize(next);
                    changed = true;
                }
            }
        }
        return changed;
    }

    private List<Integer> shrinkRowHeights(List<Integer> rowHeights) {
        List<Integer> heights = new ArrayList<>(rowHeights);
        int totalHeight = sumHeights(heights);
        while (totalHeight > MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX) {
            boolean changed = false;
            for (int index = 0; index < heights.size() && totalHeight > MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX; index++) {
                int current = heights.get(index);
                if (current > MesProBatchRecordReportShapeRules.MIN_ROW_HEIGHT_PX) {
                    heights.set(index, current - 1);
                    totalHeight--;
                    changed = true;
                }
            }
            if (!changed) {
                break;
            }
        }
        return heights;
    }

    private int sumHeights(List<Integer> rowHeights) {
        return rowHeights.stream().reduce(0, Integer::sum);
    }

    private int resolveSpanWidth(int widthPx, int colSpan) {
        int safeSpan = Math.max(colSpan, 1);
        int perColumnWidth = MesProBatchRecordReportShapeRules.clampColumnWidth(
                Math.max(1, Math.round(widthPx / (float) safeSpan)));
        return perColumnWidth * safeSpan;
    }

    private String textOf(MesProBatchRecordParsedCell cell) {
        return cell == null || cell.getText() == null ? "" : cell.getText().trim();
    }
}
