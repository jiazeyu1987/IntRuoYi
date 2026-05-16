package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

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
        assertEquals("球囊扩张压力泵生产记录", calibrated.getRows().get(0).get(0).getText());
        assertEquals(2, calibrated.getRows().get(0).get(0).getRowSpan());
        assertTrue(calibrated.getRows().get(0).get(0).getColSpan() > 1);
        assertEquals("生产记录汇总表", calibrated.getRows().get(2).get(0).getText());
        assertTrue(calibrated.getRows().stream()
                .flatMap(List::stream)
                .anyMatch(cell -> "产品信息".equals(cell.getText()) && cell.getColSpan() == parsedTable.getColumnCount()));
        assertTrue(calibrated.getRows().stream()
                .flatMap(List::stream)
                .anyMatch(cell -> cell.getText().startsWith("生效日期：")));
    }

    @Test
    void calibrate_shouldKeepProcessTemplateTitleAndInjectCommonHeader() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordParsedTable parsedTable = parser.parse(bytes).get(1);

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);

        assertEquals("球囊扩张压力泵生产记录", calibrated.getRows().get(0).get(0).getText());
        assertTrue(calibrated.getRows().stream()
                .flatMap(List::stream)
                .anyMatch(cell -> cell.getText().contains("粗洗工序生产记录")));
        assertTrue(calibrated.getRows().stream()
                .flatMap(List::stream)
                .anyMatch(cell -> cell.getText().startsWith("生效日期：")));
        assertEquals(parsedTable.getColumnCount(), calibrated.getRows().get(2).get(0).getColSpan());
        assertEquals(2, calibrated.getRows().get(8).get(0).getRowSpan());
        assertEquals(2, calibrated.getRows().get(8).get(4).getColSpan());
    }
}
