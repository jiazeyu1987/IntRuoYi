package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import lombok.Data;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableCell;
import org.apache.poi.hwpf.usermodel.TableIterator;
import org.apache.poi.hwpf.usermodel.TableRow;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Component
public class MesProBatchRecordWordParser {

    public List<ParsedTable> parse(String originalFileName, byte[] content) throws IOException {
        String fileName = StrUtil.blankToDefault(originalFileName, "batch-record.doc");
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        if (lowerName.endsWith(".docx")) {
            return parseDocx(content);
        }
        return parseDoc(content);
    }

    private List<ParsedTable> parseDoc(byte[] content) throws IOException {
        try (HWPFDocument document = new HWPFDocument(new ByteArrayInputStream(content))) {
            Range range = document.getRange();
            TableIterator iterator = new TableIterator(range);
            List<ParsedTable> result = new ArrayList<>();
            int index = 1;
            String productName = null;
            while (iterator.hasNext()) {
                Table table = iterator.next();
                ParsedTable parsed = new ParsedTable();
                parsed.setSourceTableIndex(index++);
                parsed.setRows(toDocRows(table));
                parsed.setRowCount(parsed.getRows().size());
                parsed.setColumnCount(determineColumnCount(parsed.getRows()));
                parsed.setTitle(resolveTitle(parsed.getRows(), parsed.getSourceTableIndex()));
                if (productName == null) {
                    productName = extractProductName(parsed.getRows());
                }
                parsed.setProductName(productName);
                parsed.setTemplateName(parsed.getTitle());
                parsed.setSheetLayoutJson(buildSheetLayoutJson(parsed.getRows()));
                parsed.setMetaJson(buildMetaJson(parsed));
                result.add(parsed);
            }
            return result;
        }
    }

