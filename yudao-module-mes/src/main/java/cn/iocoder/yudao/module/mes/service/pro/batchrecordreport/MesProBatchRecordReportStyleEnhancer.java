package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Component
public class MesProBatchRecordReportStyleEnhancer {

    private static final String SECTION_BAR_COLOR = "#d9d9d9";
    private static final String HEADER_ROW_COLOR = "#f2f2f2";
    private static final String HEADER_BORDER_STYLE = "medium";
    private static final String PCS_TEXT_COLOR = "#c00000";
    private static final Set<String> HEADER_LABELS = Set.of(
            "生产批号",
            "产品规格",
            "生产依据",
            "检查要求",
            "结果",
            "操作人/日期",
            "复核人/日期",
            "设备编码",
            "是否在计量效期内",
            "操作日期",
            "物料编码",
            "物料名称",
            "批号",
            "清洗次数",
            "清洗介质",
            "清洗功率",
            "清洗温度",
            "清洗时间",
            "参考值",
            "实际",
            "生产数量/pcs",
            "自检合格数量/pcs",
            "不合格数量/pcs",
            "操作人",
            "复核人",
            "项目",
            "要求"
    );
    private static final Set<String> SECTION_TITLES = Set.of(
            "生产记录汇总表",
            "产品信息",
            "生产零配件批号信息",
            "配件进货批号信息",
            "生产前检查记录",
            "粗洗生产操作及自检记录",
            "精洗生产操作及自检记录",
            "清洗生产操作及自检记录",
            "清洁生产操作及自检记录",
            "硅化Ⅰ生产操作及自检记录",
            "硅化Ⅱ生产操作及自检记录",
            "组装Ⅰ生产操作及自检记录",
            "组装Ⅱ生产操作及自检记录",
            "检测生产操作及自检记录",
            "光固Ⅰ生产操作及自检记录",
            "光固Ⅱ生产操作及自检记录",
            "单包装生产操作及自检记录",
            "中包装生产操作及自检记录",
            "大包装生产操作及自检记录",
            "生产自检",
            "生产批量汇总"
    );

    public String enhance(String jsonStr, MesProBatchRecordParsedTable parsedTable) {
        JSONObject root = JSON.parseObject(jsonStr);
        JSONArray styles = root.getJSONArray("styles");
        JSONObject rowsObject = root.getJSONObject("rows");
        if (styles == null || rowsObject == null) {
            return jsonStr;
        }

        Map<String, Integer> styleCache = new TreeMap<>();
        Map<Integer, Map<Integer, MesProBatchRecordParsedCell>> parsedCellsByRowColumn =
                placeParsedCellsByRowColumn(parsedTable);
        for (int rowIndex = 0; rowIndex < parsedTable.getRows().size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> row = parsedTable.getRows().get(rowIndex);
            JSONObject rowObject = rowsObject.getJSONObject(String.valueOf(rowIndex));
            if (rowObject == null) {
                continue;
            }
            JSONObject cellsObject = rowObject.getJSONObject("cells");
            if (cellsObject == null || cellsObject.isEmpty()) {
                continue;
            }
            List<String> sortedColumns = new ArrayList<>(cellsObject.keySet());
            sortedColumns.sort(Comparator.comparingInt(Integer::parseInt));
            Map<Integer, MesProBatchRecordParsedCell> parsedCellsByColumn =
                    parsedCellsByRowColumn.getOrDefault(rowIndex, Map.of());
            for (String columnKey : sortedColumns) {
                JSONObject cellObject = cellsObject.getJSONObject(columnKey);
                if (cellObject == null) {
                    continue;
                }
                MesProBatchRecordParsedCell parsedCell = parsedCellsByColumn.get(Integer.parseInt(columnKey));
                if (parsedCell == null) {
                    continue;
                }
                CellDecoration decoration = resolveCellDecoration(rowIndex, row, parsedCell);
                String textColor = resolveCellTextColor(parsedCell.getText());
                if (decoration == null && textColor == null) {
                    continue;
                }
                int originalStyleIndex = cellObject.getIntValue("style");
                int enhancedStyleIndex = resolveEnhancedStyleIndex(styles, styleCache, originalStyleIndex, decoration, textColor);
                cellObject.put("style", enhancedStyleIndex);
            }
        }
        return root.toJSONString();
    }

