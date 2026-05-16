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
        area.put("height", MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT);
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
        Map<Integer, boolean[]> occupiedColumnsByRow = buildOccupiedColumns(parsedTable, placedCells);
        int dataRectWidth = 0;
        for (PlacedCell cell : placedCells) {
            cellsByRow.computeIfAbsent(cell.rowIndex(), key -> new ArrayList<>()).add(cell);
            int perColumnWidth = MesProBatchRecordReportShapeRules.clampColumnWidth(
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
            int rowHeight = MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT;
            for (PlacedCell cell : cellsByRow.getOrDefault(rowIndex, List.of())) {
                int effectiveWidth = resolveEffectiveCellWidth(columnWidthMap, cell.columnIndex(), cell.cell().getColSpan());
                int estimatedHeight = MesProBatchRecordReportShapeRules.estimateRowHeight(cell.cell().getText(), effectiveWidth);
                rowHeight = Math.max(rowHeight, Math.max(cell.cell().getHeightPx(), estimatedHeight));

                JSONObject cellObject = new JSONObject(true);
                cellObject.put("text", MesProBatchRecordReportShapeRules.normalizeText(cell.cell().getText()));
                cellObject.put("style", resolveStyleIndex(cell.cell(), styles, styleIndexes));
                if (cell.cell().getRowSpan() > 1 || cell.cell().getColSpan() > 1) {
                    cellObject.put("merge", List.of(cell.cell().getRowSpan() - 1, cell.cell().getColSpan() - 1));
                    merges.add(toMergeRange(rowIndex, cell.columnIndex(),
                            rowIndex + cell.cell().getRowSpan() - 1,
                            cell.columnIndex() + cell.cell().getColSpan() - 1));
                }
                cellsObject.put(String.valueOf(cell.columnIndex()), cellObject);
            }
            fillBlankCells(parsedTable.getColumnCount(), rowIndex, occupiedColumnsByRow, cellsObject, styles, styleIndexes);
            rowObject.put("cells", cellsObject);
            rowObject.put("height", rowHeight);
            rowsObject.put(String.valueOf(rowIndex), rowObject);
        }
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
        rpBar.put("show", true);
        rpBar.put("pageSize", "");
        rpBar.put("btnList", new JSONArray());
        root.put("rpbar", rpBar);
        root.put("fixedPrintHeadRows", new JSONArray());
        root.put("fixedPrintTailRows", new JSONArray());
        root.put("displayConfig", new JSONObject(true));
        root.put("background", false);
        root.put("name", MesProBatchRecordReportShapeRules.DEFAULT_SHEET_NAME);

        JSONObject fillFormToolbar = new JSONObject(true);
        fillFormToolbar.put("show", true);
        fillFormToolbar.put("btnList", JSONArray.parseArray("[\"save\",\"subTable_add\",\"verify\",\"subTable_del\",\"print\",\"close\",\"first\",\"prev\",\"next\",\"paging\",\"total\",\"last\",\"exportPDF\",\"exportExcel\",\"exportWord\"]"));
        root.put("fillFormToolbar", fillFormToolbar);
        root.put("styles", styles);
        root.put("freezeLineColor", "rgb(185, 185, 185)");
        root.put("merges", merges);
        root.put("dataRectWidth",
                Math.max(dataRectWidth, parsedTable.getColumnCount() * MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX));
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

    private void fillBlankCells(int columnCount, int rowIndex, Map<Integer, boolean[]> occupiedColumnsByRow,
                                JSONObject cellsObject, JSONArray styles, Map<String, Integer> styleIndexes) {
        boolean[] occupied = occupiedColumnsByRow.getOrDefault(rowIndex, new boolean[columnCount]);
        MesProBatchRecordParsedCell blankCell = MesProBatchRecordParsedCell.builder()
                .text(MesProBatchRecordReportShapeRules.EMPTY_CELL_TEXT)
                .bold(false)
                .horizontalAlign(MesProBatchRecordReportShapeRules.DEFAULT_HORIZONTAL_ALIGN)
                .verticalAlign(MesProBatchRecordReportShapeRules.DEFAULT_VERTICAL_ALIGN)
                .widthPx(MesProBatchRecordReportShapeRules.MIN_COLUMN_WIDTH_PX)
                .heightPx(MesProBatchRecordReportShapeRules.DEFAULT_ROW_HEIGHT)
                .build();
        int blankStyle = resolveStyleIndex(blankCell, styles, styleIndexes);
        for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
            if (occupied[columnIndex] || cellsObject.containsKey(String.valueOf(columnIndex))) {
                continue;
            }
            JSONObject blankObject = new JSONObject(true);
            blankObject.put("text", MesProBatchRecordReportShapeRules.EMPTY_CELL_TEXT);
            blankObject.put("style", blankStyle);
            cellsObject.put(String.valueOf(columnIndex), blankObject);
        }
    }

    private int resolveStyleIndex(MesProBatchRecordParsedCell cell, JSONArray styles, Map<String, Integer> styleIndexes) {
        String align = MesProBatchRecordReportShapeRules.resolveHorizontalAlign(cell);
        String valign = MesProBatchRecordReportShapeRules.resolveVerticalAlign();
        String key = cell.isBold() + "|" + MesProBatchRecordReportShapeRules.DEFAULT_FONT_SIZE + "|" + align + "|" + valign;
        Integer existing = styleIndexes.get(key);
        if (existing != null) {
            return existing;
        }
        JSONObject style = new JSONObject(true);
        style.put("align", align);
        style.put("valign", valign);
        style.put("textwrap", true);
        JSONObject font = new JSONObject(true);
        font.put("size", MesProBatchRecordReportShapeRules.DEFAULT_FONT_SIZE);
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

    private record PlacedCell(int rowIndex, int columnIndex, MesProBatchRecordParsedCell cell) {
    }
}
