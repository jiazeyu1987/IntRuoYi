package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.CharacterRun;
import org.apache.poi.hwpf.usermodel.Paragraph;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableCell;
import org.apache.poi.hwpf.usermodel.TableIterator;
import org.apache.poi.hwpf.usermodel.TableRow;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Component
public class MesProBatchRecordDocParser {

    public List<MesProBatchRecordParsedTable> parse(byte[] bytes) {
        try (HWPFDocument document = new HWPFDocument(new ByteArrayInputStream(bytes))) {
            Range range = document.getRange();
            List<MesProBatchRecordParsedTable> tables = new ArrayList<>();
            for (Table table : collectTopLevelTables(range)) {
                tables.addAll(splitTemplates(parseTable(table)));
            }
            for (int index = 0; index < tables.size(); index++) {
                tables.get(index).setSourceTableIndex(index + 1);
            }
            return tables;
        } catch (Exception ex) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    ex.getMessage());
        }
    }

    private List<Table> collectTopLevelTables(Range range) throws Exception {
        Constructor<TableIterator> constructor = TableIterator.class.getDeclaredConstructor(Range.class, int.class);
        constructor.setAccessible(true);
        TableIterator iterator = constructor.newInstance(range, 1);
        List<Table> tables = new ArrayList<>();
        while (iterator.hasNext()) {
            tables.add(iterator.next());
        }
        return tables;
    }

    private MesProBatchRecordParsedTable parseTable(Table table) {
        List<List<MesProBatchRecordParsedCell>> parsedRows = new ArrayList<>();
        String tableTitle = "";
        int maxColumnCount = 0;
        for (int rowIndex = 0; rowIndex < table.numRows(); rowIndex++) {
            TableRow row = table.getRow(rowIndex);
            List<MesProBatchRecordParsedCell> parsedCells = new ArrayList<>();
            int rowHeightPx = toPixels(row.getRowHeight(), 36);
            for (int cellIndex = 0; cellIndex < row.numCells(); cellIndex++) {
                TableCell cell = row.getCell(cellIndex);
                if (isMergedFollower(cell)) {
                    continue;
                }
                String text = normalizeCellText(cell.text());
                MesProBatchRecordParsedCell parsedCell = MesProBatchRecordParsedCell.builder()
                        .text(text)
                        .rowSpan(resolveRowSpan(table, rowIndex, cellIndex))
                        .colSpan(resolveColSpan(row, cellIndex))
                        .bold(resolveBold(cell))
                        .fontSize(resolveFontSize(cell))
                        .horizontalAlign(resolveHorizontalAlign(cell))
                        .verticalAlign(resolveVerticalAlign(cell))
                        .widthPx(toPixels(cell.getWidth(), 120))
                        .heightPx(rowHeightPx)
                        .build();
                parsedCells.add(parsedCell);
                if (tableTitle.isBlank() && !text.isBlank()) {
                    tableTitle = extractTemplateTitle(text);
                }
            }
            maxColumnCount = Math.max(maxColumnCount, parsedCells.stream()
                    .mapToInt(MesProBatchRecordParsedCell::getColSpan)
                    .sum());
            parsedRows.add(parsedCells);
        }
        tableTitle = MesProBatchRecordSharedPageTitleRules.resolveRepresentativeTitle(tableTitle, parsedRows);
        if (tableTitle.isBlank()) {
            tableTitle = "\u8868";
        }
        return MesProBatchRecordParsedTable.builder()
                .tableTitle(tableTitle)
                .rowCount(parsedRows.size())
                .columnCount(maxColumnCount)
                .rows(parsedRows)
                .build();
    }

    private List<MesProBatchRecordParsedTable> splitTemplates(MesProBatchRecordParsedTable parsedTable) {
        List<Integer> headerIndexes = findTemplateHeaderIndexes(parsedTable.getRows());
        if (headerIndexes.isEmpty() || headerIndexes.size() == 1 && headerIndexes.get(0) == 0) {
            parsedTable.setTableTitle(MesProBatchRecordSharedPageTitleRules.resolveRepresentativeTitle(
                    parsedTable.getTableTitle(), parsedTable.getRows()));
            return List.of(parsedTable);
        }

        List<MesProBatchRecordParsedTable> templates = new ArrayList<>();
        for (int index = 0; index < headerIndexes.size(); index++) {
            int segmentStart = index == 0 ? 0 : headerIndexes.get(index);
            int titleRowIndex = headerIndexes.get(index);
            int segmentEnd = index + 1 < headerIndexes.size() ? headerIndexes.get(index + 1) : parsedTable.getRows().size();
            List<List<MesProBatchRecordParsedCell>> segmentRows = copyRows(parsedTable.getRows(), segmentStart, segmentEnd);
            String title = extractTemplateTitle(firstNonBlankRowText(parsedTable.getRows().get(titleRowIndex)));
            templates.add(buildParsedTable(title, segmentRows));
        }
        return templates;
    }

    private List<Integer> findTemplateHeaderIndexes(List<List<MesProBatchRecordParsedCell>> rows) {
        List<Integer> headerIndexes = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            if (MesProBatchRecordSharedPageTitleRules.isSharedPageTitleRow(rows.get(index))) {
                headerIndexes.add(index);
            }
        }
        return headerIndexes;
    }

    private String firstNonBlankRowText(List<MesProBatchRecordParsedCell> row) {
        for (MesProBatchRecordParsedCell cell : row) {
            if (cell.getText() != null && !cell.getText().isBlank()) {
                return cell.getText();
            }
        }
        return "";
    }

    private List<List<MesProBatchRecordParsedCell>> copyRows(List<List<MesProBatchRecordParsedCell>> rows,
                                                             int startInclusive, int endExclusive) {
        List<List<MesProBatchRecordParsedCell>> copies = new ArrayList<>();
        for (int index = startInclusive; index < endExclusive; index++) {
            copies.add(new ArrayList<>(rows.get(index)));
        }
        return copies;
    }

    private MesProBatchRecordParsedTable buildParsedTable(String title, List<List<MesProBatchRecordParsedCell>> rows) {
        int maxColumnCount = 0;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            int rowColumnCount = row.stream().mapToInt(MesProBatchRecordParsedCell::getColSpan).sum();
            maxColumnCount = Math.max(maxColumnCount, rowColumnCount);
        }
        return MesProBatchRecordParsedTable.builder()
                .tableTitle(title)
                .rowCount(rows.size())
                .columnCount(maxColumnCount)
                .rows(rows)
                .build();
    }

    private String extractTemplateTitle(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text.replace('\r', '\n').trim();
        if (normalized.isBlank()) {
            return "";
        }
        String firstLine = normalized.lines()
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .findFirst()
                .orElse(normalized);
        return firstLine.replaceAll("\\s+", " ").trim();
    }

    private boolean isMergedFollower(TableCell cell) {
        return (cell.isMerged() && !cell.isFirstMerged())
                || (cell.isVerticallyMerged() && !cell.isFirstVerticallyMerged());
    }

    private int resolveColSpan(TableRow row, int startCellIndex) {
        TableCell cell = row.getCell(startCellIndex);
        if (!cell.isFirstMerged()) {
            return 1;
        }
        int span = 1;
        for (int index = startCellIndex + 1; index < row.numCells(); index++) {
            TableCell nextCell = row.getCell(index);
            if (nextCell.isMerged() && !nextCell.isFirstMerged()) {
                span++;
                continue;
            }
            break;
        }
        return span;
    }

    private int resolveRowSpan(Table table, int rowIndex, int cellIndex) {
        TableCell cell = table.getRow(rowIndex).getCell(cellIndex);
        if (!cell.isFirstVerticallyMerged()) {
            return 1;
        }
        int span = 1;
        for (int nextRowIndex = rowIndex + 1; nextRowIndex < table.numRows(); nextRowIndex++) {
            TableRow nextRow = table.getRow(nextRowIndex);
            if (cellIndex >= nextRow.numCells()) {
                break;
            }
            TableCell nextCell = nextRow.getCell(cellIndex);
            if (nextCell.isVerticallyMerged() && !nextCell.isFirstVerticallyMerged()) {
                span++;
                continue;
            }
            break;
        }
        return span;
    }

    private boolean resolveBold(TableCell cell) {
        CharacterRun characterRun = firstCharacterRun(cell);
        return characterRun != null && characterRun.isBold();
    }

    private int resolveFontSize(TableCell cell) {
        CharacterRun characterRun = firstCharacterRun(cell);
        if (characterRun == null) {
            return 10;
        }
        int raw = characterRun.getFontSize();
        return Math.max(10, raw > 20 ? raw / 2 : raw);
    }

    private String resolveHorizontalAlign(TableCell cell) {
        Paragraph paragraph = firstParagraph(cell);
        if (paragraph == null) {
            return "left";
        }
        return switch (paragraph.getJustification()) {
            case 1 -> "center";
            case 2 -> "right";
            default -> "left";
        };
    }

    private String resolveVerticalAlign(TableCell cell) {
        return switch (cell.getVertAlign()) {
            case 1 -> "top";
            case 2 -> "middle";
            case 3 -> "bottom";
            default -> "middle";
        };
    }

    private Paragraph firstParagraph(TableCell cell) {
        if (cell.numParagraphs() <= 0) {
            return null;
        }
        return cell.getParagraph(0);
    }

    private CharacterRun firstCharacterRun(TableCell cell) {
        Paragraph paragraph = firstParagraph(cell);
        if (paragraph == null || paragraph.numCharacterRuns() <= 0) {
            return null;
        }
        return paragraph.getCharacterRun(0);
    }

    private int toPixels(int twips, int defaultValue) {
        if (twips <= 0) {
            return defaultValue;
        }
        return Math.max(defaultValue, Math.round(twips / 15.0f));
    }

    private String normalizeCellText(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text
                .replace('\u0007', ' ')
                .replace('\u0008', ' ')
                .replace('\r', '\n')
                .replace('\u0000', ' ')
                .replaceAll("[\\n]{3,}", "\n\n")
                .trim();
        return normalized.isBlank() ? "" : normalized;
    }
}

