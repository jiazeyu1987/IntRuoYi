package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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
        assertEquals(2, calibrated.getRows().get(0).get(0).getRowSpan());
        assertTrue(calibrated.getRows().get(0).get(0).getColSpan() > 1);
        assertEquals(parsedTable.getColumnCount(), calibrated.getColumnCount());
        assertEquals(parsedTable.getColumnCount(),
                calibrated.getRows().get(calibrated.getRows().size() - 1).get(0).getColSpan());
        long emptySpacerRows = calibrated.getRows().stream().filter(List::isEmpty).count();
        assertTrue(emptySpacerRows <= 1);
    }

    @Test
    void calibrate_shouldKeepProcessTemplateTitleAndInjectCommonHeader() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordParsedTable parsedTable = parser.parse(bytes).get(1);

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);

        assertEquals(2, calibrated.getRows().get(0).get(0).getRowSpan());
        assertEquals(parsedTable.getColumnCount(), calibrated.getColumnCount());
        assertTrue(calibrated.getRows().stream()
                .flatMap(List::stream)
                .map(MesProBatchRecordParsedCell::getText)
                .filter(text -> text != null && !text.isBlank())
                .anyMatch(text -> text.contains("工序生产记录")));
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
        assertTrue(calibrated.getRowCount() < 40);
    }

    @Test
    void calibrate_shouldClampWideTableIntoSinglePageWidthBudget() {
        List<MesProBatchRecordParsedCell> row = new ArrayList<>();
        for (int index = 0; index < 12; index++) {
            row.add(MesProBatchRecordParsedCell.builder()
                    .text("C" + index)
                    .widthPx(160)
                    .heightPx(40)
                    .fontSize(14)
                    .build());
        }
        MesProBatchRecordParsedTable parsedTable = MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(2)
                .tableTitle("wide")
                .rowCount(1)
                .columnCount(12)
                .rows(List.of(row))
                .build();

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);

        int maxRowWidth = calibrated.getRows().stream()
                .mapToInt(cells -> cells.stream().mapToInt(MesProBatchRecordParsedCell::getWidthPx).sum())
                .max()
                .orElse(0);

        assertTrue(maxRowWidth <= 640);
        assertTrue(calibrated.getRows().stream()
                .flatMap(List::stream)
                .allMatch(cell -> cell.getWidthPx() <= 640));
    }

    @Test
    void calibrate_shouldCompressTallRowsIntoSinglePageHeightBudget() {
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        for (int index = 0; index < 30; index++) {
            rows.add(List.of(MesProBatchRecordParsedCell.builder()
                    .text("需要填写的长文本内容-" + index)
                    .widthPx(220)
                    .heightPx(72)
                    .fontSize(16)
                    .build()));
        }
        MesProBatchRecordParsedTable parsedTable = MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(2)
                .tableTitle("tall")
                .rowCount(rows.size())
                .columnCount(1)
                .rows(rows)
                .build();

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);

        int totalHeight = calibrated.getRows().stream()
                .filter(row -> !row.isEmpty())
                .map(row -> row.stream().mapToInt(MesProBatchRecordParsedCell::getHeightPx).max().orElse(0))
                .reduce(0, Integer::sum);

        assertTrue(totalHeight <= 820);
        assertTrue(calibrated.getRows().stream()
                .flatMap(List::stream)
                .allMatch(cell -> cell.getFontSize() <= 10 && cell.getFontSize() >= 8));
        assertTrue(calibrated.getRows().stream()
                .flatMap(List::stream)
                .allMatch(cell -> cell.getHeightPx() <= 36 && cell.getHeightPx() >= 20));
    }
}
