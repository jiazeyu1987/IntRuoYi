package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.BorderCode;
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
        List<Integer> visualColumnWidths = List.of();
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
                        .widthPx(toWidthUnits(cell.getWidth()))
                        .heightPx(rowHeightPx)
                        .topBorderStyle(resolveBorderStyle(cell.getBrcTop()))
                        .bottomBorderStyle(resolveBorderStyle(cell.getBrcBottom()))
                        .leftBorderStyle(resolveBorderStyle(cell.getBrcLeft()))
                        .rightBorderStyle(resolveBorderStyle(cell.getBrcRight()))
                        .build();
                parsedCells.add(parsedCell);
                if (tableTitle.isBlank() && !text.isBlank()) {
                    tableTitle = extractTemplateTitle(text);
                }
            }
            if (row.numCells() > visualColumnWidths.size()) {
                visualColumnWidths = resolveVisualColumnWidths(row);
            }
            maxColumnCount = Math.max(maxColumnCount, row.numCells());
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
                .columnWidths(visualColumnWidths)
                .rows(parsedRows)
                .build();
    }

    private List<MesProBatchRecordParsedTable> splitTemplates(MesProBatchRecordParsedTable parsedTable) {
        List<Integer> headerIndexes = findTemplateHeaderIndexes(parsedTable.getRows());
        if (headerIndexes.isEmpty() || headerIndexes.size() == 1 && headerIndexes.get(0) == 0) {
            if (shouldPreserveFullLeadingShortTitleTable(parsedTable.getRows())) {
                String leadingTitle = resolveLeadingSharedTitle(parsedTable.getTableTitle(), parsedTable.getRows());
                return List.of(buildParsedTable(leadingTitle,
                        copyRows(parsedTable.getRows(), 0, parsedTable.getRows().size()),
                        parsedTable.getColumnWidths()));
            }
            List<List<MesProBatchRecordParsedCell>> representativeRows =
                    MesProBatchRecordSharedPageTitleRules.resolveRepresentativeRows(parsedTable.getRows());
            String representativeTitle = MesProBatchRecordSharedPageTitleRules.resolveRepresentativeTitle(
                    parsedTable.getTableTitle(), representativeRows);
            return List.of(buildParsedTable(representativeTitle, representativeRows, parsedTable.getColumnWidths()));
        }

        List<MesProBatchRecordParsedTable> templates = new ArrayList<>();
        for (int index = 0; index < headerIndexes.size(); index++) {
            int segmentStart = index == 0 ? 0 : headerIndexes.get(index);
            int titleRowIndex = headerIndexes.get(index);
            int segmentEnd = index + 1 < headerIndexes.size() ? headerIndexes.get(index + 1) : parsedTable.getRows().size();
            List<List<MesProBatchRecordParsedCell>> segmentRows = copyRows(parsedTable.getRows(), segmentStart, segmentEnd);
            String title = extractTemplateTitle(firstNonBlankRowText(parsedTable.getRows().get(titleRowIndex)));
            templates.add(buildParsedTable(title, segmentRows, parsedTable.getColumnWidths()));
        }
        return templates;
    }

    private boolean shouldPreserveFullLeadingShortTitleTable(List<List<MesProBatchRecordParsedCell>> rows) {
        if (rows == null || rows.isEmpty()) {
            return false;
        }
        MesProBatchRecordSharedPageTitleRules.SharedPageTitleType firstType =
                MesProBatchRecordSharedPageTitleRules.detectTitleType(rows.get(0));
        if (firstType != MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.OTHER_SHORT_TITLE
                && firstType != MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.INFORMATION_SUMMARY) {
            return false;
        }
        int laterShortTitleCount = 0;
        for (int index = 1; index < rows.size(); index++) {
            List<MesProBatchRecordParsedCell> row = rows.get(index);
            MesProBatchRecordSharedPageTitleRules.SharedPageTitleType titleType =
                    MesProBatchRecordSharedPageTitleRules.detectTitleType(row);
            if (titleType == MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.PROCESS_RECORD) {
                return false;
            }
            if (titleType == MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.INFORMATION_SUMMARY
                    || titleType == MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.OTHER_SHORT_TITLE) {
                laterShortTitleCount++;
            }
        }
        return laterShortTitleCount >= 1;
    }

    private String resolveLeadingSharedTitle(String fallbackTitle, List<List<MesProBatchRecordParsedCell>> rows) {
        for (List<MesProBatchRecordParsedCell> row : rows) {
            MesProBatchRecordSharedPageTitleRules.SharedPageTitleType titleType =
                    MesProBatchRecordSharedPageTitleRules.detectTitleType(row);
            if (titleType == MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.INFORMATION_SUMMARY
                    || titleType == MesProBatchRecordSharedPageTitleRules.SharedPageTitleType.OTHER_SHORT_TITLE) {
                String title = MesProBatchRecordSharedPageTitleRules.normalizeSharedTitle(firstNonBlankRowText(row));
                if (!title.isBlank()) {
                    return title;
                }
            }
        }
        return fallbackTitle;
    }

    private List<Integer> findTemplateHeaderIndexes(List<List<MesProBatchRecordParsedCell>> rows) {
        List<Integer> headerIndexes = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            MesProBatchRecordSharedPageTitleRules.SharedPageTitleType titleType =
                    MesProBatchRecordSharedPageTitleRules.detectTitleType(rows.get(index));
            if (MesProBatchRecordSharedPageTitleRules.shouldStartNewTemplate(titleType, !headerIndexes.isEmpty())) {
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

    private MesProBatchRecordParsedTable buildParsedTable(String title,
                                                          List<List<MesProBatchRecordParsedCell>> rows,
                                                          List<Integer> sourceColumnWidths) {
        int maxColumnCount = 0;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            int rowColumnCount = row.stream().mapToInt(MesProBatchRecordParsedCell::getColSpan).sum();
            maxColumnCount = Math.max(maxColumnCount, rowColumnCount);
        }
        List<Integer> columnWidths = shouldUseSourceVisualColumnWidths(rows, sourceColumnWidths, maxColumnCount)
                ? sourceColumnWidths
                : resolveSegmentColumnWidths(rows, maxColumnCount);
        if (!columnWidths.isEmpty()) {
            maxColumnCount = Math.max(maxColumnCount, columnWidths.size());
        }
        return MesProBatchRecordParsedTable.builder()
                .tableTitle(title)
                .rowCount(rows.size())
                .columnCount(maxColumnCount)
                .columnWidths(columnWidths == null ? List.of() : columnWidths)
                .rows(rows)
                .build();
    }

    private boolean shouldUseSourceVisualColumnWidths(List<List<MesProBatchRecordParsedCell>> rows,
                                                      List<Integer> sourceColumnWidths,
                                                      int maxColumnCount) {
        if (sourceColumnWidths == null || sourceColumnWidths.isEmpty() || sourceColumnWidths.size() <= maxColumnCount) {
            return false;
        }
        if (rows == null || rows.isEmpty()) {
            return false;
        }
        long denseRows = rows.stream()
                .filter(row -> row != null && row.size() >= Math.max(10, sourceColumnWidths.size() - 1))
                .count();
        boolean hasTallVisualSideHeader = rows.stream()
                .flatMap(List::stream)
                .anyMatch(cell -> cell != null
                        && Math.max(1, cell.getRowSpan()) >= 3
                        && Math.max(1, cell.getColSpan()) == 1
                        && normalizeCellText(cell.getText()).replace("\n", "").trim().length() >= 4);
        boolean hasProcessChecklistBand = rows.stream()
                .map(this::rowText)
                .anyMatch(text -> text.contains("检查要求")
                        && text.contains("操作人/日期")
                        && text.contains("复核人/日期"));
        boolean hasPostClearanceBand = rows.stream()
                .map(this::rowText)
                .anyMatch(text -> text.contains("生产后清场记录"));
        return denseRows >= 4 && hasTallVisualSideHeader && hasProcessChecklistBand && hasPostClearanceBand;
    }

    private String rowText(List<MesProBatchRecordParsedCell> row) {
        if (row == null || row.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (MesProBatchRecordParsedCell cell : row) {
            if (cell != null && cell.getText() != null) {
                builder.append(cell.getText());
            }
        }
        return builder.toString();
    }

    private List<Integer> resolveSegmentColumnWidths(List<List<MesProBatchRecordParsedCell>> rows, int maxColumnCount) {
        if (rows == null || rows.isEmpty() || maxColumnCount <= 0) {
            return List.of();
        }
        List<Integer> bestWidths = List.of();
        int bestScore = -1;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            int rowColumnCount = row.stream().mapToInt(cell -> Math.max(1, cell.getColSpan())).sum();
            if (rowColumnCount <= 0 || rowColumnCount > maxColumnCount) {
                continue;
            }
            int singleSpanCount = 0;
            for (MesProBatchRecordParsedCell cell : row) {
                if (Math.max(1, cell.getColSpan()) == 1) {
                    singleSpanCount++;
                }
            }
            int score = rowColumnCount * 100 + singleSpanCount;
            if (score > bestScore) {
                bestScore = score;
                bestWidths = expandRowToColumnWidths(row);
            }
        }
        return bestWidths;
    }

    private List<Integer> expandRowToColumnWidths(List<MesProBatchRecordParsedCell> row) {
        List<Integer> widths = new ArrayList<>();
        for (MesProBatchRecordParsedCell cell : row) {
            int colSpan = Math.max(1, cell.getColSpan());
            int width = Math.max(1, cell.getWidthPx());
            int baseWidth = Math.max(1, width / colSpan);
            int remainder = Math.max(0, width - baseWidth * colSpan);
            for (int offset = 0; offset < colSpan; offset++) {
                widths.add(baseWidth + (offset < remainder ? 1 : 0));
            }
        }
        return widths;
    }

    private List<Integer> resolveVisualColumnWidths(TableRow row) {
        List<Integer> widths = new ArrayList<>();
        for (int cellIndex = 0; cellIndex < row.numCells(); cellIndex++) {
            widths.add(toWidthUnits(row.getCell(cellIndex).getWidth()));
        }
        return widths;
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
        return MesProBatchRecordSharedPageTitleRules.normalizeSharedTitle(
                firstLine.replaceAll("\\s+", " ").trim());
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

    private int toWidthUnits(int twips) {
        if (twips <= 0) {
            return 1;
        }
        return Math.max(1, Math.round(twips / 15.0f));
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

    private String resolveBorderStyle(BorderCode borderCode) {
        if (borderCode == null || borderCode.isEmpty()) {
            return null;
        }
        int lineWidth = borderCode.getLineWidth();
        if (lineWidth >= 24) {
            return "thick";
        }
        if (lineWidth >= 12) {
            return "medium";
        }
        return "thin";
    }
}