final class MesProBatchRecordSharedPageTitleRules {

    private MesProBatchRecordSharedPageTitleRules() {
    }

    static boolean isSharedPageTitleRow(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return false;
        }
        String rowText = normalizeTitle(firstNonBlankRowText(row));
        if (rowText.isBlank()) {
            return false;
        }
        int nonBlankCells = (int) row.stream()
                .filter(cell -> cell.getText() != null && !cell.getText().isBlank())
                .count();
        if (rowText.contains("\u5de5\u5e8f\u751f\u4ea7\u8bb0\u5f55")) {
            return true;
        }
        if (nonBlankCells != 1) {
            return false;
        }
        if (rowText.length() < 2 || rowText.length() > 18) {
            return false;
        }
        if (looksLikeNarrativeOrFieldLabel(rowText)) {
            return false;
        }
        return rowText.endsWith("\u4fe1\u606f")
                || rowText.endsWith("\u8bb0\u5f55")
                || rowText.contains("\u6c47\u603b");
    }

    static String resolveRepresentativeTitle(String fallbackTitle, List<List<MesProBatchRecordParsedCell>> rows) {
        String normalizedFallback = normalizeTitle(fallbackTitle);
        if (rows == null || rows.isEmpty()) {
            return normalizedFallback;
        }
        for (List<MesProBatchRecordParsedCell> row : rows) {
            if (!isSharedPageTitleRow(row)) {
                continue;
            }
            String title = normalizeTitle(firstNonBlankRowText(row));
            if (!title.isBlank()) {
                return title;
            }
        }
        return normalizedFallback;
    }

    private static String firstNonBlankRowText(List<MesProBatchRecordParsedCell> row) {
        for (MesProBatchRecordParsedCell cell : row) {
            if (cell.getText() != null && !cell.getText().isBlank()) {
                return cell.getText();
            }
        }
        return "";
    }

    private static String normalizeTitle(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text.replace('\r', '\n').trim();
        if (normalized.isBlank()) {
            return "";
        }
        String firstLine = normalized.lines()
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .findFirst()
                .orElse(normalized);
        return firstLine.replaceAll("\\s+", " ").trim();
    }

    private static boolean looksLikeNarrativeOrFieldLabel(String text) {
        return text.contains("\u8981\u6c42")
                || text.contains("\u7ed3\u679c")
                || text.contains("\u65e5\u671f")
                || text.contains("\u5907\u6ce8")
                || text.contains("\u68c0\u67e5")
                || text.contains("\u64cd\u4f5c\u4eba")
                || text.contains("\u590d\u6838\u4eba");
    }
}
