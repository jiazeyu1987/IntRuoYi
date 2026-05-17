package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordReportLayoutCalibratorTest {

    private static final Path PILOT_SAMPLE = Path.of(
            "C:\\Users\\BJB110\\Desktop\\2\\2\\RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc");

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
    void calibrate_shouldRestoreDocumentHeaderForRoughWashTargetImage() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordParsedTable parsedTable = parser.parse(bytes).get(1);

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);

        assertEquals(20, calibrated.getColumnCount());
        assertEquals("球囊扩张压力泵生产记录", calibrated.getRows().get(0).get(0).getText());
        assertEquals("记录编号", calibrated.getRows().get(0).get(1).getText());
        assertEquals("RE-PP-ID-01", calibrated.getRows().get(0).get(2).getText());
        assertEquals("版本", calibrated.getRows().get(1).get(0).getText());
        assertEquals("A/1", calibrated.getRows().get(1).get(1).getText());
        String processHeaderText = calibrated.getRows().get(2).get(0).getText();
        assertTrue(processHeaderText.startsWith("粗洗工序生产记录\n"));
        assertTrue(processHeaderText.contains("□关键/特殊工序"));
        assertTrue(processHeaderText.contains("☑非关键/特殊工序"));
        assertEquals(20, calibrated.getRows().get(2).get(0).getColSpan());
    }

    @Test
    void calibrate_shouldUseDocLikeHeaderProportionsForRoughWash() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordParsedTable parsedTable = parser.parse(bytes).get(1);

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);
        List<MesProBatchRecordParsedCell> headerRow = calibrated.getRows().get(0);

        assertEquals(10, headerRow.get(0).getColSpan());
        assertEquals(4, headerRow.get(1).getColSpan());
        assertEquals(6, headerRow.get(2).getColSpan());
        assertEquals(520, headerRow.get(0).getWidthPx());
        assertEquals(208, headerRow.get(1).getWidthPx());
        assertEquals(312, headerRow.get(2).getWidthPx());
    }

    @Test
    void calibrate_shouldKeepRoughWashMergedSectionsAndFixedTableTree() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordParsedTable parsedTable = parser.parse(bytes).get(1);

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);

        assertEquals(22, calibrated.getRowCount());
        assertEquals(20, calibrated.getColumnWidths().size());
        assertTrue(sum(calibrated.getColumnWidths()) >= 1000);
        assertTrue(sum(calibrated.getColumnWidths()) <= 1050);

        assertEquals("生产前检查记录", calibrated.getRows().get(4).get(0).getText().replace("\n", ""));
        assertEquals(3, calibrated.getRows().get(4).get(0).getRowSpan());
        assertEquals("粗洗生产操作及自检记录", calibrated.getRows().get(7).get(0).getText().replace("\n", ""));
        assertEquals(10, calibrated.getRows().get(7).get(0).getRowSpan());
        assertEquals("清洗次数", calibrated.getRows().get(8).get(4).getText());
        assertEquals(2, calibrated.getRows().get(8).get(4).getColSpan());
        assertEquals("参考值", calibrated.getRows().get(9).get(0).getText());
        assertEquals("实际", calibrated.getRows().get(9).get(1).getText());
        assertEquals(6, calibrated.getRows().subList(10, 16).size());
        assertEquals("/", calibrated.getRows().get(10).get(1).getText());
        assertEquals("弹簧", calibrated.getRows().get(10).get(2).getText());
        assertEquals("自来\n水", calibrated.getRows().get(10).get(6).getText());
        assertEquals("生产批量汇总", calibrated.getRows().get(17).get(1).getText());
        assertEquals("生产后清场记录", calibrated.getRows().get(18).get(0).getText().replace("\n", ""));
        assertEquals("生效日期：2026年02月02日", calibrated.getRows().get(21).get(0).getText());
        assertTrue(calibrated.getRows().get(21).get(0).isBorderless());
        assertEquals(19, calibrated.getRows().get(6).get(0).getColSpan());
        assertNoMergedCellExceedsColumnCount(calibrated);
    }

    @Test
    void calibrate_shouldKeepProductionBatchSummaryBehindRoughWashSideColumn() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordParsedTable parsedTable = parser.parse(bytes).get(1);

        MesProBatchRecordParsedTable calibrated = calibrator.calibrate(parsedTable);
        List<MesProBatchRecordParsedCell> summaryRow = calibrated.getRows().get(17);

        assertEquals(8, summaryRow.size());
        assertTrue(summaryRow.get(0).isVisualBlank());
        assertEquals(1, summaryRow.get(0).getColSpan());
        assertEquals(34, summaryRow.get(0).getWidthPx());
        assertEquals("\u751f\u4ea7\u6279\u91cf\u6c47\u603b", summaryRow.get(1).getText());
        assertEquals(13, summaryRow.get(1).getColSpan());
        assertEquals(6, summaryRow.subList(2, summaryRow.size()).stream()
                .filter(MesProBatchRecordParsedCell::isVisualBlank)
                .count());
        assertEquals(20, summaryRow.stream().mapToInt(MesProBatchRecordParsedCell::getColSpan).sum());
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
                    .text("需要填写的长文本内容" + index)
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

    private int sum(List<Integer> values) {
        return values.stream().reduce(0, Integer::sum);
    }

    private static void assertNoMergedCellExceedsColumnCount(MesProBatchRecordParsedTable table) {
        Map<Integer, Integer> blockedUntilRowByColumn = new HashMap<>();
        for (int rowIndex = 0; rowIndex < table.getRows().size(); rowIndex++) {
            int columnIndex = 0;
            for (MesProBatchRecordParsedCell cell : table.getRows().get(rowIndex)) {
                while (blockedUntilRowByColumn.getOrDefault(columnIndex, -1) >= rowIndex) {
                    columnIndex++;
                }
                assertTrue(columnIndex + cell.getColSpan() <= table.getColumnCount(),
                        "cell at row " + rowIndex + " exceeds fixed column count");
                if (cell.getRowSpan() > 1) {
                    for (int offset = 0; offset < cell.getColSpan(); offset++) {
                        blockedUntilRowByColumn.put(columnIndex + offset, rowIndex + cell.getRowSpan() - 1);
                    }
                }
                columnIndex += Math.max(1, cell.getColSpan());
            }
        }
    }
}
