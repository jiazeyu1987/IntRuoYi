package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Component
public class MesProBatchRecordRouteBRecognizer implements MesProBatchRecordRouteRecognizer {

    public static final String ROUTE_KEY = MesProBatchRecordRecognitionRouteKeys.B;
    public static final int PILOT_TEMPLATE_TARGET = 15;

    private static final long DEFAULT_TIMEOUT_MS = 180_000L;
    private static final String PYTHON_SCRIPT = """
            import json
            import pathlib
            import sys

            try:
                import pythoncom
                import win32com.client
            except Exception as ex:
                print(f"route_b_prerequisite_missing:{ex}", file=sys.stderr)
                raise SystemExit(12)

            POINT_TO_PX = 96.0 / 72.0

            def normalize_text(value):
                if value is None:
                    return ""
                normalized = (
                    value.replace("\\x07", " ")
                    .replace("\\x08", " ")
                    .replace("\\r", "\\n")
                    .replace("\\x00", " ")
                    .strip()
                )
                while "\\n\\n\\n" in normalized:
                    normalized = normalized.replace("\\n\\n\\n", "\\n\\n")
                return normalized

            def first_line(value):
                if not value:
                    return ""
                for line in value.splitlines():
                    line = line.strip()
                    if line:
                        return " ".join(line.split())
                return " ".join(value.strip().split())

            def to_pixels(points_value, default_value):
                try:
                    numeric = float(points_value)
                except Exception:
                    numeric = 0.0
                if numeric <= 0:
                    return default_value
                return max(default_value, int(round(numeric * POINT_TO_PX)))

            def parse_table(table):
                rows_by_index = {}
                for cell_index in range(1, table.Range.Cells.Count + 1):
                    cell = table.Range.Cells(cell_index)
                    row_index = int(cell.RowIndex)
                    rows_by_index.setdefault(row_index, []).append({
                        "text": normalize_text(cell.Range.Text),
                        "columnIndex": int(cell.ColumnIndex),
                        "rowSpan": 1,
                        "widthPx": to_pixels(cell.Width, 60),
                        "heightPx": to_pixels(cell.Height, 24),
                    })

                logical_column_count = 1
                for row in rows_by_index.values():
                    if len(row) <= 1:
                        continue
                    positive_widths = [
                        float(cell.get("widthPx", 0))
                        for cell in row
                        if float(cell.get("widthPx", 0)) > 0
                    ]
                    baseline = min(positive_widths) if positive_widths else 0.0
                    if baseline <= 0:
                        logical_column_count = max(logical_column_count, len(row))
                        continue
                    row_column_count = 0
                    for cell in row:
                        basis = float(cell.get("widthPx", 0))
                        span = int(round(basis / baseline)) if basis > 0 else 1
                        row_column_count += max(1, span)
                    logical_column_count = max(logical_column_count, row_column_count)

                for row in rows_by_index.values():
                    if not row:
                        continue
                    if len(row) == 1:
                        row[0]["colSpan"] = logical_column_count
                        continue
                    positive_widths = [
                        float(cell.get("widthPx", 0))
                        for cell in row
                        if float(cell.get("widthPx", 0)) > 0
                    ]
                    baseline = min(positive_widths) if positive_widths else 0.0
                    if baseline <= 0:
                        for cell in row:
                            cell["colSpan"] = 1
                        continue
                    estimated_spans = []
                    for cell in row:
                        basis = float(cell.get("widthPx", 0))
                        span = int(round(basis / baseline)) if basis > 0 else 1
                        estimated_spans.append(max(1, span))
                    span_total = sum(estimated_spans)
                    if span_total <= 0:
                        estimated_spans = [1] * len(row)
                        span_total = len(row)
                    if span_total != logical_column_count:
                        estimated_spans[-1] = max(1, estimated_spans[-1] + (logical_column_count - span_total))
                    for index, cell in enumerate(row):
                        cell["colSpan"] = estimated_spans[index]

                ordered_rows = [rows_by_index[index] for index in sorted(rows_by_index.keys())]
                title = ""
                for row in ordered_rows:
                    for cell in row:
                        if cell["text"].strip():
                            title = first_line(cell["text"])
                            break
                    if title:
                        break
                if not title:
                    title = "Table"
                return {"title": title, "rows": ordered_rows}

            def main():
                source = pathlib.Path(sys.argv[1])
                output_path = pathlib.Path(sys.argv[2])
                if not source.exists():
                    print(f"route_b_source_missing:{source}", file=sys.stderr)
                    raise SystemExit(11)
                pythoncom.CoInitialize()
                word = None
                document = None
                try:
                    word = win32com.client.DispatchEx("Word.Application")
                    word.Visible = False
                    word.DisplayAlerts = 0
                    document = word.Documents.Open(str(source), ReadOnly=True, AddToRecentFiles=False)
                    payload = {"tables": [parse_table(document.Tables(index)) for index in range(1, document.Tables.Count + 1)]}
                    output_path.write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
                    print(f"route_b_output_written:{output_path}")
                finally:
                    if document is not None:
                        try:
                            document.Close(False)
                        except Exception:
                            pass
                    if word is not None:
                        try:
                            word.Quit()
                        except Exception:
                            pass
                    pythoncom.CoUninitialize()

            if __name__ == "__main__":
                main()
            """;