    private Map<Integer, Map<Integer, MesProBatchRecordParsedCell>> placeParsedCellsByRowColumn(
            MesProBatchRecordParsedTable parsedTable) {
        Map<Integer, Map<Integer, MesProBatchRecordParsedCell>> result = new HashMap<>();
        Map<Integer, Integer> blockedUntilRowByColumn = new HashMap<>();
        for (int rowIndex = 0; rowIndex < parsedTable.getRows().size(); rowIndex++) {
            int columnIndex = 0;
            for (MesProBatchRecordParsedCell cell : parsedTable.getRows().get(rowIndex)) {
                while (blockedUntilRowByColumn.getOrDefault(columnIndex, -1) >= rowIndex) {
                    columnIndex++;
                }
                result.computeIfAbsent(rowIndex, key -> new HashMap<>()).put(columnIndex, cell);
                if (cell.getRowSpan() > 1) {
                    for (int offset = 0; offset < Math.max(cell.getColSpan(), 1); offset++) {
                        blockedUntilRowByColumn.put(columnIndex + offset, rowIndex + cell.getRowSpan() - 1);
                    }
                }
                columnIndex += Math.max(1, cell.getColSpan());
            }
        }
        return result;
    }

    private CellDecoration resolveCellDecoration(int rowIndex, List<MesProBatchRecordParsedCell> row,
                                                 MesProBatchRecordParsedCell cell) {
        String compactText = compactText(cell.getText());
        if (compactText.isBlank()) {
            return null;
        }
        if (isSectionRow(row) || isSectionCell(compactText)) {
            return new CellDecoration(SECTION_BAR_COLOR, HEADER_BORDER_STYLE);
        }
        if (rowIndex >= 4 && cell.isBold()) {
            return new CellDecoration(HEADER_ROW_COLOR, HEADER_BORDER_STYLE);
        }
        if (HEADER_LABELS.contains(compactText)) {
            return new CellDecoration(HEADER_ROW_COLOR, HEADER_BORDER_STYLE);
        }
        return null;
    }

    private boolean isSectionRow(List<MesProBatchRecordParsedCell> row) {
        return row.size() == 1 && isSectionCell(compactText(row.get(0).getText()));
    }

    private boolean isSectionCell(String compactText) {
        return SECTION_TITLES.stream().anyMatch(compactText::contains)
                || compactText.contains("工序生产记录");
    }

    private String resolveCellTextColor(String text) {
        return compactText(text).contains("/pcs") ? PCS_TEXT_COLOR : null;
    }

    private String compactText(String text) {
        return text == null ? "" : text.replace("\n", "").replace(" ", "").trim();
    }

    private int resolveEnhancedStyleIndex(JSONArray styles, Map<String, Integer> styleCache, int originalStyleIndex,
                                          CellDecoration decoration, String textColor) {
        String backgroundColor = decoration == null ? "" : decoration.backgroundColor();
        String borderStyle = decoration == null ? "" : decoration.borderStyle();
        String cacheKey = originalStyleIndex + "|" + backgroundColor + "|" + borderStyle
                + "|" + (textColor == null ? "" : textColor);
        Integer cached = styleCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        JSONObject original = styles.getJSONObject(originalStyleIndex);
        JSONObject enhanced = original == null
                ? new JSONObject(true)
                : JSON.parseObject(original.toJSONString(), JSONObject.class);
        if (!backgroundColor.isBlank()) {
            enhanced.put("bgcolor", backgroundColor);
        }
        applyBorderStyle(enhanced, borderStyle);
        if (textColor != null && !textColor.isBlank()) {
            enhanced.put("color", textColor);
        }
        int newIndex = styles.size();
        styles.add(enhanced);
        styleCache.put(cacheKey, newIndex);
        return newIndex;
    }

    private void applyBorderStyle(JSONObject style, String borderStyle) {
        if (borderStyle == null || borderStyle.isBlank()) {
            return;
        }
        JSONObject border = style.getJSONObject("border");
        if (border == null) {
            border = new JSONObject(true);
            border.put("bottom", List.of("thin", "#000"));
            border.put("top", List.of("thin", "#000"));
            border.put("left", List.of("thin", "#000"));
            border.put("right", List.of("thin", "#000"));
            style.put("border", border);
        }
        updateBorderSide(border, "top", borderStyle);
        updateBorderSide(border, "bottom", borderStyle);
        updateBorderSide(border, "left", borderStyle);
        updateBorderSide(border, "right", borderStyle);
    }

    private void updateBorderSide(JSONObject border, String side, String borderStyle) {
        JSONArray current = border.getJSONArray(side);
        String color = current != null && current.size() > 1 && current.getString(1) != null
                ? current.getString(1)
                : "#000";
        border.put(side, List.of(borderStyle, color));
    }

    private record CellDecoration(String backgroundColor, String borderStyle) {
    }
}
