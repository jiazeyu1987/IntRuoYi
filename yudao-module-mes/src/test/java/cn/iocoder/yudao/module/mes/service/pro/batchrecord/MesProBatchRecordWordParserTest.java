package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MesProBatchRecordWordParserTest {

    @Test
    void parseDocFixture_returnsLogicalPilotTablesAfterLegacyConversion() throws IOException {
        byte[] bytes = readFixture("fixtures/pressure-pump-record.doc");
        MesProBatchRecordWordParser parser = new MesProBatchRecordWordParser(
                (originalFileName, content) -> TestDocxFactory.pressurePumpTablesDocx());

        List<MesProBatchRecordWordParser.ParsedTable> tables = parser.parse("pressure-pump-record.doc", bytes);

        assertEquals(10, tables.size());
        assertEquals(1, tables.get(0).getSourceTableIndex());
        assertEquals("Product Information", tables.get(0).getTitle());
        assertEquals("Rough Wash Operation Record", tables.get(1).getTitle());
        assertEquals("Outer Packaging Operation Record", tables.get(9).getTitle());
        assertFalse(tables.get(9).getSheetLayoutJson().isBlank());
        assertFalse(tables.get(9).getMetaJson().isBlank());
    }

    @Test
    void parseDocxBytes_returnsEachTopLevelTable() throws IOException {
        byte[] bytes = TestDocxFactory.twoTablesDocx();
        MesProBatchRecordWordParser parser = new MesProBatchRecordWordParser();

        List<MesProBatchRecordWordParser.ParsedTable> tables = parser.parse("two-tables.docx", bytes);

        assertEquals(2, tables.size());
        assertEquals("Product Information", tables.get(0).getTitle());
        assertEquals("Operation Record", tables.get(1).getTitle());
        assertEquals(2, tables.get(1).getSourceTableIndex());
    }

    @Test
    void parseDocxBytes_embedsCompactDisplayConstraintsAndBlankPlaceholders() throws IOException {
        byte[] bytes = TestDocxFactory.tableWithBlankInputDocx();
        MesProBatchRecordWordParser parser = new MesProBatchRecordWordParser();

        List<MesProBatchRecordWordParser.ParsedTable> tables = parser.parse("blank-input.docx", bytes);

        JSONObject root = JSON.parseObject(tables.get(0).getSheetLayoutJson());
        JSONObject displayConstraints = root.getJSONObject("displayConstraints");
        assertNotNull(displayConstraints);
        assertTrue(displayConstraints.getIntValue("defaultColumnWidthPx") > 0);
        assertTrue(displayConstraints.getIntValue("defaultRowHeightPx") > 0);
        assertTrue(displayConstraints.getIntValue("defaultFontSizePx") > 0);
        assertEquals("请填写", displayConstraints.getString("placeholderText"));

        JSONObject blankCell = root.getJSONArray("rows")
                .getJSONObject(1)
                .getJSONArray("cells")
                .getJSONObject(1);
        assertEquals("", blankCell.getString("text"));
        assertEquals("请填写", blankCell.getString("placeholderText"));
        assertTrue(blankCell.getBooleanValue("editable"));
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

        static byte[] pressurePumpTablesDocx() {
            String[] titles = new String[]{
                    "Product Information",
                    "Rough Wash Operation Record",
                    "Cleaning Operation Record",
                    "Siliconization Operation Record",
                    "Assembly Operation Record",
                    "Inspection Operation Record",
                    "Light Cure Operation Record",
                    "Inner Packaging Operation Record",
                    "Middle Packaging Operation Record",
                    "Outer Packaging Operation Record"
            };
            try (org.apache.poi.xwpf.usermodel.XWPFDocument document = new org.apache.poi.xwpf.usermodel.XWPFDocument();
                 ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                for (int i = 0; i < titles.length; i++) {
                    org.apache.poi.xwpf.usermodel.XWPFTable table = document.createTable(2, 2);
                    table.getRow(0).getCell(0).setText(titles[i]);
                    table.getRow(0).getCell(1).setText("Pressure Pump");
                    table.getRow(1).getCell(0).setText("Batch");
                    table.getRow(1).getCell(1).setText("B-00" + (i + 1));
                    if (i != titles.length - 1) {
                        document.createParagraph();
                    }
                }
                document.write(outputStream);
                return outputStream.toByteArray();
            } catch (IOException ex) {
                throw new IllegalStateException("Unable to create pressure pump docx fixture", ex);
            }
        }

        static byte[] tableWithBlankInputDocx() {
            try (org.apache.poi.xwpf.usermodel.XWPFDocument document = new org.apache.poi.xwpf.usermodel.XWPFDocument();
                 ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                org.apache.poi.xwpf.usermodel.XWPFTable table = document.createTable(2, 2);
                table.getRow(0).getCell(0).setText("Operation Record");
                table.getRow(0).getCell(1).setText("Mixing");
                table.getRow(1).getCell(0).setText("Operator");
                table.getRow(1).getCell(1).setText("");
                document.write(outputStream);
                return outputStream.toByteArray();
            } catch (IOException ex) {
                throw new IllegalStateException("Unable to create blank-input docx fixture", ex);
            }
        }
    }
}
