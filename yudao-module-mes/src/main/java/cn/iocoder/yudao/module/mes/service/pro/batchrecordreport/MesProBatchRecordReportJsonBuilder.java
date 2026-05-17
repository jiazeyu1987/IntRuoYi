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
        int tableWidth = fixedColumnWidths.isEmpty()
                ? MesProBatchRecordReportShapeRules.TARGET_RENDER_WIDTH_PX
                : sumWidths(fixedColumnWidths);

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
        area.put("width", tableWidth);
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
        if (!fixedColumnWidths.isEmpty()) {
            for (int columnIndex = 0; columnIndex < fixedColumnWidths.size(); columnIndex++) {
                columnWidthMap.put(columnIndex, fixedColumnWidths.get(columnIndex));
            }
        }
        for (PlacedCell cell : placedCells) {
            cellsByRow.computeIfAbsent(cell.rowIndex(), key -> new ArrayList<>()).add(cell);
            if (fixedColumnWidths.isEmpty()) {
                int perColumnWidth = MesProBatchRecordReportShapeRules.clampColumnWidth(
                        cell.cell().getWidthPx() / Math.max(1, cell.cell().getColSpan()));
                for (int offset = 0; offset < cell.cell().getColSpan(); offset++) {
                    columnWidthMap.merge(cell.columnIndex() + offset, perColumnWidth, Math::max);
                }
            }
        }
        int dataRectWidth = sumWidths(columnWidthMap);

        for (int rowIndex = 0; rowIndex < parsedTable.getRowCount(); rowIndex++) {
            JSONObject rowObject = new JSONObject(true);
            JSONObject cellsObject = new JSONObject(true);
            int rowHeight = MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT;
            List<MesProBatchRecordParsedCell> sourceRow = rowIndex < parsedTable.getRows().size()
                    ? parsedTable.getRows().get(rowIndex)
                    : List.of();
            boolean sectionRow = isSectionLikeRow(sourceRow);
            for (PlacedCell cell : cellsByRow.getOrDefault(rowIndex, List.of())) {
                int effectiveWidth = resolveEffectiveCellWidth(columnWidthMap, cell.columnIndex(), cell.cell().getColSpan());
                int fontSize = MesProBatchRecordReportShapeRules.clampFontSize(cell.cell().getFontSize(), cell.cell().isBold());
                String visibleText = resolveVisibleText(cell.cell());
                int estimatedHeight = MesProBatchRecordReportShapeRules.estimateRowHeight(visibleText, effectiveWidth, fontSize);
                rowHeight = Math.max(rowHeight,
                        MesProBatchRecordReportShapeRules.clampRowHeight(Math.max(cell.cell().getHeightPx(), estimatedHeight)));

                JSONObject cellObject = buildCellObject(cell.cell(), styles, styleIndexes, reportCode,
                        rowIndex, cell.columnIndex(), parsedTable.getRowCount(), parsedTable.getColumnCount(), sourceRow, sectionRow);
                if (cell.cell().getRowSpan() > 1 || cell.cell().getColSpan() > 1) {
                    cellObject.put("merge", List.of(cell.cell().getRowSpan() - 1, cell.cell().getColSpan() - 1));
                    merges.add(toMergeRange(rowIndex, cell.columnIndex(),
                            rowIndex + cell.cell().getRowSpan() - 1,
                            cell.columnIndex() + cell.cell().getColSpan() - 1));
                }
                cellsObject.put(String.valueOf(cell.columnIndex()), cellObject);
            }
            fillBlankCells(parsedTable, rowIndex, occupiedColumnsByRow, cellsObject, styles, styleIndexes, reportCode, sectionRow);
            rowObject.put("cells", cellsObject);
            rowObject.put("height", MesProBatchRecordReportShapeRules.clampRowHeight(rowHeight));
            rowsObject.put(String.valueOf(rowIndex), rowObject);
        }
        shrinkRowsToSinglePage(rowsObject, parsedTable.getRowCount());
        rowsObject.put("len", Math.max(parsedTable.getRowCount(), MesProBatchRecordReportShapeRules.DEFAULT_ROWS_LEN));
        root.put("rows", rowsObject);

        JSONObject colsObject = new JSONObject(true);
        for (int columnIndex = 0; columnIndex < parsedTable.getColumnCount(); columnIndex++) {
            JSONObject colObject = new JSONObject(true);
            colObject.put("width", MesProBatchRecordReportShapeRules.clampColumnWidth(
                    columnWidthMap.getOrDefault(columnIndex, MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX)));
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
        root.put("dataRectWidth",
                Math.max(dataRectWidth, parsedTable.getColumnCount() * MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX));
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
                                       List<MesProBatchRecordParsedCell> sourceRow, boolean sectionRow) {
        JSONObject cellObject = new JSONObject(true);
        String visibleText = resolveVisibleText(cell);
        cellObject.put("text", visibleText);
        cellObject.put("style", resolveStyleIndex(cell, styles, styleIndexes, rowIndex, columnIndex, rowCount, columnCount,
                sourceRow, sectionRow, resolveTextColor(visibleText)));
        if (MesProBatchRecordReportShapeRules.isFillable(cell)) {
            cellObject.put("fillForm", buildFillForm(cell, reportCode, rowIndex, columnIndex));
        }
        return cellObject;
    }

    private void fillBlankCells(MesProBatchRecordParsedTable parsedTable, int rowIndex,
                                Map<Integer, boolean[]> occupiedColumnsByRow,
                                JSONObject cellsObject, JSONArray styles, Map<String, Integer> styleIndexes,
                                String reportCode, boolean sectionRow) {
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
                .placeholder(MesProBatchRecordReportShapeRules.EDITABLE_PLACEHOLDER_TEXT)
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
                blankObject.put("fillForm", buildFillForm(blankCell, reportCode, rowIndex, columnIndex));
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

    private void shrinkRowsToSinglePage(JSONObject rowsObject, int rowCount) {
        int totalHeight = sumRowHeights(rowsObject, rowCount);
        while (totalHeight > MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX) {
            boolean changed = false;
            for (int rowIndex = 0; rowIndex < rowCount
                    && totalHeight > MesProBatchRecordReportShapeRules.SINGLE_PAGE_MAX_HEIGHT_PX; rowIndex++) {
                JSONObject rowObject = rowsObject.getJSONObject(String.valueOf(rowIndex));
                if (rowObject == null) {
                    continue;
                }
                int currentHeight = rowObject.getIntValue("height");
                if (currentHeight > MesProBatchRecordReportShapeRules.MIN_ROW_HEIGHT_PX) {
                    rowObject.put("height", currentHeight - 1);
                    totalHeight--;
                    changed = true;
                }
            }
            if (!changed) {
                return;
            }
        }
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

    private JSONObject buildFillForm(MesProBatchRecordParsedCell cell, String reportCode, int rowIndex, int columnIndex) {
        JSONObject fillForm = new JSONObject(true);
        String inputType = MesProBatchRecordReportShapeRules.resolveInputType(cell);
        fillForm.put("component", "Input");
        fillForm.put("field", buildFieldName(reportCode, rowIndex, columnIndex));
        fillForm.put("componentFlag", MesProBatchRecordReportShapeRules.INPUT_TYPE_TEXTAREA.equals(inputType)
                ? "input-textarea"
                : "input-text");
        fillForm.put("value", "");
        fillForm.put("defaultValue", "");
        fillForm.put("placeholder", MesProBatchRecordReportShapeRules.resolvePlaceholder(cell));
        fillForm.put("required", false);
        fillForm.put("requiredTip", "不能为空~");
        fillForm.put("label", "");
        fillForm.put("labelText", "");
        fillForm.put("pattern", "");
        fillForm.put("patternErrorTip", "");
        fillForm.put("requiredRelevanceCell", "");
        return fillForm;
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
