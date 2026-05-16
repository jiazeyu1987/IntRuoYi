package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordReportJsonBuilderTest {

    private final MesProBatchRecordReportJsonBuilder builder = new MesProBatchRecordReportJsonBuilder();

    @Test
    void build_shouldProvideJimuHiddenCollectionsAndPreserveCellText() {
        MesProBatchRecordParsedTable table = TestBatchRecordFixtures.parsedTable(8, "物料编码");

        String json = builder.build(table);
        JSONObject root = JSON.parseObject(json);

        JSONObject hidden = root.getJSONObject("hidden");
        assertNotNull(hidden);
        assertTrue(hidden.get("rows") instanceof JSONArray);
        assertTrue(hidden.get("cols") instanceof JSONArray);
        JSONObject conditions = hidden.getJSONObject("conditions");
        assertNotNull(conditions);
        assertNotNull(conditions.getJSONObject("rows"));
        assertNotNull(conditions.getJSONObject("cols"));

        JSONObject recordSubTableOrCollection = root.getJSONObject("recordSubTableOrCollection");
        assertNotNull(recordSubTableOrCollection);
        assertTrue(recordSubTableOrCollection.get("record") instanceof JSONArray);
        assertTrue(recordSubTableOrCollection.get("range") instanceof JSONArray);
        assertTrue(recordSubTableOrCollection.get("group") instanceof JSONArray);

        JSONObject area = root.getJSONObject("area");
        assertNotNull(area);
        assertEquals(0, area.getIntValue("sri"));
        assertEquals(0, area.getIntValue("sci"));

        JSONObject queryFormSetting = root.getJSONObject("queryFormSetting");
        assertNotNull(queryFormSetting);
        assertEquals("", queryFormSetting.getString("idField"));
        assertEquals(100, root.getJSONObject("rows").getIntValue("len"));
        assertEquals(100, root.getJSONObject("cols").getIntValue("len"));
        assertEquals(10, root.getJSONArray("styles").getJSONObject(0).getJSONObject("font").getIntValue("size"));

        JSONObject rows = root.getJSONObject("rows");
        assertEquals("物料编码", rows.getJSONObject("0")
                .getJSONObject("cells")
                .getJSONObject("0")
                .getString("text"));
    }

    @Test
    void build_shouldAllowDenseTemplateColumnsBelowLegacySixtyPixelFloor() {
        List<MesProBatchRecordParsedCell> headerCells = new ArrayList<>();
        for (int index = 0; index < 19; index++) {
            headerCells.add(MesProBatchRecordParsedCell.builder()
                    .text("C" + index)
                    .widthPx(24)
                    .build());
        }
        MesProBatchRecordParsedTable table = MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(1)
                .tableTitle("dense")
                .rowCount(1)
                .columnCount(19)
                .rows(List.of(headerCells))
                .build();

        String json = builder.build(table);
        JSONObject root = JSON.parseObject(json);

        assertEquals(24, root.getJSONObject("cols").getJSONObject("0").getIntValue("width"));
        assertEquals(24, root.getJSONObject("cols").getJSONObject("18").getIntValue("width"));
        assertEquals(19 * 24, root.getIntValue("dataRectWidth"));
    }

    @Test
    void build_shouldCapColumnWidthAtOneHundredPixels() {
        MesProBatchRecordParsedTable table = MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(1)
                .tableTitle("wide")
                .rowCount(1)
                .columnCount(1)
                .rows(List.of(List.of(MesProBatchRecordParsedCell.builder()
                        .text("超长单元格")
                        .widthPx(500)
                        .build())))
                .build();

        String json = builder.build(table);
        JSONObject root = JSON.parseObject(json);

        assertEquals(100, root.getJSONObject("cols").getJSONObject("0").getIntValue("width"));
    }

    @Test
    void build_shouldCenterShortTextAndBlankCellsWhileLeftAligningNarrativeText() {
        MesProBatchRecordParsedTable table = MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(1)
                .tableTitle("align")
                .rowCount(1)
                .columnCount(3)
                .rows(List.of(List.of(
                        MesProBatchRecordParsedCell.builder().text("标签").widthPx(80).build(),
                        MesProBatchRecordParsedCell.builder().text("").widthPx(80).build(),
                        MesProBatchRecordParsedCell.builder().text("备注：这里是一段较长的说明文字，用于验证叙述型内容左对齐。").widthPx(100).build()
                )))
                .build();

        String json = builder.build(table);
        JSONObject root = JSON.parseObject(json);
        JSONObject row0 = root.getJSONObject("rows").getJSONObject("0").getJSONObject("cells");
        JSONArray styles = root.getJSONArray("styles");

        JSONObject shortStyle = styles.getJSONObject(row0.getJSONObject("0").getIntValue("style"));
        JSONObject blankStyle = styles.getJSONObject(row0.getJSONObject("1").getIntValue("style"));
        JSONObject narrativeStyle = styles.getJSONObject(row0.getJSONObject("2").getIntValue("style"));

        assertEquals("center", shortStyle.getString("align"));
        assertEquals("middle", shortStyle.getString("valign"));
        assertEquals("center", blankStyle.getString("align"));
        assertEquals("middle", blankStyle.getString("valign"));
        assertEquals("left", narrativeStyle.getString("align"));
        assertEquals("middle", narrativeStyle.getString("valign"));
        assertEquals(" ", row0.getJSONObject("1").getString("text"));
    }
}
