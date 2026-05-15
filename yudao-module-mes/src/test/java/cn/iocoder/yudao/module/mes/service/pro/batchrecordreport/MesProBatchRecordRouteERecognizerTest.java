package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordRouteERecognizerTest {

    private static final Path PILOT_SAMPLE = Path.of(
            "C:\\Users\\BJB110\\Desktop\\2\\2\\RE-PP-ID-01\uFF08A 1\uFF09\u7403\u56CA\u6269\u5F20\u538B\u529B\u6CF5\u751F\u4EA7\u8BB0\u5F55(1).doc");
    private static final List<String> EXPECTED_TITLES = List.of(
            "template-01",
            "template-02",
            "template-03",
            "template-04",
            "template-05",
            "template-06",
            "template-07",
            "template-08",
            "template-09",
            "template-10",
            "template-11",
            "template-12",
            "template-13",
            "template-14",
            "template-15"
    );

    @Test
    void recognizePilotSample_batchesFifteenTemplatesThroughImageParser() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        RecordingImageParser imageParser = new RecordingImageParser();
        MesProBatchRecordRouteERecognizer recognizer =
                new MesProBatchRecordRouteERecognizer(new MesProBatchRecordDocParser(), imageParser);

        List<MesProBatchRecordParsedTable> tables = recognizer.recognize(
                PILOT_SAMPLE, bytes, MesProBatchRecordReportConstants.PILOT_FILE_NAME);

        assertEquals(MesProBatchRecordRouteERecognizer.PILOT_TEMPLATE_TARGET, tables.size());
        assertEquals(3, imageParser.calls().size());
        assertEquals(EXPECTED_TITLES, tables.stream().map(MesProBatchRecordParsedTable::getTableTitle).toList());
        assertEquals(1, tables.get(0).getSourceTableIndex());
        assertEquals(15, tables.get(14).getSourceTableIndex());
        assertTrue(imageParser.calls().stream().allMatch(call -> call.fileName().endsWith(".png")));
        assertTrue(imageParser.calls().stream().allMatch(call -> call.bytes().length > 8));
        assertTrue(imageParser.calls().stream().allMatch(call -> isPng(call.bytes())));
    }

    @Test
    void recognize_whenImageParserBatchCountDoesNotMatch_failFast() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordImageParser imageParser = new MismatchBatchImageParser();
        MesProBatchRecordRouteERecognizer recognizer =
                new MesProBatchRecordRouteERecognizer(new MesProBatchRecordDocParser(), imageParser);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> recognizer.recognize(PILOT_SAMPLE, bytes, MesProBatchRecordReportConstants.PILOT_FILE_NAME));

        assertEquals(PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID.getCode(), exception.getCode());
    }

    @Test
    void recognize_whenWordBytesAreEmpty_failFast() {
        MesProBatchRecordRouteERecognizer recognizer =
                new MesProBatchRecordRouteERecognizer(new MesProBatchRecordDocParser(),
                        (originalFileName, imageBytes) -> List.of());

        ServiceException exception = assertThrows(ServiceException.class,
                () -> recognizer.recognize(PILOT_SAMPLE, new byte[0], MesProBatchRecordReportConstants.PILOT_FILE_NAME));

        assertEquals(PRO_BATCH_RECORD_REPORT_PARSE_FAILED.getCode(), exception.getCode());
    }

    @Test
    void renderTemplatePng_whenTemplateHasManyRows_keepsCompactSummaryImage() throws Exception {
        MesProBatchRecordRouteERecognizer recognizer =
                new MesProBatchRecordRouteERecognizer(new MesProBatchRecordDocParser(),
                        (originalFileName, imageBytes) -> List.of());

        byte[] pngBytes = recognizer.renderTemplatePng(createLargeSourceTable(), 1);
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(pngBytes));

        assertTrue(isPng(pngBytes));
        assertTrue(image.getWidth() <= 700,
                () -> "expected compact route-E width, actual=" + image.getWidth());
        assertTrue(image.getHeight() <= 300,
                () -> "expected compact route-E height, actual=" + image.getHeight());
    }

    private static boolean isPng(byte[] bytes) {
        return bytes[0] == (byte) 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A;
    }

    private static MesProBatchRecordParsedTable createLargeSourceTable() {
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        for (int index = 0; index < 20; index++) {
            rows.add(List.of(MesProBatchRecordParsedCell.builder()
                    .text("line " + (index + 1) + " summary content with a long process note repeated repeated repeated")
                    .rowSpan(1)
                    .colSpan(1)
                    .build()));
        }
        return MesProBatchRecordParsedTable.builder()
                .sourceTableIndex(1)
                .tableTitle("large-template")
                .rowCount(rows.size())
                .columnCount(1)
                .rows(rows)
                .build();
    }

    private static final class RecordingImageParser implements MesProBatchRecordImageParser {

        private final List<ImageCall> calls = new ArrayList<>();

        @Override
        public List<MesProBatchRecordParsedTable> parse(String originalFileName, byte[] bytes) {
            int batchIndex = calls.size();
            calls.add(new ImageCall(originalFileName, bytes));
            int startIndex = batchIndex * 5;
            List<MesProBatchRecordParsedTable> tables = new ArrayList<>();
            for (int index = startIndex; index < Math.min(startIndex + 5, EXPECTED_TITLES.size()); index++) {
                tables.add(TestBatchRecordFixtures.parsedTable(index + 1, EXPECTED_TITLES.get(index)));
            }
            return tables;
        }

        List<ImageCall> calls() {
            return calls;
        }
    }

    private static final class MismatchBatchImageParser implements MesProBatchRecordImageParser {

        private int callCount;

        @Override
        public List<MesProBatchRecordParsedTable> parse(String originalFileName, byte[] bytes) {
            callCount++;
            int returnedCount = callCount == 1 ? 4 : 5;
            List<MesProBatchRecordParsedTable> tables = new ArrayList<>();
            for (int index = 0; index < returnedCount; index++) {
                tables.add(TestBatchRecordFixtures.parsedTable(index + 1, "batch-" + callCount + "-" + index));
            }
            return tables;
        }
    }

    private record ImageCall(String fileName, byte[] bytes) {
    }
}
