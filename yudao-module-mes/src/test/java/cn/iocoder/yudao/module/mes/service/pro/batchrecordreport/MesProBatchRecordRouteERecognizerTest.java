package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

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
            "产品信息",
            "粗洗工序生产记录",
            "精洗工序生产记录",
            "清洗工序生产记录",
            "清洁工序生产记录",
            "组装Ⅰ工序生产记录",
            "光固Ⅰ工序生产记录",
            "硅化Ⅰ工序生产记录",
            "硅化Ⅱ工序生产记录",
            "组装Ⅱ工序生产记录",
            "检测工序生产记录",
            "光固Ⅱ工序生产记录",
            "单包装工序生产记录",
            "中包装工序生产记录",
            "大包装工序生产记录"
    );

    @Test
    void recognizePilotSample_rasterizesFifteenTemplatesThroughImageParser() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        RecordingImageParser imageParser = new RecordingImageParser();
        MesProBatchRecordRouteERecognizer recognizer =
                new MesProBatchRecordRouteERecognizer(new MesProBatchRecordDocParser(), imageParser);

        List<MesProBatchRecordParsedTable> tables = recognizer.recognize(
                PILOT_SAMPLE, bytes, MesProBatchRecordReportConstants.PILOT_FILE_NAME);

        assertEquals(MesProBatchRecordRouteERecognizer.PILOT_TEMPLATE_TARGET, tables.size());
        assertEquals(MesProBatchRecordRouteERecognizer.PILOT_TEMPLATE_TARGET, imageParser.calls().size());
        assertEquals(EXPECTED_TITLES, tables.stream().map(MesProBatchRecordParsedTable::getTableTitle).toList());
        assertEquals(1, tables.get(0).getSourceTableIndex());
        assertEquals(15, tables.get(14).getSourceTableIndex());
        assertTrue(imageParser.calls().stream().allMatch(call -> call.fileName().endsWith(".png")));
        assertTrue(imageParser.calls().stream().allMatch(call -> call.bytes().length > 8));
        assertTrue(imageParser.calls().stream().allMatch(call -> isPng(call.bytes())));
    }

    @Test
    void recognize_whenImageParserReturnsMultipleTablesForOneTemplate_failFast() throws Exception {
        byte[] bytes = Files.readAllBytes(PILOT_SAMPLE);
        MesProBatchRecordImageParser imageParser = (originalFileName, imageBytes) -> List.of(
                TestBatchRecordFixtures.parsedTable(1, "模板一"),
                TestBatchRecordFixtures.parsedTable(2, "模板二"));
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

    private static final class RecordingImageParser implements MesProBatchRecordImageParser {

        private final List<ImageCall> calls = new ArrayList<>();

        @Override
        public List<MesProBatchRecordParsedTable> parse(String originalFileName, byte[] bytes) {
            calls.add(new ImageCall(originalFileName, bytes));
            int tableIndex = calls.size();
            return List.of(TestBatchRecordFixtures.parsedTable(tableIndex, EXPECTED_TITLES.get(tableIndex - 1)));
        }

        List<ImageCall> calls() {
            return calls;
        }
    }

    private record ImageCall(String fileName, byte[] bytes) {
    }
}
