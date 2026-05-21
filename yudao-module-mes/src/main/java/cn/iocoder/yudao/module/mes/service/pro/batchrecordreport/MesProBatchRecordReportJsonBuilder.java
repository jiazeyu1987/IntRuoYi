package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class MesProBatchRecordReportJsonBuilder {

    public String build(MesProBatchRecordParsedTable parsedTable) {
        return build(parsedTable, "EBR");
    }

    public String build(MesProBatchRecordParsedTable parsedTable, String reportCode) {
        List<Integer> fixedColumnWidths = resolveFixedColumnWidths(parsedTable);

        JSONObject root = new JSONObject(true);
        root.put("loopBlockList", new JSONArray());

        JSONObject querySetting = new JSONObject(true);
        querySetting.put("izOpenQueryBar", false);
        querySetting.put("izDefaultQuery", true);
        root.put("querySetting", querySetting);

        JSONObject recordSubTableOrCollection = new JSONObject(true);
        recordSubTableOrCollection.put("record", new JSONArray());
        recordSubTableOrCollection.put("range", new JSONArray());
        recordSubTableOrCollection.put("group", new JSONArray());
        root.put("recordSubTableOrCollection", recordSubTableOrCollection);

        JSONObject printConfig = new JSONObject(true);
        printConfig.put("paper", "A4");
        printConfig.put("width", 210);
        printConfig.put("height", 297);
        printConfig.put("definition", 1);
        printConfig.put("isBackend", false);
        printConfig.put("marginX", 6);
        printConfig.put("marginY", 6);
        printConfig.put("layout", "portrait");
        printConfig.put("printCallBackUrl", "");
        root.put("printConfig", printConfig);

        JSONObject hidden = new JSONObject(true);
        hidden.put("rows", new JSONArray());
        hidden.put("cols", new JSONArray());
        JSONObject hiddenConditions = new JSONObject(true);
        hiddenConditions.put("rows", new JSONObject(true));
        hiddenConditions.put("cols", new JSONObject(true));
        hidden.put("conditions", hiddenConditions);
        root.put("hidden", hidden);
        root.put("dbexps", new JSONArray());
        root.put("dicts", new JSONArray());

        JSONObject queryFormSetting = new JSONObject(true);
        queryFormSetting.put("idField", "");
        queryFormSetting.put("useQueryForm", false);
        queryFormSetting.put("dbKey", "");
        root.put("queryFormSetting", queryFormSetting);

        root.put("freeze", "A1");
        root.put("autofilter", new JSONObject(true));
        root.put("validations", new JSONArray());

        JSONObject area = new JSONObject(true);
        area.put("sri", 0);
        area.put("sci", 0);
        area.put("eri", 0);
        area.put("eci", 0);
        area.put("width", MesProBatchRecordReportShapeRules.TARGET_RENDER_WIDTH_PX);
        area.put("height", MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT);
        root.put("area", area);

        root.put("pyGroupEngine", false);
        root.put("submitHandlers", new JSONArray());
        root.put("hiddenCells", new JSONArray());
        root.put("zonedEditionList", new JSONArray());
        root.put("isViewContentHorizontalCenter", true);

        Map<Integer, Integer> columnWidthMap = new HashMap<>();
        JSONObject rowsObject = new JSONObject(true);
        JSONArray styles = new JSONArray();
        Map<String, Integer> styleIndexes = new HashMap<>();
        List<String> merges = new ArrayList<>();

        List<PlacedCell> placedCells = placeCells(parsedTable);
        Map<Integer, List<PlacedCell>> cellsByRow = new HashMap<>();
        Map<Integer, boolean[]> occupiedColumnsByRow = buildOccupiedColumns(parsedTable, placedCells);
        List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes = classifyRowTypes(parsedTable.getRows());
        if (!fixedColumnWidths.isEmpty()) {
            for (int columnIndex = 0; columnIndex < fixedColumnWidths.size(); columnIndex++) {
                columnWidthMap.put(columnIndex, fixedColumnWidths.get(columnIndex));
            }
        }
        for (PlacedCell cell : placedCells) {
            cellsByRow.computeIfAbsent(cell.rowIndex(), key -> new ArrayList<>()).add(cell);
            if (fixedColumnWidths.isEmpty()) {
                int perColumnWidth = Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX,
                        cell.cell().getWidthPx() / Math.max(1, cell.cell().getColSpan()));
                for (int offset = 0; offset < cell.cell().getColSpan(); offset++) {
                    columnWidthMap.merge(cell.columnIndex() + offset, perColumnWidth, Math::max);
                }
            }
        }
        Map<Integer, Integer> renderedColumnWidthMap = resolveRenderedColumnWidths(columnWidthMap, parsedTable.getColumnCount());
        int dataRectWidth = resolveRenderedTableWidth(renderedColumnWidthMap, parsedTable.getColumnCount());
        area.put("width", dataRectWidth);
        boolean preserveCompactedOneLineRows = hasStructuredTailAfterSummary(rowTypes);

        for (int rowIndex = 0; rowIndex < parsedTable.getRowCount(); rowIndex++) {
            JSONObject rowObject = new JSONObject(true);
            JSONObject cellsObject = new JSONObject(true);
            List<MesProBatchRecordParsedCell> sourceRow = rowIndex < parsedTable.getRows().size()
                    ? parsedTable.getRows().get(rowIndex)
                    : List.of();
            MesProBatchRecordSharedRowTypeRules.RowType rowType = rowTypeAt(rowTypes, rowIndex);
            boolean sectionRow = isSectionLikeRow(sourceRow);
            int rowHeight = preserveCompactedOneLineRows
                    ? MesProBatchRecordReportShapeRules.resolveRowHeightFloor(rowType, 1)
                    : MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT;
            int maxVisualLines = 1;
            for (PlacedCell cell : cellsByRow.getOrDefault(rowIndex, List.of())) {
                int effectiveWidth = resolveEffectiveCellWidth(renderedColumnWidthMap, cell.columnIndex(), cell.cell().getColSpan());
                int fontSize = MesProBatchRecordReportShapeRules.clampFontSize(cell.cell().getFontSize(), cell.cell().isBold());
                String visibleText = resolveVisibleText(cell.cell());
                int estimatedHeight = MesProBatchRecordReportShapeRules.estimateRowHeight(visibleText, effectiveWidth, fontSize);
                estimatedHeight = reserveWhitespaceForWideBlankArea(cell.cell(), effectiveWidth, estimatedHeight);
                int visualLines = estimateVisualLines(visibleText, effectiveWidth, fontSize);
                maxVisualLines = Math.max(maxVisualLines, visualLines);
                int candidateHeight = cell.cell().getHeightPx();
                if (!preserveCompactedOneLineRows || shouldAllowJsonHeightGrowth(rowType, visibleText)) {
                    candidateHeight = Math.max(candidateHeight, estimatedHeight);
                }
                rowHeight = Math.max(rowHeight,
                        MesProBatchRecordReportShapeRules.clampRowHeight(candidateHeight));

                JSONObject cellObject = buildCellObject(cell.cell(), styles, styleIndexes, reportCode,
                        rowIndex, cell.columnIndex(), parsedTable.getRowCount(), parsedTable.getColumnCount(),
                        sourceRow, sectionRow, effectiveWidth);
                if (cell.cell().getRowSpan() > 1 || cell.cell().getColSpan() > 1) {
                    cellObject.put("merge", List.of(cell.cell().getRowSpan() - 1, cell.cell().getColSpan() - 1));
                    merges.add(toMergeRange(rowIndex, cell.columnIndex(),
                            rowIndex + cell.cell().getRowSpan() - 1,
                            cell.columnIndex() + cell.cell().getColSpan() - 1));
                }
                cellsObject.put(String.valueOf(cell.columnIndex()), cellObject);
            }
            fillBlankCells(parsedTable, rowIndex, occupiedColumnsByRow, cellsObject, styles, styleIndexes,
                    reportCode, sectionRow, renderedColumnWidthMap);
            rowObject.put("cells", cellsObject);
            rowObject.put("height", MesProBatchRecordReportShapeRules.clampRowHeight(Math.max(rowHeight,
                    MesProBatchRecordReportShapeRules.resolveRowHeightFloor(rowType, maxVisualLines))));
            rowsObject.put(String.valueOf(rowIndex), rowObject);
        }
        shrinkRowsToSinglePage(rowsObject, parsedTable.getRowCount(), parsedTable.getColumnCount(), rowTypes);
        rowsObject.put("len", Math.max(parsedTable.getRowCount(), MesProBatchRecordReportShapeRules.DEFAULT_ROWS_LEN));
        root.put("rows", rowsObject);

        JSONObject colsObject = new JSONObject(true);
        for (int columnIndex = 0; columnIndex < parsedTable.getColumnCount(); columnIndex++) {
            JSONObject colObject = new JSONObject(true);
            colObject.put("width",
                    renderedColumnWidthMap.getOrDefault(columnIndex, MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX));
            colsObject.put(String.valueOf(columnIndex), colObject);
        }
        colsObject.put("len", Math.max(parsedTable.getColumnCount(), MesProBatchRecordReportShapeRules.DEFAULT_COLS_LEN));
        root.put("cols", colsObject);

        JSONObject rpBar = new JSONObject(true);
        rpBar.put("show", false);
        rpBar.put("pageSize", "");
        rpBar.put("btnList", new JSONArray());
        root.put("rpbar", rpBar);
        root.put("fixedPrintHeadRows", new JSONArray());
        root.put("fixedPrintTailRows", new JSONArray());
        root.put("displayConfig", new JSONObject(true));
        root.put("background", false);
        root.put("name", MesProBatchRecordReportShapeRules.DEFAULT_SHEET_NAME);

        JSONObject fillFormToolbar = new JSONObject(true);
        fillFormToolbar.put("show", false);
        fillFormToolbar.put("btnList", JSONArray.parseArray(
                "[\"save\",\"subTable_add\",\"verify\",\"subTable_del\",\"print\",\"close\",\"first\",\"prev\",\"next\",\"paging\",\"total\",\"last\",\"exportPDF\",\"exportExcel\",\"exportWord\"]"));
        root.put("fillFormToolbar", fillFormToolbar);

        JSONObject fillFormInfo = new JSONObject(true);
        JSONObject fillFormLayout = new JSONObject(true);
        fillFormLayout.put("direction", "horizontal");
        fillFormLayout.put("width", 120);
        fillFormLayout.put("height", MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT);
        fillFormInfo.put("layout", fillFormLayout);
        root.put("fillFormInfo", fillFormInfo);

        root.put("styles", styles);
        root.put("freezeLineColor", "rgb(185, 185, 185)");
        root.put("merges", merges);
        root.put("dataRectWidth", dataRectWidth);
        return JSON.toJSONString(root);
    }

    private List<Integer> resolveFixedColumnWidths(MesProBatchRecordParsedTable parsedTable) {
        if (parsedTable.getColumnWidths() == null || parsedTable.getColumnWidths().isEmpty()) {
            return List.of();
        }
        if (parsedTable.getColumnWidths().size() != parsedTable.getColumnCount()) {
            throw new IllegalArgumentException("Parsed table fixed column width count must equal columnCount");
        }
        List<Integer> widths = new ArrayList<>(parsedTable.getColumnWidths().size());
        for (Integer width : parsedTable.getColumnWidths()) {
            if (width == null || width <= 0) {
                throw new IllegalArgumentException("Parsed table fixed column widths must be positive");
            }
            widths.add(width);
        }
        return widths;
    }

    private int sumWidths(List<Integer> widths) {
        return widths.stream().reduce(0, Integer::sum);
    }

    private int sumWidths(Map<Integer, Integer> widthsByColumn) {
        return widthsByColumn.values().stream().reduce(0, Integer::sum);
    }

    private Map<Integer, Integer> resolveRenderedColumnWidths(Map<Integer, Integer> rawColumnWidths, int columnCount) {
        Map<Integer, Integer> renderedColumnWidths = new HashMap<>();
        if (columnCount <= 0) {
            return renderedColumnWidths;
        }
        int sharedBudget = MesProBatchRecordReportShapeRules.resolveSharedPageWidthBudget(columnCount);
        int rawTotalWidth = sumWidths(rawColumnWidths);
        int tolerance = Math.max(12, columnCount * 2);
        boolean preserveBudgetSizedWidths = rawColumnWidths.size() >= columnCount
                && Math.abs(rawTotalWidth - sharedBudget) <= tolerance;
        boolean stretchNarrowPageWidths = rawColumnWidths.size() >= columnCount
                && columnCount > 1
                && columnCount <= MesProBatchRecordReportShapeRules.SHARED_PAGE_WIDTH_NARROW_COLUMN_COUNT
                && rawTotalWidth > 0
                && rawTotalWidth < sharedBudget;
        if (stretchNarrowPageWidths) {
            return stretchWidthsToBudget(rawColumnWidths, columnCount, sharedBudget);
        }
        for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
            int rawWidth = rawColumnWidths.getOrDefault(columnIndex, MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX);
            renderedColumnWidths.put(columnIndex, preserveBudgetSizedWidths
                    ? rawWidth
                    : MesProBatchRecordReportShapeRules.clampColumnWidth(rawWidth));
        }
        return renderedColumnWidths;
    }

    private Map<Integer, Integer> stretchWidthsToBudget(Map<Integer, Integer> rawColumnWidths, int columnCount, int targetBudget) {
        Map<Integer, Integer> stretchedWidths = new HashMap<>();
        int rawTotalWidth = sumWidths(rawColumnWidths);
        if (columnCount <= 0 || rawTotalWidth <= 0) {
            return stretchedWidths;
        }
        int assignedWidth = 0;
        for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
            int rawWidth = rawColumnWidths.getOrDefault(columnIndex, MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX);
            int stretched = Math.max(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX,
                    Math.round(rawWidth * (targetBudget / (float) rawTotalWidth)));
            stretchedWidths.put(columnIndex, stretched);
            assignedWidth += stretched;
        }
        int remainder = targetBudget - assignedWidth;
        int cursor = 0;
        while (remainder != 0 && columnCount > 0) {
            int columnIndex = cursor % columnCount;
            int currentWidth = stretchedWidths.getOrDefault(columnIndex, MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX);
            if (remainder > 0) {
                stretchedWidths.put(columnIndex, currentWidth + 1);
                remainder--;
            } else if (currentWidth > MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX) {
                stretchedWidths.put(columnIndex, currentWidth - 1);
                remainder++;
            }
            cursor++;
            if (cursor > columnCount * 4 && remainder < 0) {
                break;
            }
        }
        return stretchedWidths;
    }

    private int resolveRenderedTableWidth(Map<Integer, Integer> renderedColumnWidths, int columnCount) {
        if (!renderedColumnWidths.isEmpty()) {
            return sumWidths(renderedColumnWidths);
        }
        return MesProBatchRecordReportShapeRules.resolveTargetRenderWidth(Math.max(columnCount, 1));
    }

    private List<PlacedCell> placeCells(MesProBatchRecordParsedTable parsedTable) {
        List<PlacedCell> placedCells = new ArrayList<>();
        Map<Integer, Integer> blockedUntilRowByColumn = new HashMap<>();
        for (int rowIndex = 0; rowIndex < parsedTable.getRows().size(); rowIndex++) {
            int columnIndex = 0;
            for (MesProBatchRecordParsedCell cell : parsedTable.getRows().get(rowIndex)) {
                while (blockedUntilRowByColumn.getOrDefault(columnIndex, -1) >= rowIndex) {
                    columnIndex++;
                }
                placedCells.add(new PlacedCell(rowIndex, columnIndex, cell));
                if (cell.getRowSpan() > 1) {
                    for (int offset = 0; offset < cell.getColSpan(); offset++) {
                        blockedUntilRowByColumn.put(columnIndex + offset, rowIndex + cell.getRowSpan() - 1);
                    }
                }
                columnIndex += Math.max(1, cell.getColSpan());
            }
        }
        return placedCells;
    }

    private Map<Integer, boolean[]> buildOccupiedColumns(MesProBatchRecordParsedTable parsedTable, List<PlacedCell> placedCells) {
        Map<Integer, boolean[]> occupiedByRow = new HashMap<>();
        int columnCount = Math.max(parsedTable.getColumnCount(), 1);
        for (PlacedCell cell : placedCells) {
            for (int rowOffset = 0; rowOffset < Math.max(cell.cell().getRowSpan(), 1); rowOffset++) {
                boolean[] occupied = occupiedByRow.computeIfAbsent(cell.rowIndex() + rowOffset, key -> new boolean[columnCount]);
                for (int colOffset = 0; colOffset < Math.max(cell.cell().getColSpan(), 1); colOffset++) {
                    int columnIndex = cell.columnIndex() + colOffset;
                    if (columnIndex >= 0 && columnIndex < columnCount) {
                        occupied[columnIndex] = true;
                    }
                }
            }
        }
        return occupiedByRow;
    }

    private JSONObject buildCellObject(MesProBatchRecordParsedCell cell, JSONArray styles,
                                       Map<String, Integer> styleIndexes, String reportCode,
                                       int rowIndex, int columnIndex, int rowCount, int columnCount,
                                       List<MesProBatchRecordParsedCell> sourceRow, boolean sectionRow,
                                       int effectiveWidth) {
        JSONObject cellObject = new JSONObject(true);
        String visibleText = resolveVisibleText(cell);
        cellObject.put("text", visibleText);
        cellObject.put("style", resolveStyleIndex(cell, styles, styleIndexes, rowIndex, columnIndex, rowCount, columnCount,
                sourceRow, sectionRow, resolveTextColor(visibleText)));
        if (MesProBatchRecordReportShapeRules.isFillable(cell)) {
            cellObject.put("fillForm", buildFillForm(cell, reportCode, rowIndex, columnIndex, effectiveWidth));
        }
        return cellObject;
    }

    private void fillBlankCells(MesProBatchRecordParsedTable parsedTable, int rowIndex,
                                Map<Integer, boolean[]> occupiedColumnsByRow,
                                JSONObject cellsObject, JSONArray styles, Map<String, Integer> styleIndexes,
                                String reportCode, boolean sectionRow, Map<Integer, Integer> columnWidthMap) {
        int columnCount = parsedTable.getColumnCount();
        boolean[] occupied = occupiedColumnsByRow.getOrDefault(rowIndex, new boolean[columnCount]);
        boolean populatedRow = hasVisibleContentRow(occupied, cellsObject);
        MesProBatchRecordParsedCell blankCell = populatedRow
                ? MesProBatchRecordParsedCell.builder()
                .text("")
                .bold(false)
                .fontSize(MesProBatchRecordReportShapeRules.DEFAULT_FONT_SIZE)
                .horizontalAlign("left")
                .verticalAlign(MesProBatchRecordReportShapeRules.DEFAULT_VERTICAL_ALIGN)
                .widthPx(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX)
                .heightPx(MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT)
                .fillable(true)
                .placeholder("")
                .inputType(MesProBatchRecordReportShapeRules.INPUT_TYPE_INPUT)
                .build()
                : MesProBatchRecordParsedCell.builder()
                .text(MesProBatchRecordReportShapeRules.normalizePaddingText())
                .bold(false)
                .fontSize(MesProBatchRecordReportShapeRules.DEFAULT_FONT_SIZE)
                .horizontalAlign(MesProBatchRecordReportShapeRules.DEFAULT_HORIZONTAL_ALIGN)
                .verticalAlign(MesProBatchRecordReportShapeRules.DEFAULT_VERTICAL_ALIGN)
                .widthPx(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX)
                .heightPx(MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT)
                .fillable(false)
                .build();
        for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
            if (occupied[columnIndex] || cellsObject.containsKey(String.valueOf(columnIndex))) {
                continue;
            }
            int blankStyle = resolveStyleIndex(blankCell, styles, styleIndexes,
                    rowIndex, columnIndex, parsedTable.getRowCount(), parsedTable.getColumnCount(),
                    rowIndex < parsedTable.getRows().size() ? parsedTable.getRows().get(rowIndex) : List.of(),
                    sectionRow, null);
            JSONObject blankObject = new JSONObject(true);
            blankObject.put("text", populatedRow
                    ? ""
                    : MesProBatchRecordReportShapeRules.normalizePaddingText());
            blankObject.put("style", blankStyle);
            if (populatedRow) {
                int effectiveWidth = resolveEffectiveCellWidth(columnWidthMap, columnIndex, 1);
                blankObject.put("fillForm", buildFillForm(blankCell, reportCode, rowIndex, columnIndex, effectiveWidth));
            }
            cellsObject.put(String.valueOf(columnIndex), blankObject);
        }
    }

    private boolean hasVisibleContentRow(boolean[] occupied, JSONObject cellsObject) {
        if (cellsObject != null && !cellsObject.isEmpty()) {
            return true;
        }
        for (boolean value : occupied) {
            if (value) {
                return true;
            }
        }
        return false;
    }

    private void shrinkRowsToSinglePage(JSONObject rowsObject, int rowCount, int columnCount,
                                        List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes) {
        int targetHeight = resolveTargetSinglePageHeight(rowCount, columnCount, rowTypes);
        int totalHeight = sumRowHeights(rowsObject, rowCount);
        while (totalHeight > targetHeight) {
            boolean changed = false;
            for (int priority = 0; priority <= 6
                    && totalHeight > targetHeight; priority++) {
                for (int rowIndex = 0; rowIndex < rowCount
                        && totalHeight > targetHeight; rowIndex++) {
                    JSONObject rowObject = rowsObject.getJSONObject(String.valueOf(rowIndex));
                    if (rowObject == null) {
                        continue;
                    }
                    MesProBatchRecordSharedRowTypeRules.RowType rowType = rowTypeAt(rowTypes, rowIndex);
                    if (resolveCompressionPriority(rowType) != priority) {
                        continue;
                    }
                    int currentHeight = rowObject.getIntValue("height");
                    int floor = MesProBatchRecordReportShapeRules.resolveRowHeightFloor(rowType, 1);
                    if (currentHeight > floor) {
                        rowObject.put("height", currentHeight - 1);
                        totalHeight--;
                        changed = true;
                    }
                }
            }
            if (!changed) {
                return;
            }
        }
    }

    private int resolveTargetSinglePageHeight(int rowCount, int columnCount,
                                              List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes) {
        int targetHeight = MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX;
        if (isLiveLikeDenseProcessPage(rowCount, columnCount, rowTypes)) {
            return 680;
        }
        if (isLiveLikeMediumProcessPage(rowCount, columnCount, rowTypes)) {
            return 670;
        }
        return targetHeight;
    }

    private boolean isLiveLikeDenseProcessPage(int rowCount, int columnCount,
                                               List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes) {
        if (rowTypes == null || columnCount < 15 || rowCount < 20) {
            return false;
        }
        long titleRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.TITLE);
        long fieldRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.FIELD);
        long longDescriptionRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION);
        long summaryRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.SUMMARY);
        long footerRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.FOOTER);
        return summaryRows >= 1
                && footerRows >= 1
                && fieldRows >= 2
                && (longDescriptionRows >= 1 || titleRows >= 2);
    }

    private boolean isLiveLikeMediumProcessPage(int rowCount, int columnCount,
                                                List<MesProBatchRecordSharedRowTypeRules.RowType> rowTypes) {
        if (rowTypes == null || columnCount < 9 || columnCount > 14 || rowCount < 22) {
            return false;
        }
        long titleRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.TITLE);
        long fieldRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.FIELD);
        long longDescriptionRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION);
        long summaryRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.SUMMARY);
        long footerRows = countRowsOfType(rowTypes, MesProBatchRecordSharedRowTypeRules.RowType.FOOTER);
        return summaryRows >= 1
                && footerRows >= 1
                && fieldRows >= 2
                && (longDescriptionRows >= 1 || titleRows >= 1);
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

    private int sumRowHeights(JSONObject rowsObject, int rowCount) {
        int totalHeight = 0;
        for (int rowIndex = 0; rowIndex < rowCount; rowIndex++) {
            JSONObject rowObject = rowsObject.getJSONObject(String.valueOf(rowIndex));
            if (rowObject != null) {
                totalHeight += rowObject.getIntValue("height");
            }
        }
        return totalHeight;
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
        int horizontalPadding = narrative
                ? MesProBatchRecordReportShapeRules.NARRATIVE_CELL_HORIZONTAL_PADDING
                : MesProBatchRecordReportShapeRules.ESTIMATED_CELL_HORIZONTAL_PADDING;
        int availableWidth = Math.max(effectiveWidth - horizontalPadding, MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX);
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

    private boolean shouldAllowJsonHeightGrowth(MesProBatchRecordSharedRowTypeRules.RowType rowType,
                                                 String visibleText) {
        return rowType == MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION
                || MesProBatchRecordReportShapeRules.isNarrativeText(visibleText);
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
        int structuredTailRows = 0;
        int tailFieldRows = 0;
        int tailNarrativeRows = 0;
        for (int index = lastSummaryIndex + 1; index < footerIndex; index++) {
            MesProBatchRecordSharedRowTypeRules.RowType rowType = rowTypes.get(index);
            tailRows++;
            if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.TABLE_HEADER) {
                structuredTailRows++;
            } else if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.FIELD) {
                structuredTailRows++;
                tailFieldRows++;
            } else if (rowType == MesProBatchRecordSharedRowTypeRules.RowType.LONG_DESCRIPTION) {
                structuredTailRows++;
                tailNarrativeRows++;
            }
        }
        return tailRows >= 3
                && structuredTailRows >= 3
                && (tailFieldRows + tailNarrativeRows) >= 1;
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

    private JSONObject buildFillForm(MesProBatchRecordParsedCell cell, String reportCode,
                                     int rowIndex, int columnIndex, int effectiveWidth) {
        JSONObject fillForm = new JSONObject(true);
        String inputType = resolveFillInputType(cell, effectiveWidth);
        fillForm.put("component", "Input");
        fillForm.put("field", buildFieldName(reportCode, rowIndex, columnIndex));
        fillForm.put("componentFlag", MesProBatchRecordReportShapeRules.INPUT_TYPE_TEXTAREA.equals(inputType)
                ? "input-textarea"
                : "input-text");
        fillForm.put("value", "");
        fillForm.put("defaultValue", "");
        fillForm.put("placeholder", resolveFillPlaceholder(cell));
        fillForm.put("required", false);
        fillForm.put("requiredTip", "\u4e0d\u80fd\u4e3a\u7a7a~");
        fillForm.put("label", "");
        fillForm.put("labelText", "");
        fillForm.put("pattern", "");
        fillForm.put("patternErrorTip", "");
        fillForm.put("requiredRelevanceCell", "");
        return fillForm;
    }

    private String resolveFillInputType(MesProBatchRecordParsedCell cell, int effectiveWidth) {
        if (isWideBlankNarrativeArea(cell, effectiveWidth)) {
            return MesProBatchRecordReportShapeRules.INPUT_TYPE_TEXTAREA;
        }
        return MesProBatchRecordReportShapeRules.resolveInputType(cell);
    }

    private String resolveFillPlaceholder(MesProBatchRecordParsedCell cell) {
        if (cell != null && cell.getPlaceholder() != null && cell.getPlaceholder().isEmpty()) {
            return "";
        }
        return MesProBatchRecordReportShapeRules.resolvePlaceholder(cell);
    }

    private String buildFieldName(String reportCode, int rowIndex, int columnIndex) {
        String normalizedReportCode = reportCode == null ? "EBR" : reportCode.replaceAll("[^A-Za-z0-9_]", "_");
        return "ebr_" + normalizedReportCode + "_r" + rowIndex + "_c" + columnIndex;
    }

    private String resolveVisibleText(MesProBatchRecordParsedCell cell) {
        if (MesProBatchRecordReportShapeRules.isFillable(cell)) {
            String normalizedText = MesProBatchRecordReportShapeRules.normalizeRecognizedText(cell.getText());
            return normalizedText.isBlank()
                    ? ""
                    : normalizedText;
        }
        String normalizedText = MesProBatchRecordReportShapeRules.normalizeRecognizedText(cell.getText());
        if (normalizedText.contains("特殊工序") && normalizedText.contains("\u2611")) {
            normalizedText = normalizedText.replace('\u2611', '\u25A1');
        }
        return normalizedText.isBlank()
                ? MesProBatchRecordReportShapeRules.normalizePaddingText()
                : normalizedText;
    }

    private int resolveStyleIndex(MesProBatchRecordParsedCell cell, JSONArray styles, Map<String, Integer> styleIndexes,
                                  int rowIndex, int columnIndex, int rowCount, int columnCount,
                                  List<MesProBatchRecordParsedCell> sourceRow, boolean sectionRow, String textColor) {
        String align = MesProBatchRecordReportShapeRules.resolveHorizontalAlign(cell);
        String valign = MesProBatchRecordReportShapeRules.resolveVerticalAlign();
        int fontSize = MesProBatchRecordReportShapeRules.clampFontSize(cell.getFontSize(), cell.isBold());
        String backgroundColor = cell.getBackgroundColor() == null ? "" : cell.getBackgroundColor().trim();
        BorderSpec borderSpec = resolveBorderSpec(cell, rowIndex, columnIndex, rowCount, columnCount, sourceRow, sectionRow);
        String key = cell.isBold() + "|" + fontSize + "|" + align + "|" + valign + "|" + cell.isBorderless()
                + "|" + backgroundColor + "|" + borderSpec.key() + "|" + (textColor == null ? "" : textColor);
        Integer existing = styleIndexes.get(key);
        if (existing != null) {
            return existing;
        }
        JSONObject style = new JSONObject(true);
        style.put("align", align);
        style.put("valign", valign);
        style.put("textwrap", true);
        JSONObject font = new JSONObject(true);
        font.put("size", fontSize);
        if (cell.isBold()) {
            font.put("bold", true);
        }
        style.put("font", font);
        if (!backgroundColor.isBlank()) {
            style.put("bgcolor", backgroundColor);
        }
        if (textColor != null && !textColor.isBlank()) {
            style.put("color", textColor);
        }
        if (!borderSpec.isEmpty()) {
            JSONObject border = new JSONObject(true);
            border.put("bottom", List.of(borderSpec.bottom(), "#000"));
            border.put("top", List.of(borderSpec.top(), "#000"));
            border.put("left", List.of(borderSpec.left(), "#000"));
            border.put("right", List.of(borderSpec.right(), "#000"));
            style.put("border", border);
        }
        int index = styles.size();
        styles.add(style);
        styleIndexes.put(key, index);
        return index;
    }

    private String resolveTextColor(String text) {
        return compactText(text).contains("/pcs") ? "#c00000" : null;
    }

    private int reserveWhitespaceForWideBlankArea(MesProBatchRecordParsedCell cell, int effectiveWidth, int estimatedHeight) {
        if (!isWideBlankNarrativeArea(cell, effectiveWidth)) {
            return estimatedHeight;
        }
        return Math.max(estimatedHeight, MesProBatchRecordReportShapeRules.resolveNarrativeRowHeightFloor(1));
    }

    private BorderSpec resolveBorderSpec(MesProBatchRecordParsedCell cell, int rowIndex, int columnIndex,
                                         int rowCount, int columnCount, List<MesProBatchRecordParsedCell> sourceRow,
                                         boolean sectionRow) {
        if (cell.isBorderless()) {
            return BorderSpec.empty();
        }
        return new BorderSpec(
                resolveBorderWeight("top", rowIndex, columnIndex, cell, rowCount, columnCount, sourceRow, sectionRow),
                resolveBorderWeight("bottom", rowIndex, columnIndex, cell, rowCount, columnCount, sourceRow, sectionRow),
                resolveBorderWeight("left", rowIndex, columnIndex, cell, rowCount, columnCount, sourceRow, sectionRow),
                resolveBorderWeight("right", rowIndex, columnIndex, cell, rowCount, columnCount, sourceRow, sectionRow)
        );
    }

    private String resolveBorderWeight(String side, int rowIndex, int columnIndex, MesProBatchRecordParsedCell cell,
                                       int rowCount, int columnCount, List<MesProBatchRecordParsedCell> sourceRow,
                                       boolean sectionRow) {
        if (isOuterBorderSide(side, rowIndex, columnIndex, cell, rowCount, columnCount)) {
            return "thick";
        }
        if (sectionRow && ("top".equals(side) || "bottom".equals(side))) {
            return "medium";
        }
        if (("top".equals(side) || "bottom".equals(side)) && isSectionLikeCell(cell, sourceRow)) {
            return "medium";
        }
        return "thin";
    }

    private boolean isOuterBorderSide(String side, int rowIndex, int columnIndex, MesProBatchRecordParsedCell cell,
                                      int rowCount, int columnCount) {
        int rowSpan = Math.max(cell.getRowSpan(), 1);
        int colSpan = Math.max(cell.getColSpan(), 1);
        return switch (side) {
            case "top" -> rowIndex == 0;
            case "bottom" -> rowIndex + rowSpan >= rowCount;
            case "left" -> columnIndex == 0;
            case "right" -> columnIndex + colSpan >= columnCount;
            default -> false;
        };
    }

    private boolean isSectionLikeRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return false;
        }
        if (row.size() == 1) {
            return isSectionLikeCell(row.get(0), row);
        }
        long decoratedCount = row.stream().filter(cell -> cell.isBold()
                || hasBackgroundColor(cell)
                || cell.getColSpan() > 1
                || cell.getRowSpan() > 1).count();
        long fillableCount = row.stream().filter(MesProBatchRecordReportShapeRules::isFillable).count();
        return decoratedCount > 0 && decoratedCount >= fillableCount;
    }

    private boolean isSectionLikeCell(MesProBatchRecordParsedCell cell, List<MesProBatchRecordParsedCell> row) {
        if (cell == null) {
            return false;
        }
        String compactText = compactText(cell.getText());
        if (compactText.isBlank()) {
            return false;
        }
        boolean headerShape = cell.isBold()
                || hasBackgroundColor(cell)
                || cell.getColSpan() > 1
                || cell.getRowSpan() > 1;
        boolean compactShape = compactText.length() <= 24
                || "center".equalsIgnoreCase(MesProBatchRecordReportShapeRules.resolveHorizontalAlign(cell));
        if (!headerShape || !compactShape) {
            return false;
        }
        if (row == null || row.size() <= 1) {
            return true;
        }
        long decoratedCount = row.stream().filter(item -> item.isBold()
                || hasBackgroundColor(item)
                || item.getColSpan() > 1
                || item.getRowSpan() > 1).count();
        long fillableCount = row.stream().filter(MesProBatchRecordReportShapeRules::isFillable).count();
        return decoratedCount > 0 && decoratedCount >= fillableCount;
    }

    private boolean hasBackgroundColor(MesProBatchRecordParsedCell cell) {
        return cell != null && cell.getBackgroundColor() != null && !cell.getBackgroundColor().trim().isBlank();
    }

    private String compactText(String text) {
        return text == null ? "" : text.replace("\n", "").replace(" ", "").trim();
    }

    private boolean isWideBlankNarrativeArea(MesProBatchRecordParsedCell cell, int effectiveWidth) {
        if (cell == null || !MesProBatchRecordReportShapeRules.isFillable(cell)) {
            return false;
        }
        if (!MesProBatchRecordReportShapeRules.normalizeRecognizedText(cell.getText()).isBlank()) {
            return false;
        }
        return effectiveWidth >= 180 && (cell.getColSpan() > 1 || cell.getWidthPx() >= 180);
    }

    private int resolveEffectiveCellWidth(Map<Integer, Integer> columnWidthMap, int columnIndex, int colSpan) {
        int width = 0;
        for (int offset = 0; offset < Math.max(colSpan, 1); offset++) {
            width += MesProBatchRecordReportShapeRules.clampColumnWidth(
                    columnWidthMap.getOrDefault(columnIndex + offset, MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX));
        }
        return width;
    }

    private String toMergeRange(int startRow, int startColumn, int endRow, int endColumn) {
        return toCellRef(startRow, startColumn) + ":" + toCellRef(endRow, endColumn);
    }

    private String toCellRef(int rowIndex, int columnIndex) {
        return toColumnName(columnIndex) + (rowIndex + 1);
    }

    private String toColumnName(int columnIndex) {
        StringBuilder builder = new StringBuilder();
        int current = columnIndex;
        while (current >= 0) {
            builder.insert(0, (char) ('A' + (current % 26)));
            current = current / 26 - 1;
        }
        return builder.toString();
    }

    private record BorderSpec(String top, String bottom, String left, String right) {
        private static BorderSpec empty() {
            return new BorderSpec("", "", "", "");
        }

        private boolean isEmpty() {
            return top.isBlank() && bottom.isBlank() && left.isBlank() && right.isBlank();
        }

        private String key() {
            return top + "|" + bottom + "|" + left + "|" + right;
        }
    }

    private record PlacedCell(int rowIndex, int columnIndex, MesProBatchRecordParsedCell cell) {
    }
}
