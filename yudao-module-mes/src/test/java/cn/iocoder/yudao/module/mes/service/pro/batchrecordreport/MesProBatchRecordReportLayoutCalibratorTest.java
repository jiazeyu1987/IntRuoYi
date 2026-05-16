package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordReportLayoutCalibratorTest {

    private static final Path PILOT_SAMPLE = Path.of(
            "C:\\Users\\BJB110\\Desktop\\2\\2\\RE-PP-ID-01\uFF08A 1\uFF09\u7403\u56CA\u6269\u5F20\u538B\u529B\u6CF5\u751F\u4EA7\u8BB0\u5F55(1).doc");

    private final MesProBatchRecordDocParser parser = new MesProBatchRecordDocParser();
    private final MesProBatchRecordReportLayoutCalibrator calibrator = new MesProBatchRecordReportLayoutCalibrator();

    @Test
    void calibrate_shouldAddDocHeaderAndFooterForProductInfoTemplate() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordParsedTable parsedTable = parser.parse(bytes).get(0);

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);

        assertEquals(parsedTable.getSourceTableIndex(), calibrated.getSourceTableIndex());
        assertEquals(parsedTable.getTableTitle(), calibrated.getTableTitle());
        assertEquals(2, calibrated.getRows().get(0).get(0).getRowSpan());
        assertTrue(calibrated.getRows().get(0).get(0).getColSpan() > 1);
        assertEquals(92, calibrated.getRowCount());
        assertEquals(parsedTable.getColumnCount(), calibrated.getColumnCount());
        assertEquals(parsedTable.getColumnCount(),
                calibrated.getRows().get(calibrated.getRows().size() - 1).get(0).getColSpan());
    }

    @Test
    void calibrate_shouldKeepProcessTemplateTitleAndInjectCommonHeader() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordParsedTable parsedTable = parser.parse(bytes).get(1);

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);

        assertEquals(2, calibrated.getRows().get(0).get(0).getRowSpan());
        assertEquals(parsedTable.getColumnCount(), calibrated.getColumnCount());
        assertTrue(calibrated.getRows().get(2).get(0).getText().contains("粗洗工序生产记录"));
        assertEquals(2, calibrated.getRows().get(8).get(0).getRowSpan());
        assertEquals(1, calibrated.getRows().get(8).get(4).getColSpan());
    }

    @Test
    void calibrate_shouldKeepProcessTemplateMergedSectionsForScreenshotLayout() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordParsedTable parsedTable = parser.parse(bytes).get(1);

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);

        assertEquals("生产前检查记录", calibrated.getRows().get(4).get(0).getText());
        assertEquals(3, calibrated.getRows().get(4).get(0).getRowSpan());
        assertEquals("粗洗生产操作及自检记录", calibrated.getRows().get(7).get(0).getText());
        assertEquals(11, calibrated.getRows().get(7).get(0).getRowSpan());
        assertEquals(2, calibrated.getRows().get(8).get(0).getRowSpan());
        assertEquals("参考值", calibrated.getRows().get(9).get(0).getText());
        assertEquals("实际", calibrated.getRows().get(9).get(1).getText());
    }
}