    private List<ParsedTable> parseDocx(byte[] content) throws IOException {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(content))) {
            List<ParsedTable> result = new ArrayList<>();
            int index = 1;
            String productName = null;
            for (XWPFTable table : document.getTables()) {
                ParsedTable parsed = new ParsedTable();
                parsed.setSourceTableIndex(index++);
                parsed.setRows(toDocxRows(table));
                parsed.setRowCount(parsed.getRows().size());
                parsed.setColumnCount(determineColumnCount(parsed.getRows()));
                parsed.setTitle(resolveTitle(parsed.getRows(), parsed.getSourceTableIndex()));
                if (productName == null) {
                    productName = extractProductName(parsed.getRows());
                }
                parsed.setProductName(productName);
                parsed.setTemplateName(parsed.getTitle());
                parsed.setSheetLayoutJson(buildSheetLayoutJson(parsed.getRows()));
                parsed.setMetaJson(buildMetaJson(parsed));
                result.add(parsed);
            }
            return result;
        }
    }

    private List<MesProBatchRecordParseRow> toDocRows(Table table) {
        List<MesProBatchRecordParseRow> rows = new ArrayList<>();
        for (int rowIndex = 0; rowIndex < table.numRows(); rowIndex++) {
            TableRow row = table.getRow(rowIndex);
            MesProBatchRecordParseRow parsedRow = new MesProBatchRecordParseRow();
            parsedRow.setRowIndex(rowIndex);
            List<MesProBatchRecordParseCell> cells = new ArrayList<>();
            for (int cellIndex = 0; cellIndex < row.numCells(); cellIndex++) {
                TableCell cell = row.getCell(cellIndex);
                MesProBatchRecordParseCell parsedCell = new MesProBatchRecordParseCell();
                parsedCell.setColumnIndex(cellIndex);
                parsedCell.setText(normalizeText(cell.text()));
                parsedCell.setRowSpan(1);
                parsedCell.setColSpan(1);
                cells.add(parsedCell);
            }
            parsedRow.setCells(cells);
            rows.add(parsedRow);
        }
        return rows;
    }

    private List<MesProBatchRecordParseRow> toDocxRows(XWPFTable table) {
        List<MesProBatchRecordParseRow> rows = new ArrayList<>();
        int rowIndex = 0;
        for (XWPFTableRow row : table.getRows()) {
            MesProBatchRecordParseRow parsedRow = new MesProBatchRecordParseRow();
            parsedRow.setRowIndex(rowIndex++);
            List<MesProBatchRecordParseCell> cells = new ArrayList<>();
            int cellIndex = 0;
            for (XWPFTableCell cell : row.getTableCells()) {
                MesProBatchRecordParseCell parsedCell = new MesProBatchRecordParseCell();
                parsedCell.setColumnIndex(cellIndex++);
                parsedCell.setText(normalizeText(cell.getText()));
                parsedCell.setRowSpan(1);
                parsedCell.setColSpan(1);
                cells.add(parsedCell);
            }
            parsedRow.setCells(cells);
            rows.add(parsedRow);
        }
        return rows;
    }

    private int determineColumnCount(List<MesProBatchRecordParseRow> rows) {
        return rows.stream().map(MesProBatchRecordParseRow::getCells).filter(Objects::nonNull)
                .mapToInt(List::size).max().orElse(0);
    }

    private String resolveTitle(List<MesProBatchRecordParseRow> rows, int sourceTableIndex) {
        for (MesProBatchRecordParseRow row : rows) {
            if (row.getCells() == null) {
                continue;
            }
            for (MesProBatchRecordParseCell cell : row.getCells()) {
                if (StrUtil.isNotBlank(cell.getText())) {
                    return cell.getText();
                }
            }
        }
        return "Table " + sourceTableIndex;
    }

    private String extractProductName(List<MesProBatchRecordParseRow> rows) {
        for (MesProBatchRecordParseRow row : rows) {
            List<MesProBatchRecordParseCell> cells = row.getCells();
            if (cells == null || cells.size() < 2) {
                continue;
            }
            for (int i = 0; i < cells.size() - 1; i++) {
                String label = StrUtil.blankToDefault(cells.get(i).getText(), "");
                if (label.contains("产品名称")) {
                    String value = StrUtil.blankToDefault(cells.get(i + 1).getText(), "");
                    if (StrUtil.isNotBlank(value)) {
                        return value;
                    }
                }
            }
        }
        return null;
    }

    private String buildSheetLayoutJson(List<MesProBatchRecordParseRow> rows) {
        Map<String, Object> payload = new LinkedHashMap<>();
        List<Map<String, Object>> serializedRows = new ArrayList<>();
        for (MesProBatchRecordParseRow row : rows) {
            Map<String, Object> rowMap = new LinkedHashMap<>();
            rowMap.put("rowIndex", row.getRowIndex());
            List<Map<String, Object>> cells = new ArrayList<>();
            if (row.getCells() != null) {
                for (MesProBatchRecordParseCell cell : row.getCells()) {
                    Map<String, Object> cellMap = new LinkedHashMap<>();
                    cellMap.put("columnIndex", cell.getColumnIndex());
                    cellMap.put("text", cell.getText());
                    cellMap.put("rowSpan", cell.getRowSpan());
                    cellMap.put("colSpan", cell.getColSpan());
                    cells.add(cellMap);
                }
            }
            rowMap.put("cells", cells);
            serializedRows.add(rowMap);
        }
        payload.put("rows", serializedRows);
        return JsonUtils.toJsonString(payload);
    }

    private String buildMetaJson(ParsedTable table) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sourceTableIndex", table.getSourceTableIndex());
        payload.put("title", table.getTitle());
        payload.put("rowCount", table.getRowCount());
        payload.put("columnCount", table.getColumnCount());
        payload.put("productName", table.getProductName());
        return JsonUtils.toJsonString(payload);
    }

    private String normalizeText(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("[\\u0000-\\u001F\\u007F]+", " ")
                .replace('\u0007', ' ')
                .replace('\u000B', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    @Data
    public static class ParsedTable {
        private Integer sourceTableIndex;
        private String title;
        private String templateName;
        private String productName;
        private Integer rowCount;
        private Integer columnCount;
        private String sheetLayoutJson;
        private String metaJson;
        private List<MesProBatchRecordParseRow> rows;
    }
}
