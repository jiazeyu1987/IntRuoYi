package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static cn.iocoder.yudao.module.mes.service.pro.batchrecordreport.MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordRouteCRecognizerTest {

    @Test
    void recognize_normalizedDocx_returnsFifteenBusinessTemplates() throws Exception {
        AtomicReference<String> fileNameRef = new AtomicReference<>();
        MesProBatchRecordRouteCRecognizer recognizer = new MesProBatchRecordRouteCRecognizer((originalFileName, bytes) -> {
            fileNameRef.set(originalFileName);
            return new MesProBatchRecordRouteCRecognizer.NormalizedDocument("docx", fifteenTemplateDocx());
        });

        List<MesProBatchRecordParsedTable> tables = recognizer.recognize(
                MesProBatchRecordReportConstants.PILOT_FILE_NAME,
                "fake-doc".getBytes(StandardCharsets.UTF_8));

        assertEquals(MesProBatchRecordRouteCRecognizer.PILOT_TEMPLATE_TARGET, tables.size());
        assertEquals(MesProBatchRecordReportConstants.PILOT_FILE_NAME, fileNameRef.get());
        assertEquals(1, tables.get(0).getSourceTableIndex());
        assertEquals(15, tables.get(14).getSourceTableIndex());
        assertEquals("Product Information", tables.get(0).getTableTitle());
        assertEquals("Outer Packaging Operation Record", tables.get(14).getTableTitle());
        assertTrue(tables.stream().allMatch(table -> !table.getRows().isEmpty()));
        assertFalse(tables.stream().anyMatch(table -> table.getTableTitle().isBlank()));
    }

    @Test
    void recognize_whenNormalizationOutputMissing_failFast() {
        MesProBatchRecordRouteCRecognizer recognizer = new MesProBatchRecordRouteCRecognizer((originalFileName, bytes) ->
                new MesProBatchRecordRouteCRecognizer.NormalizedDocument("docx", new byte[0]));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> recognizer.recognize("pilot.doc", "fake-doc".getBytes(StandardCharsets.UTF_8)));

        assertEquals(PRO_BATCH_RECORD_REPORT_PARSE_FAILED.getCode(), exception.getCode());
    }

    @Test
    void recognize_whenNormalizationOutputIsInvalidDocx_failFast() {
        MesProBatchRecordRouteCRecognizer recognizer = new MesProBatchRecordRouteCRecognizer((originalFileName, bytes) ->
                new MesProBatchRecordRouteCRecognizer.NormalizedDocument("docx",
                        "not-a-docx".getBytes(StandardCharsets.UTF_8)));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> recognizer.recognize("pilot.doc", "fake-doc".getBytes(StandardCharsets.UTF_8)));

        assertEquals(PRO_BATCH_RECORD_REPORT_PARSE_FAILED.getCode(), exception.getCode());
    }

    private static byte[] fifteenTemplateDocx() {
        String[][] groupedTitles = new String[][]{
                {"Product Information"},
                {"Rough Wash Operation Record"},
                {"Fine Wash Operation Record", "Cleaning Operation Record"},
                {"Purification Operation Record"},
                {"Assembly I Operation Record", "Light Cure I Operation Record"},
                {"Siliconization I Operation Record"},
                {"Siliconization II Operation Record"},
                {"Assembly II Operation Record", "Inspection Operation Record"},
                {"Light Cure II Operation Record"},
                {"Inner Packaging Operation Record", "Middle Packaging Operation Record", "Outer Packaging Operation Record"}
        };
        try {
            try (XWPFDocument document = new XWPFDocument();
                 ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                for (int tableIndex = 0; tableIndex < groupedTitles.length; tableIndex++) {
                    int rowCount = groupedTitles[tableIndex].length * 2;
                    XWPFTable table = document.createTable(rowCount, 2);
                    int rowIndex = 0;
                    for (String title : groupedTitles[tableIndex]) {
                        table.getRow(rowIndex).getCell(0).setText(title);
                        table.getRow(rowIndex).getCell(1).setText("Pressure Pump");
                        table.getRow(rowIndex + 1).getCell(0).setText("Operator");
                        table.getRow(rowIndex + 1).getCell(1).setText("Alice");
                        rowIndex += 2;
                    }
                    if (tableIndex < groupedTitles.length - 1) {
                        document.createParagraph();
                    }
                }
                document.write(outputStream);
                return outputStream.toByteArray();
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to build route-c docx fixture", ex);
        }
    }
}
