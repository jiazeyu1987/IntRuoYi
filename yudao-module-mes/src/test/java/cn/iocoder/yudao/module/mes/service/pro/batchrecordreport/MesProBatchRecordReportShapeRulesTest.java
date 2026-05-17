package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordReportShapeRulesTest {

    @Test
    void resolveTargetRenderWidth_shouldUseSharedBudgetByColumnDensity() {
        assertEquals(720, MesProBatchRecordReportShapeRules.resolveTargetRenderWidth(8));
        assertEquals(MesProBatchRecordReportShapeRules.TARGET_RENDER_WIDTH_PX,
                MesProBatchRecordReportShapeRules.resolveTargetRenderWidth(12));
        assertEquals(700, MesProBatchRecordReportShapeRules.resolveTargetRenderWidth(20));
    }

    @Test
    void resolveSharedPageWidthBudget_shouldFollowGenericDensityBands() {
        assertEquals(720, MesProBatchRecordReportShapeRules.resolveSharedPageWidthBudget(6));
        assertEquals(720, MesProBatchRecordReportShapeRules.resolveSharedPageWidthBudget(8));
        assertEquals(640, MesProBatchRecordReportShapeRules.resolveSharedPageWidthBudget(9));
        assertEquals(640, MesProBatchRecordReportShapeRules.resolveSharedPageWidthBudget(14));
        assertEquals(700, MesProBatchRecordReportShapeRules.resolveSharedPageWidthBudget(15));
    }

    @Test
    void resolveDenseTailColumnWidthFloor_shouldReserveMoreBreathingRoomForRightSideDenseLabels() {
        assertEquals(44, MesProBatchRecordReportShapeRules.resolveDenseTailColumnWidthFloor(
                "生产数量/pcs", 16, 20));
        assertEquals(40, MesProBatchRecordReportShapeRules.resolveDenseTailColumnWidthFloor(
                "操作人", 18, 20));
        assertEquals(44, MesProBatchRecordReportShapeRules.resolveDenseTailColumnWidthFloor(
                "复核人/日期", 19, 20));
        assertEquals(0, MesProBatchRecordReportShapeRules.resolveDenseTailColumnWidthFloor(
                "物料编码", 2, 20));
    }

    @Test
    void estimateRowHeight_shouldReserveExtraWhitespaceForNarrativeBlocks() {
        int compactHeight = MesProBatchRecordReportShapeRules.estimateRowHeight(
                "\u751f\u4ea7\u6279\u53f7", 220, 9);
        int narrativeHeight = MesProBatchRecordReportShapeRules.estimateRowHeight(
                "1\u3001\u8f6c\u5165\u6d01\u51c0\u533a\u540e\u5b8c\u6210\u64e6\u62ed\uff0c\u5e76\u572830\u5206\u949f\u5185\u56de\u4f20\u3002\n"
                        + "2\u3001\u786e\u8ba4\u5de5\u5177\u3001\u7269\u6599\u548c\u573a\u5730\u72b6\u6001\u6e05\u695a\u3002",
                220, 9);

        assertTrue(narrativeHeight > compactHeight);
        assertTrue(narrativeHeight >= 40);
    }

    @Test
    void resolveNarrativeRowHeightFloor_shouldReserveStepwiseWhitespace() {
        assertEquals(40, MesProBatchRecordReportShapeRules.resolveNarrativeRowHeightFloor(1));
        assertEquals(44, MesProBatchRecordReportShapeRules.resolveNarrativeRowHeightFloor(2));
        assertEquals(48, MesProBatchRecordReportShapeRules.resolveNarrativeRowHeightFloor(3));
    }

    @Test
    void resolveHorizontalAlign_shouldLeftAlignGenericNarrativeSentences() {
        MesProBatchRecordParsedCell cell = MesProBatchRecordParsedCell.builder()
                .text("\u8f6c\u5165\u6d01\u51c0\u533a\u540e\u5b8c\u6210\u64e6\u62ed\uff0c\u5e76\u572830\u5206\u949f\u5185\u56de\u4f20\u3002")
                .horizontalAlign("left")
                .build();

        assertEquals("left", MesProBatchRecordReportShapeRules.resolveHorizontalAlign(cell));
    }
}
