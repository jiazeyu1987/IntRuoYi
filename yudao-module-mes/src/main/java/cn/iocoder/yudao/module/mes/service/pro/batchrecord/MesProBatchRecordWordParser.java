package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import lombok.Data;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTVMerge;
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

    private final MesProBatchRecordLegacyDocConverter legacyDocConverter;

    public MesProBatchRecordWordParser() {
        this(new MesProBatchRecordWordComLegacyDocConverter());
    }

    MesProBatchRecordWordParser(MesProBatchRecordLegacyDocConverter legacyDocConverter) {
        this.legacyDocConverter = legacyDocConverter;
    }

    public List<ParsedTable> parse(String originalFileName, byte[] content) throws IOException {
        String fileName = StrUtil.blankToDefault(originalFileName, "batch-record.doc");
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        if (lowerName.endsWith(".docx")) {
            return parseDocx(content);
        }
        byte[] convertedDocx = legacyDocConverter.convertToDocx(fileName, content);
        return parseDocx(convertedDocx);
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

    private List<MesProBatchRecordParseRow> toDocxRows(XWPFTable table) {
        List<MesProBatchRecordParseRow> rows = new ArrayList<>();
        List<MesProBatchRecordParseCell> openVerticalCells = new ArrayList<>();
        int rowIndex = 0;
        for (XWPFTableRow row : table.getRows()) {
            MesProBatchRecordParseRow parsedRow = new MesProBatchRecordParseRow();
            parsedRow.setRowIndex(rowIndex++);
            List<MesProBatchRecordParseCell> cells = new ArrayList<>();
            int columnIndex = 0;
            for (XWPFTableCell cell : row.getTableCells()) {
                int colSpan = resolveColSpan(cell);
                String verticalMergeState = resolveVerticalMergeState(cell);
                ensureCapacity(openVerticalCells, columnIndex + colSpan);

                if ("continue".equals(verticalMergeState)) {
                    MesProBatchRecordParseCell master = openVerticalCells.get(columnIndex);
                    if (master != null) {
                        master.setRowSpan(Math.max(1, master.getRowSpan()) + 1);
                        for (int offset = 0; offset < colSpan; offset++) {
                            openVerticalCells.set(columnIndex + offset, master);
                        }
                    }
                    columnIndex += colSpan;
                    continue;
                }

                MesProBatchRecordParseCell parsedCell = new MesProBatchRecordParseCell();
                parsedCell.setColumnIndex(columnIndex);
                parsedCell.setText(normalizeText(cell.getText()));
                parsedCell.setRowSpan(1);
                parsedCell.setColSpan(colSpan);
                cells.add(parsedCell);

                if ("restart".equals(verticalMergeState)) {
                    for (int offset = 0; offset < colSpan; offset++) {
                        openVerticalCells.set(columnIndex + offset, parsedCell);
                    }
                } else {
                    for (int offset = 0; offset < colSpan; offset++) {
                        openVerticalCells.set(columnIndex + offset, null);
                    }
                }
                columnIndex += colSpan;
            }
            parsedRow.setCells(cells);
            rows.add(parsedRow);
        }
        return rows;
    }

    private void ensureCapacity(List<MesProBatchRecordParseCell> cells, int size) {
        while (cells.size() < size) {
            cells.add(null);
        }
    }

    private int determineColumnCount(List<MesProBatchRecordParseRow> rows) {
        return rows.stream().map(MesProBatchRecordParseRow::getCells).filter(Objects::nonNull)
                .mapToInt(cells -> cells.stream()
                        .filter(Objects::nonNull)
                        .mapToInt(cell -> Math.max(1, cell.getColSpan()))
                        .sum())
                .max().orElse(0);
    }

    private int resolveColSpan(XWPFTableCell cell) {
        CTTcPr tcPr = cell.getCTTc().getTcPr();
        if (tcPr == null || !tcPr.isSetGridSpan() || tcPr.getGridSpan() == null || tcPr.getGridSpan().getVal() == null) {
            return 1;
        }
        return Math.max(1, tcPr.getGridSpan().getVal().intValue());
    }

    private String resolveVerticalMergeState(XWPFTableCell cell) {
        CTTcPr tcPr = cell.getCTTc().getTcPr();
        if (tcPr == null || !tcPr.isSetVMerge()) {
            return null;
        }
        CTVMerge vMerge = tcPr.getVMerge();
        if (vMerge == null || vMerge.getVal() == null) {
            return "continue";
        }
        String value = String.valueOf(vMerge.getVal()).trim().toLowerCase(Locale.ROOT);
        if ("restart".equals(value)) {
            return "restart";
        }
        return "continue";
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
                if (label.contains("浜у搧鍚嶇О")) {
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
        int rowCount = rows.size();
        int columnCount = determineColumnCount(rows);
        int defaultColumnWidthPx = MesProBatchRecordTemplateLayoutRules.resolveColumnWidthPx(columnCount);
        int defaultRowHeightPx = MesProBatchRecordTemplateLayoutRules.resolveRowHeightPx(rowCount);
        int defaultFontSizePx = MesProBatchRecordTemplateLayoutRules.resolveFontSizePx(
                defaultColumnWidthPx, defaultRowHeightPx);
        Map<String, Object> payload = new LinkedHashMap<>();
        Map<String, Object> displayConstraints = new LinkedHashMap<>();
        displayConstraints.put("fitMode", "single-page");
        displayConstraints.put("viewportWidthPx", MesProBatchRecordTemplateLayoutRules.TARGET_VIEWPORT_WIDTH_PX);
        displayConstraints.put("viewportHeightPx", MesProBatchRecordTemplateLayoutRules.TARGET_VIEWPORT_HEIGHT_PX);
        displayConstraints.put("defaultColumnWidthPx", defaultColumnWidthPx);
        displayConstraints.put("defaultRowHeightPx", defaultRowHeightPx);
        displayConstraints.put("defaultFontSizePx", defaultFontSizePx);
        displayConstraints.put("cellPaddingXpx", MesProBatchRecordTemplateLayoutRules.DEFAULT_CELL_PADDING_X_PX);
        displayConstraints.put("cellPaddingYpx", MesProBatchRecordTemplateLayoutRules.DEFAULT_CELL_PADDING_Y_PX);
        displayConstraints.put("placeholderText", MesProBatchRecordTemplateLayoutRules.EDITABLE_PLACEHOLDER_TEXT);
        payload.put("displayConstraints", displayConstraints);
        List<Map<String, Object>> serializedRows = new ArrayList<>();
        for (MesProBatchRecordParseRow row : rows) {
            Map<String, Object> rowMap = new LinkedHashMap<>();
            rowMap.put("rowIndex", row.getRowIndex());
            rowMap.put("heightPx", defaultRowHeightPx);
            List<Map<String, Object>> cells = new ArrayList<>();
            if (row.getCells() != null) {
                for (MesProBatchRecordParseCell cell : row.getCells()) {
                    String normalizedText = MesProBatchRecordTemplateLayoutRules.normalizeCellText(cell.getText());
                    boolean editable = normalizedText.isEmpty();
                    Map<String, Object> cellMap = new LinkedHashMap<>();
                    cellMap.put("columnIndex", cell.getColumnIndex());
                    cellMap.put("text", normalizedText);
                    cellMap.put("rowSpan", cell.getRowSpan());
                    cellMap.put("colSpan", cell.getColSpan());
                    cellMap.put("widthPx", defaultColumnWidthPx * Math.max(cell.getColSpan(), 1));
                    cellMap.put("heightPx", defaultRowHeightPx * Math.max(cell.getRowSpan(), 1));
                    cellMap.put("fontSizePx", defaultFontSizePx);
                    cellMap.put("editable", editable);
                    if (editable) {
                        cellMap.put("placeholderText", MesProBatchRecordTemplateLayoutRules.EDITABLE_PLACEHOLDER_TEXT);
                    }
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
