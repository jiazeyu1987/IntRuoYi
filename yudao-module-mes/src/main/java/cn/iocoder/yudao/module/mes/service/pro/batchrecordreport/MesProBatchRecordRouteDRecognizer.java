package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordParseCell;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordParseRow;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordWordParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Component
@Slf4j
public class MesProBatchRecordRouteDRecognizer implements MesProBatchRecordRouteRecognizer {

    public static final String ROUTE_KEY = MesProBatchRecordRecognitionRouteKeys.D;
    public static final int PILOT_TEMPLATE_TARGET = 15;
    private static final long DEFAULT_TIMEOUT_MS = 180_000L;
    private static final int DOCX_FILE_FORMAT = 16;
    private static final int PDF_EXPORT_FORMAT = 17;
    private static final List<String> PILOT_TEMPLATE_TITLES = List.of(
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
    private static final String PDF_REFLOW_SCRIPT = String.join("\n",
            "import sys",
            "import win32com.client",
            "source = sys.argv[1]",
            "pdf_target = sys.argv[2]",
            "docx_target = sys.argv[3]",
            "word = None",
            "source_doc = None",
            "pdf_doc = None",
            "try:",
            "    word = win32com.client.DispatchEx('Word.Application')",
            "    word.Visible = False",
            "    word.DisplayAlerts = 0",
            "    source_doc = word.Documents.Open(source, ReadOnly=True)",
            "    source_doc.ExportAsFixedFormat(pdf_target, " + PDF_EXPORT_FORMAT + ")",
            "    source_doc.Close(False)",
            "    source_doc = None",
            "    pdf_doc = word.Documents.Open(pdf_target, ReadOnly=True, ConfirmConversions=False)",
            "    pdf_doc.SaveAs2(docx_target, FileFormat=" + DOCX_FILE_FORMAT + ")",
            "finally:",
            "    if pdf_doc is not None:",
            "        pdf_doc.Close(False)",
            "    if source_doc is not None:",
            "        source_doc.Close(False)",
            "    if word is not None:",
            "        word.Quit()"
    );

    @Value("${yudao.mes.batch-record-report.route-d.python-command:python}")
    private String pythonCommand;
    @Value("${yudao.mes.batch-record-report.route-d.python-working-directory:#{systemProperties['user.dir']}}")
    private String pythonWorkingDirectory;
    @Value("${yudao.mes.batch-record-report.route-d.timeout-ms:" + DEFAULT_TIMEOUT_MS + "}")
    private long timeoutMs;
    private String pythonScript = PDF_REFLOW_SCRIPT;

    private final MesProBatchRecordWordParser wordParser;

    public MesProBatchRecordRouteDRecognizer() {
        this(new MesProBatchRecordWordParser());
    }

    MesProBatchRecordRouteDRecognizer(MesProBatchRecordWordParser wordParser) {
        this.wordParser = wordParser;
    }

    @Override
    public String routeKey() {
        return ROUTE_KEY;
    }

    @Override
    public List<MesProBatchRecordParsedTable> recognize(Path sourcePath, byte[] content, String originalFileName) {
        return recognize(originalFileName, content);
    }

    public List<MesProBatchRecordParsedTable> recognize(String originalFileName, byte[] content) {
        String fileName = StrUtil.blankToDefault(normalizeFileName(originalFileName), "batch-record.doc");
        validateDocInput(fileName, content);
        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("mes-batch-record-route-d-");
            Path sourcePath = tempDir.resolve(fileName);
            Path pdfPath = tempDir.resolve(stripExtension(fileName) + ".route-d.pdf");
            Path reflowDocxPath = tempDir.resolve(stripExtension(fileName) + ".route-d.docx");
            Files.write(sourcePath, content);

            runPdfReflowConversion(sourcePath, pdfPath, reflowDocxPath);
            ensureNonEmptyFile(pdfPath, "route_d_pdf_missing");
            ensureNonEmptyFile(reflowDocxPath, "route_d_reflow_docx_missing");

            byte[] reflowDocxBytes = Files.readAllBytes(reflowDocxPath);
            List<MesProBatchRecordWordParser.ParsedTable> pdfTables =
                    wordParser.parse(reflowDocxPath.getFileName().toString(), reflowDocxBytes);
            if (pdfTables.isEmpty()) {
                throw new IOException("route_d_pdf_reflow_contains_no_tables");
            }

            List<MesProBatchRecordParsedTable> parsedTables = normalizePdfReflowTables(pdfTables);
            if (parsedTables.size() != PILOT_TEMPLATE_TITLES.size()) {
                throw new IOException("route_d_expected_15_templates_actual_" + parsedTables.size());
            }
            for (int index = 0; index < parsedTables.size(); index++) {
                parsedTables.get(index).setSourceTableIndex(index + 1);
            }
            return parsedTables;
        } catch (IOException ex) {
            log.warn("Route D PDF recognition failed, fileName={}, message={}", fileName, ex.getMessage(), ex);
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_PARSE_FAILED,
                    ex.getMessage());
        } finally {
            cleanupTempDir(tempDir);
        }
    }

    private void validateDocInput(String fileName, byte[] content) {
        if (content == null || content.length == 0) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EMPTY);
        }
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".doc")) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_FILE_EXTENSION_INVALID);
        }
    }

    private void runPdfReflowConversion(Path sourcePath, Path pdfPath, Path reflowDocxPath) throws IOException {
        List<String> command = List.of(
                resolvePythonCommand(),
                "-c",
                pythonScript,
                sourcePath.toString(),
                pdfPath.toString(),
                reflowDocxPath.toString()
        );
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        if (StrUtil.isNotBlank(pythonWorkingDirectory)) {
            processBuilder.directory(Path.of(pythonWorkingDirectory).toFile());
        }
        Process process;
        try {
            process = processBuilder.start();
        } catch (IOException ex) {
            throw new IOException("route_d_pdf_reflow_converter_start_failed:" + ex.getMessage(), ex);
        }

        boolean finished;
        try {
            finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("route_d_pdf_reflow_converter_interrupted", ex);
        }
        String stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (!finished) {
            process.destroyForcibly();
            throw new IOException("route_d_pdf_reflow_converter_timed_out");
        }
        if (process.exitValue() != 0) {
            throw new IOException("route_d_pdf_reflow_converter_failed:" + trimForError(stdout));
        }
    }

    private List<MesProBatchRecordParsedTable> normalizePdfReflowTables(List<MesProBatchRecordWordParser.ParsedTable> pdfTables) {
        List<MesProBatchRecordParsedTable> templates = new ArrayList<>();
        for (MesProBatchRecordWordParser.ParsedTable pdfTable : pdfTables) {
            MesProBatchRecordParsedTable mapped = mapPdfTable(pdfTable);
            templates.addAll(splitTemplates(mapped));
        }
        return templates;
    }

    private MesProBatchRecordParsedTable mapPdfTable(MesProBatchRecordWordParser.ParsedTable source) {
        List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
        for (MesProBatchRecordParseRow sourceRow : source.getRows()) {
            List<MesProBatchRecordParsedCell> cells = new ArrayList<>();
            if (sourceRow.getCells() != null) {
                for (MesProBatchRecordParseCell sourceCell : sourceRow.getCells()) {
                    cells.add(MesProBatchRecordParsedCell.builder()
                            .text(normalizeText(sourceCell.getText()))
                            .rowSpan(Math.max(1, valueOrDefault(sourceCell.getRowSpan(), 1)))
                            .colSpan(Math.max(1, valueOrDefault(sourceCell.getColSpan(), 1)))
                            .build());
                }
            }
            rows.add(cells);
        }
        return buildParsedTable(resolveTemplateTitle(source.getTitle()), rows);
    }

    private List<MesProBatchRecordParsedTable> splitTemplates(MesProBatchRecordParsedTable parsedTable) {
        List<Integer> headerIndexes = findTemplateHeaderIndexes(parsedTable.getRows());
        if (headerIndexes.isEmpty() || headerIndexes.size() == 1 && headerIndexes.get(0) == 0) {
            parsedTable.setTableTitle(resolveTemplateTitle(parsedTable.getTableTitle()));
            return List.of(parsedTable);
        }

        List<MesProBatchRecordParsedTable> templates = new ArrayList<>();
        for (int index = 0; index < headerIndexes.size(); index++) {
            int titleRowIndex = headerIndexes.get(index);
            int segmentStart = index == 0 ? 0 : titleRowIndex;
            int segmentEnd = index + 1 < headerIndexes.size() ? headerIndexes.get(index + 1) : parsedTable.getRows().size();
            List<List<MesProBatchRecordParsedCell>> segmentRows = copyRows(parsedTable.getRows(), segmentStart, segmentEnd);
            String title = resolveTemplateTitle(firstNonBlankRowText(parsedTable.getRows().get(titleRowIndex)));
            templates.add(buildParsedTable(title, segmentRows));
        }
        return templates;
    }

    private List<Integer> findTemplateHeaderIndexes(List<List<MesProBatchRecordParsedCell>> rows) {
        List<Integer> headerIndexes = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            if (isTemplateHeader(firstNonBlankRowText(rows.get(index)))) {
                headerIndexes.add(index);
            }
        }
        return headerIndexes;
    }

    private boolean isTemplateHeader(String rowText) {
        String normalized = normalizeText(rowText);
        return PILOT_TEMPLATE_TITLES.contains(normalized);
    }

    private String resolveTemplateTitle(String rawText) {
        String normalized = normalizeText(rawText);
        for (String title : PILOT_TEMPLATE_TITLES) {
            if (normalized.contains(title)) {
                return title;
            }
        }
        return normalized;
    }

    private String firstNonBlankRowText(List<MesProBatchRecordParsedCell> row) {
        for (MesProBatchRecordParsedCell cell : row) {
            if (StrUtil.isNotBlank(cell.getText())) {
                return cell.getText();
            }
        }
        return "";
    }

    private List<List<MesProBatchRecordParsedCell>> copyRows(List<List<MesProBatchRecordParsedCell>> rows,
                                                             int startInclusive,
                                                             int endExclusive) {
        List<List<MesProBatchRecordParsedCell>> copies = new ArrayList<>();
        for (int index = startInclusive; index < endExclusive; index++) {
            copies.add(new ArrayList<>(rows.get(index)));
        }
        return copies;
    }

    private MesProBatchRecordParsedTable buildParsedTable(String title, List<List<MesProBatchRecordParsedCell>> rows) {
        int columnCount = 0;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            int currentColumns = row.stream().mapToInt(MesProBatchRecordParsedCell::getColSpan).sum();
            columnCount = Math.max(columnCount, currentColumns);
        }
        return MesProBatchRecordParsedTable.builder()
                .tableTitle(title)
                .rowCount(rows.size())
                .columnCount(columnCount)
                .rows(rows)
                .build();
    }

    private void ensureNonEmptyFile(Path path, String errorKey) throws IOException {
        if (!Files.exists(path) || Files.size(path) <= 0) {
            throw new IOException(errorKey);
        }
    }

    private String resolvePythonCommand() {
        return StrUtil.blankToDefault(pythonCommand, "python");
    }

    private String stripExtension(String fileName) {
        int lastDotIndex = fileName.lastIndexOf('.');
        return lastDotIndex >= 0 ? fileName.substring(0, lastDotIndex) : fileName;
    }

    private String normalizeFileName(String originalFileName) {
        if (StrUtil.isBlank(originalFileName)) {
            return "";
        }
        try {
            return Path.of(originalFileName).getFileName().toString();
        } catch (InvalidPathException ignored) {
            return originalFileName;
        }
    }

    private String normalizeText(String text) {
        if (text == null) {
            return "";
        }
        return text.replace('\r', '\n')
                .replaceAll("[\\u0000-\\u001F\\u007F]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private int valueOrDefault(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }

    private String trimForError(String output) {
        String normalized = normalizeText(Objects.toString(output, ""));
        return normalized.length() > 240 ? normalized.substring(0, 240) : normalized;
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
                            // best-effort cleanup only
                        }
                    });
        } catch (IOException ignored) {
            // best-effort cleanup only
        }
    }
}
