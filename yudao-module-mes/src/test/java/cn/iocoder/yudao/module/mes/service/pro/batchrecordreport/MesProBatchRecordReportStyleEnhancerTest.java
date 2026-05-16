package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class MesProBatchRecordReportStyleEnhancerTest {

    private final MesProBatchRecordReportJsonBuilder builder = new MesProBatchRecordReportJsonBuilder();
    private final MesProBatchRecordReportStyleEnhancer enhancer = new MesProBatchRecordReportStyleEnhancer();

    @Test
    void enhance_shouldAddBackgroundForSectionBarAndHeaderRows() {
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
        int sectionStyleBefore = before.getJSONObject("rows").getJSONObject("0").getJSONObject("cells").getJSONObject("0")
                .getIntValue("style");
        int headerStyleBefore = before.getJSONObject("rows").getJSONObject("1").getJSONObject("cells").getJSONObject("0")
                .getIntValue("style");

        JSONObject after = JSON.parseObject(enhancer.enhance(before.toJSONString(), table));
        JSONArray styles = after.getJSONArray("styles");
        int sectionStyleAfter = after.getJSONObject("rows").getJSONObject("0").getJSONObject("cells").getJSONObject("0")
                .getIntValue("style");
        int headerStyleAfter = after.getJSONObject("rows").getJSONObject("1").getJSONObject("cells").getJSONObject("0")
                .getIntValue("style");

        assertNotEquals(sectionStyleBefore, sectionStyleAfter);
        assertNotEquals(headerStyleBefore, headerStyleAfter);
        assertEquals("#d9d9d9", styles.getJSONObject(sectionStyleAfter).getString("bgcolor"));
        assertEquals("#f2f2f2", styles.getJSONObject(headerStyleAfter).getString("bgcolor"));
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
                                .text("□关键/特殊工序   ☑非关键/特殊工序")
                                .colSpan(20)
                                .widthPx(640)
                                .build())
                ))
                .build();

        JSONObject before = JSON.parseObject(builder.build(table, "EBR_STYLE_T02"));
        int titleStyleBefore = before.getJSONObject("rows").getJSONObject("0").getJSONObject("cells").getJSONObject("0")
                .getIntValue("style");

        JSONObject after = JSON.parseObject(enhancer.enhance(before.toJSONString(), table));
        JSONArray styles = after.getJSONArray("styles");
        int titleStyleAfter = after.getJSONObject("rows").getJSONObject("0").getJSONObject("cells").getJSONObject("0")
                .getIntValue("style");

        assertNotEquals(titleStyleBefore, titleStyleAfter);
        assertEquals("#d9d9d9", styles.getJSONObject(titleStyleAfter).getString("bgcolor"));
    }
}
