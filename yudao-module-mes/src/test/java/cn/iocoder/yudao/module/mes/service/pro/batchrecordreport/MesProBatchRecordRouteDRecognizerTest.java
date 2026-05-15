package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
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
    void recognize_returnsFifteenTemplatesFromPdfReflowDocx() throws Exception {
        Path tempDir = Files.createTempDirectory("route-d-recognizer-");
        Path fakePython = tempDir.resolve("fake-python.cmd");
        Path preparedDocx = tempDir.resolve("prepared.docx");
        try {
            Files.write(preparedDocx, createPdfReflowDocxFixture());
            Files.writeString(fakePython, """
                    @echo off
                    setlocal
                    set "PDF_TARGET=%4"
                    set "DOCX_TARGET=%5"
                    copy /Y "%~dp0prepared.docx" "%DOCX_TARGET%" >nul
                    > "%PDF_TARGET%" echo fake-pdf
                    echo route-d-test-ok
                    """, StandardCharsets.UTF_8);

            MesProBatchRecordRouteDRecognizer recognizer = new MesProBatchRecordRouteDRecognizer();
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
    void recognize_failsFastWhenReflowDocxIsMissing() throws Exception {
        Path tempDir = Files.createTempDirectory("route-d-recognizer-missing-docx-");
        Path fakePython = tempDir.resolve("fake-python-missing-docx.cmd");
        try {
            Files.writeString(fakePython, """
                    @echo off
                    setlocal
                    set "PDF_TARGET=%4"
                    > "%PDF_TARGET%" echo fake-pdf
                    echo route-d-test-missing-docx
                    """, StandardCharsets.UTF_8);

            MesProBatchRecordRouteDRecognizer recognizer = new MesProBatchRecordRouteDRecognizer();
            setField(recognizer, "pythonCommand", fakePython.toString());
            setField(recognizer, "pythonWorkingDirectory", tempDir.toString());
            setField(recognizer, "timeoutMs", 5000L);
            setField(recognizer, "pythonScript", "fake-script");

            ServiceException exception = assertThrows(ServiceException.class,
                    () -> recognizer.recognize("pilot.doc", loadPilotFixtureBytes()));

            assertEquals(PRO_BATCH_RECORD_REPORT_PARSE_FAILED.getCode(), exception.getCode());
            assertTrue(exception.getMessage().contains("route_d_reflow_docx_missing"));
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

    private static byte[] createPdfReflowDocxFixture() throws Exception {
        List<List<String>> groupedTitles = List.of(
                List.of(EXPECTED_TITLES.get(0)),
                List.of(EXPECTED_TITLES.get(1), EXPECTED_TITLES.get(2)),
                List.of(EXPECTED_TITLES.get(3), EXPECTED_TITLES.get(4)),
                List.of(EXPECTED_TITLES.get(5)),
                List.of(EXPECTED_TITLES.get(6), EXPECTED_TITLES.get(7)),
                List.of(EXPECTED_TITLES.get(8)),
                List.of(EXPECTED_TITLES.get(9), EXPECTED_TITLES.get(10)),
                List.of(EXPECTED_TITLES.get(11)),
                List.of(EXPECTED_TITLES.get(12)),
                List.of(EXPECTED_TITLES.get(13), EXPECTED_TITLES.get(14))
        );
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            for (List<String> group : groupedTitles) {
                XWPFTable table = document.createTable(1, 4);
                populateRow(table.getRow(0), group.get(0), "", "", "");
                appendTemplateBody(table, group.get(0));
                for (int index = 1; index < group.size(); index++) {
                    populateRow(table.createRow(), group.get(index), "", "", "");
                    appendTemplateBody(table, group.get(index));
                }
            }
            document.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private static void appendTemplateBody(XWPFTable table, String title) {
        populateRow(table.createRow(), "STEP", "RESULT", "OPERATOR", "REVIEWER");
        populateRow(table.createRow(), title + "-1", "OK", "A", "B");
    }

    private static void populateRow(XWPFTableRow row, String... values) {
        while (row.getTableCells().size() < values.length) {
            row.addNewTableCell();
        }
        for (int index = 0; index < values.length; index++) {
            row.getCell(index).removeParagraph(0);
            row.getCell(index).setText(values[index]);
        }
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
        var field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
