package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

@Component
@Slf4j
public class MesProBatchRecordCodexCliImageParser implements MesProBatchRecordImageParser {

    private static final List<String> SUPPORTED_EXTENSIONS = List.of(".png", ".jpg", ".jpeg", ".bmp");
    private static final String IMAGE_SCHEMA = """
            {
              "type": "object",
              "properties": {
                "confidence": { "type": "number" },
                "issues": {
                  "type": "array",
                  "items": { "type": "string" }
                },
                "tables": {
                  "type": "array",
                  "items": {
                    "type": "object",
                    "properties": {
                      "title": { "type": "string" },
                      "templateName": { "type": "string" },
                      "productName": { "type": "string" },
                      "rows": {
                        "type": "array",
                        "items": {
                          "type": "object",
                          "properties": {
                            "cells": {
                              "type": "array",
                              "items": {
                                "type": "object",
                                "properties": {
                                  "text": { "type": "string" },
                                  "rowSpan": { "type": "integer", "minimum": 1 },
                                  "colSpan": { "type": "integer", "minimum": 1 }
                                },
                                "required": ["text", "rowSpan", "colSpan"],
                                "additionalProperties": false
                              }
                            }
                          },
                          "required": ["cells"],
                          "additionalProperties": false
                        }
                      }
                    },
                    "required": ["title", "templateName", "productName", "rows"],
                    "additionalProperties": false
                  }
                }
              },
              "required": ["confidence", "issues", "tables"],
              "additionalProperties": false
            }
            """;
    private static final String PROMPT = """
            你正在把一张电子批记录图片识别成系统报表表格。
            只返回符合 schema 的 JSON，不要输出解释。

            规则：
            1. tables 按图片从上到下排序。
            2. 每个 table 的 title 使用该区域最明显的表标题。
            3. templateName 与 title 保持一致。
            4. productName 能确认就填，不能确认就输出空字符串。
            5. rows 按从上到下排列，cells 按从左到右排列。
            6. cell.text 保留图片中能确认的原文；不能确认时输出空字符串，不要猜测。
            7. rowSpan 和 colSpan 至少为 1；遇到明显合并单元格时要体现出来。
            8. confidence 输出 0 到 1 之间的小数。
            9. issues 列出不确定点；没有不确定点时返回空数组。
            """;
    private static final double DEFAULT_MIN_CONFIDENCE = 0.60D;
    private static final long DEFAULT_TIMEOUT_MS = 240000L;

    @Value("${yudao.mes.batch-record-report.image.codex-command:}")
    private String codexCommand;
    @Value("${yudao.mes.batch-record-report.image.codex-model:}")
    private String codexModel;
    @Value("${yudao.mes.batch-record-report.image.codex-timeout-ms:" + DEFAULT_TIMEOUT_MS + "}")
    private long timeoutMs;
    @Value("${yudao.mes.batch-record-report.image.min-confidence:" + DEFAULT_MIN_CONFIDENCE + "}")
    private double minConfidence;

