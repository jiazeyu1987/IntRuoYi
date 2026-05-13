package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MesProBatchRecordWordParserTest {

    private final MesProBatchRecordWordParser parser = new MesProBatchRecordWordParser();

    @Test
    void parseDocFixture_returnsPilotTablePreview() throws IOException {
        byte[] bytes = readFixture("fixtures/pressure-pump-record.doc");

        List<MesProBatchRecordWordParser.ParsedTable> tables = parser.parse("pressure-pump-record.doc", bytes);

        assertEquals(3, tables.size());
        assertEquals(1, tables.get(0).getSourceTableIndex());
        assertFalse(tables.get(0).getTitle().isBlank());
        assertFalse(tables.get(0).getSheetLayoutJson().isBlank());
        assertFalse(tables.get(0).getMetaJson().isBlank());
    }

    @Test
    void parseDocxBytes_returnsEachTopLevelTable() throws IOException {
        byte[] bytes = TestDocxFactory.twoTablesDocx();

        List<MesProBatchRecordWordParser.ParsedTable> tables = parser.parse("two-tables.docx", bytes);

        assertEquals(2, tables.size());
        assertEquals("Product Information", tables.get(0).getTitle());
        assertEquals("Operation Record", tables.get(1).getTitle());
        assertEquals(2, tables.get(1).getSourceTableIndex());
    }

    private static byte[] readFixture(String path) throws IOException {
        try (InputStream inputStream = MesProBatchRecordWordParserTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(inputStream, "Missing fixture: " + path);
            return inputStream.readAllBytes();
        }
    }

    static final class TestDocxFactory {

        private TestDocxFactory() {
        }

        static byte[] twoTablesDocx() {
            try (org.apache.poi.xwpf.usermodel.XWPFDocument document = new org.apache.poi.xwpf.usermodel.XWPFDocument();
                 ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                org.apache.poi.xwpf.usermodel.XWPFTable first = document.createTable(2, 2);
                first.getRow(0).getCell(0).setText("Product Information");
                first.getRow(0).getCell(1).setText("Pressure Pump");
                first.getRow(1).getCell(0).setText("Batch");
                first.getRow(1).getCell(1).setText("B-001");

                document.createParagraph();

                org.apache.poi.xwpf.usermodel.XWPFTable second = document.createTable(2, 2);
                second.getRow(0).getCell(0).setText("Operation Record");
                second.getRow(0).getCell(1).setText("Mixing");
                second.getRow(1).getCell(0).setText("Operator");
                second.getRow(1).getCell(1).setText("Alice");

                document.write(outputStream);
                return outputStream.toByteArray();
            } catch (IOException ex) {
                throw new IllegalStateException("Unable to create docx fixture", ex);
            }
        }
    }
}
