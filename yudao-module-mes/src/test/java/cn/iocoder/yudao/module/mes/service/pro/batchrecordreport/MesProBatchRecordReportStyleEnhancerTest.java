package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MesProBatchRecordReportStyleEnhancerTest {

    private final MesProBatchRecordReportJsonBuilder builder = new MesProBatchRecordReportJsonBuilder();
    private final MesProBatchRecordReportStyleEnhancer enhancer = new MesProBatchRecordReportStyleEnhancer();

    @Test
    void enhance_shouldAddBackgroundAndMediumBorderForSectionBarAndHeaderRows() {
        MesProBatchRecordParsedTable table = MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(1)
                .tableTitle("测试模板")
                .columnCount(4)
                .rows(List.of(
                        List.of(MesProBatchRecordParsedCell.builder().text("产品信息").colSpan(4).widthPx(720).bold(true).build()),
                        List.of(
                                MesProBatchRecordParsedCell.builder().text("检查要求").bold(true).build(),
                                MesProBatchRecordParsedCell.builder().text("结果").bold(true).build(),
                                MesProBatchRecordParsedCell.builder().text("操作人/日期").bold(true).build(),
                                MesProBatchRecordParsedCell.builder().text("复核人/日期").bold(true).build()
                        )
                ))
                .rowCount(2)
                .build();

        JSONObject before = JSON.parseObject(builder.build(table, "EBR_STYLE_T01"));
        int sectionStyleBefore = styleIndex(before, 0, "0");
        int headerStyleBefore = styleIndex(before, 1, "0");

        JSONObject after = JSON.parseObject(enhancer.enhance(before.toJSONString(), table));
        JSONArray styles = after.getJSONArray("styles");
        int sectionStyleAfter = styleIndex(after, 0, "0");
        int headerStyleAfter = styleIndex(after, 1, "0");

        assertNotEquals(sectionStyleBefore, sectionStyleAfter);
        assertNotEquals(headerStyleBefore, headerStyleAfter);
        assertEquals("#d9d9d9", styles.getJSONObject(sectionStyleAfter).getString("bgcolor"));
        assertEquals("#f2f2f2", styles.getJSONObject(headerStyleAfter).getString("bgcolor"));
        assertEquals("medium", styles.getJSONObject(sectionStyleAfter).getJSONObject("border").getJSONArray("top").getString(0));
        assertEquals("medium", styles.getJSONObject(headerStyleAfter).getJSONObject("border").getJSONArray("top").getString(0));
    }

    @Test
    void enhance_shouldAddSectionBackgroundForRoughWashTitleRow() {
        MesProBatchRecordParsedTable table = MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(2)
                .tableTitle("粗洗工序生产记录")
                .columnCount(20)
                .rowCount(2)
                .rows(List.of(
                        List.of(MesProBatchRecordParsedCell.builder()
                                .text("粗洗工序生产记录")
                                .colSpan(20)
                                .widthPx(640)
                                .bold(true)
                                .build()),
                        List.of(MesProBatchRecordParsedCell.builder()
                                .text("□关键/特殊工序   □非关键/特殊工序")
                                .colSpan(20)
                                .widthPx(640)
                                .build())
                ))
                .build();

        JSONObject before = JSON.parseObject(builder.build(table, "EBR_STYLE_T02"));
        int titleStyleBefore = styleIndex(before, 0, "0");

        JSONObject after = JSON.parseObject(enhancer.enhance(before.toJSONString(), table));
        JSONArray styles = after.getJSONArray("styles");
        int titleStyleAfter = styleIndex(after, 0, "0");

        assertNotEquals(titleStyleBefore, titleStyleAfter);
        assertEquals("#d9d9d9", styles.getJSONObject(titleStyleAfter).getString("bgcolor"));
        assertEquals("medium", styles.getJSONObject(titleStyleAfter).getJSONObject("border").getJSONArray("bottom").getString(0));
    }

    @Test
    void enhance_shouldShadeMixedEquipmentHeaderLabelsAndKeepItsValuesWhite() {
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        rows.add(List.of());
        rows.add(List.of());
        rows.add(List.of());
        rows.add(List.of());
        rows.add(List.of(
                MesProBatchRecordParsedCell.builder().text("设备编码").colSpan(5).widthPx(240).bold(true).build(),
                MesProBatchRecordParsedCell.builder().text("超声波清洗机：B09393").colSpan(5).widthPx(240).build(),
                MesProBatchRecordParsedCell.builder().text("是否在计量效期内").colSpan(5).widthPx(240).bold(true).build(),
                MesProBatchRecordParsedCell.builder().text("□是  □否").colSpan(5).widthPx(240).build()
        ));
        MesProBatchRecordParsedTable table = MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(2)
                .tableTitle("粗洗工序生产记录")
                .columnCount(20)
                .rowCount(rows.size())
                .rows(rows)
                .build();

        JSONObject root = JSON.parseObject(enhancer.enhance(builder.build(table, "EBR_STYLE_T03"), table));
        JSONArray styles = root.getJSONArray("styles");

        assertEquals("#f2f2f2", styleOf(styles, root, 4, "0").getString("bgcolor"));
        assertNull(styleOf(styles, root, 4, "5").getString("bgcolor"));
        assertEquals("#f2f2f2", styleOf(styles, root, 4, "10").getString("bgcolor"));
        assertNull(styleOf(styles, root, 4, "15").getString("bgcolor"));
    }

    @Test
    void enhance_shouldAccentPcsHeaderCellsWithRedText() {
        MesProBatchRecordParsedTable table = MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(2)
                .tableTitle("粗洗工序生产记录")
                .columnCount(3)
                .rowCount(1)
                .rows(List.of(
                        List.of(
                                MesProBatchRecordParsedCell.builder().text("生产数量/pcs").bold(true).widthPx(120).build(),
                                MesProBatchRecordParsedCell.builder().text("自检合格数量/pcs").bold(true).widthPx(120).build(),
                                MesProBatchRecordParsedCell.builder().text("不合格数量/pcs").bold(true).widthPx(120).build()
                        )
                ))
                .build();

        JSONObject root = JSON.parseObject(enhancer.enhance(builder.build(table, "EBR_STYLE_T04"), table));
        JSONArray styles = root.getJSONArray("styles");

        assertEquals("#c00000", styleOf(styles, root, 0, "0").getString("color"));
        assertEquals("#c00000", styleOf(styles, root, 0, "1").getString("color"));
        assertEquals("#c00000", styleOf(styles, root, 0, "2").getString("color"));
    }

    private static int styleIndex(JSONObject root, int rowIndex, String columnIndex) {
        return root.getJSONObject("rows").getJSONObject(String.valueOf(rowIndex))
                .getJSONObject("cells").getJSONObject(columnIndex).getIntValue("style");
    }

    private static JSONObject styleOf(JSONArray styles, JSONObject root, int rowIndex, String columnIndex) {
        return styles.getJSONObject(styleIndex(root, rowIndex, columnIndex));
    }
}