    private final String pythonCommand;
    private final Path pythonWorkingDirectory;
    private final long timeoutMs;

    public MesProBatchRecordRouteBRecognizer() {
        this("python", Path.of(System.getProperty("user.dir")), DEFAULT_TIMEOUT_MS);
    }

    MesProBatchRecordRouteBRecognizer(String pythonCommand, Path pythonWorkingDirectory, long timeoutMs) {
        this.pythonCommand = pythonCommand;
        this.pythonWorkingDirectory = pythonWorkingDirectory;
        this.timeoutMs = timeoutMs;
    }

    @Override
    public String routeKey() {
        return ROUTE_KEY;
    }

    @Override
    public List<MesProBatchRecordParsedTable> recognize(Path sourcePath, byte[] sourceBytes, String originalFileName) {
        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("mes-batch-record-route-b-");
            Path resolvedSourcePath = resolveSourcePath(sourcePath, sourceBytes, originalFileName, tempDir);
            Path scriptPath = tempDir.resolve("route-b-word-com.py");
            Path outputPath = tempDir.resolve("route-b-output.json");
            Files.writeString(scriptPath, PYTHON_SCRIPT, StandardCharsets.UTF_8);

            ProcessBuilder builder = new ProcessBuilder(
                    pythonCommand,
                    scriptPath.toString(),
                    resolvedSourcePath.toString(),
                    outputPath.toString()
            );
            builder.redirectErrorStream(true);
            if (pythonWorkingDirectory != null && Files.exists(pythonWorkingDirectory)) {
                builder.directory(pythonWorkingDirectory.toFile());
            }
            builder.environment().put("PYTHONIOENCODING", "utf-8");

            Process process;
            try {
                process = builder.start();
            } catch (IOException ex) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                        "route_b_python_process_start_failed:" + ex.getMessage());
            }

            boolean finished;
            try {
                finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                        "route_b_python_process_interrupted");
            }
            if (!finished) {
                process.destroyForcibly();
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                        "route_b_python_process_timeout");
            }

            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (process.exitValue() != 0) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                        "route_b_python_process_failed:" + output);
            }
            if (!Files.exists(outputPath) || Files.size(outputPath) == 0) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                        "route_b_python_output_file_missing:" + output);
            }

            RouteBResponse response = JsonUtils.parseObject(Files.readString(outputPath, StandardCharsets.UTF_8),
                    RouteBResponse.class);
            if (response == null || response.getTables() == null || response.getTables().isEmpty()) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                        "route_b_python_output_invalid");
            }

            List<MesProBatchRecordParsedTable> parsedTables = new ArrayList<>();
            for (RawTablePayload rawTable : response.getTables()) {
                parsedTables.addAll(splitTemplates(toParsedTable(rawTable)));
            }
            for (int index = 0; index < parsedTables.size(); index++) {
                parsedTables.get(index).setSourceTableIndex(index + 1);
            }
            return parsedTables;
        } catch (RuntimeException ex) {
            throw ex;
        } catch (IOException ex) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    "route_b_io_failed:" + ex.getMessage());
        } finally {
            cleanupTempDir(tempDir);
        }
    }

    private Path resolveSourcePath(Path sourcePath, byte[] sourceBytes, String originalFileName, Path tempDir) throws IOException {
        if (sourcePath != null && Files.exists(sourcePath)) {
            return sourcePath;
        }
        if (sourceBytes == null || sourceBytes.length == 0) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    "route_b_source_bytes_empty");
        }
        String fileName = normalizeFileName(originalFileName);
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".doc")) {
            fileName = MesProBatchRecordReportConstants.PILOT_FILE_NAME;
        }
        Path tempSourcePath = tempDir.resolve(fileName);
        Files.write(tempSourcePath, sourceBytes);
        return tempSourcePath;
    }

    private MesProBatchRecordParsedTable toParsedTable(RawTablePayload rawTable) {
        if (rawTable == null || rawTable.getRows() == null || rawTable.getRows().isEmpty()) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    "route_b_table_rows_empty");
        }
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        int maxColumnCount = 0;
        for (List<RawCellPayload> rawRow : rawTable.getRows()) {
            List<MesProBatchRecordParsedCell> row = new ArrayList<>();
            int rowColumnCount = 0;
            if (rawRow != null) {
                for (RawCellPayload rawCell : rawRow) {
                    if (rawCell == null) {
                        continue;
                    }
                    int colSpan = Math.max(1, rawCell.getColSpan());
                    row.add(MesProBatchRecordParsedCell.builder()
                            .text(StrUtil.blankToDefault(rawCell.getText(), ""))
                            .rowSpan(Math.max(1, rawCell.getRowSpan()))
                            .colSpan(colSpan)
                            .bold(rawCell.isBold())
                            .fontSize(Math.max(10, rawCell.getFontSize()))
                            .horizontalAlign(StrUtil.blankToDefault(rawCell.getHorizontalAlign(), "left"))
                            .verticalAlign(StrUtil.blankToDefault(rawCell.getVerticalAlign(), "middle"))
                            .widthPx(Math.max(60, rawCell.getWidthPx()))
                            .heightPx(Math.max(24, rawCell.getHeightPx()))
                            .build());
                    rowColumnCount += colSpan;
                }
            }
            rows.add(row);
            maxColumnCount = Math.max(maxColumnCount, rowColumnCount);
        }
        restoreSharedVerticalSideHeaders(rows, Math.max(1, maxColumnCount));
        String tableTitle = resolveRepresentativeTitle(
                extractTemplateTitle(StrUtil.blankToDefault(rawTable.getTitle(), "")), rows);
        if (tableTitle.isBlank()) {
            tableTitle = "Table";
        }
        return MesProBatchRecordParsedTable.builder()
                .tableTitle(tableTitle)
                .rowCount(rows.size())
                .columnCount(Math.max(1, maxColumnCount))
                .rows(rows)
                .build();
    }

    private void restoreSharedVerticalSideHeaders(List<List<MesProBatchRecordParsedCell>> rows, int columnCount) {
        if (rows == null || rows.size() < 3 || columnCount < 6) {
            return;
        }
        for (int rowIndex = 0; rowIndex < rows.size() - 1; rowIndex++) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            if (!looksLikeSharedVerticalBandAnchor(row, columnCount)) {
                continue;
            }
            MesProBatchRecordParsedCell sideHeader = row.get(0);
            int continuationCount = countSharedVerticalBandContinuations(rows, rowIndex + 1, columnCount);
            if (continuationCount < 2) {
                continue;
            }
            sideHeader.setRowSpan(Math.max(Math.max(1, sideHeader.getRowSpan()), 1 + continuationCount));
        }
    }

    private boolean looksLikeSharedVerticalBandAnchor(List<MesProBatchRecordParsedCell> row, int columnCount) {
        if (row == null || row.size() < 2) {
            return false;
        }
        MesProBatchRecordParsedCell sideHeader = row.get(0);
        String sideHeaderText = compactCellText(sideHeader);
        if (sideHeaderText.isBlank() || Math.max(1, sideHeader.getColSpan()) != 1) {
            return false;
        }
        int totalSpan = row.stream().mapToInt(cell -> Math.max(1, cell.getColSpan())).sum();
        if (totalSpan < columnCount - 1) {
            return false;
        }
        int sideWidth = Math.max(1, sideHeader.getWidthPx());
        int rowWidth = row.stream().mapToInt(cell -> Math.max(1, cell.getWidthPx())).sum();
        if (sideWidth > 180 || sideWidth * 4 > Math.max(rowWidth, sideWidth)) {
            return false;
        }
        if (row.size() == 2) {
            String bodyText = compactCellText(row.get(1));
            return bodyText.contains("\n") || bodyText.length() >= 16;
        }
        int repeatedShortLabelCount = 0;
        List<String> tokens = new ArrayList<>();
        for (int index = 1; index < row.size(); index++) {
            String token = compactCellText(row.get(index));
            if (token.isBlank() || token.length() > 10) {
                continue;
            }
            if (tokens.contains(token)) {
                repeatedShortLabelCount++;
            } else {
                tokens.add(token);
            }
        }
        return repeatedShortLabelCount >= 1;
    }

    private int countSharedVerticalBandContinuations(List<List<MesProBatchRecordParsedCell>> rows,
                                                     int startRowIndex,
                                                     int columnCount) {
        int continuationCount = 0;
        for (int rowIndex = startRowIndex; rowIndex < rows.size(); rowIndex++) {
            List<MesProBatchRecordParsedCell> row = rows.get(rowIndex);
            if (!looksLikeSharedVerticalBandContinuation(row, columnCount)) {
                break;
            }
            continuationCount++;
        }
        return continuationCount;
    }

    private boolean looksLikeSharedVerticalBandContinuation(List<MesProBatchRecordParsedCell> row, int columnCount) {
        if (row == null || row.isEmpty()) {
            return false;
        }
        MesProBatchRecordParsedCell firstCell = row.get(0);
        String firstText = compactCellText(firstCell);
        if (looksLikeSharedVerticalBandAnchor(row, columnCount)) {
            return false;
        }
        if (looksLikeIndependentSideHeader(firstCell, firstText)) {
            return false;
        }
        int totalSpan = row.stream().mapToInt(cell -> Math.max(1, cell.getColSpan())).sum();
        if (totalSpan < Math.max(3, columnCount - 3)) {
            return false;
        }
        return true;
    }

    private boolean looksLikeIndependentSideHeader(MesProBatchRecordParsedCell firstCell, String firstText) {
        if (firstCell == null || firstText.isBlank()) {
            return false;
        }
        if (Math.max(1, firstCell.getColSpan()) != 1) {
            return false;
        }
        if (firstCell.getWidthPx() > 180) {
            return false;
        }
        return firstText.endsWith("记录")
                || firstText.endsWith("信息")
                || firstText.endsWith("汇总")
                || firstText.contains("工序");
    }

    private String compactCellText(MesProBatchRecordParsedCell cell) {
        if (cell == null || cell.getText() == null) {
            return "";
        }
        return cell.getText().replace('\r', '\n').trim();
    }

    private List<MesProBatchRecordParsedTable> splitTemplates(MesProBatchRecordParsedTable parsedTable) {
        List<Integer> headerIndexes = findTemplateHeaderIndexes(parsedTable.getRows());
        if (headerIndexes.isEmpty() || (headerIndexes.size() == 1 && headerIndexes.get(0) == 0)) {
            if (shouldPreserveFullLeadingShortTitleTable(parsedTable.getRows())) {
                String leadingTitle = resolveLeadingSharedTitle(parsedTable.getTableTitle(), parsedTable.getRows());
                return List.of(buildParsedTable(leadingTitle,
                        copyRows(parsedTable.getRows(), 0, parsedTable.getRows().size())));
            }
            List<List<MesProBatchRecordParsedCell>> representativeRows =
                    MesProBatchRecordSharedPageTitleRules.resolveRepresentativeRows(parsedTable.getRows());
            String representativeTitle = MesProBatchRecordSharedPageTitleRules.resolveRepresentativeTitle(
                    parsedTable.getTableTitle(), representativeRows);
            return List.of(buildParsedTable(representativeTitle, representativeRows));
        }
        List<MesProBatchRecordParsedTable> templates = new ArrayList<>();
        for (int index = 0; index < headerIndexes.size(); index++) {
            int titleRowIndex = headerIndexes.get(index);
            int segmentStart = index == 0 ? 0 : titleRowIndex;
            int segmentEnd = index + 1 < headerIndexes.size() ? headerIndexes.get(index + 1) : parsedTable.getRows().size();
            List<List<MesProBatchRecordParsedCell>> segmentRows = copyRows(parsedTable.getRows(), segmentStart, segmentEnd);
            String title = MesProBatchRecordSharedPageTitleRules.normalizeSharedTitle(
                    firstNonBlankRowText(parsedTable.getRows().get(titleRowIndex)));
            templates.add(buildParsedTable(title, segmentRows));
        }
        return templates;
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

    boolean isGenericTemplateHeaderRow(List<MesProBatchRecordParsedCell> row) {
        return MesProBatchRecordSharedPageTitleRules.isSharedPageTitleRow(row);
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
                .columnCount(Math.max(1, maxColumnCount))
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
        return MesProBatchRecordSharedPageTitleRules.normalizeSharedTitle(
                firstLine.replaceAll("\\s+", " ").trim());
    }

    String resolveRepresentativeTitle(String fallbackTitle, List<List<MesProBatchRecordParsedCell>> rows) {
        return MesProBatchRecordSharedPageTitleRules.resolveRepresentativeTitle(
                extractTemplateTitle(fallbackTitle), rows);
    }

    private String normalizeFileName(String originalFileName) {
        String fileName = StrUtil.blankToDefault(originalFileName, "");
        if (StrUtil.isBlank(fileName)) {
            return MesProBatchRecordReportConstants.PILOT_FILE_NAME;
        }
        try {
            return Path.of(fileName).getFileName().toString();
        } catch (InvalidPathException ignored) {
            return fileName;
        }
    }

    private void cleanupTempDir(Path tempDir) {
        if (tempDir == null || Files.notExists(tempDir)) {
            return;
        }
        try (var stream = Files.walk(tempDir)) {
            stream.sorted((left, right) -> right.getNameCount() - left.getNameCount())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                            // keep primary failure visible
                        }
                    });
        } catch (IOException ignored) {
            // keep primary failure visible
        }
    }

    @Data
    static class RouteBResponse {
        private List<RawTablePayload> tables;
    }

    @Data
    static class RawTablePayload {
        private String title;
        private List<List<RawCellPayload>> rows;
    }

    @Data
    static class RawCellPayload {
        private String text;
        private int rowSpan;
        private int colSpan;
        private boolean bold;
        private int fontSize;
        private String horizontalAlign;
        private String verticalAlign;
        private int widthPx;
        private int heightPx;
    }
}
