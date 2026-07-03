package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    private static final String ROUGH_WASH_TEMPLATE_KEYWORD = "粗洗工序生产记录";
    private static final List<Integer> ROUGH_WASH_COLUMN_WIDTHS = List.of(
            34, 62, 72, 45, 65, 40, 40, 45, 45, 42,
            42, 42, 42, 45, 45, 65, 65, 65, 65, 65);
    private static final int ROUGH_WASH_COLUMN_COUNT = 20;
    private static final List<String> REPEATED_OPERATION_PARAMETER_LABELS = List.of(
            "清洗次数", "清洗介质", "清洗功率", "清洗温度", "清洗时间");
    private static final List<String> REPEATED_EQUIPMENT_MATRIX_LABELS = List.of(
            "封口热合机", "热合机", "自动热合机", "□是", "□否");
    private static final List<String> PACKED_MATERIAL_MATRIX_HEADERS = List.of(
            "物料编码", "物料名称", "批号", "物料编码", "物料名称", "批号");
    private static final int OVERVIEW_SECTION_CONTINUATION_MIN_GAP = 12;
    private static final int CHECKLIST_SIDE_HEADER_COL_SPAN = 1;
    private static final int[] CHECKLIST_OUTCOME_FIXED_TAIL_COL_SPANS = {3, 3, 3};
    private static final int[] CHECKLIST_HEADER_FIXED_TAIL_COL_SPANS = {3, 3, 3};
    private static final int[] CHECKLIST_BODY_FIXED_TAIL_COL_SPANS = {3, 3, 3};
    private static final List<String> CHECKLIST_HEADER_LABELS = List.of("检查要求", "结果", "操作人/日期", "复核人/日期");
    private static final int[] METADATA_LABEL_VALUE_PAIR_SPANS = {3, 4};
    private static final int OPERATION_BAND_LABEL_COL_SPAN = 3;
    private static final int OPERATION_BAND_SELF_INSPECTION_COL_SPAN = 3;
    private static final int OPERATION_BAND_TAIL_COL_SPAN = 2;

    public MesProBatchRecordParsedTable calibrate(MesProBatchRecordParsedTable parsedTable) {
        if (isRoughWashTemplate(parsedTable)) {
            return calibrateRoughWashFixedLayout(parsedTable);
        }

        int columnCount = Math.max(parsedTable.getColumnCount(), 1);
        int measuredSourceWidth = measureTableWidth(parsedTable.getRows(), columnCount);
        int sourceWidth = Math.max(measuredSourceWidth,
                MesProBatchRecordReportShapeRules.resolveTargetRenderWidth(columnCount));
        Map<String, Integer> rowSignatureCounts = MesProBatchRecordSharedRowTypeRules.countRowSignatures(parsedTable.getRows());
        boolean processTemplate = isSharedProcessTemplate(parsedTable)
                || isMultiSegmentProcessPage(parsedTable.getRows(), rowSignatureCounts);
        boolean sharedOverviewTemplate = isSharedOverviewTemplate(parsedTable);
        List<Integer> sourceColumnWidths = parsedTable.getColumnWidths();
        boolean preserveSourceGrid = shouldPreserveSourceGrid(parsedTable.getRows(), sourceColumnWidths, columnCount);
        int renderWidth = resolveRenderWidth(sourceWidth, measuredSourceWidth, columnCount,
                processTemplate || sharedOverviewTemplate,
                preserveSourceGrid,
                parsedTable.getRows());
        List<List<MesProBatchRecordParsedCell>> normalizedRows = normalizeImplicitMergedRows(
                parsedTable.getRows(), columnCount, sourceWidth, renderWidth, processTemplate,
                preserveSourceGrid ? sourceColumnWidths : List.of());
        if (processTemplate) {
            int effectiveColumnCount = Math.max(columnCount, resolveLogicalMaxColumnCount(normalizedRows, columnCount));
            if (effectiveColumnCount != columnCount) {
                columnCount = effectiveColumnCount;
                sourceColumnWidths = parsedTable.getColumnWidths();
                preserveSourceGrid = shouldPreserveSourceGrid(parsedTable.getRows(), sourceColumnWidths, columnCount);
                renderWidth = resolveRenderWidth(sourceWidth, measuredSourceWidth, columnCount, true,
                        preserveSourceGrid,
                        parsedTable.getRows());
                normalizedRows = normalizeImplicitMergedRows(
                        parsedTable.getRows(), columnCount, sourceWidth, renderWidth, true,
                        preserveSourceGrid ? sourceColumnWidths : List.of());
            }
        }

        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        rows.addAll(buildDocumentHeaderRows(columnCount, renderWidth));
        rows.addAll(normalizedRows);
        if (!preserveSourceGrid) {
            normalizeChecklistNarrativeBands(rows, columnCount, renderWidth, processTemplate);
            normalizeExplicitMaterialMatrixHeaderRows(rows, columnCount, renderWidth, processTemplate);
            normalizeOperationInstructionBands(rows, columnCount, renderWidth, processTemplate);
            expandPackedMaterialMatrixRows(rows, columnCount, renderWidth, processTemplate);
        }
        insertContinuationHeadersForLongRepeatedOperationSegments(rows, columnCount, renderWidth, processTemplate);
        insertContinuationHeadersForLongOverviewSections(rows, columnCount, renderWidth, sharedOverviewTemplate);
        if (!preserveSourceGrid) {
            mergeTrailingBlankColumnsAcrossRepeatedOperationBlocks(rows, columnCount, processTemplate);
        }
        enforceDeclaredColumnBudget(rows, columnCount, renderWidth, sourceColumnWidths);
        for (int index = 0; index < FOOTER_SPACER_ROW_COUNT; index++) {
            rows.add(List.of());
        }
        rows.add(buildFullWidthRow(DOCUMENT_EFFECTIVE_DATE, columnCount, renderWidth, false, 8, 20, "left"));

        List<Integer> fixedColumnWidths = resolveFixedColumnWidths(parsedTable, rows, columnCount, renderWidth,
                sharedOverviewTemplate, preserveSourceGrid);
        if (!preserveSourceGrid) {
            applySinglePageCompression(rows);
        }
        applyResolvedColumnWidths(rows, toIntArray(fixedColumnWidths));

        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(parsedTable.getSourceTableIndex())
                .tableTitle(parsedTable.getTableTitle())
                .rowCount(rows.size())
                .columnCount(columnCount)
                .columnWidths(fixedColumnWidths)
                .preserveSourceGrid(preserveSourceGrid)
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
        applySinglePageCompression(rows);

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
                .text("")
                .rowSpan(1)
                .colSpan(colSpan)
                .bold(false)
                .fontSize(MesProBatchRecordReportShapeRules.DEFAULT_FONT_SIZE)
                .horizontalAlign("center")
                .verticalAlign(MesProBatchRecordReportShapeRules.DEFAULT_VERTICAL_ALIGN)
                .widthPx(roughSpanWidth(startColumn, colSpan))
                .heightPx(MesProBatchRecordReportShapeRules.clampRowHeight(heightPx))
                .fillable(true)
                .visualBlank(false)
                .placeholder("")
                .inputType(MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT)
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
        int leftColSpan = Math.max(1, Math.round(columnCount * 0.50f));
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
            List<List<MesProBatchRecordParsedCell>> originalRows, int columnCount, int sourceWidth, int renderWidth,
            boolean processTemplate, List<Integer> sourceColumnWidths) {
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        float scale = renderWidth / (float) sourceWidth;
        Map<String, Integer> rowSignatureCounts = MesProBatchRecordSharedRowTypeRules.countRowSignatures(originalRows);
        Map<String, RowShapeTemplate> repeatedRowTemplates = new HashMap<>();
        Map<Integer, Integer> blockedUntilRowByColumn = new HashMap<>();

        for (int rowIndex = 0; rowIndex < originalRows.size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> originalRow = originalRows.get(rowIndex);
            String rowSignature = rowStructureKey(originalRow);
            if (processTemplate) {
                List<MesProBatchRecordParsedCell> specializedRow = normalizeProcessTemplateRow(
                        originalRows, rowIndex, originalRow, columnCount, renderWidth, scale, rowSignatureCounts,
                        sourceColumnWidths, blockedUntilRowByColumn);
                if (specializedRow != null) {
                    rows.add(specializedRow);
                    markBlockedColumns(specializedRow, rowIndex, blockedUntilRowByColumn);
                    if (shouldCacheRepeatedRowTemplate(originalRows, rowIndex, rowSignatureCounts)) {
                        repeatedRowTemplates.putIfAbsent(rowSignature, RowShapeTemplate.from(specializedRow));
                    }
                    continue;
                }
                RowShapeTemplate repeatedTemplate = repeatedRowTemplates.get(rowSignature);
                if (repeatedTemplate != null) {
                    List<MesProBatchRecordParsedCell> templatedRow = applyRowShapeTemplate(
                            originalRow, scale, renderWidth, columnCount, repeatedTemplate);
                    rows.add(templatedRow);
                    markBlockedColumns(templatedRow, rowIndex, blockedUntilRowByColumn);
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
            markBlockedColumns(clonedRow, rowIndex, blockedUntilRowByColumn);
        }
        return rows;
    }

    private void insertContinuationHeadersForLongRepeatedOperationSegments(List<List<MesProBatchRecordParsedCell>> rows,
                                                                           int columnCount,
                                                                           int renderWidth,
                                                                           boolean processTemplate) {
        if (!processTemplate || countDocumentHeaderRows(rows) > 1) {
            return;
        }
        int continuationIndex = resolveRepeatedOperationContinuationIndex(rows);
        if (continuationIndex < 0) {
            return;
        }
        rows.addAll(continuationIndex, buildDocumentHeaderRows(columnCount, renderWidth));
    }

    private int countDocumentHeaderRows(List<List<MesProBatchRecordParsedCell>> rows) {
        int count = 0;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            if (!row.isEmpty() && DOCUMENT_TITLE.equals(textOf(row.get(0)))) {
                count++;
            }
        }
        return count;
    }

    private int resolveRepeatedOperationContinuationIndex(List<List<MesProBatchRecordParsedCell>> rows) {
        List<Integer> operationParameterRows = new ArrayList<>();
        List<Integer> equipmentMatrixRows = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            if (isRepeatedOperationParameterRow(rows.get(index))) {
                operationParameterRows.add(index);
            }
            if (isRepeatedEquipmentMatrixRow(rows.get(index))) {
                equipmentMatrixRows.add(index);
            }
        }
        if (operationParameterRows.size() < 6) {
            return resolveRepeatedEquipmentMatrixContinuationIndex(rows, equipmentMatrixRows);
        }
        return operationParameterRows.get(3);
    }

    private int resolveRepeatedEquipmentMatrixContinuationIndex(List<List<MesProBatchRecordParsedCell>> rows,
                                                               List<Integer> equipmentMatrixRows) {
        if (equipmentMatrixRows.size() < 8) {
            return -1;
        }
        int continuationIndex = equipmentMatrixRows.get(equipmentMatrixRows.size() / 2);
        if (isInsideOpenVerticalMergeBand(rows, continuationIndex)) {
            return -1;
        }
        return continuationIndex;
    }

    private boolean isInsideOpenVerticalMergeBand(List<List<MesProBatchRecordParsedCell>> rows, int rowIndex) {
        for (int index = 0; index < rowIndex; index++) {
            List<MesProBatchRecordParsedCell> row = rows.get(index);
            if (row == null || row.isEmpty()) {
                continue;
            }
            for (MesProBatchRecordParsedCell cell : row) {
                if (Math.max(1, cell.getRowSpan()) > rowIndex - index) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isRepeatedOperationParameterRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return false;
        }
        StringBuilder combinedText = new StringBuilder();
        for (MesProBatchRecordParsedCell cell : row) {
            combinedText.append(textOf(cell));
        }
        int matchedLabelCount = 0;
        String text = combinedText.toString();
        for (String label : REPEATED_OPERATION_PARAMETER_LABELS) {
            if (text.contains(label)) {
                matchedLabelCount++;
            }
        }
        return matchedLabelCount >= 3;
    }

    private boolean isRepeatedEquipmentMatrixRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return false;
        }
        StringBuilder combinedText = new StringBuilder();
        for (MesProBatchRecordParsedCell cell : row) {
            combinedText.append(textOf(cell));
        }
        int matchedLabelCount = 0;
        String text = combinedText.toString();
        for (String label : REPEATED_EQUIPMENT_MATRIX_LABELS) {
            if (text.contains(label)) {
                matchedLabelCount++;
            }
        }
        return matchedLabelCount >= 3;
    }

    private void normalizeChecklistNarrativeBands(List<List<MesProBatchRecordParsedCell>> rows,
                                                  int columnCount,
                                                  int renderWidth,
                                                  boolean processTemplate) {
        if (!processTemplate || columnCount < 6) {
            return;
        }
        for (int rowIndex = resolveLeadingDocumentHeaderRowCount(rows); rowIndex < rows.size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            if (isChecklistOutcomeAlignmentHeaderRow(row)) {
                int bodyEndIndex = resolveChecklistOutcomeBodyEndIndex(rows, rowIndex + 1);
                rows.set(rowIndex, normalizeChecklistOutcomeAlignmentHeaderRow(
                        row, columnCount, renderWidth, Math.max(0, bodyEndIndex - rowIndex)));
                int blockedColumns = Math.max(1, rows.get(rowIndex).get(0).getColSpan());
                for (int bodyRowIndex = rowIndex + 1; bodyRowIndex <= bodyEndIndex; bodyRowIndex++) {
                    List<MesProBatchRecordParsedCell> bodyRow = rows.get(bodyRowIndex);
                    if (!isChecklistOutcomeBodyRow(bodyRow)) {
                        continue;
                    }
                    rows.set(bodyRowIndex, normalizeChecklistOutcomeBodyRow(
                            bodyRow, blockedColumns, columnCount, renderWidth));
                }
                rowIndex = Math.max(rowIndex, bodyEndIndex);
                continue;
            }
            if (!isChecklistNarrativeBandHeaderRow(row)) {
                continue;
            }
            int bandEndIndex = Math.min(rows.size() - 1, rowIndex + Math.max(1, row.get(0).getRowSpan()) - 1);
            if (!containsChecklistNarrativeBandRows(rows, rowIndex + 1, bandEndIndex)) {
                continue;
            }
            rows.set(rowIndex, normalizeChecklistNarrativeBandHeaderRow(row, columnCount, renderWidth));
            for (int bandRowIndex = rowIndex + 1; bandRowIndex <= bandEndIndex; bandRowIndex++) {
                List<MesProBatchRecordParsedCell> bandRow = rows.get(bandRowIndex);
                if (!isChecklistNarrativeBandRow(bandRow)) {
                    continue;
                }
                rows.set(bandRowIndex,
                        normalizeChecklistNarrativeBandRow(bandRow, columnCount - 1, renderWidth, columnCount));
            }
            rowIndex = bandEndIndex;
        }
    }

    private boolean isChecklistNarrativeBandHeaderRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.size() < 2) {
            return false;
        }
        MesProBatchRecordParsedCell firstCell = row.get(0);
        return Math.max(1, firstCell.getRowSpan()) >= 2
                && Math.max(1, firstCell.getColSpan()) > 1
                && isShortLabelText(textOf(firstCell));
    }

    private boolean containsChecklistNarrativeBandRows(List<List<MesProBatchRecordParsedCell>> rows,
                                                       int startRowIndex,
                                                       int endRowIndex) {
        for (int rowIndex = startRowIndex; rowIndex <= endRowIndex; rowIndex++) {
            if (isChecklistNarrativeBandRow(rows.get(rowIndex))) {
                return true;
            }
        }
        return false;
    }

    private boolean isChecklistNarrativeBandRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.size() < 4 || row.size() > 6) {
            return false;
        }
        int narrativeIndex = findNarrativeCellIndex(row);
        if (narrativeIndex != 1 || !isShortLabelText(textOf(row.get(0)))) {
            return false;
        }
        boolean hasTailOutcome = false;
        boolean hasTailBlank = false;
        for (int index = narrativeIndex + 1; index < row.size(); index++) {
            String text = textOf(row.get(index));
            if (containsChecklistChoice(text) || isShortLabelText(text)) {
                hasTailOutcome = true;
            }
            if (text.isBlank() || row.get(index).isVisualBlank()) {
                hasTailBlank = true;
            }
        }
        return hasTailOutcome && hasTailBlank;
    }

    private int findNarrativeCellIndex(List<MesProBatchRecordParsedCell> row) {
        int narrativeIndex = -1;
        for (int index = 0; index < row.size(); index++) {
            if (!looksLikeParagraphText(textOf(row.get(index)))) {
                continue;
            }
            if (narrativeIndex >= 0) {
                return -1;
            }
            narrativeIndex = index;
        }
        return narrativeIndex;
    }

    private boolean containsChecklistChoice(String text) {
        return normalizeStructureToken(text).contains("□");
    }

    private void normalizeExplicitMaterialMatrixHeaderRows(List<List<MesProBatchRecordParsedCell>> rows,
                                                           int columnCount,
                                                           int renderWidth,
                                                           boolean processTemplate) {
        if (!processTemplate || columnCount < PACKED_MATERIAL_MATRIX_HEADERS.size() + 1) {
            return;
        }
        for (int rowIndex = resolveLeadingDocumentHeaderRowCount(rows); rowIndex < rows.size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            if (!isExplicitMaterialMatrixHeaderRow(row)) {
                continue;
            }
            rows.set(rowIndex, normalizeExplicitMaterialMatrixHeaderRow(rows, rowIndex, columnCount, renderWidth));
        }
    }

    private boolean isExplicitMaterialMatrixHeaderRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.size() != PACKED_MATERIAL_MATRIX_HEADERS.size() + 1) {
            return false;
        }
        MesProBatchRecordParsedCell sideHeaderCell = row.get(0);
        if (sideHeaderCell == null || Math.max(1, sideHeaderCell.getColSpan()) != 1) {
            return false;
        }
        String sideHeaderText = textOf(sideHeaderCell).replace("\n", "").trim();
        if (sideHeaderText.isBlank()) {
            return false;
        }
        for (int index = 0; index < PACKED_MATERIAL_MATRIX_HEADERS.size(); index++) {
            if (!PACKED_MATERIAL_MATRIX_HEADERS.get(index).equals(textOf(row.get(index + 1)).trim())) {
                return false;
            }
        }
        return true;
    }

    private List<MesProBatchRecordParsedCell> normalizeExplicitMaterialMatrixHeaderRow(
            List<List<MesProBatchRecordParsedCell>> rows, int rowIndex, int columnCount, int renderWidth) {
        List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
        MesProBatchRecordParsedCell sideHeaderCell = cloneCell(row.get(0), 1.0f);
        sideHeaderCell.setColSpan(1);
        sideHeaderCell.setRowSpan(1);
        int availableColumns = Math.max(1, columnCount - 1);
        List<MesProBatchRecordParsedCell> headerCells = new ArrayList<>();
        for (int index = 1; index < row.size(); index++) {
            headerCells.add(cloneCell(row.get(index), 1.0f));
        }
        int[] colSpans = resolvePackedMaterialHeaderColSpans(headerCells, availableColumns);
        List<MesProBatchRecordParsedCell> normalized = new ArrayList<>();
        normalized.add(sideHeaderCell);
        normalized.addAll(cloneRowWithDistributedSpans(headerCells, 1.0f, renderWidth, availableColumns, colSpans, null));
        return tuneProcessRow(normalized, resolveStructuredFontSize(row), resolveStructuredHeight(row), true);
    }

    private int[] resolvePackedMaterialHeaderColSpans(List<MesProBatchRecordParsedCell> headerCells, int availableColumns) {
        if (headerCells == null || headerCells.size() != PACKED_MATERIAL_MATRIX_HEADERS.size()) {
            return distributeAdaptiveColSpans(headerCells, availableColumns);
        }
        int[] preferred = {5, 5, 1, 4, 4, 1};
        int preferredSum = sum(preferred);
        if (preferredSum == availableColumns) {
            return preferred;
        }
        int[] scaled = new int[preferred.length];
        int assigned = 0;
        for (int index = 0; index < preferred.length; index++) {
            scaled[index] = Math.max(1, Math.round(preferred[index] * availableColumns / (float) preferredSum));
            assigned += scaled[index];
        }
        scaled[scaled.length - 1] = Math.max(1, scaled[scaled.length - 1] + (availableColumns - assigned));
        return sum(scaled) == availableColumns ? scaled : distributeAdaptiveColSpans(headerCells, availableColumns);
    }

    private void normalizeOperationInstructionBands(List<List<MesProBatchRecordParsedCell>> rows,
                                                    int columnCount,
                                                    int renderWidth,
                                                    boolean processTemplate) {
        if (!processTemplate || columnCount < 12) {
            return;
        }
        for (int rowIndex = resolveLeadingDocumentHeaderRowCount(rows); rowIndex < rows.size() - 1; rowIndex++) {
            List<MesProBatchRecordParsedCell> equipmentRow = rows.get(rowIndex);
            List<MesProBatchRecordParsedCell> bodyRow = rows.get(rowIndex + 1);
            if (!isOperationInstructionEquipmentRow(equipmentRow) || !isOperationInstructionBodyRow(bodyRow)) {
                continue;
            }
            MesProBatchRecordParsedCell sharedSideHeader = resolveOrRestoreSharedOperationBandSideHeader(
                    rows, rowIndex, columnCount);
            int availableColumns = resolveOperationBandAvailableColumns(columnCount, sharedSideHeader);
            if (availableColumns < 10) {
                continue;
            }
            List<MesProBatchRecordParsedCell> normalizedEquipmentRow = normalizeOperationInstructionEquipmentRow(
                    equipmentRow, availableColumns, renderWidth, sharedSideHeader != null);
            List<MesProBatchRecordParsedCell> normalizedBodyRow = normalizeOperationInstructionBodyRow(
                    bodyRow, availableColumns, renderWidth, sharedSideHeader != null);
            rows.set(rowIndex, normalizedEquipmentRow);
            rows.set(rowIndex + 1, normalizedBodyRow);
            restoreOperationInstructionDetailRows(rows, rowIndex + 1, normalizedBodyRow, sharedSideHeader != null);
        }
    }

    private boolean isOperationInstructionEquipmentRow(List<MesProBatchRecordParsedCell> row) {
        String text = rowText(row);
        return text.contains("设备编码") && text.contains("是否在计量效期内");
    }

    private boolean isOperationInstructionBodyRow(List<MesProBatchRecordParsedCell> row) {
        String text = rowText(row);
        return text.contains("操作日期")
                && text.contains("生产自检")
                && text.contains("合格标准")
                && text.contains("生产数量/pcs");
    }

    private List<MesProBatchRecordParsedCell> normalizeOperationInstructionEquipmentRow(
            List<MesProBatchRecordParsedCell> row, int availableColumns, int renderWidth, boolean sharedSideHeaderPresent) {
        MesProBatchRecordParsedCell equipmentLabel = findCellContaining(row, "设备编码");
        MesProBatchRecordParsedCell equipmentValue = findFirstNonEmptyCellAfter(row, equipmentLabel, "是否在计量效期内");
        MesProBatchRecordParsedCell validityLabel = findCellContaining(row, "是否在计量效期内");
        MesProBatchRecordParsedCell validityValue = findCellContaining(row, "□");
        if (equipmentLabel == null || equipmentValue == null || validityLabel == null || validityValue == null) {
            return row;
        }
        int effectiveAvailableColumns = resolveOperationInstructionStructuredColumnCount(row, availableColumns);
        int labelSpan = sharedSideHeaderPresent ? OPERATION_BAND_LABEL_COL_SPAN : OPERATION_BAND_LABEL_COL_SPAN;
        int validityLabelSpan = 6;
        int validityValueSpan = 2;
        int valueSpan = effectiveAvailableColumns - labelSpan - validityLabelSpan - validityValueSpan;
        if (valueSpan < 6) {
            return row;
        }
        List<MesProBatchRecordParsedCell> normalized = new ArrayList<>();
        MesProBatchRecordParsedCell clonedLabel = cloneCell(equipmentLabel, 1.0f);
        clonedLabel.setColSpan(labelSpan);
        normalized.add(clonedLabel);

        MesProBatchRecordParsedCell clonedValue = cloneCell(equipmentValue, 1.0f);
        clonedValue.setColSpan(valueSpan);
        normalized.add(clonedValue);

        MesProBatchRecordParsedCell clonedValidityLabel = cloneCell(validityLabel, 1.0f);
        clonedValidityLabel.setColSpan(validityLabelSpan);
        normalized.add(clonedValidityLabel);

        MesProBatchRecordParsedCell clonedValidityValue = cloneCell(validityValue, 1.0f);
        clonedValidityValue.setColSpan(validityValueSpan);
        normalized.add(clonedValidityValue);
        return tuneProcessRow(normalized, resolveStructuredFontSize(row), Math.max(32, resolveStructuredHeight(row)), true);
    }

    private List<MesProBatchRecordParsedCell> normalizeOperationInstructionBodyRow(
            List<MesProBatchRecordParsedCell> row, int availableColumns, int renderWidth, boolean sharedSideHeaderPresent) {
        MesProBatchRecordParsedCell dateCell = findCellContaining(row, "操作日期");
        MesProBatchRecordParsedCell selfInspectionCell = findCellContaining(row, "生产自检");
        MesProBatchRecordParsedCell narrativeCell = findCellContaining(row, "合格标准");
        if (dateCell == null || selfInspectionCell == null || narrativeCell == null) {
            return row;
        }
        List<MesProBatchRecordParsedCell> tailCells = new ArrayList<>();
        for (MesProBatchRecordParsedCell cell : row) {
            String text = textOf(cell);
            if (text.contains("生产数量/pcs")
                    || text.contains("自检合格数量/pcs")
                    || text.contains("不合格数量/pcs")
                    || "操作人".equals(text)
                    || "复核人".equals(text)) {
                tailCells.add(cell);
            }
        }
        if (tailCells.size() < 5) {
            return row;
        }
        int effectiveAvailableColumns = resolveOperationInstructionStructuredColumnCount(row, availableColumns);
        int dateSpan = sharedSideHeaderPresent ? 1 : 1;
        int selfInspectionSpan = sharedSideHeaderPresent ? 3 : OPERATION_BAND_SELF_INSPECTION_COL_SPAN;
        int[] tailColSpans = resolveOperationInstructionTailColSpans(tailCells, sharedSideHeaderPresent);
        int fixedTailWidth = 0;
        for (int span : tailColSpans) {
            fixedTailWidth += span;
        }
        int narrativeSpan = effectiveAvailableColumns - dateSpan - selfInspectionSpan - fixedTailWidth;
        if (narrativeSpan < 8) {
            return row;
        }
        List<MesProBatchRecordParsedCell> normalized = new ArrayList<>();
        MesProBatchRecordParsedCell clonedDateCell = cloneCell(dateCell, 1.0f);
        clonedDateCell.setColSpan(dateSpan);
        normalized.add(clonedDateCell);

        MesProBatchRecordParsedCell clonedSelfInspectionCell = cloneCell(selfInspectionCell, 1.0f);
        clonedSelfInspectionCell.setColSpan(selfInspectionSpan);
        normalized.add(clonedSelfInspectionCell);

        MesProBatchRecordParsedCell clonedNarrativeCell = cloneCell(narrativeCell, 1.0f);
        clonedNarrativeCell.setColSpan(narrativeSpan);
        alignCellLeft(clonedNarrativeCell);
        normalized.add(clonedNarrativeCell);

        for (int index = 0; index < tailCells.size(); index++) {
            MesProBatchRecordParsedCell tailCell = tailCells.get(index);
            if (tailColSpans[index] <= 0) {
                continue;
            }
            MesProBatchRecordParsedCell clonedTailCell = cloneCell(tailCell, 1.0f);
            clonedTailCell.setColSpan(tailColSpans[index]);
            normalized.add(clonedTailCell);
        }
        int resolvedHeight = resolveChecklistNarrativeRowHeight(row, normalized);
        if (sharedSideHeaderPresent && textOf(narrativeCell).contains("合格标准")) {
            resolvedHeight = Math.max(resolvedHeight, 84);
        }
        return tuneProcessRow(normalized, PROCESS_BODY_FONT_SIZE, resolvedHeight, false);
    }

    private int[] resolveOperationInstructionTailColSpans(List<MesProBatchRecordParsedCell> tailCells,
                                                          boolean sharedSideHeaderPresent) {
        int[] colSpans = new int[tailCells.size()];
        for (int index = 0; index < colSpans.length; index++) {
            colSpans[index] = sharedSideHeaderPresent ? 1 : OPERATION_BAND_TAIL_COL_SPAN;
        }
        if (sharedSideHeaderPresent && colSpans.length >= 5) {
            for (int index = colSpans.length - 1; index >= 1; index--) {
                String currentText = textOf(tailCells.get(index));
                String previousText = textOf(tailCells.get(index - 1));
                if ("复核人".equals(currentText) && "操作人".equals(previousText)) {
                    colSpans[index - 1] = 0;
                    return colSpans;
                }
            }
            return colSpans;
        }
        if (colSpans.length < 5) {
            return colSpans;
        }
        for (int index = colSpans.length - 1; index >= 0; index--) {
            String text = textOf(tailCells.get(index));
            if ("操作人".equals(text) || "复核人".equals(text)) {
                colSpans[index] = 1;
                return colSpans;
            }
        }
        return colSpans;
    }

    private int resolveOperationInstructionStructuredColumnCount(List<MesProBatchRecordParsedCell> row, int availableColumns) {
        int sourceSpan = row.stream()
                .mapToInt(cell -> Math.max(1, cell.getColSpan()))
                .sum();
        if (sourceSpan >= 10) {
            return Math.max(10, Math.min(availableColumns, sourceSpan));
        }
        return Math.max(10, availableColumns);
    }

    private void restoreOperationInstructionDetailRows(List<List<MesProBatchRecordParsedCell>> rows,
                                                       int bodyRowIndex,
                                                       List<MesProBatchRecordParsedCell> bodyTemplateRow,
                                                       boolean sharedSideHeaderPresent) {
        if (rows == null || bodyTemplateRow == null || bodyTemplateRow.isEmpty()) {
            return;
        }
        List<Integer> detailRowIndexes = new ArrayList<>();
        for (int rowIndex = bodyRowIndex + 1; rowIndex < rows.size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            if (row == null || row.isEmpty()) {
                continue;
            }
            if (rowText(row).contains("生产批量汇总")) {
                mergeOperationInstructionNarrativeBand(rows, bodyRowIndex, detailRowIndexes);
                rows.set(rowIndex, normalizeOperationInstructionSummaryRow(row, bodyTemplateRow, sharedSideHeaderPresent));
                break;
            }
            if (!isOperationInstructionDetailBlankRow(row)) {
                break;
            }
            rows.set(rowIndex, buildOperationInstructionDetailRowFromTemplate(row, bodyTemplateRow));
            detailRowIndexes.add(rowIndex);
        }
    }

    private boolean isOperationInstructionDetailBlankRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return false;
        }
        return row.stream().allMatch(cell -> textOf(cell).isBlank() || cell.isVisualBlank());
    }

    private List<MesProBatchRecordParsedCell> buildOperationInstructionDetailRowFromTemplate(
            List<MesProBatchRecordParsedCell> sourceRow,
            List<MesProBatchRecordParsedCell> bodyTemplateRow) {
        List<MesProBatchRecordParsedCell> normalized = new ArrayList<>(bodyTemplateRow.size());
        int rowHeight = resolveStructuredHeight(sourceRow);
        for (MesProBatchRecordParsedCell templateCell : bodyTemplateRow) {
            MesProBatchRecordParsedCell cloned = cloneCell(templateCell, 1.0f);
            cloned.setText("");
            cloned.setBold(false);
            cloned.setRowSpan(1);
            cloned.setHeightPx(Math.max(18, rowHeight));
            normalized.add(cloned);
        }
        return tuneProcessRow(normalized, PROCESS_BODY_FONT_SIZE, Math.max(18, rowHeight), false);
    }

    private List<MesProBatchRecordParsedCell> normalizeOperationInstructionSummaryRow(
            List<MesProBatchRecordParsedCell> sourceRow,
            List<MesProBatchRecordParsedCell> bodyTemplateRow,
            boolean sharedSideHeaderPresent) {
        if (sourceRow == null || sourceRow.isEmpty() || bodyTemplateRow == null || bodyTemplateRow.size() < 4) {
            return sourceRow;
        }
        MesProBatchRecordParsedCell summaryCell = sourceRow.get(0);
        if (!textOf(summaryCell).contains("生产批量汇总")) {
            return sourceRow;
        }
        int leadingSpan = Math.max(1, bodyTemplateRow.get(0).getColSpan())
                + Math.max(1, bodyTemplateRow.get(1).getColSpan())
                + Math.max(1, bodyTemplateRow.get(2).getColSpan());
        List<MesProBatchRecordParsedCell> normalized = new ArrayList<>();
        MesProBatchRecordParsedCell clonedSummary = cloneCell(summaryCell, 1.0f);
        clonedSummary.setColSpan(leadingSpan);
        normalized.add(clonedSummary);
        for (int index = 3; index < bodyTemplateRow.size(); index++) {
            MesProBatchRecordParsedCell blank = cloneCell(bodyTemplateRow.get(index), 1.0f);
            blank.setText("");
            blank.setBold(false);
            blank.setRowSpan(1);
            normalized.add(blank);
        }
        if (!sharedSideHeaderPresent) {
            return normalized;
        }
        return normalized;
    }

    private void mergeOperationInstructionNarrativeBand(List<List<MesProBatchRecordParsedCell>> rows,
                                                        int bodyRowIndex,
                                                        List<Integer> detailRowIndexes) {
        if (rows == null || detailRowIndexes == null || detailRowIndexes.isEmpty()) {
            return;
        }
        List<MesProBatchRecordParsedCell> bodyRow = rows.get(bodyRowIndex);
        if (bodyRow == null || bodyRow.size() < 3) {
            return;
        }
        int mergedRowSpan = detailRowIndexes.size() + 1;
        // Remove continuation cells from right to left so later deletions do not shift
        // the remaining column skeleton and accidentally swallow neighboring blank cells.
        mergeOperationInstructionColumnGroup(bodyRow, detailRowIndexes, 2, mergedRowSpan, rows);
        mergeOperationInstructionColumnGroup(bodyRow, detailRowIndexes, 1, mergedRowSpan, rows);
    }

    private void mergeOperationInstructionColumnGroup(List<MesProBatchRecordParsedCell> bodyRow,
                                                      List<Integer> detailRowIndexes,
                                                      int bodyCellIndex,
                                                      int mergedRowSpan,
                                                      List<List<MesProBatchRecordParsedCell>> rows) {
        if (bodyCellIndex < 0 || bodyCellIndex >= bodyRow.size()) {
            return;
        }
        MesProBatchRecordParsedCell anchorCell = bodyRow.get(bodyCellIndex);
        anchorCell.setRowSpan(mergedRowSpan);
        for (Integer detailRowIndex : detailRowIndexes) {
            List<MesProBatchRecordParsedCell> detailRow = rows.get(detailRowIndex);
            if (detailRow == null || bodyCellIndex >= detailRow.size()) {
                continue;
            }
            detailRow.remove(bodyCellIndex);
        }
    }

    private MesProBatchRecordParsedCell resolveOrRestoreSharedOperationBandSideHeader(
            List<List<MesProBatchRecordParsedCell>> rows, int equipmentRowIndex, int columnCount) {
        MesProBatchRecordParsedCell existing = findSharedOperationBandSideHeader(rows, equipmentRowIndex);
        if (existing != null) {
            return existing;
        }
        int anchorRowIndex = findOperationBandAnchorRowIndex(rows, equipmentRowIndex, columnCount);
        if (anchorRowIndex < 0) {
            return null;
        }
        MesProBatchRecordParsedCell anchorCell = rows.get(anchorRowIndex).get(0);
        int continuationCount = countOperationBandContinuationRows(rows, anchorRowIndex, columnCount);
        if (continuationCount < 2) {
            return null;
        }
        anchorCell.setRowSpan(Math.max(Math.max(1, anchorCell.getRowSpan()), 1 + continuationCount));
        return anchorCell;
    }

    private MesProBatchRecordParsedCell findSharedOperationBandSideHeader(List<List<MesProBatchRecordParsedCell>> rows,
                                                                          int targetRowIndex) {
        if (rows == null || targetRowIndex <= 0) {
            return null;
        }
        for (int rowIndex = targetRowIndex - 1; rowIndex >= 0; rowIndex--) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            if (row == null || row.isEmpty()) {
                continue;
            }
            MesProBatchRecordParsedCell firstCell = row.get(0);
            if (Math.max(1, firstCell.getColSpan()) != 1 || Math.max(1, firstCell.getRowSpan()) < 2) {
                continue;
            }
            if (rowIndex + Math.max(1, firstCell.getRowSpan()) - 1 >= targetRowIndex) {
                return firstCell;
            }
        }
        return null;
    }

    private int findOperationBandAnchorRowIndex(List<List<MesProBatchRecordParsedCell>> rows,
                                                int equipmentRowIndex,
                                                int columnCount) {
        if (rows == null || equipmentRowIndex <= 0) {
            return -1;
        }
        for (int rowIndex = equipmentRowIndex - 1; rowIndex >= 0; rowIndex--) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            if (looksLikeOperationBandAnchorRow(row, columnCount)) {
                return rowIndex;
            }
            if (looksLikeIndependentOperationSectionBoundary(row)) {
                break;
            }
        }
        return -1;
    }

    private int countOperationBandContinuationRows(List<List<MesProBatchRecordParsedCell>> rows,
                                                   int anchorRowIndex,
                                                   int columnCount) {
        int continuationCount = 0;
        for (int rowIndex = anchorRowIndex + 1; rowIndex < rows.size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            if (!looksLikeOperationBandContinuationRow(row, columnCount)) {
                break;
            }
            continuationCount++;
        }
        return continuationCount;
    }

    private boolean looksLikeOperationBandAnchorRow(List<MesProBatchRecordParsedCell> row, int columnCount) {
        if (row == null || row.size() < 2) {
            return false;
        }
        MesProBatchRecordParsedCell firstCell = row.get(0);
        if (Math.max(1, firstCell.getColSpan()) != 1 || firstCell.getWidthPx() > 180) {
            return false;
        }
        String firstText = textOf(firstCell).replace("\n", "").trim();
        if (firstText.isBlank() || firstText.length() > 20) {
            return false;
        }
        int totalSpan = row.stream().mapToInt(cell -> Math.max(1, cell.getColSpan())).sum();
        if (totalSpan < columnCount - 1) {
            return false;
        }
        int repeatedHeaderCount = 0;
        boolean hasMultiLineBody = false;
        List<String> seen = new ArrayList<>();
        for (int index = 1; index < row.size(); index++) {
            String text = textOf(row.get(index)).trim();
            if (text.contains("\n")) {
                hasMultiLineBody = true;
            }
            if (text.isBlank() || text.length() > 10) {
                continue;
            }
            if (seen.contains(text)) {
                repeatedHeaderCount++;
            } else {
                seen.add(text);
            }
        }
        return hasMultiLineBody || repeatedHeaderCount >= 1;
    }

    private boolean looksLikeOperationBandContinuationRow(List<MesProBatchRecordParsedCell> row, int columnCount) {
        if (row == null || row.isEmpty()) {
            return false;
        }
        if (looksLikeIndependentOperationSectionBoundary(row)) {
            return false;
        }
        if (isOperationInstructionEquipmentRow(row)
                || isOperationInstructionBodyRow(row)
                || rowText(row).contains("生产批量汇总")) {
            return true;
        }
        int totalSpan = row.stream().mapToInt(cell -> Math.max(1, cell.getColSpan())).sum();
        return totalSpan >= Math.max(3, columnCount - 5);
    }

    private boolean looksLikeIndependentOperationSectionBoundary(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return false;
        }
        MesProBatchRecordParsedCell firstCell = row.get(0);
        String firstText = textOf(firstCell).replace("\n", "").trim();
        if (firstText.isBlank()) {
            return false;
        }
        if (Math.max(1, firstCell.getColSpan()) != 1 || firstCell.getWidthPx() > 180) {
            return false;
        }
        return firstText.endsWith("记录")
                || firstText.endsWith("信息")
                || firstText.contains("工序");
    }

    private int resolveOperationBandAvailableColumns(int columnCount, MesProBatchRecordParsedCell sharedSideHeader) {
        if (sharedSideHeader == null) {
            return Math.max(1, columnCount);
        }
        int blockedColumns = Math.max(1, sharedSideHeader.getColSpan());
        return Math.max(1, columnCount - blockedColumns);
    }

    private MesProBatchRecordParsedCell findCellContaining(List<MesProBatchRecordParsedCell> row, String fragment) {
        if (row == null || fragment == null) {
            return null;
        }
        for (MesProBatchRecordParsedCell cell : row) {
            if (textOf(cell).contains(fragment)) {
                return cell;
            }
        }
        return null;
    }

    private MesProBatchRecordParsedCell findFirstNonEmptyCellAfter(List<MesProBatchRecordParsedCell> row,
                                                                   MesProBatchRecordParsedCell anchor,
                                                                   String excludedFragment) {
        if (row == null || anchor == null) {
            return null;
        }
        boolean found = false;
        for (MesProBatchRecordParsedCell cell : row) {
            if (cell == anchor) {
                found = true;
                continue;
            }
            if (!found) {
                continue;
            }
            String text = textOf(cell);
            if (!text.isBlank() && (excludedFragment == null || !text.contains(excludedFragment)) && !containsChecklistChoice(text)) {
                return cell;
            }
        }
        return null;
    }

    private boolean isChecklistOutcomeAlignmentHeaderRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.size() < 4) {
            return false;
        }
        String firstText = textOf(row.get(0)).replace("\n", "");
        if (!firstText.contains("生产前检查记录") && !firstText.contains("生产后清场记录")) {
            return false;
        }
        int matched = 0;
        for (MesProBatchRecordParsedCell cell : row) {
            String text = textOf(cell);
            for (String label : CHECKLIST_HEADER_LABELS) {
                if (label.equals(text)) {
                    matched++;
                    break;
                }
            }
        }
        return matched >= 3;
    }

    private List<MesProBatchRecordParsedCell> normalizeChecklistOutcomeAlignmentHeaderRow(
            List<MesProBatchRecordParsedCell> row, int columnCount, int renderWidth, int bodyRowCount) {
        if (row.size() < 4 || columnCount < 5) {
            return row;
        }
        List<MesProBatchRecordParsedCell> normalized = new ArrayList<>();
        MesProBatchRecordParsedCell sideHeaderCell = cloneCell(row.get(0), 1.0f);
        sideHeaderCell.setColSpan(resolveChecklistHeaderSideSpan(row, columnCount));
        sideHeaderCell.setRowSpan(Math.max(Math.max(1, sideHeaderCell.getRowSpan()), 1 + bodyRowCount));
        sideHeaderCell.setHorizontalAlign("center");
        String normalizedText = textOf(sideHeaderCell).replace("\n", "");
        if (!normalizedText.isBlank()) {
            sideHeaderCell.setText(vertical(normalizedText));
        }
        normalized.add(sideHeaderCell);

        int[] tailColSpans = resolveChecklistOutcomeTailColSpans(columnCount, row.size() - 2);
        int tailCellCount = tailColSpans.length;
        int narrativeSpan = Math.max(1,
                columnCount - sideHeaderCell.getColSpan() - sum(tailColSpans));
        MesProBatchRecordParsedCell checkCell = cloneCell(resolveChecklistHeaderCheckCell(row), 1.0f);
        checkCell.setColSpan(narrativeSpan);
        normalized.add(checkCell);

        for (int offset = 0; offset < tailCellCount; offset++) {
            int index = Math.max(2, row.size() - tailCellCount) + offset;
            MesProBatchRecordParsedCell cloned = cloneCell(row.get(index), 1.0f);
            cloned.setColSpan(tailColSpans[offset]);
            normalized.add(cloned);
        }
        return tuneProcessRow(normalized, resolveStructuredFontSize(row), resolveStructuredHeight(row), true);
    }

    private int resolveChecklistHeaderSideSpan(List<MesProBatchRecordParsedCell> row, int columnCount) {
        if (columnCount < 5) {
            return 1;
        }
        return Math.min(CHECKLIST_SIDE_HEADER_COL_SPAN, Math.max(1, columnCount - 4));
    }

    private MesProBatchRecordParsedCell resolveChecklistHeaderCheckCell(List<MesProBatchRecordParsedCell> row) {
        for (MesProBatchRecordParsedCell cell : row) {
            if ("检查要求".equals(textOf(cell))) {
                return cell;
            }
        }
        return row.get(1);
    }

    private int resolveChecklistOutcomeBodyEndIndex(List<List<MesProBatchRecordParsedCell>> rows, int startRowIndex) {
        int bodyEndIndex = startRowIndex - 1;
        for (int rowIndex = startRowIndex; rowIndex < rows.size(); rowIndex++) {
            if (!isChecklistOutcomeBodyRow(rows.get(rowIndex))) {
                break;
            }
            bodyEndIndex = rowIndex;
        }
        return bodyEndIndex;
    }

    private boolean isChecklistOutcomeBodyRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.size() < 2 || row.size() > 4) {
            return false;
        }
        if (textOf(row.get(0)).startsWith("备注")) {
            return false;
        }
        if (!looksLikeParagraphText(textOf(row.get(0)))) {
            return false;
        }
        boolean hasOutcomeChoice = false;
        for (int index = 1; index < row.size(); index++) {
            String text = textOf(row.get(index));
            if (containsChecklistChoice(text) || isShortLabelText(text)) {
                hasOutcomeChoice = true;
                break;
            }
        }
        return hasOutcomeChoice;
    }

    private List<MesProBatchRecordParsedCell> normalizeChecklistOutcomeBodyRow(
            List<MesProBatchRecordParsedCell> row, int blockedColumns, int columnCount, int renderWidth) {
        int availableColumns = Math.max(1, columnCount - Math.max(1, blockedColumns));
        int[] tailColSpans = resolveChecklistOutcomeTailColSpans(availableColumns, row.size() - 1);
        if (availableColumns <= tailColSpans.length) {
            return row;
        }
        MesProBatchRecordParsedCell narrativeCell = cloneCell(row.get(0), 1.0f);
        narrativeCell.setColSpan(availableColumns - sum(tailColSpans));
        alignCellLeft(narrativeCell);

        List<MesProBatchRecordParsedCell> normalized = new ArrayList<>();
        normalized.add(narrativeCell);
        int tailStartIndex = Math.max(1, row.size() - tailColSpans.length);
        for (int offset = 0; offset < tailColSpans.length; offset++) {
            int sourceIndex = tailStartIndex + offset;
            MesProBatchRecordParsedCell tailCell = cloneCell(row.get(sourceIndex), 1.0f);
            tailCell.setColSpan(tailColSpans[offset]);
            normalized.add(tailCell);
        }
        return tuneProcessRow(normalized, PROCESS_BODY_FONT_SIZE,
                resolveChecklistNarrativeRowHeight(row, normalized), false);
    }

    private int[] resolveChecklistOutcomeTailColSpans(int availableColumns, int tailCellCount) {
        int resolvedTailCellCount = Math.max(0, Math.min(CHECKLIST_OUTCOME_FIXED_TAIL_COL_SPANS.length, tailCellCount));
        if (resolvedTailCellCount <= 0) {
            return new int[0];
        }
        int[] colSpans = new int[resolvedTailCellCount];
        int tailWidth = 0;
        for (int index = 0; index < resolvedTailCellCount; index++) {
            colSpans[index] = CHECKLIST_OUTCOME_FIXED_TAIL_COL_SPANS[index];
            tailWidth += colSpans[index];
        }
        if (tailWidth >= availableColumns) {
            for (int index = 0; index < resolvedTailCellCount; index++) {
                colSpans[index] = 1;
            }
        }
        return colSpans;
    }

    private int sum(int[] values) {
        int total = 0;
        for (int value : values) {
            total += value;
        }
        return total;
    }

    private List<Integer> buildChecklistOutcomeHeaderWidthHints(List<MesProBatchRecordParsedCell> row, int tailCellCount) {
        if (row == null || row.isEmpty()) {
            return List.of();
        }
        List<Integer> hints = new ArrayList<>(tailCellCount + 2);
        hints.add(resolveSourceCellWidth(row.get(0)));
        hints.add(resolveSourceCellWidth(resolveChecklistHeaderCheckCell(row)));
        int tailStart = Math.max(2, row.size() - tailCellCount);
        for (int index = tailStart; index < row.size(); index++) {
            hints.add(resolveSourceCellWidth(row.get(index)));
        }
        return hints;
    }

    private List<Integer> buildChecklistOutcomeBodyWidthHints(List<MesProBatchRecordParsedCell> row, int tailCellCount) {
        if (row == null || row.isEmpty()) {
            return List.of();
        }
        List<Integer> hints = new ArrayList<>(tailCellCount + 1);
        hints.add(resolveSourceCellWidth(row.get(0)));
        int tailStart = Math.max(1, row.size() - tailCellCount);
        for (int index = tailStart; index < row.size(); index++) {
            hints.add(resolveSourceCellWidth(row.get(index)));
        }
        return hints;
    }

    private List<Integer> buildWidthHints(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return List.of();
        }
        List<Integer> hints = new ArrayList<>(row.size());
        for (MesProBatchRecordParsedCell cell : row) {
            hints.add(resolveSourceCellWidth(cell));
        }
        return hints;
    }

    private int resolveSourceCellWidth(MesProBatchRecordParsedCell cell) {
        if (cell == null) {
            return MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX;
        }
        return Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX, cell.getWidthPx());
    }

    private void applySemanticGroupWidths(List<MesProBatchRecordParsedCell> normalizedRow,
                                          List<Integer> sourceWidthHints,
                                          int targetWidth,
                                          int fixedTailCellCount) {
        if (normalizedRow == null || normalizedRow.isEmpty()
                || sourceWidthHints == null || sourceWidthHints.size() != normalizedRow.size()
                || targetWidth <= 0) {
            return;
        }
        int[] weights = new int[sourceWidthHints.size()];
        int totalWeight = 0;
        for (int index = 0; index < sourceWidthHints.size(); index++) {
            weights[index] = Math.max(1, sourceWidthHints.get(index));
            totalWeight += weights[index];
        }
        if (fixedTailCellCount > 1 && weights.length >= fixedTailCellCount + 1) {
            int tailStart = weights.length - fixedTailCellCount;
            int tailTotal = 0;
            for (int index = tailStart; index < weights.length; index++) {
                tailTotal += weights[index];
            }
            int averageTailWidth = Math.max(1, Math.round(tailTotal / (float) fixedTailCellCount));
            for (int index = tailStart; index < weights.length; index++) {
                totalWeight -= weights[index];
                weights[index] = averageTailWidth;
                totalWeight += weights[index];
            }
        }

        int[] resolvedWidths = new int[normalizedRow.size()];
        double[] fractions = new double[normalizedRow.size()];
        int assignedWidth = 0;
        for (int index = 0; index < normalizedRow.size(); index++) {
            MesProBatchRecordParsedCell cell = normalizedRow.get(index);
            int minWidth = MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX * Math.max(1, cell.getColSpan());
            double exactWidth = targetWidth * (weights[index] / (double) Math.max(totalWeight, 1));
            int resolvedWidth = Math.max(minWidth, (int) Math.floor(exactWidth));
            resolvedWidths[index] = resolvedWidth;
            fractions[index] = exactWidth - Math.floor(exactWidth);
            assignedWidth += resolvedWidth;
        }
        while (assignedWidth < targetWidth) {
            int receiverIndex = findBestWidthReceiver(fractions);
            resolvedWidths[receiverIndex]++;
            fractions[receiverIndex] = 0;
            assignedWidth++;
        }
        while (assignedWidth > targetWidth) {
            int donorIndex = findBestSemanticWidthDonor(normalizedRow, resolvedWidths);
            if (donorIndex < 0) {
                break;
            }
            resolvedWidths[donorIndex]--;
            assignedWidth--;
        }
        for (int index = 0; index < normalizedRow.size(); index++) {
            normalizedRow.get(index).setWidthPx(resolvedWidths[index]);
        }
    }

    private int findBestSemanticWidthDonor(List<MesProBatchRecordParsedCell> normalizedRow, int[] resolvedWidths) {
        int bestIndex = -1;
        int bestSurplus = 0;
        for (int index = 0; index < normalizedRow.size(); index++) {
            int minWidth = MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX
                    * Math.max(1, normalizedRow.get(index).getColSpan());
            int surplus = resolvedWidths[index] - minWidth;
            if (surplus > bestSurplus) {
                bestSurplus = surplus;
                bestIndex = index;
            }
        }
        return bestIndex;
    }

    private List<MesProBatchRecordParsedCell> normalizeChecklistNarrativeBandHeaderRow(
            List<MesProBatchRecordParsedCell> row, int columnCount, int renderWidth) {
        MesProBatchRecordParsedCell sideHeaderCell = cloneCell(row.get(0), 1.0f);
        sideHeaderCell.setColSpan(1);
        sideHeaderCell.setHorizontalAlign("center");
        String normalizedText = textOf(sideHeaderCell).replace("\n", "");
        if (!normalizedText.isBlank()) {
            sideHeaderCell.setText(vertical(normalizedText));
        }
        int availableColumns = Math.max(1, columnCount - 1);
        List<MesProBatchRecordParsedCell> normalizedRow = new ArrayList<>();
        normalizedRow.add(sideHeaderCell);
        if (row.size() == 1) {
            return normalizedRow;
        }
        List<MesProBatchRecordParsedCell> tailCells = row.subList(1, row.size());
        int[] tailRowSpans = tailCells.stream()
                .mapToInt(cell -> Math.max(1, cell.getRowSpan()))
                .toArray();
        int[] tailColSpans = distributeChecklistHeaderColSpans(tailCells, availableColumns);
        int normalizedWidth = Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX * availableColumns,
                Math.round(renderWidth * (availableColumns / (float) Math.max(columnCount, 1))));
        normalizedRow.addAll(cloneRowWithDistributedSpans(
                tailCells, 1.0f, normalizedWidth, availableColumns, tailColSpans, tailRowSpans));
        return tuneProcessRow(normalizedRow, resolveStructuredFontSize(row), resolveStructuredHeight(row), true);
    }

    private List<MesProBatchRecordParsedCell> normalizeChecklistNarrativeBandRow(
            List<MesProBatchRecordParsedCell> row, int availableColumns, int renderWidth, int columnCount) {
        int[] rowSpans = row.stream()
                .mapToInt(cell -> Math.max(1, cell.getRowSpan()))
                .toArray();
        int[] colSpans = distributeChecklistNarrativeColSpans(row, availableColumns);
        if (colSpans == null) {
            return row;
        }
        int normalizedWidth = Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX * availableColumns,
                Math.round(renderWidth * (availableColumns / (float) Math.max(columnCount, 1))));
        List<MesProBatchRecordParsedCell> normalizedRow = cloneRowWithDistributedSpans(
                row, 1.0f, normalizedWidth, availableColumns, colSpans, rowSpans);
        alignFirstNarrativeCellLeft(normalizedRow);
        return tuneProcessRow(normalizedRow, PROCESS_BODY_FONT_SIZE,
                resolveChecklistNarrativeRowHeight(row, normalizedRow), false);
    }

    private int resolveChecklistNarrativeRowHeight(List<MesProBatchRecordParsedCell> sourceRow,
                                                   List<MesProBatchRecordParsedCell> normalizedRow) {
        int sourceHeight = sourceRow == null
                ? 0
                : sourceRow.stream().mapToInt(MesProBatchRecordParsedCell::getHeightPx).max().orElse(0);
        int estimatedHeight = MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT;
        if (normalizedRow != null) {
            for (MesProBatchRecordParsedCell cell : normalizedRow) {
                int fontSize = MesProBatchRecordReportShapeRules.clampFontSize(cell.getFontSize(), cell.isBold());
                String visibleText = MesProBatchRecordReportShapeRules.normalizeRecognizedText(cell.getText());
                estimatedHeight = Math.max(estimatedHeight,
                        MesProBatchRecordReportShapeRules.estimatePreservedRowHeight(
                                visibleText,
                                Math.max(cell.getWidthPx(), MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX),
                                fontSize));
            }
        }
        return MesProBatchRecordReportShapeRules.clampPreservedRowHeight(Math.max(sourceHeight, estimatedHeight));
    }

    private void alignCellLeft(MesProBatchRecordParsedCell cell) {
        if (cell != null) {
            cell.setHorizontalAlign("left");
        }
    }

    private int[] distributeChecklistNarrativeColSpans(List<MesProBatchRecordParsedCell> row, int totalColSpan) {
        if (!isChecklistNarrativeBandRow(row) || totalColSpan < row.size()) {
            return null;
        }
        int[] fixedTailTemplate = tryBuildChecklistFixedTailTemplate(row, totalColSpan, CHECKLIST_BODY_FIXED_TAIL_COL_SPANS);
        if (fixedTailTemplate != null) {
            return fixedTailTemplate;
        }
        int[] colSpans = new int[row.size()];
        for (int index = 0; index < row.size(); index++) {
            colSpans[index] = 1;
        }
        colSpans[0] = 3;
        for (int index = 2; index < row.size(); index++) {
            String text = textOf(row.get(index));
            colSpans[index] = text.isBlank() || row.get(index).isVisualBlank() ? 2 : 3;
        }
        int fixedColSpan = 0;
        for (int index = 0; index < row.size(); index++) {
            if (index == 1) {
                continue;
            }
            fixedColSpan += colSpans[index];
        }
        if (fixedColSpan >= totalColSpan) {
            return distributeAdaptiveColSpans(row, totalColSpan);
        }
        colSpans[1] = totalColSpan - fixedColSpan;
        int narrativeMaxColSpan = Math.max(5, (int) Math.ceil(totalColSpan * 0.5));
        while (colSpans[1] > narrativeMaxColSpan) {
            int receiverIndex = findChecklistNarrativeSpanReceiver(row, colSpans, totalColSpan);
            if (receiverIndex < 0) {
                break;
            }
            colSpans[1]--;
            colSpans[receiverIndex]++;
        }
        return colSpans;
    }

    private int findChecklistNarrativeSpanReceiver(List<MesProBatchRecordParsedCell> row,
                                                   int[] colSpans,
                                                   int totalColSpan) {
        for (int index = 2; index < row.size(); index++) {
            if (!textOf(row.get(index)).isBlank()
                    && colSpans[index] < resolveChecklistNarrativeTailSpanCap(row, index, totalColSpan)) {
                return index;
            }
        }
        if (colSpans[0] < 4) {
            return 0;
        }
        for (int index = row.size() - 1; index >= 2; index--) {
            if ((textOf(row.get(index)).isBlank() || row.get(index).isVisualBlank())
                    && colSpans[index] < resolveChecklistNarrativeTailSpanCap(row, index, totalColSpan)) {
                return index;
            }
        }
        return -1;
    }

    private int resolveChecklistNarrativeTailSpanCap(List<MesProBatchRecordParsedCell> row,
                                                     int index,
                                                     int totalColSpan) {
        boolean compactTailBand = row.size() <= 4;
        boolean blankTailCell = textOf(row.get(index)).isBlank() || row.get(index).isVisualBlank();
        if (compactTailBand) {
            return blankTailCell
                    ? Math.max(3, (int) Math.ceil(totalColSpan * 0.2))
                    : Math.max(4, (int) Math.ceil(totalColSpan * 0.18));
        }
        return blankTailCell ? 3 : 4;
    }

    private int[] distributeChecklistHeaderColSpans(List<MesProBatchRecordParsedCell> row, int totalColSpan) {
        int[] fixedTailTemplate = tryBuildChecklistFixedTailTemplate(row, totalColSpan, CHECKLIST_HEADER_FIXED_TAIL_COL_SPANS);
        if (fixedTailTemplate != null) {
            return fixedTailTemplate;
        }
        return distributeAdaptiveColSpans(row, totalColSpan);
    }

    private int[] tryBuildChecklistFixedTailTemplate(List<MesProBatchRecordParsedCell> row,
                                                     int totalColSpan,
                                                     int[] fixedTailColSpans) {
        if (row == null || row.size() < fixedTailColSpans.length + 1) {
            return null;
        }
        int[] colSpans = new int[row.size()];
        int tailStart = row.size() - fixedTailColSpans.length;
        int tailTotal = 0;
        for (int index = 0; index < fixedTailColSpans.length; index++) {
            int span = fixedTailColSpans[index];
            colSpans[tailStart + index] = span;
            tailTotal += span;
        }
        int headReserved = Math.max(3, Math.min(4, totalColSpan / 6));
        colSpans[0] = headReserved;
        int narrativeSpan = totalColSpan - headReserved - tailTotal;
        if (narrativeSpan < 4) {
            return null;
        }
        for (int index = 1; index < tailStart; index++) {
            colSpans[index] = index == 1 ? narrativeSpan : 1;
        }
        if (tailStart > 2) {
            int consumed = 0;
            for (int span : colSpans) {
                consumed += span;
            }
            if (consumed != totalColSpan) {
                colSpans[1] += totalColSpan - consumed;
            }
        }
        int sum = 0;
        for (int span : colSpans) {
            sum += span;
        }
        return sum == totalColSpan ? colSpans : null;
    }

    private void insertContinuationHeadersForLongOverviewSections(List<List<MesProBatchRecordParsedCell>> rows,
                                                                  int columnCount,
                                                                  int renderWidth,
                                                                  boolean sharedOverviewTemplate) {
        if (!sharedOverviewTemplate || countDocumentHeaderRows(rows) > 1) {
            return;
        }
        List<Integer> continuationIndexes = resolveOverviewSectionContinuationIndexes(rows);
        for (int index = continuationIndexes.size() - 1; index >= 0; index--) {
            rows.addAll(continuationIndexes.get(index), buildDocumentHeaderRows(columnCount, renderWidth));
        }
    }

    private List<Integer> resolveOverviewSectionContinuationIndexes(List<List<MesProBatchRecordParsedCell>> rows) {
        List<Integer> continuationIndexes = new ArrayList<>();
        int lastContinuationIndex = 0;
        for (int index = 0; index < rows.size(); index++) {
            if (!isOverviewSectionTitleRow(rows.get(index))) {
                continue;
            }
            if (index - lastContinuationIndex >= OVERVIEW_SECTION_CONTINUATION_MIN_GAP) {
                continuationIndexes.add(index);
                lastContinuationIndex = index;
            }
        }
        return continuationIndexes;
    }

    private boolean isOverviewSectionTitleRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty() || countNonEmptyCells(row) != 1) {
            return false;
        }
        String text = textOf(firstMeaningfulCell(row));
        return text.endsWith("信息") && text.length() <= 16;
    }

    private List<MesProBatchRecordParsedCell> normalizeProcessTemplateRow(List<List<MesProBatchRecordParsedCell>> originalRows,
                                                                           int rowIndex,
                                                                           List<MesProBatchRecordParsedCell> originalRow,
                                                                           int columnCount,
                                                                           int renderWidth,
                                                                           float scale,
                                                                           Map<String, Integer> rowSignatureCounts,
                                                                           List<Integer> sourceColumnWidths,
                                                                           Map<Integer, Integer> blockedUntilRowByColumn) {
        if (originalRow == null || originalRow.isEmpty()) {
            return null;
        }
        List<MesProBatchRecordParsedCell> sourceMappedRow = cloneRowWithSourceWidthSpans(
                originalRow, scale, renderWidth, columnCount, sourceColumnWidths, rowIndex, blockedUntilRowByColumn);
        if (isExplicitMaterialMatrixHeaderRow(originalRow)) {
            if (sourceMappedRow != null) {
                return tuneProcessRowKeepingHeight(sourceMappedRow, resolveStructuredFontSize(originalRow), true);
            }
            return normalizeExplicitMaterialMatrixHeaderRow(originalRows, rowIndex, columnCount, renderWidth);
        }
        MesProBatchRecordSharedRowTypeRules.RowType rowType =
                MesProBatchRecordSharedRowTypeRules.classifyRow(originalRows, rowIndex, rowSignatureCounts);
        if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.TITLE) {
            MesProBatchRecordParsedCell titleCell = cloneCell(firstMeaningfulCell(originalRow), scale);
            titleCell.setColSpan(columnCount);
            titleCell.setWidthPx(renderWidth);
            titleCell.setHorizontalAlign("center");
            titleCell.setBold(true);
            titleCell.setFontSize(10);
            titleCell.setHeightPx(sourceMappedRow != null ? resolveOriginalRowHeight(originalRow) : 30);
            return List.of(titleCell);
        }
        if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.FOOTER) {
            MesProBatchRecordParsedCell footerCell = cloneCell(firstMeaningfulCell(originalRow), scale);
            footerCell.setColSpan(columnCount);
            footerCell.setWidthPx(renderWidth);
            footerCell.setHorizontalAlign("left");
            footerCell.setFontSize(8);
            footerCell.setHeightPx(20);
            footerCell.setBorderless(true);
            return List.of(footerCell);
        }
        if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION
                && countNonEmptyCells(originalRow) == 1) {
            MesProBatchRecordParsedCell noteCell = cloneCell(firstMeaningfulCell(originalRow), scale);
            noteCell.setColSpan(columnCount);
            noteCell.setWidthPx(renderWidth);
            noteCell.setHorizontalAlign("left");
            noteCell.setFontSize(PROCESS_BODY_FONT_SIZE);
            noteCell.setHeightPx(sourceMappedRow != null
                    ? resolveOriginalRowHeight(originalRow)
                    : resolveNarrativeHeight(originalRow));
            return List.of(noteCell);
        }
        if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION) {
            if (sourceMappedRow != null) {
                alignFirstNarrativeCellLeft(sourceMappedRow);
                return tuneProcessRowKeepingHeight(sourceMappedRow, PROCESS_BODY_FONT_SIZE, false);
            }
            List<MesProBatchRecordParsedCell> mixedRow =
                    cloneRowWithAdaptiveSpans(originalRow, scale, renderWidth, columnCount);
            alignFirstNarrativeCellLeft(mixedRow);
            return tuneProcessRow(mixedRow, PROCESS_BODY_FONT_SIZE, 36, false);
        }
        if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.FIELD) {
            if (sourceMappedRow != null) {
                return tuneProcessRowKeepingHeight(sourceMappedRow, PROCESS_BODY_FONT_SIZE, false);
            }
            List<MesProBatchRecordParsedCell> metadataRow =
                    tryNormalizeMetadataLabelValuePairs(originalRow, scale, renderWidth, columnCount);
            if (metadataRow != null) {
                return tuneProcessRow(metadataRow, PROCESS_BODY_FONT_SIZE, 26, false);
            }
            return tuneProcessRow(cloneRowWithAdaptiveSpans(originalRow, scale, renderWidth, columnCount),
                    PROCESS_BODY_FONT_SIZE, 26, false);
        }
        if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.TABLE_HEADER
                || rowType == MesProBatchRecordSharedRowTypeRules.RowType.SUMMARY) {
            if (sourceMappedRow != null) {
                return tuneProcessRowKeepingHeight(sourceMappedRow,
                        resolveStructuredFontSize(originalRow), resolveStructuredBold(originalRow));
            }
            List<MesProBatchRecordParsedCell> verticalSideHeaderRow =
                    tryNormalizeLeadingOperationSideHeaderRow(originalRow, scale, renderWidth, columnCount);
            if (verticalSideHeaderRow != null) {
                return tuneProcessRow(verticalSideHeaderRow,
                        resolveStructuredFontSize(originalRow), resolveStructuredHeight(originalRow),
                        resolveStructuredBold(originalRow));
            }
            return tuneProcessRow(cloneRowWithAdaptiveSpans(originalRow, scale, renderWidth, columnCount),
                    resolveStructuredFontSize(originalRow), resolveStructuredHeight(originalRow), resolveStructuredBold(originalRow));
        }
        return null;
    }

    private List<MesProBatchRecordParsedCell> tryNormalizeLeadingOperationSideHeaderRow(
            List<MesProBatchRecordParsedCell> originalRow, float scale, int renderWidth, int columnCount) {
        if (originalRow == null || originalRow.size() < 2 || columnCount < 3) {
            return null;
        }
        MesProBatchRecordParsedCell sideHeader = originalRow.get(0);
        if (sideHeader == null || Math.max(1, sideHeader.getRowSpan()) < 2) {
            return null;
        }
        if (!looksLikeOperationSideHeaderText(textOf(sideHeader))) {
            return null;
        }

        List<MesProBatchRecordParsedCell> normalized = new ArrayList<>();
        MesProBatchRecordParsedCell normalizedSideHeader = cloneCell(sideHeader, scale);
        normalizedSideHeader.setColSpan(1);
        normalizedSideHeader.setWidthPx(Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX,
                Math.round(renderWidth / (float) Math.max(columnCount, 1))));
        normalized.add(normalizedSideHeader);

        List<MesProBatchRecordParsedCell> remainingCells = new ArrayList<>(originalRow.subList(1, originalRow.size()));
        int availableColumns = Math.max(remainingCells.size(), columnCount - 1);
        int[] colSpans = distributeAdaptiveColSpans(remainingCells, availableColumns);
        normalized.addAll(cloneRowWithDistributedSpans(remainingCells, scale,
                Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX * availableColumns,
                        renderWidth - normalizedSideHeader.getWidthPx()),
                availableColumns, colSpans, null));
        return normalized;
    }

    private boolean looksLikeOperationSideHeaderText(String text) {
        String normalized = normalizeStructureToken(text).replace(" ", "");
        return normalized.length() <= 24
                && normalized.contains("操作")
                && normalized.contains("自检")
                && normalized.endsWith("记录");
    }

    private boolean isMultiSegmentProcessPage(List<List<MesProBatchRecordParsedCell>> rows,
                                              Map<String, Integer> rowSignatureCounts) {
        if (rows == null || rows.isEmpty()) {
            return false;
        }
        boolean hasTitle = false;
        boolean hasMetadataOrNarrative = false;
        boolean hasStructuredSection = false;
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            if (row == null || row.isEmpty()) {
                continue;
            }
            MesProBatchRecordSharedRowTypeRules.RowType rowType =
                    MesProBatchRecordSharedRowTypeRules.classifyRow(rows, rowIndex, rowSignatureCounts);
            if (!hasTitle && rowType == MesProBatchRecordSharedRowTypeRules.RowType.TITLE) {
                hasTitle = true;
            }
            if (!hasMetadataOrNarrative && (rowType == MesProBatchRecordSharedRowTypeRules.RowType.FIELD
                    || rowType == MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION)) {
                hasMetadataOrNarrative = true;
            }
            if (!hasStructuredSection && (rowType == MesProBatchRecordSharedRowTypeRules.RowType.TABLE_HEADER
                    || rowType == MesProBatchRecordSharedRowTypeRules.RowType.DETAIL_DATA
                    || rowType == MesProBatchRecordSharedRowTypeRules.RowType.SUMMARY)) {
                hasStructuredSection = true;
            }
        }
        return hasTitle && hasStructuredSection && hasMetadataOrNarrative;
    }

    private Map<String, Integer> countRowSignatures(List<List<MesProBatchRecordParsedCell>> rows) {
        Map<String, Integer> counts = new HashMap<>();
        for (List<MesProBatchRecordParsedCell> row : rows) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            counts.merge(rowStructureKey(row), 1, Integer::sum);
        }
        return counts;
    }

    private boolean shouldCacheRepeatedRowTemplate(List<List<MesProBatchRecordParsedCell>> rows,
                                                   int rowIndex,
                                                   Map<String, Integer> rowSignatureCounts) {
        if (rows == null || rowIndex < 0 || rowIndex >= rows.size()) {
            return false;
        }
        List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
        if (row == null || row.isEmpty()) {
            return false;
        }
        MesProBatchRecordSharedRowTypeRules.RowType rowType =
                MesProBatchRecordSharedRowTypeRules.classifyRow(rows, rowIndex, rowSignatureCounts);
        return MesProBatchRecordSharedRowTypeRules.isStructuredTemplateRow(rowType)
                && rowSignatureCounts.getOrDefault(rowStructureKey(row), 0) >= 2;
    }

    private boolean isStructuredProcessRow(List<MesProBatchRecordParsedCell> row) {
        return isMetadataRow(row) || isStructuredHeaderRow(row) || isValueHeaderRow(row);
    }

    private boolean isRepeatedStructuredRow(List<MesProBatchRecordParsedCell> row,
                                            Map<String, Integer> rowSignatureCounts) {
        return isStructuredProcessRow(row) && rowSignatureCounts.getOrDefault(rowStructureKey(row), 0) >= 2;
    }

    private boolean isTitleLikeRow(List<List<MesProBatchRecordParsedCell>> rows, int rowIndex,
                                   List<MesProBatchRecordParsedCell> row) {
        return isFirstMeaningfulRow(rows, rowIndex)
                && countNonEmptyCells(row) == 1
                && normalizedTextLength(firstMeaningfulText(row)) >= 4;
    }

    private boolean isFooterDateRow(List<MesProBatchRecordParsedCell> row) {
        String text = firstMeaningfulText(row);
        return countNonEmptyCells(row) == 1 && text.startsWith("生效日期");
    }

    private boolean isNarrativeRow(List<MesProBatchRecordParsedCell> row) {
        if (countNonEmptyCells(row) != 1) {
            return false;
        }
        String text = firstMeaningfulText(row);
        return text.startsWith("备注") || text.startsWith("说明") || text.startsWith("补充说明")
                || normalizedTextLength(text) >= 18;
    }

    private boolean isMetadataRow(List<MesProBatchRecordParsedCell> row) {
        int nonEmptyCells = countNonEmptyCells(row);
        if (nonEmptyCells < 3 || nonEmptyCells > 8) {
            return false;
        }
        if (countLongTextCells(row) > 0) {
            return false;
        }
        return countShortLabelCells(row) >= 2 && countValueLikeCells(row) <= 1 && countBlankCells(row) >= 1;
    }

    private List<MesProBatchRecordParsedCell> tryNormalizeMetadataLabelValuePairs(
            List<MesProBatchRecordParsedCell> originalRow, float scale, int renderWidth, int columnCount) {
        if (!isMetadataLabelValuePairsRow(originalRow, columnCount)) {
            return null;
        }
        int pairCount = originalRow.size() / 2;
        int[] colSpans = new int[originalRow.size()];
        for (int pairIndex = 0; pairIndex < pairCount; pairIndex++) {
            int baseIndex = pairIndex * 2;
            colSpans[baseIndex] = METADATA_LABEL_VALUE_PAIR_SPANS[0];
            colSpans[baseIndex + 1] = METADATA_LABEL_VALUE_PAIR_SPANS[1];
        }
        return cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount, colSpans, null);
    }

    private boolean isMetadataLabelValuePairsRow(List<MesProBatchRecordParsedCell> row, int columnCount) {
        if (row == null || row.isEmpty() || row.size() % 2 != 0) {
            return false;
        }
        int pairCount = row.size() / 2;
        if (pairCount < 2) {
            return false;
        }
        int expectedTotalSpan = pairCount * (METADATA_LABEL_VALUE_PAIR_SPANS[0] + METADATA_LABEL_VALUE_PAIR_SPANS[1]);
        if (expectedTotalSpan != columnCount) {
            return false;
        }
        for (int pairIndex = 0; pairIndex < pairCount; pairIndex++) {
            String labelText = textOf(row.get(pairIndex * 2));
            String valueText = textOf(row.get(pairIndex * 2 + 1));
            if (!isShortLabelText(labelText)) {
                return false;
            }
            if (looksLikeParagraphText(valueText)) {
                return false;
            }
        }
        return true;
    }

    private boolean isMixedNarrativeStructuredRow(List<MesProBatchRecordParsedCell> row) {
        int nonEmptyCells = countNonEmptyCells(row);
        if (row == null || row.size() < 4 || nonEmptyCells < 2 || nonEmptyCells > 6) {
            return false;
        }
        return countLongTextCells(row) == 1
                && countShortLabelCells(row) >= 1
                && countValueLikeCells(row) <= Math.max(2, nonEmptyCells / 2);
    }

    private boolean isStructuredHeaderRow(List<MesProBatchRecordParsedCell> row) {
        int nonEmptyCells = countNonEmptyCells(row);
        if (nonEmptyCells < 3 || nonEmptyCells > 16) {
            return false;
        }
        if (countLongTextCells(row) > 0) {
            return false;
        }
        return countShortLabelCells(row) >= Math.max(3, (int) Math.ceil(nonEmptyCells * 0.6))
                && countValueLikeCells(row) <= 1;
    }

    private boolean isValueHeaderRow(List<MesProBatchRecordParsedCell> row) {
        int nonEmptyCells = countNonEmptyCells(row);
        if (nonEmptyCells < 4) {
            return false;
        }
        if (countLongTextCells(row) > 0 || countValueLikeCells(row) > 1) {
            return false;
        }
        int distinctTokens = (int) row.stream()
                .map(MesProBatchRecordParsedCell::getText)
                .map(this::normalizeStructureToken)
                .filter(text -> text != null && !text.isBlank())
                .distinct()
                .count();
        return distinctTokens <= Math.max(2, nonEmptyCells / 2);
    }

    private boolean isFirstMeaningfulRow(List<List<MesProBatchRecordParsedCell>> rows, int rowIndex) {
        for (int index = 0; index < rowIndex; index++) {
            if (countNonEmptyCells(rows.get(index)) > 0) {
                return false;
            }
        }
        return true;
    }

    private boolean appearsBeforeFirstRepeatedSection(List<List<MesProBatchRecordParsedCell>> rows, int rowIndex,
                                                      Map<String, Integer> rowSignatureCounts) {
        int firstRepeatedSectionIndex = findFirstRepeatedStructuredIndex(rows, rowSignatureCounts);
        return firstRepeatedSectionIndex < 0 || rowIndex < firstRepeatedSectionIndex;
    }

    private boolean appearsBeforeFirstDataBlock(List<List<MesProBatchRecordParsedCell>> rows, int rowIndex,
                                                Map<String, Integer> rowSignatureCounts) {
        int firstDataIndex = findFirstDataBlockIndex(rows, rowSignatureCounts);
        return firstDataIndex < 0 || rowIndex < firstDataIndex;
    }

    private int findFirstRepeatedStructuredIndex(List<List<MesProBatchRecordParsedCell>> rows,
                                                 Map<String, Integer> rowSignatureCounts) {
        for (int index = 0; index < rows.size(); index++) {
            List<MesProBatchRecordParsedCell> row = rows.get(index);
            if (isRepeatedStructuredRow(row, rowSignatureCounts)) {
                return index;
            }
        }
        return -1;
    }

    private int findFirstDataBlockIndex(List<List<MesProBatchRecordParsedCell>> rows,
                                        Map<String, Integer> rowSignatureCounts) {
        for (int index = 0; index < rows.size(); index++) {
            List<MesProBatchRecordParsedCell> row = rows.get(index);
            if (row == null || row.isEmpty()) {
                continue;
            }
            if (!isStructuredProcessRow(row)
                    && countValueLikeCells(row) >= Math.max(2, countNonEmptyCells(row) / 2)
                    && !isNarrativeRow(row)) {
                return index;
            }
        }
        return -1;
    }

    private int resolveStructuredFontSize(List<MesProBatchRecordParsedCell> row) {
        return MesProBatchRecordSharedRowTypeRules.isCompactTableHeaderRow(row)
                ? PROCESS_BODY_FONT_SIZE
                : PROCESS_HEADER_FONT_SIZE;
    }

    private int resolveStructuredHeight(List<MesProBatchRecordParsedCell> row) {
        return MesProBatchRecordSharedRowTypeRules.isCompactTableHeaderRow(row) ? 24 : 28;
    }

    private boolean resolveStructuredBold(List<MesProBatchRecordParsedCell> row) {
        return !MesProBatchRecordSharedRowTypeRules.isCompactTableHeaderRow(row);
    }

    private int resolveNarrativeHeight(List<MesProBatchRecordParsedCell> row) {
        return Math.max(24, Math.min(36, 18 + countNonEmptyCells(row) * 2));
    }

    private int resolveOriginalRowHeight(List<MesProBatchRecordParsedCell> row) {
        int rowHeight = 0;
        if (row != null) {
            for (MesProBatchRecordParsedCell cell : row) {
                if (cell != null) {
                    rowHeight = Math.max(rowHeight, cell.getHeightPx());
                }
            }
        }
        return MesProBatchRecordReportShapeRules.clampPreservedRowHeight(rowHeight);
    }

    private MesProBatchRecordParsedCell firstMeaningfulCell(List<MesProBatchRecordParsedCell> row) {
        for (MesProBatchRecordParsedCell cell : row) {
            if (cell != null && cell.getText() != null && !cell.getText().isBlank()) {
                return cell;
            }
        }
        return row.get(0);
    }

    private String firstMeaningfulText(List<MesProBatchRecordParsedCell> row) {
        MesProBatchRecordParsedCell cell = firstMeaningfulCell(row);
        return cell == null ? "" : textOf(cell);
    }

    private List<MesProBatchRecordParsedCell> cloneRowWithAdaptiveSpans(List<MesProBatchRecordParsedCell> originalRow,
                                                                        float scale,
                                                                        int renderWidth,
                                                                        int totalColSpan) {
        int safeTotalColSpan = Math.max(totalColSpan, originalRow.size());
        int[] colSpans = distributeAdaptiveColSpans(originalRow, safeTotalColSpan);
        return cloneRowWithDistributedSpans(originalRow, scale, renderWidth, safeTotalColSpan, colSpans, null);
    }

    private List<MesProBatchRecordParsedCell> cloneRowWithSourceWidthSpans(List<MesProBatchRecordParsedCell> originalRow,
                                                                          float scale,
                                                                          int renderWidth,
                                                                          int columnCount,
                                                                          List<Integer> sourceColumnWidths,
                                                                          int rowIndex,
                                                                          Map<Integer, Integer> blockedUntilRowByColumn) {
        if (originalRow == null || originalRow.isEmpty()
                || !hasUsableSourceColumnWidths(sourceColumnWidths, columnCount)) {
            return null;
        }
        int[] colSpans = resolveSourceWidthColSpans(
                originalRow, sourceColumnWidths, columnCount, rowIndex, blockedUntilRowByColumn);
        if (colSpans == null) {
            return null;
        }
        int[] rowSpans = originalRow.stream()
                .mapToInt(cell -> Math.max(1, cell.getRowSpan()))
                .toArray();
        return cloneRowWithDistributedSpans(originalRow, scale, renderWidth, columnCount, colSpans, rowSpans);
    }

    private int[] resolveSourceWidthColSpans(List<MesProBatchRecordParsedCell> row,
                                             List<Integer> sourceColumnWidths,
                                             int startColumn,
                                             int totalColumns) {
        if (row == null || sourceColumnWidths == null || startColumn < 0
                || startColumn >= sourceColumnWidths.size()) {
            return null;
        }
        int[] colSpans = new int[row.size()];
        int cursor = startColumn;
        int maxColumn = Math.min(sourceColumnWidths.size(), startColumn + Math.max(1, totalColumns));
        for (int index = 0; index < row.size(); index++) {
            MesProBatchRecordParsedCell cell = row.get(index);
            if (cursor >= maxColumn) {
                return null;
            }
            int remainingCells = row.size() - index;
            int remainingColumns = maxColumn - cursor;
            if (remainingColumns < remainingCells) {
                return null;
            }
            int span = resolveWidthMappedSpan(cell, sourceColumnWidths, cursor, maxColumn, remainingCells);
            colSpans[index] = Math.max(1, span);
            cursor += colSpans[index];
        }
        return cursor <= maxColumn ? colSpans : null;
    }

    private int[] resolveSourceWidthColSpans(List<MesProBatchRecordParsedCell> row,
                                             List<Integer> sourceColumnWidths,
                                             int columnCount,
                                             int rowIndex,
                                             Map<Integer, Integer> blockedUntilRowByColumn) {
        if (row == null || sourceColumnWidths == null || columnCount <= 0) {
            return null;
        }
        int[] colSpans = new int[row.size()];
        int cursor = 0;
        int maxColumn = Math.min(sourceColumnWidths.size(), columnCount);
        for (int index = 0; index < row.size(); index++) {
            while (blockedUntilRowByColumn != null
                    && blockedUntilRowByColumn.getOrDefault(cursor, -1) >= rowIndex) {
                cursor++;
            }
            if (cursor >= maxColumn) {
                return null;
            }
            int remainingCells = row.size() - index;
            if (countAvailableColumns(cursor, maxColumn, rowIndex, blockedUntilRowByColumn) < remainingCells) {
                return null;
            }
            MesProBatchRecordParsedCell cell = row.get(index);
            int span = resolveWidthMappedSpan(cell, sourceColumnWidths, cursor, maxColumn, remainingCells);
            colSpans[index] = Math.max(1, span);
            cursor += colSpans[index];
        }
        return colSpans;
    }

    private int countAvailableColumns(int startColumn,
                                      int maxColumn,
                                      int rowIndex,
                                      Map<Integer, Integer> blockedUntilRowByColumn) {
        int count = 0;
        for (int columnIndex = startColumn; columnIndex < maxColumn; columnIndex++) {
            if (blockedUntilRowByColumn != null
                    && blockedUntilRowByColumn.getOrDefault(columnIndex, -1) >= rowIndex) {
                continue;
            }
            count++;
        }
        return count;
    }

    private int resolveWidthMappedSpan(MesProBatchRecordParsedCell cell,
                                       List<Integer> sourceColumnWidths,
                                       int startColumn,
                                       int maxColumn,
                                       int remainingCells) {
        int sourceWidth = Math.max(1, cell == null ? 0 : cell.getWidthPx());
        int totalSourceWidth = sourceColumnWidths.stream().mapToInt(width -> Math.max(1, width)).sum();
        if (remainingCells == 1 && sourceWidth >= totalSourceWidth * 0.92f) {
            return Math.max(1, maxColumn - startColumn);
        }
        if (sourceWidth <= sourceColumnWidths.get(startColumn) * 1.25f) {
            return 1;
        }
        int accumulatedWidth = 0;
        int maxSpan = Math.max(1, maxColumn - startColumn - Math.max(0, remainingCells - 1));
        for (int span = 1; span <= maxSpan; span++) {
            accumulatedWidth += Math.max(1, sourceColumnWidths.get(startColumn + span - 1));
            if (accumulatedWidth >= sourceWidth * 0.85f) {
                return span;
            }
        }
        return maxSpan;
    }

    private int[] distributeAdaptiveColSpans(List<MesProBatchRecordParsedCell> originalRow, int totalColSpan) {
        int size = originalRow.size();
        int[] colSpans = new int[size];
        int totalWeight = 0;
        int[] weights = new int[size];
        for (int index = 0; index < size; index++) {
            weights[index] = estimateCellWeight(originalRow, index, totalColSpan);
            totalWeight += weights[index];
            colSpans[index] = 1;
        }
        int remaining = totalColSpan - size;
        while (remaining > 0) {
            int bestIndex = 0;
            int bestScore = Integer.MIN_VALUE;
            for (int index = 0; index < size; index++) {
                int score = weights[index] * 100 - colSpans[index] * totalWeight;
                if (score > bestScore) {
                    bestScore = score;
                    bestIndex = index;
                }
            }
            colSpans[bestIndex]++;
            remaining--;
        }
        return colSpans;
    }


    private int estimateCellWeight(List<MesProBatchRecordParsedCell> row, int index, int totalColSpan) {
        MesProBatchRecordParsedCell cell = row.get(index);
        String text = normalizeStructureToken(cell == null ? null : cell.getText());
        if (text.isBlank()) {
            return 1;
        }
        int widthFloor = MesProBatchRecordReportShapeRules.resolveDenseTailColumnWidthFloor(text, index, totalColSpan);
        if (looksLikeParagraphText(text)) {
            int base = Math.max(6, Math.min(14, text.length() / 5 + 2));
            if (index == 0 || index == 1) {
                base += 2;
            }
            return Math.min(16, base);
        }
        int weight = Math.max(1, Math.min(6, text.length() / 3 + 1));
        if (widthFloor >= MesProBatchRecordReportShapeRules.DENSE_TAIL_UNIT_COLUMN_WIDTH_FLOOR_PX) {
            weight += 3;
        } else if (widthFloor >= MesProBatchRecordReportShapeRules.DENSE_TAIL_COLUMN_WIDTH_FLOOR_PX) {
            weight += 2;
        } else if (widthFloor > 0) {
            weight += 1;
        }
        return Math.min(8, weight);
    }

    private void alignFirstNarrativeCellLeft(List<MesProBatchRecordParsedCell> row) {
        if (row == null) {
            return;
        }
        for (MesProBatchRecordParsedCell cell : row) {
            if (looksLikeParagraphText(textOf(cell))) {
                cell.setHorizontalAlign("left");
                return;
            }
        }
    }

    private int countNonEmptyCells(List<MesProBatchRecordParsedCell> row) {
        int count = 0;
        for (MesProBatchRecordParsedCell cell : row) {
            if (cell != null && cell.getText() != null && !cell.getText().isBlank()) {
                count++;
            }
        }
        return count;
    }

    private int countBlankCells(List<MesProBatchRecordParsedCell> row) {
        return Math.max(0, row.size() - countNonEmptyCells(row));
    }

    private int countShortLabelCells(List<MesProBatchRecordParsedCell> row) {
        int count = 0;
        for (MesProBatchRecordParsedCell cell : row) {
            if (isShortLabelText(textOf(cell))) {
                count++;
            }
        }
        return count;
    }

    private int countLongTextCells(List<MesProBatchRecordParsedCell> row) {
        int count = 0;
        for (MesProBatchRecordParsedCell cell : row) {
            if (looksLikeParagraphText(textOf(cell))) {
                count++;
            }
        }
        return count;
    }

    private int countValueLikeCells(List<MesProBatchRecordParsedCell> row) {
        int count = 0;
        for (MesProBatchRecordParsedCell cell : row) {
            if (isValueLikeText(textOf(cell))) {
                count++;
            }
        }
        return count;
    }

    private boolean isShortLabelText(String text) {
        String normalized = normalizeStructureToken(text);
        return !normalized.isBlank() && normalized.length() <= 12 && !looksLikeParagraphText(normalized);
    }

    private boolean looksLikeParagraphText(String text) {
        String normalized = normalizeStructureToken(text);
        return normalized.length() >= 18 || normalized.contains("\n") || normalized.contains("。")
                || normalized.contains("，") || normalized.contains("；");
    }

    private boolean isValueLikeText(String text) {
        String normalized = normalizeStructureToken(text);
        return !normalized.isBlank()
                && (normalized.matches("(?i)^[A-Z0-9./%:-]+$")
                || normalized.matches("^\\d{4}-\\d{2}-\\d{2}.*$")
                || normalized.matches("^\\d{1,2}:\\d{2}.*$")
                || normalized.matches(".*\\d{1,2}%$")
                || normalized.matches(".*\\d+min$"));
    }

    private String rowStructureKey(List<MesProBatchRecordParsedCell> row) {
        StringBuilder builder = new StringBuilder();
        for (MesProBatchRecordParsedCell cell : row) {
            String token = normalizeStructureToken(textOf(cell));
            if (token.isBlank()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append('|');
            }
            builder.append(token);
        }
        if (builder.isEmpty()) {
            return "empty:" + row.size();
        }
        return builder.toString();
    }

    private String normalizeStructureToken(String text) {
        if (text == null) {
            return "";
        }
        return text.replace('\r', ' ')
                .replace('\n', ' ')
                .replace("  ", " ")
                .trim();
    }

    private int normalizedTextLength(String text) {
        return normalizeStructureToken(text).length();
    }

    private List<MesProBatchRecordParsedCell> applyRowShapeTemplate(List<MesProBatchRecordParsedCell> sourceRow,
                                                                    float scale,
                                                                    int renderWidth,
                                                                    int columnCount,
                                                                    RowShapeTemplate template) {
        if (sourceRow.size() != template.colSpans.size()) {
            List<MesProBatchRecordParsedCell> adaptiveRow = cloneRowWithAdaptiveSpans(
                    sourceRow, scale, renderWidth, Math.max(columnCount, sourceRow.size()));
            return tuneProcessRow(adaptiveRow, template.primaryFontSize(), template.primaryHeight(), template.isBoldRow());
        }
        List<MesProBatchRecordParsedCell> row = new ArrayList<>(sourceRow.size());
        for (int index = 0; index < sourceRow.size(); index++) {
            MesProBatchRecordParsedCell cloned = cloneCell(sourceRow.get(index), scale);
            cloned.setColSpan(template.colSpans.get(index));
            cloned.setRowSpan(template.rowSpans.get(index));
            cloned.setWidthPx(template.widths.get(index));
            cloned.setHeightPx(template.heights.get(index));
            cloned.setBold(template.bolds.get(index));
            cloned.setFontSize(template.fontSizes.get(index));
            cloned.setHorizontalAlign(template.horizontalAligns.get(index));
            row.add(cloned);
        }
        return row;
    }

    private List<MesProBatchRecordParsedCell> cloneRowWithDistributedSpans(List<MesProBatchRecordParsedCell> originalRow,
                                                                            float scale,
                                                                            int renderWidth,
                                                                            int totalColSpan,
                                                                            int[] colSpans,
                                                                            int[] rowSpans) {
        List<MesProBatchRecordParsedCell> row = new ArrayList<>();
        int totalSourceWidth = originalRow.stream()
                .mapToInt(cell -> Math.max(cell == null ? 0 : cell.getWidthPx(),
                        MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX))
                .sum();
        for (int index = 0; index < originalRow.size(); index++) {
            MesProBatchRecordParsedCell cloned = cloneCell(originalRow.get(index), scale);
            cloned.setColSpan(colSpans[index]);
            int sourceWidth = Math.max(originalRow.get(index) == null ? 0 : originalRow.get(index).getWidthPx(),
                    MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX);
            int proportionalWidth = totalSourceWidth <= 0
                    ? Math.round(renderWidth * (colSpans[index] / (float) totalColSpan))
                    : Math.round(renderWidth * (sourceWidth / (float) totalSourceWidth));
            cloned.setWidthPx(Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX,
                    proportionalWidth));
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

    private List<MesProBatchRecordParsedCell> tuneProcessRowKeepingHeight(List<MesProBatchRecordParsedCell> row,
                                                                         int fontSize,
                                                                         boolean bold) {
        for (MesProBatchRecordParsedCell cell : row) {
            cell.setFontSize(fontSize);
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

    private int measureTableWidth(List<List<MesProBatchRecordParsedCell>> rows, int columnCount) {
        int width = columnCount * MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            int rowWidth = row.stream().mapToInt(MesProBatchRecordParsedCell::getWidthPx).sum();
            width = Math.max(width, rowWidth);
        }
        return width;
    }

    private int resolveRenderWidth(int sourceWidth,
                                   int measuredSourceWidth,
                                   int columnCount,
                                   boolean processTemplate,
                                   boolean preserveSourceGrid,
                                   List<List<MesProBatchRecordParsedCell>> rows) {
        int minRequiredWidth = columnCount * MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX;
        int targetWidth = MesProBatchRecordReportShapeRules.resolveTargetRenderWidth(columnCount);
        int maxWidthBudget = targetWidth;
        int candidate = processTemplate ? targetWidth : Math.min(sourceWidth, targetWidth);
        if (preserveSourceGrid) {
            int sourceGridWidth = Math.max(minRequiredWidth, measuredSourceWidth);
            if (processTemplate && shouldUseLandscapeProcessBudget(columnCount, measuredSourceWidth, rows)) {
                return Math.max(sourceGridWidth, MesProBatchRecordReportShapeRules.SHARED_PAGE_WIDTH_LANDSCAPE_BUDGET_PX);
            }
            return sourceGridWidth;
        }
        if (processTemplate && shouldUseLandscapeProcessBudget(columnCount, measuredSourceWidth, rows)) {
            candidate = Math.max(candidate, MesProBatchRecordReportShapeRules.SHARED_PAGE_WIDTH_LANDSCAPE_BUDGET_PX);
            maxWidthBudget = Math.max(maxWidthBudget, MesProBatchRecordReportShapeRules.SHARED_PAGE_WIDTH_LANDSCAPE_BUDGET_PX);
        }
        return Math.min(maxWidthBudget,
                Math.max(minRequiredWidth, candidate));
    }

    private boolean shouldUseLandscapeProcessBudget(int columnCount,
                                                    int measuredSourceWidth,
                                                    List<List<MesProBatchRecordParsedCell>> rows) {
        return measuredSourceWidth >= MesProBatchRecordReportShapeRules.SHARED_PAGE_WIDTH_DENSE_BUDGET_PX
                || (columnCount >= MesProBatchRecordReportShapeRules.SHARED_PAGE_WIDTH_MEDIUM_COLUMN_COUNT
                && hasWideOperationMatrix(rows));
    }

    private boolean hasWideOperationMatrix(List<List<MesProBatchRecordParsedCell>> rows) {
        if (rows == null || rows.isEmpty()) {
            return false;
        }
        boolean hasEquipmentRow = false;
        boolean hasBodyRow = false;
        boolean hasRepeatedProcessDetails = false;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            String text = rowText(row);
            hasEquipmentRow = hasEquipmentRow || text.contains("设备编码") && text.contains("是否在计量效期内");
            hasBodyRow = hasBodyRow || text.contains("操作日期")
                    && text.contains("生产数量/pcs")
                    && text.contains("复核人");
            hasRepeatedProcessDetails = hasRepeatedProcessDetails
                    || text.contains("烘干温度")
                    || text.contains("烘干时间")
                    || text.contains("热合");
        }
        return hasEquipmentRow && hasBodyRow && hasRepeatedProcessDetails;
    }

    private boolean isSharedOverviewTemplate(MesProBatchRecordParsedTable parsedTable) {
        if (parsedTable == null) {
            return false;
        }
        if (parsedTable.getSourceTableIndex() != null && parsedTable.getSourceTableIndex() == 1) {
            return true;
        }
        MesProBatchRecordSharedPageTitleRules.SharedPageTitleType titleType = detectSharedPageTitleType(parsedTable);
        return titleType == MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.INFORMATION_SUMMARY
                || titleType == MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.OTHER_SHORT_TITLE;
    }

    private boolean isSharedProcessTemplate(MesProBatchRecordParsedTable parsedTable) {
        return detectSharedPageTitleType(parsedTable)
                == MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.PROCESS_RECORD;
    }

    private MesProBatchRecordSharedPageTitleRules.SharedPageTitleType detectSharedPageTitleType(
            MesProBatchRecordParsedTable parsedTable) {
        if (parsedTable == null) {
            return MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.NONE;
        }
        List<MesProBatchRecordParsedCell> probeRow = List.of(MesProBatchRecordParsedCell.builder()
                .text(parsedTable.getTableTitle())
                .rowSpan(1)
                .colSpan(1)
                .widthPx(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX)
                .heightPx(MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT)
                .build());
        return MesProBatchRecordSharedPageTitleRules.detectTitleType(probeRow);
    }

    private List<Integer> buildUniformOverviewWidths(int columnCount, int renderWidth) {
        int[] columnWidths = new int[Math.max(columnCount, 1)];
        int baseWidth = Math.max(1, renderWidth / Math.max(columnCount, 1));
        int remainder = Math.max(0, renderWidth - baseWidth * columnWidths.length);
        for (int index = 0; index < columnWidths.length; index++) {
            columnWidths[index] = baseWidth + (index < remainder ? 1 : 0);
        }
        List<Integer> widths = new ArrayList<>(columnWidths.length);
        for (int width : columnWidths) {
            widths.add(width);
        }
        return widths;
    }

    private List<Integer> resolveFixedColumnWidths(MesProBatchRecordParsedTable parsedTable,
                                                   List<List<MesProBatchRecordParsedCell>> rows,
                                                   int columnCount,
                                                   int renderWidth,
                                                   boolean sharedOverviewTemplate,
                                                   boolean preserveSourceGrid) {
        if (sharedOverviewTemplate) {
            return buildUniformOverviewWidths(columnCount, renderWidth);
        }
        List<Integer> sourceColumnWidths = parsedTable == null ? List.of() : parsedTable.getColumnWidths();
        if (preserveSourceGrid) {
            return scaleColumnWidthsToBudget(sourceColumnWidths, renderWidth);
        }
        return resolveFullWidthColumnBudget(rows, columnCount, renderWidth);
    }

    private boolean shouldPreserveSourceGrid(List<List<MesProBatchRecordParsedCell>> rows,
                                             List<Integer> sourceColumnWidths,
                                             int columnCount) {
        if (!hasUsableSourceColumnWidths(sourceColumnWidths, columnCount)) {
            return false;
        }
        if (rows == null || rows.isEmpty()) {
            return false;
        }
        long denseRows = rows.stream()
                .filter(row -> row != null && row.size() >= Math.max(10, columnCount - 1))
                .count();
        boolean hasTallVisualSideHeader = rows.stream()
                .flatMap(List::stream)
                .anyMatch(cell -> cell != null
                        && Math.max(1, cell.getRowSpan()) >= 3
                        && Math.max(1, cell.getColSpan()) == 1
                        && normalizeStructureToken(textOf(cell)).length() >= 4);
        boolean hasProcessChecklistBand = rows.stream()
                .anyMatch(row -> rowText(row).contains("检查要求")
                        && rowText(row).contains("操作人/日期")
                        && rowText(row).contains("复核人/日期"));
        boolean hasPostClearanceBand = rows.stream()
                .anyMatch(row -> rowText(row).contains("生产后清场记录"));
        return denseRows >= 4 && hasTallVisualSideHeader && hasProcessChecklistBand && hasPostClearanceBand;
    }

    private boolean hasUsableSourceColumnWidths(List<Integer> sourceColumnWidths, int columnCount) {
        if (sourceColumnWidths == null || sourceColumnWidths.size() != columnCount || columnCount <= 0) {
            return false;
        }
        for (Integer sourceColumnWidth : sourceColumnWidths) {
            if (sourceColumnWidth == null || sourceColumnWidth <= 0) {
                return false;
            }
        }
        return true;
    }

    private List<Integer> scaleColumnWidthsToBudget(List<Integer> sourceColumnWidths, int renderWidth) {
        int columnCount = sourceColumnWidths.size();
        int targetWidth = Math.max(columnCount, renderWidth);
        int sourceTotalWidth = 0;
        for (Integer sourceColumnWidth : sourceColumnWidths) {
            sourceTotalWidth += Math.max(1, sourceColumnWidth == null ? 0 : sourceColumnWidth);
        }
        if (sourceTotalWidth <= 0) {
            return buildUniformOverviewWidths(columnCount, targetWidth);
        }

        int[] scaledWidths = new int[columnCount];
        double[] fractions = new double[columnCount];
        int assignedWidth = 0;
        for (int index = 0; index < columnCount; index++) {
            int sourceWidth = Math.max(1, sourceColumnWidths.get(index));
            double exactWidth = targetWidth * (sourceWidth / (double) sourceTotalWidth);
            int scaledWidth = Math.max(1, (int) Math.floor(exactWidth));
            scaledWidths[index] = scaledWidth;
            fractions[index] = exactWidth - Math.floor(exactWidth);
            assignedWidth += scaledWidth;
        }
        while (assignedWidth < targetWidth) {
            int receiver = findBestWidthReceiver(fractions);
            scaledWidths[receiver]++;
            fractions[receiver] = 0;
            assignedWidth++;
        }
        while (assignedWidth > targetWidth) {
            int donor = findLargestShrinkableWidth(scaledWidths);
            if (donor < 0) {
                break;
            }
            scaledWidths[donor]--;
            assignedWidth--;
        }
        return toIntegerList(scaledWidths);
    }

    private int findLargestShrinkableWidth(int[] widths) {
        int bestIndex = -1;
        int bestWidth = 1;
        for (int index = 0; index < widths.length; index++) {
            if (widths[index] > bestWidth) {
                bestWidth = widths[index];
                bestIndex = index;
            }
        }
        return bestIndex;
    }

    private List<Integer> resolveFullWidthColumnBudget(List<List<MesProBatchRecordParsedCell>> rows,
                                                       int columnCount,
                                                       int renderWidth) {
        int[] resolvedColumnWidths = resolveColumnWidths(rows, columnCount);
        fitColumnWidthsToBudget(resolvedColumnWidths, renderWidth);
        if (columnCount > 1) {
            int[] floors = resolveDenseTailColumnFloors(rows, columnCount);
            mergeSharedVerticalSideHeaderFloors(rows, floors);
            mergeOperationNarrativeFloors(rows, floors);
            applyColumnFloors(resolvedColumnWidths, floors);
        }
        harmonizeChecklistOutcomeTailColumns(rows, resolvedColumnWidths);
        stretchColumnWidthsToBudget(resolvedColumnWidths, renderWidth);
        harmonizeChecklistOutcomeTailColumns(rows, resolvedColumnWidths);
        return toIntegerList(resolvedColumnWidths);
    }

    private int[] toIntArray(List<Integer> widths) {
        int[] values = new int[widths == null ? 0 : widths.size()];
        if (widths == null) {
            return values;
        }
        for (int index = 0; index < widths.size(); index++) {
            values[index] = widths.get(index) == null ? 0 : widths.get(index);
        }
        return values;
    }

    private List<Integer> toIntegerList(int[] widths) {
        List<Integer> values = new ArrayList<>(widths == null ? 0 : widths.length);
        if (widths == null) {
            return values;
        }
        for (int width : widths) {
            values.add(width);
        }
        return values;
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
                .heightPx(MesProBatchRecordReportShapeRules.clampPreservedRowHeight(source.getHeightPx()))
                .fillable(fillable)
                .visualBlank(source.isVisualBlank())
                .borderless(source.isBorderless())
                .topBorderStyle(source.getTopBorderStyle())
                .bottomBorderStyle(source.getBottomBorderStyle())
                .leftBorderStyle(source.getLeftBorderStyle())
                .rightBorderStyle(source.getRightBorderStyle())
                .placeholder(placeholder)
                .inputType(inputType)
                .build();
    }

    private void applySinglePageCompression(List<List<MesProBatchRecordParsedCell>> rows) {
        normalizeCellWidths(rows);
        rebalanceDenseTailColumns(rows);
        List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes = classifyRowTypes(rows);
        int targetHeight = MesProBatchRecordReportShapeRules.shouldUseRelaxedCalibratorViewport(
                rows.size(), resolveMaxColumnCount(rows), rowTypes)
                ? MesProBatchRecordReportShapeRules.RELAXED_SINGLE_PAGE_MAX_HEIGHT_PX
                : MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX;
        List<Integer> rowHeights = resolveRowHeights(rows, rowTypes);
        while (sumHeights(rowHeights) > targetHeight
                && shrinkFonts(rows)) {
            rowHeights = resolveRowHeights(rows, rowTypes);
        }
        if (sumHeights(rowHeights) > targetHeight) {
            rowHeights = shrinkRowHeights(rowHeights, rowTypes, targetHeight);
        }
        int preferredViewportBudget = resolvePreferredViewportHeightBudget(rowTypes, targetHeight);
        if (preferredViewportBudget < targetHeight
                && sumHeights(rowHeights) > preferredViewportBudget) {
            rowHeights = shrinkRowHeights(rowHeights, rowTypes, preferredViewportBudget);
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

    private void rebalanceDenseTailColumns(List<List<MesProBatchRecordParsedCell>> rows) {
        int columnCount = resolveMaxColumnCount(rows);
        if (columnCount < 12) {
            return;
        }
        int targetWidth = rows.stream()
                .mapToInt(row -> row.stream().mapToInt(MesProBatchRecordParsedCell::getWidthPx).sum())
                .max()
                .orElse(MesProBatchRecordReportShapeRules.resolveTargetRenderWidth(columnCount));
        int[] columnWidths = resolveColumnWidths(rows, columnCount);
        fitColumnWidthsToBudget(columnWidths, targetWidth);
        int[] floors = resolveDenseTailColumnFloors(rows, columnCount);
        if (!applyColumnFloors(columnWidths, floors)) {
            return;
        }
        applyResolvedColumnWidths(rows, columnWidths);
    }

    private List<Integer> resolveRowHeights(List<List<MesProBatchRecordParsedCell>> rows,
                                            List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes) {
        List<Integer> rowHeights = new ArrayList<>(rows.size());
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            MesProBatchRecordSharedRowTypeRules.RowType rowType = rowTypeAt(rowTypes, rowIndex);
            if (row.isEmpty()) {
                rowHeights.add(MesProBatchRecordReportShapeRules.resolveRowHeightFloor(rowType, 1));
                continue;
            }
            if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.FOOTER) {
                rowHeights.add(MesProBatchRecordReportShapeRules.resolveRowHeightFloor(rowType, 1));
                continue;
            }
            int rowHeight = MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT;
            boolean preserveRowHeight = shouldPreserveResolvedRowHeight(row);
            int maxVisualLines = 1;
            for (MesProBatchRecordParsedCell cell : row) {
                int fontSize = MesProBatchRecordReportShapeRules.clampFontSize(cell.getFontSize(), cell.isBold());
                String visibleText = cell.isFillable()
                        ? MesProBatchRecordReportShapeRules.resolvePlaceholder(cell)
                        : MesProBatchRecordReportShapeRules.normalizeRecognizedText(cell.getText());
                int estimatedHeight = preserveRowHeight
                        ? MesProBatchRecordReportShapeRules.estimatePreservedRowHeight(
                        visibleText, Math.max(cell.getWidthPx(), MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX), fontSize)
                        : MesProBatchRecordReportShapeRules.estimateRowHeight(
                        visibleText, Math.max(cell.getWidthPx(), MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX), fontSize);
                maxVisualLines = Math.max(maxVisualLines, estimateVisualLines(visibleText, cell.getWidthPx(), fontSize));
                rowHeight = Math.max(rowHeight, Math.max(cell.getHeightPx(), estimatedHeight));
            }
            rowHeight = Math.max(rowHeight,
                    MesProBatchRecordReportShapeRules.resolveRowHeightFloor(rowType, maxVisualLines));
            rowHeights.add(preserveRowHeight
                    ? MesProBatchRecordReportShapeRules.clampPreservedRowHeight(rowHeight)
                    : MesProBatchRecordReportShapeRules.clampRowHeight(rowHeight));
        }
        return rowHeights;
    }

    private boolean shouldPreserveResolvedRowHeight(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return false;
        }
        return row.stream()
                .filter(cell -> cell != null)
                .anyMatch(cell -> cell.getHeightPx() > MesProBatchRecordReportShapeRules.MAX_ROW_HEIGHT_PX);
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

    private List<Integer> shrinkRowHeights(List<Integer> rowHeights,
                                           List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes) {
        return shrinkRowHeights(rowHeights, rowTypes, MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX);
    }

    private List<Integer> shrinkRowHeights(List<Integer> rowHeights,
                                           List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes,
                                           int targetHeight) {
        List<Integer> heights = new ArrayList<>(rowHeights);
        int totalHeight = sumHeights(heights);
        while (totalHeight > targetHeight) {
            boolean changed = false;
            for (int priority = 0; priority <= 6
                    && totalHeight > targetHeight; priority++) {
                for (int index = 0; index < heights.size()
                        && totalHeight > targetHeight; index++) {
                    MesProBatchRecordSharedRowTypeRules.RowType rowType = rowTypeAt(rowTypes, index);
                    if (resolveCompressionPriority(rowType) != priority) {
                        continue;
                    }
                    int current = heights.get(index);
                    int floor = resolveCompressionFloor(rowHeights, rowTypes, index, current);
                    if (current > floor) {
                        heights.set(index, current - 1);
                        totalHeight--;
                        changed = true;
                    }
                }
            }
            if (!changed) {
                break;
            }
        }
        return heights;
    }

    private int resolvePreferredViewportHeightBudget(
            List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes, int targetHeight) {
        if (targetHeight > MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX) {
            return targetHeight;
        }
        long headerRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.TABLE_HEADER);
        long fieldRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.FIELD);
        long longDescriptionRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION);
        long detailRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.DETAIL_DATA);
        long summaryRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.SUMMARY);
        long footerRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.FOOTER);
        long structuredRows = headerRows + fieldRows + longDescriptionRows;
        boolean structuredTailAfterSummary = hasStructuredTailAfterSummary(rowTypes);
        if (rowTypes == null || rowTypes.size() < 18 || structuredRows < 8
                || summaryRows == 0 || footerRows == 0) {
            return targetHeight;
        }
        int budget = MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX
                - MesProBatchRecordReportShapeRules.HEADER_ROW_HEIGHT_FLOOR_PX
                - MesProBatchRecordReportShapeRules.FOOTER_ROW_HEIGHT_FLOOR_PX;
        if (detailRows >= 8) {
            budget -= structuredTailAfterSummary ? 12 : 36;
        } else if (detailRows >= 6) {
            budget -= structuredTailAfterSummary ? 0 : 24;
        }
        if (structuredTailAfterSummary) {
            budget += 12;
        }
        return Math.max(520, Math.min(MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX - 1, budget));
    }

    private boolean hasStructuredTailAfterSummary(List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes) {
        if (rowTypes == null || rowTypes.isEmpty()) {
            return false;
        }
        int lastSummaryIndex = -1;
        for (int index = 0; index < rowTypes.size(); index++) {
            if (rowTypes.get(index) == MesProBatchRecordSharedRowTypeRules.RowType.SUMMARY) {
                lastSummaryIndex = index;
            }
        }
        if (lastSummaryIndex < 0) {
            return false;
        }
        int footerIndex = -1;
        for (int index = lastSummaryIndex + 1; index < rowTypes.size(); index++) {
            if (rowTypes.get(index) == MesProBatchRecordSharedRowTypeRules.RowType.FOOTER) {
                footerIndex = index;
                break;
            }
        }
        if (footerIndex <= lastSummaryIndex + 1) {
            return false;
        }
        int tailRows = 0;
        int tailHeaderRows = 0;
        int tailNarrativeRows = 0;
        for (int index = lastSummaryIndex + 1; index < footerIndex; index++) {
            MesProBatchRecordSharedRowTypeRules.RowType rowType = rowTypes.get(index);
            tailRows++;
            if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.TABLE_HEADER) {
                tailHeaderRows++;
            } else if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION) {
                tailNarrativeRows++;
            }
        }
        return tailRows >= 3 && tailHeaderRows >= 1 && tailNarrativeRows >= 1;
    }

    private long countRowsOfType(List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes,
                                 MesProBatchRecordSharedRowTypeRules.RowType targetType) {
        if (rowTypes == null || targetType == null) {
            return 0;
        }
        return rowTypes.stream()
                .filter(targetType::equals)
                .count();
    }

    private int sumHeights(List<Integer> rowHeights) {
        return rowHeights.stream().reduce(0, Integer::sum);
    }

    private List<MesProBatchRecordSharedRowTypeRules.RowType> classifyRowTypes(List<List<MesProBatchRecordParsedCell>> rows) {
        Map<String, Integer> rowSignatureCounts = MesProBatchRecordSharedRowTypeRules.countRowSignatures(rows);
        List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes = new ArrayList<>(rows.size());
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            rowTypes.add(MesProBatchRecordSharedRowTypeRules.classifyRow(rows, rowIndex, rowSignatureCounts));
        }
        return rowTypes;
    }

    private MesProBatchRecordSharedRowTypeRules.RowType rowTypeAt(
            List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes, int rowIndex) {
        if (rowTypes == null || rowIndex < 0 || rowIndex >= rowTypes.size()) {
            return MesProBatchRecordSharedRowTypeRules.RowType.FIELD;
        }
        return rowTypes.get(rowIndex);
    }

    private int estimateVisualLines(String text, int effectiveWidth, int fontSize) {
        if (text == null || text.isBlank()) {
            return 1;
        }
        boolean narrative = MesProBatchRecordReportShapeRules.isNarrativeText(text);
        int availableWidth = Math.max(effectiveWidth
                        - (narrative ? MesProBatchRecordReportShapeRules.NARRATIVE_CELL_HORIZONTAL_PADDING
                        : MesProBatchRecordReportShapeRules.ESTIMATED_CELL_HORIZONTAL_PADDING),
                MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX);
        int charsPerLine = Math.max(1, availableWidth / Math.max(fontSize, 1));
        if (narrative) {
            charsPerLine = Math.min(charsPerLine, MesProBatchRecordReportShapeRules.NARRATIVE_MAX_CHAR_PER_LINE);
        }
        int visualLines = 0;
        for (String line : text.split("\\R", -1)) {
            int length = Math.max(line.trim().length(), 1);
            visualLines += Math.max(1, (int) Math.ceil(length / (double) charsPerLine));
        }
        return Math.max(1, visualLines);
    }

    private int resolveCompressionPriority(MesProBatchRecordSharedRowTypeRules.RowType rowType) {
        if (rowType == null) {
            return 0;
        }
        return switch (rowType) {
            case FIELD -> 0;
            case DETAIL_DATA -> 1;
            case TITLE -> 2;
            case TABLE_HEADER -> 3;
            case FOOTER -> 4;
            case SUMMARY -> 5;
            case LONG_DESCRIPTION -> 6;
        };
    }

    private int resolveCompressionFloor(List<Integer> originalRowHeights,
                                        List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes,
                                        int rowIndex,
                                        int currentHeight) {
        MesProBatchRecordSharedRowTypeRules.RowType rowType = rowTypeAt(rowTypes, rowIndex);
        int baseFloor = MesProBatchRecordReportShapeRules.resolveRowHeightFloor(rowType, 1);
        if (isProtectedOperationBandEquipmentRow(rowIndex, rowTypes)) {
            return Math.max(baseFloor, 52);
        }
        if (isProtectedOperationBandBodyRow(rowIndex, rowTypes)) {
            return Math.max(baseFloor, 84);
        }
        if (isProtectedOperationBandSummaryRow(rowIndex, rowTypes)) {
            return Math.max(baseFloor, 24);
        }
        int originalHeight = rowIndex >= 0 && rowIndex < originalRowHeights.size()
                ? originalRowHeights.get(rowIndex)
                : currentHeight;
        if (originalHeight <= MesProBatchRecordReportShapeRules.MAX_ROW_HEIGHT_PX) {
            return baseFloor;
        }
        if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION) {
            return Math.max(baseFloor, Math.min(originalHeight, 84));
        }
        if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.FIELD
                || rowType == MesProBatchRecordSharedRowTypeRules.RowType.SUMMARY
                || rowType == MesProBatchRecordSharedRowTypeRules.RowType.TABLE_HEADER) {
            return Math.max(baseFloor, Math.min(originalHeight, 52));
        }
        return baseFloor;
    }

    private boolean isProtectedOperationBandEquipmentRow(int rowIndex,
                                                         List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes) {
        return rowTypeAt(rowTypes, rowIndex) == MesProBatchRecordSharedRowTypeRules.RowType.FIELD
                && rowIndex >= 0
                && rowIndex + 1 < rowTypes.size()
                && rowTypeAt(rowTypes, rowIndex + 1) == MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION;
    }

    private boolean isProtectedOperationBandBodyRow(int rowIndex,
                                                    List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes) {
        return rowTypeAt(rowTypes, rowIndex) == MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION
                && rowIndex > 0
                && rowTypeAt(rowTypes, rowIndex - 1) == MesProBatchRecordSharedRowTypeRules.RowType.FIELD;
    }

    private boolean isProtectedOperationBandSummaryRow(int rowIndex,
                                                       List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes) {
        return rowTypeAt(rowTypes, rowIndex) == MesProBatchRecordSharedRowTypeRules.RowType.SUMMARY;
    }

    private int resolveSpanWidth(int widthPx, int colSpan) {
        int safeSpan = Math.max(colSpan, 1);
        int perColumnWidth = MesProBatchRecordReportShapeRules.clampColumnWidth(
                Math.max(1, Math.round(widthPx / (float) safeSpan)));
        return perColumnWidth * safeSpan;
    }

    private int resolveMaxColumnCount(List<List<MesProBatchRecordParsedCell>> rows) {
        int columnCount = 0;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            int rowColSpan = row.stream().mapToInt(cell -> Math.max(1, cell.getColSpan())).sum();
            columnCount = Math.max(columnCount, rowColSpan);
        }
        return columnCount;
    }

    private int resolveLogicalMaxColumnCount(List<List<MesProBatchRecordParsedCell>> rows, int declaredColumnCount) {
        Map<Integer, Integer> blockedUntilRowByColumn = new HashMap<>();
        int logicalMaxColumnCount = 0;
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            int columnIndex = 0;
            int leadingBlockedColumns = 0;
            while (blockedUntilRowByColumn.getOrDefault(columnIndex, -1) >= rowIndex) {
                columnIndex++;
                leadingBlockedColumns++;
            }
            int rowColSpan = rows.get(rowIndex).stream()
                    .mapToInt(cell -> Math.max(1, cell.getColSpan()))
                    .sum();
            if (declaredColumnCount > 0
                    && leadingBlockedColumns > 0
                    && rowColSpan <= declaredColumnCount
                    && leadingBlockedColumns + rowColSpan > declaredColumnCount) {
                logicalMaxColumnCount = Math.max(logicalMaxColumnCount, declaredColumnCount);
            }
            for (MesProBatchRecordParsedCell cell : rows.get(rowIndex)) {
                while (blockedUntilRowByColumn.getOrDefault(columnIndex, -1) >= rowIndex) {
                    columnIndex++;
                }
                int colSpan = Math.max(1, cell.getColSpan());
                boolean rowHasOpenBlockedColumn = declaredColumnCount > 0
                        && hasOpenBlockedColumnBefore(blockedUntilRowByColumn, rowIndex,
                        Math.max(columnIndex, declaredColumnCount));
                if (rowHasOpenBlockedColumn && columnIndex >= declaredColumnCount) {
                    logicalMaxColumnCount = Math.max(logicalMaxColumnCount, declaredColumnCount);
                } else if (declaredColumnCount > 0
                        && columnIndex < declaredColumnCount
                        && columnIndex + colSpan > declaredColumnCount
                        && rowHasOpenBlockedColumn) {
                    logicalMaxColumnCount = Math.max(logicalMaxColumnCount, declaredColumnCount);
                } else {
                    logicalMaxColumnCount = Math.max(logicalMaxColumnCount, columnIndex + colSpan);
                }
                if (cell.getRowSpan() > 1) {
                    for (int offset = 0; offset < colSpan; offset++) {
                        blockedUntilRowByColumn.put(columnIndex + offset, rowIndex + cell.getRowSpan() - 1);
                    }
                }
                columnIndex += colSpan;
            }
        }
        return Math.max(logicalMaxColumnCount, resolveMaxColumnCount(rows));
    }

    private boolean hasOpenBlockedColumnBefore(Map<Integer, Integer> blockedUntilRowByColumn,
                                               int rowIndex,
                                               int columnIndex) {
        for (int blockedColumnIndex = 0; blockedColumnIndex < columnIndex; blockedColumnIndex++) {
            if (blockedUntilRowByColumn.getOrDefault(blockedColumnIndex, -1) >= rowIndex) {
                return true;
            }
        }
        return false;
    }

    private int[] resolveColumnWidths(List<List<MesProBatchRecordParsedCell>> rows, int columnCount) {
        int[] columnWidths = new int[columnCount];
        for (List<MesProBatchRecordParsedCell> row : rows) {
            int cursor = 0;
            for (MesProBatchRecordParsedCell cell : row) {
                int colSpan = Math.max(1, cell.getColSpan());
                int width = Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX,
                        Math.round(cell.getWidthPx() / (float) colSpan));
                for (int index = 0; index < colSpan && cursor + index < columnCount; index++) {
                    columnWidths[cursor + index] = Math.max(columnWidths[cursor + index], width);
                }
                cursor += colSpan;
            }
        }
        for (int index = 0; index < columnWidths.length; index++) {
            if (columnWidths[index] <= 0) {
                columnWidths[index] = MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX;
            }
        }
        return columnWidths;
    }

    private int[] resolveDenseTailColumnFloors(List<List<MesProBatchRecordParsedCell>> rows, int columnCount) {
        int[] floors = new int[columnCount];
        for (List<MesProBatchRecordParsedCell> row : rows) {
            int cursor = 0;
            for (MesProBatchRecordParsedCell cell : row) {
                int colSpan = Math.max(1, cell.getColSpan());
                if (colSpan == 1) {
                    floors[cursor] = Math.max(floors[cursor],
                            MesProBatchRecordReportShapeRules.resolveDenseTailColumnWidthFloor(
                                    cell.getText(), cursor, columnCount));
                } else {
                    mergeShortSemanticSpanFloor(floors, cursor, colSpan, cell);
                }
                cursor += colSpan;
            }
        }
        return floors;
    }

    private void mergeShortSemanticSpanFloor(int[] floors,
                                             int startColumn,
                                             int colSpan,
                                             MesProBatchRecordParsedCell cell) {
        if (floors == null || cell == null || colSpan <= 1) {
            return;
        }
        String text = MesProBatchRecordReportShapeRules.normalizeRecognizedText(cell.getText()).replace('\n', ' ').trim();
        if (text.isBlank() || text.length() > 12 || text.contains("：") || text.contains(":")) {
            return;
        }
        int minWidth = 120;
        int perColumnFloor = (int) Math.ceil(minWidth / (double) colSpan);
        for (int index = 0; index < colSpan && startColumn + index < floors.length; index++) {
            floors[startColumn + index] = Math.max(floors[startColumn + index], perColumnFloor);
        }
    }

    private void mergeSharedVerticalSideHeaderFloors(List<List<MesProBatchRecordParsedCell>> rows, int[] floors) {
        if (rows == null || floors == null || floors.length == 0) {
            return;
        }
        for (List<MesProBatchRecordParsedCell> row : rows) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            MesProBatchRecordParsedCell firstCell = row.get(0);
            if (firstCell == null) {
                continue;
            }
            if (Math.max(1, firstCell.getColSpan()) != 1 || Math.max(1, firstCell.getRowSpan()) < 4) {
                continue;
            }
            String text = textOf(firstCell).replace("\n", "").trim();
            if (text.isBlank()) {
                continue;
            }
            floors[0] = Math.max(floors[0], 120);
        }
    }

    private void mergeOperationNarrativeFloors(List<List<MesProBatchRecordParsedCell>> rows, int[] floors) {
        if (rows == null || floors == null || floors.length == 0) {
            return;
        }
        for (List<MesProBatchRecordParsedCell> row : rows) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            int cursor = 0;
            for (MesProBatchRecordParsedCell cell : row) {
                int colSpan = Math.max(1, cell.getColSpan());
                String text = textOf(cell);
                if (text.contains("合格标准")) {
                    int perColumnFloor = (int) Math.ceil(520D / colSpan);
                    for (int index = 0; index < colSpan && cursor + index < floors.length; index++) {
                        floors[cursor + index] = Math.max(floors[cursor + index], perColumnFloor);
                    }
                }
                cursor += colSpan;
            }
        }
    }

    private boolean applyColumnFloors(int[] columnWidths, int[] floors) {
        int deficit = 0;
        for (int index = 0; index < columnWidths.length; index++) {
            if (floors[index] > columnWidths[index]) {
                deficit += floors[index] - columnWidths[index];
            }
        }
        if (deficit <= 0) {
            return false;
        }
        for (int index = 0; index < floors.length; index++) {
            if (floors[index] > columnWidths[index]) {
                columnWidths[index] = floors[index];
            }
        }
        while (deficit > 0) {
            int donor = findBestWidthDonor(columnWidths, floors);
            if (donor < 0) {
                break;
            }
            columnWidths[donor]--;
            deficit--;
        }
        return true;
    }

    private void fitColumnWidthsToBudget(int[] columnWidths, int targetWidth) {
        int totalWidth = 0;
        for (int columnWidth : columnWidths) {
            totalWidth += columnWidth;
        }
        if (totalWidth <= targetWidth) {
            return;
        }
        int[] floors = new int[columnWidths.length];
        int shrinkableWidth = 0;
        for (int index = 0; index < columnWidths.length; index++) {
            floors[index] = MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX;
            shrinkableWidth += Math.max(0, columnWidths[index] - floors[index]);
        }
        int overflow = totalWidth - targetWidth;
        if (overflow <= 0) {
            return;
        }
        if (shrinkableWidth <= 0) {
            return;
        }
        if (overflow >= shrinkableWidth) {
            for (int index = 0; index < columnWidths.length; index++) {
                columnWidths[index] = floors[index];
            }
            return;
        }

        double[] fractions = new double[columnWidths.length];
        int reduced = 0;
        for (int index = 0; index < columnWidths.length; index++) {
            int capacity = Math.max(0, columnWidths[index] - floors[index]);
            if (capacity <= 0) {
                fractions[index] = -1;
                continue;
            }
            double exactReduction = overflow * (capacity / (double) shrinkableWidth);
            int appliedReduction = Math.min(capacity, (int) Math.floor(exactReduction));
            columnWidths[index] -= appliedReduction;
            fractions[index] = capacity - appliedReduction <= 0 ? -1 : exactReduction - Math.floor(exactReduction);
            reduced += appliedReduction;
        }
        int remaining = overflow - reduced;
        while (remaining > 0) {
            int donor = findBestShrinkReceiver(fractions, columnWidths, floors);
            if (donor < 0) {
                donor = findBestWidthDonor(columnWidths, floors);
                if (donor < 0) {
                    break;
                }
            }
            columnWidths[donor]--;
            if (columnWidths[donor] <= floors[donor]) {
                fractions[donor] = -1;
            } else {
                fractions[donor] = 0;
            }
            remaining--;
        }
    }

    private int findBestShrinkReceiver(double[] fractions, int[] columnWidths, int[] floors) {
        int bestIndex = -1;
        double bestFraction = Double.NEGATIVE_INFINITY;
        for (int index = 0; index < fractions.length; index++) {
            if (columnWidths[index] <= floors[index]) {
                continue;
            }
            if (fractions[index] > bestFraction) {
                bestFraction = fractions[index];
                bestIndex = index;
            }
        }
        return bestIndex;
    }

    private void stretchColumnWidthsToBudget(int[] columnWidths, int targetWidth) {
        int totalWidth = 0;
        for (int columnWidth : columnWidths) {
            totalWidth += columnWidth;
        }
        if (totalWidth <= 0 || totalWidth >= targetWidth) {
            return;
        }
        int extraWidth = targetWidth - totalWidth;
        double[] fractions = new double[columnWidths.length];
        int distributed = 0;
        for (int index = 0; index < columnWidths.length; index++) {
            double exactShare = extraWidth * (columnWidths[index] / (double) totalWidth);
            int share = (int) Math.floor(exactShare);
            columnWidths[index] += share;
            fractions[index] = exactShare - share;
            distributed += share;
        }
        int remaining = extraWidth - distributed;
        while (remaining > 0) {
            int receiver = findBestWidthReceiver(fractions);
            columnWidths[receiver]++;
            fractions[receiver] = 0;
            remaining--;
        }
    }

    private int findBestWidthDonor(int[] columnWidths, int[] floors) {
        int bestIndex = -1;
        int bestSlack = 0;
        for (int index = 0; index < columnWidths.length; index++) {
            int floor = floors[index] > 0
                    ? floors[index]
                    : MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX;
            int slack = columnWidths[index] - floor;
            if (slack > bestSlack) {
                bestSlack = slack;
                bestIndex = index;
            }
        }
        return bestIndex;
    }

    private int findBestWidthReceiver(double[] fractions) {
        int bestIndex = 0;
        double bestFraction = Double.NEGATIVE_INFINITY;
        for (int index = 0; index < fractions.length; index++) {
            if (fractions[index] > bestFraction) {
                bestFraction = fractions[index];
                bestIndex = index;
            }
        }
        return bestIndex;
    }

    private void harmonizeChecklistOutcomeTailColumns(List<List<MesProBatchRecordParsedCell>> rows, int[] columnWidths) {
        if (rows == null || columnWidths == null || columnWidths.length == 0) {
            return;
        }
        for (List<MesProBatchRecordParsedCell> row : rows) {
            if (!isChecklistOutcomeAlignmentHeaderRow(row) || row.size() < 5) {
                continue;
            }
            int cursor = 0;
            List<int[]> tailRanges = new ArrayList<>();
            for (int cellIndex = 0; cellIndex < row.size(); cellIndex++) {
                MesProBatchRecordParsedCell cell = row.get(cellIndex);
                int span = Math.max(1, cell.getColSpan());
                if (cellIndex >= row.size() - CHECKLIST_OUTCOME_FIXED_TAIL_COL_SPANS.length) {
                    tailRanges.add(new int[]{cursor, span});
                }
                cursor += span;
            }
            if (tailRanges.size() != CHECKLIST_OUTCOME_FIXED_TAIL_COL_SPANS.length) {
                continue;
            }
            rebalanceColumnGroupsToNearEqualTotals(columnWidths, tailRanges);
        }
    }

    private void rebalanceColumnGroupsToNearEqualTotals(int[] columnWidths, List<int[]> columnGroups) {
        if (columnGroups == null || columnGroups.isEmpty()) {
            return;
        }
        int totalWidth = 0;
        for (int[] group : columnGroups) {
            totalWidth += sumColumns(columnWidths, group[0], group[1]);
        }
        if (totalWidth <= 0) {
            return;
        }
        int groupCount = columnGroups.size();
        int baseGroupWidth = totalWidth / groupCount;
        int remainder = totalWidth % groupCount;
        for (int groupIndex = 0; groupIndex < groupCount; groupIndex++) {
            int targetGroupWidth = baseGroupWidth + (groupIndex < remainder ? 1 : 0);
            distributeWidthAcrossColumns(columnWidths,
                    columnGroups.get(groupIndex)[0],
                    columnGroups.get(groupIndex)[1],
                    targetGroupWidth);
        }
    }

    private int sumColumns(int[] columnWidths, int start, int length) {
        int total = 0;
        for (int offset = 0; offset < length && start + offset < columnWidths.length; offset++) {
            total += columnWidths[start + offset];
        }
        return total;
    }

    private void distributeWidthAcrossColumns(int[] columnWidths, int start, int length, int totalWidth) {
        if (length <= 0 || start < 0 || start >= columnWidths.length) {
            return;
        }
        int normalizedLength = Math.min(length, columnWidths.length - start);
        int baseWidth = Math.max(1, totalWidth / normalizedLength);
        int remainder = Math.max(0, totalWidth - baseWidth * normalizedLength);
        for (int offset = 0; offset < normalizedLength; offset++) {
            columnWidths[start + offset] = baseWidth + (offset < remainder ? 1 : 0);
        }
    }

    private void applyResolvedColumnWidths(List<List<MesProBatchRecordParsedCell>> rows, int[] columnWidths) {
        for (List<MesProBatchRecordParsedCell> row : rows) {
            int cursor = 0;
            for (MesProBatchRecordParsedCell cell : row) {
                int colSpan = Math.max(1, cell.getColSpan());
                int width = 0;
                for (int index = 0; index < colSpan && cursor + index < columnWidths.length; index++) {
                    width += columnWidths[cursor + index];
                }
                cell.setWidthPx(width);
                cursor += colSpan;
            }
        }
    }

    private String textOf(MesProBatchRecordParsedCell cell) {
        return cell == null || cell.getText() == null ? "" : cell.getText().trim();
    }

    private void mergeTrailingBlankColumnsAcrossRepeatedOperationBlocks(List<List<MesProBatchRecordParsedCell>> rows,
                                                                       int columnCount,
                                                                       boolean processTemplate) {
        if (!processTemplate || columnCount < 10) {
            return;
        }
        int scanIndex = 0;
        while (scanIndex < rows.size()) {
            if (!isRepeatedOperationBlockStartRow(rows.get(scanIndex))) {
                scanIndex++;
                continue;
            }
            int blockEndIndex = scanIndex + 1;
            while (blockEndIndex < rows.size()
                    && !isRepeatedOperationBlockStartRow(rows.get(blockEndIndex))
                    && !isRepeatedOperationBlockBoundaryRow(rows.get(blockEndIndex))) {
                blockEndIndex++;
            }
            if (blockEndIndex - scanIndex >= 3 && containsDryingSubsection(rows, scanIndex, blockEndIndex)) {
                mergeTrailingBlankColumns(rows, scanIndex, blockEndIndex - 1, columnCount - 5, columnCount - 1);
            }
            scanIndex = blockEndIndex;
        }
    }

    private void expandPackedMaterialMatrixRows(List<List<MesProBatchRecordParsedCell>> rows,
                                                int columnCount,
                                                int renderWidth,
                                                boolean processTemplate) {
        if (!processTemplate || columnCount < PACKED_MATERIAL_MATRIX_HEADERS.size() + 1) {
            return;
        }
        for (int rowIndex = resolveLeadingDocumentHeaderRowCount(rows); rowIndex < rows.size(); rowIndex++) {
            PackedMaterialMatrix packed = parsePackedMaterialMatrixRow(rows.get(rowIndex), columnCount);
            if (packed == null) {
                continue;
            }
            List<List<MesProBatchRecordParsedCell>> expandedRows = buildPackedMaterialMatrixRows(
                    packed, columnCount, renderWidth);
            if (expandedRows.isEmpty()) {
                continue;
            }
            rows.remove(rowIndex);
            rows.addAll(rowIndex, expandedRows);
            rowIndex += expandedRows.size() - 1;
        }
    }

    private PackedMaterialMatrix parsePackedMaterialMatrixRow(List<MesProBatchRecordParsedCell> row, int columnCount) {
        if (row == null || row.size() != 2) {
            return null;
        }
        MesProBatchRecordParsedCell sideHeaderCell = row.get(0);
        MesProBatchRecordParsedCell packedCell = row.get(1);
        if (sideHeaderCell == null || packedCell == null
                || Math.max(1, sideHeaderCell.getColSpan()) != 1
                || Math.max(1, packedCell.getColSpan()) < columnCount - 2) {
            return null;
        }
        List<String> lines = packedCell.getText() == null
                ? List.of()
                : packedCell.getText().lines()
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .toList();
        if (lines.size() < PACKED_MATERIAL_MATRIX_HEADERS.size() + 2) {
            return null;
        }
        for (int index = 0; index < PACKED_MATERIAL_MATRIX_HEADERS.size(); index++) {
            if (!PACKED_MATERIAL_MATRIX_HEADERS.get(index).equals(lines.get(index))) {
                return null;
            }
        }
        boolean explicitMergedSideHeader = Math.max(1, sideHeaderCell.getRowSpan()) >= 4;
        boolean routeDStyleCollapsedMatrix = textOf(sideHeaderCell).contains("生产操作及自检记录")
                && lines.size() >= PACKED_MATERIAL_MATRIX_HEADERS.size() + 4;
        if (!explicitMergedSideHeader && !routeDStyleCollapsedMatrix) {
            return null;
        }
        List<String> itemNames = new ArrayList<>();
        for (int index = PACKED_MATERIAL_MATRIX_HEADERS.size(); index < lines.size(); index++) {
            String line = lines.get(index);
            if ("/".equals(line)) {
                continue;
            }
            itemNames.add(line);
        }
        if (itemNames.size() < 2) {
            return null;
        }
        return new PackedMaterialMatrix(sideHeaderCell, packedCell, itemNames);
    }

    private List<List<MesProBatchRecordParsedCell>> buildPackedMaterialMatrixRows(PackedMaterialMatrix packed,
                                                                                  int columnCount,
                                                                                  int renderWidth) {
        int availableColumns = Math.max(1, columnCount - Math.max(1, packed.sideHeaderCell().getColSpan()));
        if (availableColumns < PACKED_MATERIAL_MATRIX_HEADERS.size()) {
            return List.of();
        }
        List<MesProBatchRecordParsedCell> headerCells = new ArrayList<>();
        for (String text : PACKED_MATERIAL_MATRIX_HEADERS) {
            headerCells.add(buildPackedMaterialMatrixCell(text, 1, renderWidth, columnCount, true, 9, 24));
        }
        int[] colSpans = distributeAdaptiveColSpans(headerCells, availableColumns);
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        MesProBatchRecordParsedCell sideHeaderCell = cloneCell(packed.sideHeaderCell(), 1.0f);
        int detailRowCount = (int) Math.ceil(packed.itemNames().size() / 2.0d);
        sideHeaderCell.setRowSpan(Math.max(1, sideHeaderCell.getRowSpan()) + detailRowCount);
        sideHeaderCell.setColSpan(1);

        List<MesProBatchRecordParsedCell> firstRow = new ArrayList<>();
        firstRow.add(sideHeaderCell);
        firstRow.addAll(cloneRowWithDistributedSpans(headerCells, 1.0f, renderWidth, availableColumns, colSpans, null));
        rows.add(tuneProcessRow(firstRow, PROCESS_BODY_FONT_SIZE, 24, true));

        for (int pairIndex = 0; pairIndex < detailRowCount; pairIndex++) {
            int leftIndex = pairIndex * 2;
            String leftItem = packed.itemNames().get(leftIndex);
            String rightItem = leftIndex + 1 < packed.itemNames().size() ? packed.itemNames().get(leftIndex + 1) : "";
            List<MesProBatchRecordParsedCell> detailCells = List.of(
                    buildPackedMaterialMatrixCell("/", 1, renderWidth, availableColumns, false, 9, 24),
                    buildPackedMaterialMatrixCell(leftItem, 1, renderWidth, availableColumns, false, 9, 24),
                    buildPackedMaterialMatrixCell("", 1, renderWidth, availableColumns, false, 9, 24),
                    buildPackedMaterialMatrixCell("/", 1, renderWidth, availableColumns, false, 9, 24),
                    buildPackedMaterialMatrixCell(rightItem, 1, renderWidth, availableColumns, false, 9, 24),
                    buildPackedMaterialMatrixCell("", 1, renderWidth, availableColumns, false, 9, 24)
            );
            rows.add(tuneProcessRow(
                    cloneRowWithDistributedSpans(detailCells, 1.0f, renderWidth, availableColumns, colSpans, null),
                    PROCESS_BODY_FONT_SIZE, 24, false));
        }
        return rows;
    }

    private MesProBatchRecordParsedCell buildPackedMaterialMatrixCell(String text,
                                                                      int colSpan,
                                                                      int renderWidth,
                                                                      int columnCount,
                                                                      boolean bold,
                                                                      int fontSize,
                                                                      int heightPx) {
        return MesProBatchRecordParsedCell.builder()
                .text(text)
                .rowSpan(1)
                .colSpan(colSpan)
                .bold(bold)
                .fontSize(MesProBatchRecordReportShapeRules.clampFontSize(fontSize, bold))
                .horizontalAlign("center")
                .verticalAlign(MesProBatchRecordReportShapeRules.DEFAULT_VERTICAL_ALIGN)
                .widthPx(Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX,
                        Math.round(renderWidth / (float) Math.max(columnCount, 1))))
                .heightPx(MesProBatchRecordReportShapeRules.clampRowHeight(heightPx))
                .fillable(false)
                .visualBlank(text == null || text.isBlank())
                .build();
    }

    private boolean isRepeatedOperationBlockStartRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return false;
        }
        boolean hasSlashMarker = false;
        boolean hasMaterialToken = false;
        for (int index = 0; index < row.size(); index++) {
            String text = textOf(row.get(index));
            if (index <= 2 && "/".equals(text)) {
                hasSlashMarker = true;
            }
            if (!text.isBlank()
                    && !"/".equals(text)
                    && !text.contains("清洗次数")
                    && !text.contains("清洗介质")
                    && !text.contains("清洗功率")
                    && !text.contains("清洗温度")
                    && !text.contains("清洗时间")
                    && !text.contains("烘干温度")
                    && !text.contains("烘干时间")) {
                hasMaterialToken = true;
            }
        }
        return hasSlashMarker && hasMaterialToken;
    }

    private boolean isRepeatedOperationBlockBoundaryRow(List<MesProBatchRecordParsedCell> row) {
        String text = rowText(row);
        return text.contains(DOCUMENT_TITLE)
                || text.contains("生产自检")
                || text.contains("生产批量汇总")
                || text.contains("生产后清场记录")
                || text.contains(DOCUMENT_EFFECTIVE_DATE);
    }

    private boolean containsDryingSubsection(List<List<MesProBatchRecordParsedCell>> rows, int startIndex, int endExclusive) {
        for (int index = startIndex; index < endExclusive; index++) {
            if (rowText(rows.get(index)).contains("烘干温度")) {
                return true;
            }
        }
        return false;
    }

    private void mergeTrailingBlankColumns(List<List<MesProBatchRecordParsedCell>> rows,
                                           int startRowIndex,
                                           int endRowIndex,
                                           int startColumnIndex,
                                           int endColumnIndex) {
        for (int columnIndex = endColumnIndex; columnIndex >= startColumnIndex; columnIndex--) {
            List<CellPosition> positions = new ArrayList<>();
            boolean allBlank = true;
            for (int rowIndex = startRowIndex; rowIndex <= endRowIndex; rowIndex++) {
                CellPosition position = findCellPositionAtColumn(rows.get(rowIndex), columnIndex);
                if (position == null || !textOf(position.cell()).isBlank()) {
                    allBlank = false;
                    break;
                }
                positions.add(position);
            }
            if (!allBlank || positions.size() < 2) {
                continue;
            }
            CellPosition first = positions.get(0);
            first.cell().setRowSpan(positions.size());
            for (int index = positions.size() - 1; index >= 1; index--) {
                CellPosition position = positions.get(index);
                rows.get(startRowIndex + index).remove(position.cellIndex());
            }
        }
    }

    private void enforceDeclaredColumnBudget(List<List<MesProBatchRecordParsedCell>> rows,
                                             int columnCount,
                                             int renderWidth,
                                             List<Integer> sourceColumnWidths) {
        Map<Integer, Integer> blockedUntilRowByColumn = new HashMap<>();
        for (int rowIndex = resolveLeadingDocumentHeaderRowCount(rows); rowIndex < rows.size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            if (row == null || row.isEmpty()) {
                continue;
            }
            if (rowExceedsDeclaredColumnBudget(row, rowIndex, columnCount, blockedUntilRowByColumn)) {
                row = normalizeRowToAvailableColumns(row, rowIndex, columnCount, renderWidth, blockedUntilRowByColumn,
                        sourceColumnWidths);
                rows.set(rowIndex, row);
            }
            markBlockedColumns(row, rowIndex, blockedUntilRowByColumn);
        }
    }

    private int resolveLeadingDocumentHeaderRowCount(List<List<MesProBatchRecordParsedCell>> rows) {
        if (rows.size() >= 2
                && !rows.get(0).isEmpty()
                && DOCUMENT_TITLE.equals(textOf(rows.get(0).get(0)))) {
            return 2;
        }
        return 0;
    }

    private boolean rowExceedsDeclaredColumnBudget(List<MesProBatchRecordParsedCell> row,
                                                   int rowIndex,
                                                   int columnCount,
                                                   Map<Integer, Integer> blockedUntilRowByColumn) {
        int columnIndex = 0;
        for (MesProBatchRecordParsedCell cell : row) {
            while (blockedUntilRowByColumn.getOrDefault(columnIndex, -1) >= rowIndex) {
                columnIndex++;
            }
            int colSpan = Math.max(1, cell.getColSpan());
            if (columnIndex + colSpan > columnCount) {
                return true;
            }
            columnIndex += colSpan;
        }
        return false;
    }

    private List<MesProBatchRecordParsedCell> normalizeRowToAvailableColumns(List<MesProBatchRecordParsedCell> row,
                                                                              int rowIndex,
                                                                              int columnCount,
                                                                              int renderWidth,
                                                                              Map<Integer, Integer> blockedUntilRowByColumn,
                                                                              List<Integer> sourceColumnWidths) {
        int availableColumns = resolveAvailableColumnSlots(row, rowIndex, columnCount, blockedUntilRowByColumn);
        List<MesProBatchRecordParsedCell> trimmedRow = trimTrailingBlankCellsToFit(row, availableColumns);
        if (trimmedRow.size() > availableColumns) {
            trimmedRow = mergeTrailingCellsToFit(trimmedRow, availableColumns);
        }
        if (trimmedRow.size() > availableColumns) {
            throw new IllegalStateException("row_shape_exceeds_available_columns rowIndex=" + rowIndex
                    + " size=" + trimmedRow.size() + " availableColumns=" + availableColumns
                    + " texts=" + trimmedRow.stream().map(this::textOf).toList());
        }
        int[] rowSpans = trimmedRow.stream()
                .mapToInt(cell -> Math.max(1, cell.getRowSpan()))
                .toArray();
        int[] colSpans = resolveSourceWidthColSpans(trimmedRow, sourceColumnWidths, 0, availableColumns);
        if (colSpans == null) {
            colSpans = distributeAdaptiveColSpans(trimmedRow, Math.max(availableColumns, trimmedRow.size()));
        }
        int normalizedWidth = Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX * availableColumns,
                Math.round(renderWidth * (availableColumns / (float) Math.max(columnCount, 1))));
        return cloneRowWithDistributedSpans(trimmedRow, 1.0f, normalizedWidth,
                Math.max(availableColumns, trimmedRow.size()), colSpans, rowSpans);
    }

    private int resolveAvailableColumnSlots(List<MesProBatchRecordParsedCell> row,
                                            int rowIndex,
                                            int columnCount,
                                            Map<Integer, Integer> blockedUntilRowByColumn) {
        int minimalRequiredColumns = row.stream()
                .mapToInt(cell -> Math.max(1, cell.getColSpan()))
                .sum();
        int availableColumns = 0;
        for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
            if (blockedUntilRowByColumn.getOrDefault(columnIndex, -1) >= rowIndex) {
                continue;
            }
            availableColumns++;
        }
        int requiredWithinDeclaredColumns = Math.min(columnCount, minimalRequiredColumns);
        if (availableColumns < columnCount) {
            return Math.max(1, Math.min(availableColumns, requiredWithinDeclaredColumns));
        }
        return Math.max(1, requiredWithinDeclaredColumns);
    }

    private List<MesProBatchRecordParsedCell> trimTrailingBlankCellsToFit(List<MesProBatchRecordParsedCell> row,
                                                                          int availableColumns) {
        List<MesProBatchRecordParsedCell> trimmed = new ArrayList<>(row);
        while (trimmed.size() > availableColumns) {
            int removableIndex = findTrailingBlankCellIndex(trimmed);
            if (removableIndex < 0) {
                break;
            }
            trimmed.remove(removableIndex);
        }
        return trimmed;
    }

    private List<MesProBatchRecordParsedCell> mergeTrailingCellsToFit(List<MesProBatchRecordParsedCell> row,
                                                                       int availableColumns) {
        List<MesProBatchRecordParsedCell> merged = new ArrayList<>(row);
        while (merged.size() > availableColumns && merged.size() >= 2) {
            int rightIndex = merged.size() - 1;
            int leftIndex = rightIndex - 1;
            MesProBatchRecordParsedCell left = cloneCell(merged.get(leftIndex), 1.0f);
            MesProBatchRecordParsedCell right = merged.get(rightIndex);
            String joinedText = joinCellText(left.getText(), right == null ? "" : right.getText());
            left.setText(joinedText);
            left.setColSpan(Math.max(1, left.getColSpan()) + Math.max(1, right == null ? 1 : right.getColSpan()));
            left.setWidthPx(Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX,
                    Math.max(0, left.getWidthPx()) + Math.max(0, right == null ? 0 : right.getWidthPx())));
            left.setRowSpan(Math.max(Math.max(1, left.getRowSpan()), Math.max(1, right == null ? 1 : right.getRowSpan())));
            merged.set(leftIndex, left);
            merged.remove(rightIndex);
        }
        return merged;
    }

    private String joinCellText(String left, String right) {
        String leftText = left == null ? "" : left.trim();
        String rightText = right == null ? "" : right.trim();
        if (leftText.isBlank()) {
            return rightText;
        }
        if (rightText.isBlank()) {
            return leftText;
        }
        return leftText + "\n" + rightText;
    }

    private int findTrailingBlankCellIndex(List<MesProBatchRecordParsedCell> row) {
        for (int index = row.size() - 1; index >= 0; index--) {
            MesProBatchRecordParsedCell cell = row.get(index);
            if (cell == null) {
                return index;
            }
            if (textOf(cell).isBlank() || cell.isVisualBlank()) {
                return index;
            }
        }
        return -1;
    }

    private void markBlockedColumns(List<MesProBatchRecordParsedCell> row,
                                    int rowIndex,
                                    Map<Integer, Integer> blockedUntilRowByColumn) {
        int columnIndex = 0;
        for (MesProBatchRecordParsedCell cell : row) {
            while (blockedUntilRowByColumn.getOrDefault(columnIndex, -1) >= rowIndex) {
                columnIndex++;
            }
            int colSpan = Math.max(1, cell.getColSpan());
            int rowSpan = Math.max(1, cell.getRowSpan());
            if (rowSpan > 1) {
                for (int offset = 0; offset < colSpan; offset++) {
                    blockedUntilRowByColumn.put(columnIndex + offset, rowIndex + rowSpan - 1);
                }
            }
            columnIndex += colSpan;
        }
    }

    private CellPosition findCellPositionAtColumn(List<MesProBatchRecordParsedCell> row, int targetColumnIndex) {
        if (row == null) {
            return null;
        }
        int columnIndex = 0;
        for (int cellIndex = 0; cellIndex < row.size(); cellIndex++) {
            MesProBatchRecordParsedCell cell = row.get(cellIndex);
            int colSpan = Math.max(cell.getColSpan(), 1);
            if (targetColumnIndex >= columnIndex && targetColumnIndex < columnIndex + colSpan) {
                return new CellPosition(cellIndex, cell);
            }
            columnIndex += colSpan;
        }
        return null;
    }

    private String rowText(List<MesProBatchRecordParsedCell> row) {
        StringBuilder builder = new StringBuilder();
        if (row == null) {
            return "";
        }
        for (MesProBatchRecordParsedCell cell : row) {
            builder.append(textOf(cell));
        }
        return builder.toString();
    }

    private String rowSignature(List<MesProBatchRecordParsedCell> row) {
        StringBuilder builder = new StringBuilder();
        for (MesProBatchRecordParsedCell cell : row) {
            if (builder.length() > 0) {
                builder.append('|');
            }
            builder.append(textOf(cell));
        }
        return builder.toString();
    }

    private static final class RowShapeTemplate {
        private final List<Integer> colSpans;
        private final List<Integer> rowSpans;
        private final List<Integer> widths;
        private final List<Integer> heights;
        private final List<Boolean> bolds;
        private final List<Integer> fontSizes;
        private final List<String> horizontalAligns;

        private RowShapeTemplate(List<Integer> colSpans, List<Integer> rowSpans, List<Integer> widths,
                                 List<Integer> heights, List<Boolean> bolds, List<Integer> fontSizes,
                                 List<String> horizontalAligns) {
            this.colSpans = colSpans;
            this.rowSpans = rowSpans;
            this.widths = widths;
            this.heights = heights;
            this.bolds = bolds;
            this.fontSizes = fontSizes;
            this.horizontalAligns = horizontalAligns;
        }

        private static RowShapeTemplate from(List<MesProBatchRecordParsedCell> row) {
            List<Integer> colSpans = new ArrayList<>(row.size());
            List<Integer> rowSpans = new ArrayList<>(row.size());
            List<Integer> widths = new ArrayList<>(row.size());
            List<Integer> heights = new ArrayList<>(row.size());
            List<Boolean> bolds = new ArrayList<>(row.size());
            List<Integer> fontSizes = new ArrayList<>(row.size());
            List<String> horizontalAligns = new ArrayList<>(row.size());
            for (MesProBatchRecordParsedCell cell : row) {
                colSpans.add(cell.getColSpan());
                rowSpans.add(cell.getRowSpan());
                widths.add(cell.getWidthPx());
                heights.add(cell.getHeightPx());
                bolds.add(cell.isBold());
                fontSizes.add(cell.getFontSize());
                horizontalAligns.add(cell.getHorizontalAlign());
            }
            return new RowShapeTemplate(colSpans, rowSpans, widths, heights, bolds, fontSizes, horizontalAligns);
        }

        private int primaryFontSize() {
            return fontSizes.stream().findFirst().orElse(PROCESS_BODY_FONT_SIZE);
        }

        private int primaryHeight() {
            return heights.stream().findFirst().orElse(MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT);
        }

        private boolean isBoldRow() {
            return bolds.stream().anyMatch(Boolean::booleanValue);
        }
    }

    private record PackedMaterialMatrix(MesProBatchRecordParsedCell sideHeaderCell,
                                        MesProBatchRecordParsedCell packedCell,
                                        List<String> itemNames) {
    }

    private record CellPosition(int cellIndex, MesProBatchRecordParsedCell cell) {
    }
}