    @Override
    public List<MesProBatchRecordParsedTable> parse(String originalFileName, byte[] bytes) {
        String extension = normalizeExtension(originalFileName);
        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("mes-batch-record-image-");
            Path imagePath = tempDir.resolve("source" + extension);
            Path schemaPath = tempDir.resolve("schema.json");
            Files.write(imagePath, bytes);
            Files.writeString(schemaPath, IMAGE_SCHEMA, StandardCharsets.UTF_8);

            ProcessBuilder processBuilder = new ProcessBuilder(buildCommand(imagePath, schemaPath));
            processBuilder.redirectErrorStream(true);
            processBuilder.directory(tempDir.toFile());
            Process process = processBuilder.start();
            closeStdin(process);
            String stdout = readStdout(process);

            boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_CODEX_TIMEOUT);
            }
            if (process.exitValue() != 0) {
                log.warn("Codex CLI image parse failed, exitCode={}, stdout={}", process.exitValue(), trimForLog(stdout));
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_PARSE_FAILED,
                        "codex_exit_" + process.exitValue());
            }

            CodexImageResponse response = extractStructuredResponse(stdout);
            if (response.getConfidence() < minConfidence) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_CONFIDENCE_LOW,
                        response.getConfidence());
            }
            if (response.getTables() == null || response.getTables().isEmpty()) {
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID);
            }
            return toParsedTables(response);
        } catch (IOException ex) {
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_PARSE_FAILED,
                    ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_CODEX_TIMEOUT);
        } finally {
            cleanupTempDir(tempDir);
        }
    }

    private List<String> buildCommand(Path imagePath, Path schemaPath) {
        List<String> command = new ArrayList<>();
        command.add(resolveCodexCommand());
        command.add("exec");
        command.add("--json");
        command.add("--skip-git-repo-check");
        command.add("--dangerously-bypass-approvals-and-sandbox");
        command.add("-i");
        command.add(imagePath.toString());
        command.add("--output-schema");
        command.add(schemaPath.toString());
        if (StrUtil.isNotBlank(codexModel)) {
            command.add("-m");
            command.add(codexModel);
        }
        command.add(PROMPT);
        return command;
    }

    private String resolveCodexCommand() {
        if (StrUtil.isNotBlank(codexCommand)) {
            return codexCommand;
        }
        String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return osName.contains("win") ? "codex.cmd" : "codex";
    }

    private String normalizeExtension(String originalFileName) {
        String fileName = Objects.toString(originalFileName, "").trim().toLowerCase(Locale.ROOT);
        for (String extension : SUPPORTED_EXTENSIONS) {
            if (fileName.endsWith(extension)) {
                return extension;
            }
        }
        throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_FILE_EXTENSION_INVALID);
    }

    private String readStdout(Process process) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append(System.lineSeparator());
            }
            return builder.toString();
        }
    }

    private CodexImageResponse extractStructuredResponse(String stdout) {
        String structuredText = null;
        for (String line : stdout.split("\\R")) {
            JsonNode node = JsonUtils.parseObjectQuietly(line, JsonNode.class);
            if (node == null || !"item.completed".equals(node.path("type").asText())) {
                continue;
            }
            JsonNode itemNode = node.path("item");
            if (!"agent_message".equals(itemNode.path("type").asText())) {
                continue;
            }
            structuredText = itemNode.path("text").asText(null);
        }
        if (StrUtil.isBlank(structuredText)) {
            log.warn("Codex CLI image parse missing structured item.completed output: {}", trimForLog(stdout));
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID);
        }
        CodexImageResponse response = JsonUtils.parseObjectQuietly(structuredText, CodexImageResponse.class);
        if (response == null) {
            log.warn("Codex CLI image parse output is not valid JSON payload: {}", structuredText);
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID);
        }
        return response;
    }

    private List<MesProBatchRecordParsedTable> toParsedTables(CodexImageResponse response) {
        List<MesProBatchRecordParsedTable> tables = new ArrayList<>();
        int tableIndex = 1;
        for (CodexTable table : response.getTables()) {
            List<List<MesProBatchRecordParsedCell>> rows = new ArrayList<>();
            int maxColumnCount = 0;
            for (CodexRow row : table.getRows()) {
                List<MesProBatchRecordParsedCell> cells = new ArrayList<>();
                int columnCount = 0;
                for (CodexCell cell : row.getCells()) {
                    int rowSpan = cell.getRowSpan() == null || cell.getRowSpan() < 1 ? 1 : cell.getRowSpan();
                    int colSpan = cell.getColSpan() == null || cell.getColSpan() < 1 ? 1 : cell.getColSpan();
                    cells.add(MesProBatchRecordParsedCell.builder()
                            .text(StrUtil.blankToDefault(cell.getText(), ""))
                            .rowSpan(rowSpan)
                            .colSpan(colSpan)
                            .build());
                    columnCount += colSpan;
                }
                maxColumnCount = Math.max(maxColumnCount, columnCount);
                rows.add(cells);
            }
            tables.add(MesProBatchRecordParsedTable.builder()
                    .sourceTableIndex(tableIndex++)
                    .tableTitle(StrUtil.blankToDefault(table.getTitle(), table.getTemplateName()))
                    .rowCount(rows.size())
                    .columnCount(maxColumnCount)
                    .rows(rows)
                    .build());
        }
        return tables;
    }

    private void cleanupTempDir(Path tempDir) {
        if (tempDir == null) {
            return;
        }
        try (var stream = Files.list(tempDir)) {
            stream.forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ex) {
                    log.warn("Failed to delete temporary image parse file {}", path, ex);
                }
            });
            Files.deleteIfExists(tempDir);
        } catch (IOException ex) {
            log.warn("Failed to delete temporary image parse directory {}", tempDir, ex);
        }
    }

    private String trimForLog(String stdout) {
        return StrUtil.maxLength(StrUtil.blankToDefault(stdout, ""), 4000);
    }

    private void closeStdin(Process process) throws IOException {
        try (OutputStream outputStream = process.getOutputStream()) {
            outputStream.flush();
        }
    }

    @Data
    public static class CodexImageResponse {
        private double confidence;
        private List<String> issues;
        private List<CodexTable> tables;
    }

    @Data
    public static class CodexTable {
        private String title;
        private String templateName;
        private String productName;
        private List<CodexRow> rows;
    }

    @Data
    public static class CodexRow {
        private List<CodexCell> cells;
    }

    @Data
    public static class CodexCell {
        private String text;
        private Integer rowSpan;
        private Integer colSpan;
    }
}
