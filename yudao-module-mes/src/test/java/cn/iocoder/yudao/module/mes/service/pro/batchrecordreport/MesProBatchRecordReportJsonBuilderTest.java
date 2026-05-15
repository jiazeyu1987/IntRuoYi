package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.Test;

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

        JSONObject rows = root.getJSONObject("rows");
        assertEquals("物料编码", rows.getJSONObject("0")
                .getJSONObject("cells")
                .getJSONObject("0")
                .getString("text"));
    }
}
