package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Component
public class MesProBatchRecordReportStyleEnhancer {

    private static final String SECTION_BAR_COLOR = "#d9d9d9";
    private static final String HEADER_ROW_COLOR = "#f2f2f2";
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
            String rowColor = resolveRowColor(row);
            if (rowColor == null) {
                continue;
            }
            List<String> sortedColumns = new ArrayList<>(cellsObject.keySet());
            sortedColumns.sort(Comparator.comparingInt(Integer::parseInt));
            for (String columnKey : sortedColumns) {
                JSONObject cellObject = cellsObject.getJSONObject(columnKey);
                if (cellObject == null) {
                    continue;
                }
                int originalStyleIndex = cellObject.getIntValue("style");
                int enhancedStyleIndex = resolveEnhancedStyleIndex(styles, styleCache, originalStyleIndex, rowColor);
                cellObject.put("style", enhancedStyleIndex);
            }
        }
        return root.toJSONString();
    }

    private String resolveRowColor(List<MesProBatchRecordParsedCell> row) {
        String firstNonBlank = firstNonBlank(row);
        if (firstNonBlank.isBlank()) {
            return null;
        }
        String compactFirstNonBlank = firstNonBlank.replace("\n", "");
        if (row.size() == 1 && SECTION_TITLES.stream().anyMatch(compactFirstNonBlank::contains)) {
            return SECTION_BAR_COLOR;
        }
        if (row.size() == 1 && compactFirstNonBlank.contains("工序生产记录")) {
            return SECTION_BAR_COLOR;
        }
        String joined = joinTexts(row);
        if (joined.contains("生产批号")
                && joined.contains("产品规格")
                && joined.contains("生产依据")) {
            return HEADER_ROW_COLOR;
        }
        if (joined.contains("检查要求")
                || joined.contains("设备编码")
                || joined.contains("是否在计量效期内")
                || joined.contains("操作人/日期")
                || joined.contains("复核人/日期")
                || joined.contains("清洗次数")
                || joined.contains("清洗介质")
                || joined.contains("清洗功率")
                || joined.contains("清洗温度")
                || joined.contains("清洗时间")
                || joined.contains("参考值")
                || joined.contains("实际")
                || joined.contains("生产数量/pcs")
                || joined.contains("自检合格数量/pcs")
                || joined.contains("不合格数量/pcs")
                || joined.contains("生产批量汇总")
                || joined.contains("项目")
                || joined.contains("要求")) {
            return HEADER_ROW_COLOR;
        }
        return null;
    }

    private int resolveEnhancedStyleIndex(JSONArray styles, Map<String, Integer> styleCache, int originalStyleIndex,
                                          String rowColor) {
        String cacheKey = originalStyleIndex + "|" + rowColor;
        Integer cached = styleCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        JSONObject original = styles.getJSONObject(originalStyleIndex);
        JSONObject enhanced = original == null
                ? new JSONObject(true)
                : JSON.parseObject(original.toJSONString(), JSONObject.class);
        enhanced.put("bgcolor", rowColor);
        int newIndex = styles.size();
        styles.add(enhanced);
        styleCache.put(cacheKey, newIndex);
        return newIndex;
    }

    private String firstNonBlank(List<MesProBatchRecordParsedCell> row) {
        for (MesProBatchRecordParsedCell cell : row) {
            if (cell.getText() != null && !cell.getText().isBlank()) {
                return cell.getText().trim();
            }
        }
        return "";
    }

    private String joinTexts(List<MesProBatchRecordParsedCell> row) {
        StringBuilder builder = new StringBuilder();
        for (MesProBatchRecordParsedCell cell : row) {
            if (cell.getText() == null || cell.getText().isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(" | ");
            }
            builder.append(cell.getText().trim());
        }
        return builder.toString();
    }
}
