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

    private static final int MIN_COLUMN_WIDTH_PX = 24;
    private static final int MAX_COLUMN_WIDTH_PX = 100;
    private static final int DEFAULT_FONT_SIZE = 10;
    private static final int DEFAULT_ROW_HEIGHT = 37;
    private static final int ESTIMATED_CELL_HORIZONTAL_PADDING = 12;

    public String build(MesProBatchRecordParsedTable parsedTable) {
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
        printConfig.put("marginX", 10);
        printConfig.put("marginY", 10);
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
        area.put("width", 120);
        area.put("height", 36);
        root.put("area", area);
        root.put("pyGroupEngine", false);
        root.put("submitHandlers", new JSONArray());
        root.put("hiddenCells", new JSONArray());
        root.put("zonedEditionList", new JSONArray());
        root.put("isViewContentHorizontalCenter", false);

        Map<Integer, Integer> columnWidthMap = new HashMap<>();
        JSONObject rowsObject = new JSONObject(true);
        JSONArray styles = new JSONArray();
        Map<String, Integer> styleIndexes = new HashMap<>();
        List<String> merges = new ArrayList<>();

        List<PlacedCell> placedCells = placeCells(parsedTable);
        Map<Integer, List<PlacedCell>> cellsByRow = new HashMap<>();
        int dataRectWidth = 0;
        for (PlacedCell cell : placedCells) {
            cellsByRow.computeIfAbsent(cell.rowIndex(), key -> new ArrayList<>()).add(cell);
            int perColumnWidth = clampColumnWidth(
                    cell.cell().getWidthPx() / Math.max(1, cell.cell().getColSpan()));
            for (int offset = 0; offset < cell.cell().getColSpan(); offset++) {
                columnWidthMap.merge(cell.columnIndex() + offset, perColumnWidth, Math::max);
            }
        }
        for (Map.Entry<Integer, Integer> entry : columnWidthMap.entrySet()) {
            dataRectWidth += entry.getValue();
        }

        for (int rowIndex = 0; rowIndex < parsedTable.getRowCount(); rowIndex++) {
            JSONObject rowObject = new JSONObject(true);
            JSONObject cellsObject = new JSONObject(true);
            int rowHeight = DEFAULT_ROW_HEIGHT;
            for (PlacedCell cell : cellsByRow.getOrDefault(rowIndex, List.of())) {
                int effectiveWidth = resolveEffectiveCellWidth(columnWidthMap, cell.columnIndex(), cell.cell().getColSpan());
                int estimatedHeight = estimateRowHeight(cell.cell().getText(), effectiveWidth);
                rowHeight = Math.max(rowHeight, Math.max(cell.cell().getHeightPx(), estimatedHeight));
                JSONObject cellObject = new JSONObject(true);
                cellObject.put("text", cell.cell().getText().isBlank() ? " " : cell.cell().getText());
                cellObject.put("style", resolveStyleIndex(cell.cell(), styles, styleIndexes));
                if (cell.cell().getRowSpan() > 1 || cell.cell().getColSpan() > 1) {
                    cellObject.put("merge", List.of(cell.cell().getRowSpan() - 1, cell.cell().getColSpan() - 1));
                    merges.add(toMergeRange(rowIndex, cell.columnIndex(),
                            rowIndex + cell.cell().getRowSpan() - 1,
                            cell.columnIndex() + cell.cell().getColSpan() - 1));
                }
                cellsObject.put(String.valueOf(cell.columnIndex()), cellObject);
            }
            rowObject.put("cells", cellsObject);
            rowObject.put("height", rowHeight);
            rowsObject.put(String.valueOf(rowIndex), rowObject);
        }
        rowsObject.put("len", Math.max(parsedTable.getRowCount(), 100));
        root.put("rows", rowsObject);

        JSONObject colsObject = new JSONObject(true);
        for (int columnIndex = 0; columnIndex < parsedTable.getColumnCount(); columnIndex++) {
            JSONObject colObject = new JSONObject(true);
            colObject.put("width", clampColumnWidth(columnWidthMap.getOrDefault(columnIndex, MIN_COLUMN_WIDTH_PX)));
            colsObject.put(String.valueOf(columnIndex), colObject);
        }
        colsObject.put("len", Math.max(parsedTable.getColumnCount(), 100));
        root.put("cols", colsObject);

        JSONObject rpBar = new JSONObject(true);
        rpBar.put("show", true);
        rpBar.put("pageSize", "");
        rpBar.put("btnList", new JSONArray());
        root.put("rpbar", rpBar);
        root.put("fixedPrintHeadRows", new JSONArray());
        root.put("fixedPrintTailRows", new JSONArray());
        root.put("displayConfig", new JSONObject(true));
        root.put("background", false);
        root.put("name", "默认Sheet");
        JSONObject fillFormToolbar = new JSONObject(true);
        fillFormToolbar.put("show", true);
        fillFormToolbar.put("btnList", JSONArray.parseArray("[\"save\",\"subTable_add\",\"verify\",\"subTable_del\",\"print\",\"close\",\"first\",\"prev\",\"next\",\"paging\",\"total\",\"last\",\"exportPDF\",\"exportExcel\",\"exportWord\"]"));
        root.put("fillFormToolbar", fillFormToolbar);
        root.put("styles", styles);
        root.put("freezeLineColor", "rgb(185, 185, 185)");
        root.put("merges", merges);
        root.put("dataRectWidth", Math.max(dataRectWidth, parsedTable.getColumnCount() * MIN_COLUMN_WIDTH_PX));
        return JSON.toJSONString(root);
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

    private int resolveStyleIndex(MesProBatchRecordParsedCell cell, JSONArray styles, Map<String, Integer> styleIndexes) {
        String key = cell.isBold() + "|" + DEFAULT_FONT_SIZE + "|" + cell.getHorizontalAlign() + "|" + cell.getVerticalAlign();
        Integer existing = styleIndexes.get(key);
        if (existing != null) {
            return existing;
        }
        JSONObject style = new JSONObject(true);
        style.put("align", cell.getHorizontalAlign());
        style.put("valign", cell.getVerticalAlign());
        style.put("textwrap", true);
        JSONObject font = new JSONObject(true);
        font.put("size", DEFAULT_FONT_SIZE);
        if (cell.isBold()) {
            font.put("bold", true);
        }
        style.put("font", font);
        JSONObject border = new JSONObject(true);
        border.put("bottom", List.of("thin", "#000"));
        border.put("top", List.of("thin", "#000"));
        border.put("left", List.of("thin", "#000"));
        border.put("right", List.of("thin", "#000"));
        style.put("border", border);
        int index = styles.size();
        styles.add(style);
        styleIndexes.put(key, index);
        return index;
    }

    private int clampColumnWidth(int width) {
        return Math.max(MIN_COLUMN_WIDTH_PX, Math.min(MAX_COLUMN_WIDTH_PX, width));
    }

    private int resolveEffectiveCellWidth(Map<Integer, Integer> columnWidthMap, int columnIndex, int colSpan) {
        int width = 0;
        for (int offset = 0; offset < Math.max(colSpan, 1); offset++) {
            width += clampColumnWidth(columnWidthMap.getOrDefault(columnIndex + offset, MIN_COLUMN_WIDTH_PX));
        }
        return width;
    }

    private int estimateRowHeight(String text, int effectiveWidth) {
        if (text == null || text.isBlank()) {
            return DEFAULT_ROW_HEIGHT;
        }
        int availableWidth = Math.max(effectiveWidth - ESTIMATED_CELL_HORIZONTAL_PADDING, MIN_COLUMN_WIDTH_PX);
        int charsPerLine = Math.max(1, availableWidth / DEFAULT_FONT_SIZE);
        int visualLines = 0;
        for (String line : text.split("\\R", -1)) {
            int length = Math.max(line.trim().length(), 1);
            visualLines += Math.max(1, (int) Math.ceil(length / (double) charsPerLine));
        }
        return Math.max(DEFAULT_ROW_HEIGHT, visualLines * DEFAULT_ROW_HEIGHT);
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

    private record PlacedCell(int rowIndex, int columnIndex, MesProBatchRecordParsedCell cell) {
    }
}
