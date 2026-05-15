package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordRouteDRecognizerTest {

    private static final List<String> EXPECTED_TITLES = List.of(
            "\u4ea7\u54c1\u4fe1\u606f",
            "\u7c97\u6d17\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u7cbe\u6d17\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u6e05\u6d17\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u6e05\u6d01\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u7ec4\u88c5\u2160\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u5149\u56fa\u2160\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u7845\u5316\u2160\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u7845\u5316\u2161\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u7ec4\u88c5\u2161\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u68c0\u6d4b\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u5149\u56fa\u2161\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u5355\u5305\u88c5\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u4e2d\u5305\u88c5\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55",
            "\u5927\u5305\u88c5\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55"
    );

    @Test
    void recognize_returnsFifteenTemplatesFromPdfText() throws Exception {
        Path tempDir = Files.createTempDirectory("route-d-recognizer-");
        Path fakePython = tempDir.resolve("fake-python.cmd");
        Path preparedDocx = tempDir.resolve("prepared.docx");
        try {
            Files.writeString(fakePython, """
                    @echo off
                    setlocal
                    set "PDF_TARGET=%4"
                    > "%PDF_TARGET%" echo fake-pdf
                    echo route-d-test-ok
                    """, StandardCharsets.UTF_8);

            MesProBatchRecordRouteDRecognizer recognizer = new RouteDPdfLineStub(createPdfLinesFixture());
            setField(recognizer, "pythonCommand", fakePython.toString());
            setField(recognizer, "pythonWorkingDirectory", tempDir.toString());
            setField(recognizer, "timeoutMs", 5000L);
            setField(recognizer, "pythonScript", "fake-script");

            List<MesProBatchRecordParsedTable> tables = recognizer.recognize("pilot.doc", loadPilotFixtureBytes());

            assertEquals(15, tables.size());
            assertEquals(EXPECTED_TITLES, tables.stream().map(MesProBatchRecordParsedTable::getTableTitle).toList());
            assertEquals(1, tables.get(0).getSourceTableIndex());
            assertEquals(15, tables.get(14).getSourceTableIndex());
            assertTrue(tables.stream().allMatch(table -> table.getRowCount() >= 3));
        } finally {
            deleteRecursively(tempDir);
        }
    }

    @Test
    void recognize_failsFastWhenPdfIsMissing() throws Exception {
        Path tempDir = Files.createTempDirectory("route-d-recognizer-missing-pdf-");
        Path fakePython = tempDir.resolve("fake-python-missing-pdf.cmd");
        try {
            Files.writeString(fakePython, """
                    @echo off
                    setlocal
                    echo route-d-test-missing-pdf
                    """, StandardCharsets.UTF_8);

            MesProBatchRecordRouteDRecognizer recognizer = new MesProBatchRecordRouteDRecognizer();
            setField(recognizer, "pythonCommand", fakePython.toString());
            setField(recognizer, "pythonWorkingDirectory", tempDir.toString());
            setField(recognizer, "timeoutMs", 5000L);
            setField(recognizer, "pythonScript", "fake-script");

            ServiceException exception = assertThrows(ServiceException.class,
                    () -> recognizer.recognize("pilot.doc", loadPilotFixtureBytes()));

            assertEquals(PRO_BATCH_RECORD_REPORT_PARSE_FAILED.getCode(), exception.getCode());
            assertTrue(exception.getMessage().contains("route_d_pdf_missing"));
        } finally {
            deleteRecursively(tempDir);
        }
    }

    private static byte[] loadPilotFixtureBytes() throws Exception {
        try (InputStream inputStream = MesProBatchRecordRouteDRecognizerTest.class
                .getResourceAsStream("/fixtures/pressure-pump-record.doc")) {
            if (inputStream == null) {
                throw new IllegalStateException("missing fixture /fixtures/pressure-pump-record.doc");
            }
            return inputStream.readAllBytes();
        }
    }

    private static List<String> createPdfLinesFixture() {
        List<String> lines = new java.util.ArrayList<>();
        lines.add("球囊扩张压力泵生产记录 记录编号 RE-PP-ID-01");
        lines.add("生产记录汇总表");
        for (String title : EXPECTED_TITLES) {
            lines.add(title);
            lines.add("检查项目 | 结果 | 操作人");
            lines.add(title + " 明细记录");
        }
        return lines;
    }

    private static void deleteRecursively(Path path) throws Exception {
        if (path == null || Files.notExists(path)) {
            return;
        }
        try (var stream = Files.walk(path)) {
            stream.sorted((left, right) -> right.getNameCount() - left.getNameCount())
                    .forEach(current -> {
                        try {
                            Files.deleteIfExists(current);
                        } catch (Exception ignored) {
                            // best-effort cleanup for test temp files
                        }
                    });
        }
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Class<?> type = target.getClass();
        java.lang.reflect.Field field = null;
        while (type != null && field == null) {
            try {
                field = type.getDeclaredField(fieldName);
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        if (field == null) {
            throw new NoSuchFieldException(fieldName);
        }
        field.setAccessible(true);
        field.set(target, value);
    }

    private static final class RouteDPdfLineStub extends MesProBatchRecordRouteDRecognizer {

        private final List<String> pdfLines;

        private RouteDPdfLineStub(List<String> pdfLines) {
            this.pdfLines = pdfLines;
        }

        protected List<String> extractPdfLines(Path pdfPath) {
            return pdfLines;
        }
    }
}
