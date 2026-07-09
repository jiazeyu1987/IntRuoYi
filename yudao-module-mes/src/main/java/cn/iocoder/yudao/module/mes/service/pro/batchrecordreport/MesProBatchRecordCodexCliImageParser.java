package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import com.fasterxml.jackson.annotation.JsonProperty;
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
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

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
            2. 每个 table 的 title 使用该区域最明显的表格标题。
            3. templateName 与 title 保持一致。
            4. productName 能确认就填写，不能确认就输出空字符串。
            5. rows 按从上到下排列，cells 按从左到右排列。
            6. cell.text 保留图片中能确认的原文；不能确认时输出空字符串，不要猜测。
            7. rowSpan 和 colSpan 至少为 1；遇到明显合并单元格时要体现出来。
            8. confidence 输出 0 到 1 之间的小数。
            9. issues 列出不确定点；没有不确定点时返回空数组。
            10. 不要把表格最右侧外边框、页面边距或无文字空白竖线识别成额外单元格。
            """;
    private static final double DEFAULT_MIN_CONFIDENCE = 0.60D;
    private static final long DEFAULT_TIMEOUT_MS = 600000L;
    private static final long STDOUT_DRAIN_TIMEOUT_MS = 10000L;

    @Value("${yudao.mes.batch-record-report.image.codex-command:}")
    private String codexCommand;
    @Value("${yudao.mes.batch-record-report.image.codex-model:}")
    private String codexModel;
    @Value("${yudao.mes.batch-record-report.image.codex-reasoning-effort:minimal}")
    private String codexReasoningEffort;
    @Value("${yudao.mes.batch-record-report.image.codex-working-directory:}")
    private String codexWorkingDirectory;
    @Value("${yudao.mes.batch-record-report.image.codex-timeout-ms:" + DEFAULT_TIMEOUT_MS + "}")
    private long timeoutMs;
    @Value("${yudao.mes.batch-record-report.image.min-confidence:" + DEFAULT_MIN_CONFIDENCE + "}")
    private double minConfidence;

    @Override
    public List<MesProBatchRecordParsedTable> parse(String originalFileName, byte[] bytes) {
        String extension = normalizeExtension(originalFileName);
        String fileName = Objects.toString(originalFileName, "").trim();
        long startNanos = System.nanoTime();
        Path tempDir = null;
        ExecutorService stdoutExecutor = Executors.newSingleThreadExecutor();
        try {
            tempDir = Files.createTempDirectory("mes-batch-record-image-");
            Path imagePath = tempDir.resolve("source" + extension);
            Path schemaPath = tempDir.resolve("schema.json");
            Files.write(imagePath, bytes);
            Files.writeString(schemaPath, IMAGE_SCHEMA, StandardCharsets.UTF_8);

            List<String> command = buildCommand(imagePath, schemaPath);
            log.info("Batch record image recognition started, fileName={}, sizeBytes={}, timeoutMs={}, model={}, codexWorkDir={}, tempDir={}",
                    fileName, bytes.length, timeoutMs, StrUtil.blankToDefault(codexModel, "<default>"),
                    StrUtil.blankToDefault(codexWorkingDirectory, "<unset>"), tempDir);

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(true);
            processBuilder.directory(tempDir.toFile());
            Process process = processBuilder.start();
            closeStdin(process);

            long pid = process.pid();
            log.info("Batch record image recognition process started, fileName={}, pid={}, command={}",
                    fileName, pid, buildCommandSummary(command));
            Future<String> stdoutFuture = stdoutExecutor.submit(() -> readStdout(process));

            boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            long elapsedMs = elapsedMs(startNanos);
            if (!finished) {
                process.destroyForcibly();
                String stdoutPreview = tryGetStdout(stdoutFuture);
                log.warn("Batch record image recognition timed out, fileName={}, pid={}, timeoutMs={}, elapsedMs={}, stdoutPreview={}",
                        fileName, pid, timeoutMs, elapsedMs, trimForLog(stdoutPreview));
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_CODEX_TIMEOUT);
            }

            String stdout = getStdout(stdoutFuture, remainingTimeoutMs(startNanos));
            int exitCode = process.exitValue();
            log.info("Batch record image recognition process finished, fileName={}, pid={}, exitCode={}, elapsedMs={}, stdoutChars={}",
                    fileName, pid, exitCode, elapsedMs, stdout.length());
            if (exitCode != 0) {
                log.warn("Codex CLI image parse failed, fileName={}, pid={}, exitCode={}, stdoutPreview={}",
                        fileName, pid, exitCode, trimForLog(stdout));
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_PARSE_FAILED,
                        "codex_exit_" + exitCode);
            }

            CodexImageResponse response = extractStructuredResponse(stdout);
            if (response.getConfidence() < minConfidence) {
                log.warn("Batch record image recognition confidence too low, fileName={}, confidence={}, minConfidence={}, issueCount={}",
                        fileName, response.getConfidence(), minConfidence, sizeOf(response.getIssues()));
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_CONFIDENCE_LOW,
                        response.getConfidence());
            }
            if (response.getTables() == null || response.getTables().isEmpty()) {
                log.warn("Batch record image recognition returned no tables, fileName={}, stdoutPreview={}",
                        fileName, trimForLog(stdout));
                throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID);
            }

            List<MesProBatchRecordParsedTable> tables = toParsedTables(response);
            log.info("Batch record image recognition parsed structured output, fileName={}, confidence={}, issueCount={}, tableCount={}, elapsedMs={}",
                    fileName, response.getConfidence(), sizeOf(response.getIssues()), tables.size(), elapsedMs(startNanos));
            return tables;
        } catch (IOException ex) {
            log.warn("Batch record image recognition I/O failed, fileName={}, message={}", fileName, ex.getMessage(), ex);
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_PARSE_FAILED,
                    ex.getMessage());
        } catch (TimeoutException ex) {
            log.warn("Batch record image recognition stdout wait timed out, fileName={}, timeoutMs={}, elapsedMs={}",
                    fileName, timeoutMs, elapsedMs(startNanos), ex);
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_CODEX_TIMEOUT);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Batch record image recognition interrupted, fileName={}", fileName, ex);
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_CODEX_TIMEOUT);
        } finally {
            stdoutExecutor.shutdownNow();
            cleanupTempDir(tempDir);
        }
    }

    private List<String> buildCommand(Path imagePath, Path schemaPath) {
        List<String> command = new ArrayList<>();
        command.add(resolveCodexCommand());
        command.add("exec");
        command.add("--json");
        command.add("--ephemeral");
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
        if (StrUtil.isNotBlank(codexReasoningEffort)) {
            command.add("-c");
            command.add("model_reasoning_effort=\"" + codexReasoningEffort.trim() + "\"");
        }
        if (StrUtil.isNotBlank(codexWorkingDirectory)) {
            command.add("-C");
            command.add(codexWorkingDirectory.trim());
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
            log.warn("Codex CLI image parse missing structured item.completed output, stdoutPreview={}", trimForLog(stdout));
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID);
        }
        CodexImageResponse response = parseStructuredJsonPayload(structuredText);
        if (response == null) {
            log.warn("Codex CLI image parse output is not valid JSON payload, payloadPreview={}",
                    trimForLog(structuredText));
            throw exception(MesProBatchRecordReportErrorCodeConstants.PRO_BATCH_RECORD_REPORT_IMAGE_OUTPUT_INVALID);
        }
        return response;
    }

    private CodexImageResponse parseStructuredJsonPayload(String structuredText) {
        CodexImageResponse directResponse = JsonUtils.parseObjectQuietly(structuredText, CodexImageResponse.class);
        if (isValidStructuredResponse(directResponse)) {
            return directResponse;
        }
        CodexImageResponse domainResponse = parseLossReportDomainPayload(structuredText);
        if (domainResponse != null) {
            return domainResponse;
        }
        CodexImageResponse semanticResponse = parseLossReportSemanticPayload(structuredText);
        if (semanticResponse != null) {
            return semanticResponse;
        }
        CodexImageResponse chineseResponse = parseLossReportChinesePayload(structuredText);
        if (chineseResponse != null) {
            return chineseResponse;
        }
        for (String candidate : extractBalancedJsonObjectCandidates(structuredText)) {
            CodexImageResponse response = JsonUtils.parseObjectQuietly(candidate, CodexImageResponse.class);
            if (isValidStructuredResponse(response)) {
                return response;
            }
            CodexImageResponse candidateDomainResponse = parseLossReportDomainPayload(candidate);
            if (candidateDomainResponse != null) {
                return candidateDomainResponse;
            }
            CodexImageResponse candidateSemanticResponse = parseLossReportSemanticPayload(candidate);
            if (candidateSemanticResponse != null) {
                return candidateSemanticResponse;
            }
            CodexImageResponse candidateChineseResponse = parseLossReportChinesePayload(candidate);
            if (candidateChineseResponse != null) {
                return candidateChineseResponse;
            }
        }
        CodexImageResponse markdownResponse = parseLossReportMarkdownPayload(structuredText);
        if (markdownResponse != null) {
            return markdownResponse;
        }
        return null;
    }

    private boolean isValidStructuredResponse(CodexImageResponse response) {
        return response != null && response.getTables() != null && !response.getTables().isEmpty();
    }

    private CodexImageResponse parseLossReportDomainPayload(String structuredText) {
        LossReportDomainResponse domainResponse =
                JsonUtils.parseObjectQuietly(structuredText, LossReportDomainResponse.class);
        if (domainResponse == null || !domainResponse.hasLossReportShape()) {
            return null;
        }
        return buildLossReportResponse(domainResponse, "converted_loss_report_domain_json");
    }

    private CodexImageResponse parseLossReportSemanticPayload(String structuredText) {
        LossReportSemanticResponse semanticResponse =
                JsonUtils.parseObjectQuietly(structuredText, LossReportSemanticResponse.class);
        if (semanticResponse == null || !semanticResponse.hasLossReportShape()) {
            return null;
        }
        LossReportDomainResponse domainResponse = new LossReportDomainResponse();
        if (semanticResponse.getBasicInfo() != null) {
            domainResponse.setProductName(semanticResponse.getBasicInfo().getProductName());
            domainResponse.setModelSpecification(semanticResponse.getBasicInfo().getModelSpec());
            domainResponse.setBatchNumber(semanticResponse.getBasicInfo().getBatchNo());
            domainResponse.setProductionQuantity(semanticResponse.getBasicInfo().getProductionQty());
        }
        domainResponse.setLossDescriptionFields(buildSemanticLossDescriptionFields(semanticResponse));
        domainResponse.setDisposalOptions(buildSemanticDisposalOptions(semanticResponse));
        if (semanticResponse.getApproval() != null) {
            domainResponse.setApproverDate(semanticResponse.getApproval().getApproverDate());
        }
        return buildLossReportResponse(domainResponse, "converted_loss_report_semantic_json");
    }

    private CodexImageResponse parseLossReportChinesePayload(String structuredText) {
        LossReportChineseResponse chineseResponse =
                JsonUtils.parseObjectQuietly(structuredText, LossReportChineseResponse.class);
        if (chineseResponse == null || !chineseResponse.hasLossReportShape()) {
            return null;
        }
        LossReportDomainResponse domainResponse = new LossReportDomainResponse();
        if (chineseResponse.getBasicInfo() != null) {
            domainResponse.setProductName(chineseResponse.getBasicInfo().getProductName());
            domainResponse.setModelSpecification(chineseResponse.getBasicInfo().getModelSpecification());
            domainResponse.setBatchNumber(chineseResponse.getBasicInfo().getBatchNumber());
            domainResponse.setProductionQuantity(chineseResponse.getBasicInfo().getProductionQuantity());
        }
        domainResponse.setLossDescriptionFields(buildChineseLossDescriptionFields(chineseResponse));
        domainResponse.setDisposalOptions(buildChineseDisposalOptions(chineseResponse));
        if (chineseResponse.getApproval() != null) {
            domainResponse.setApproverDate(chineseResponse.getApproval().getApproverDate());
        }
        domainResponse.setEffectiveDate(chineseResponse.getEffectiveDate());
        return buildLossReportResponse(domainResponse, "converted_loss_report_chinese_json");
    }

    private CodexImageResponse parseLossReportMarkdownPayload(String structuredText) {
        if (!looksLikeLossReportMarkdown(structuredText)) {
            return null;
        }
        LossReportDomainResponse domainResponse = new LossReportDomainResponse();
        List<String> lossDescriptionFields = extractPlainTextLossReportFields(structuredText);
        if (lossDescriptionFields.isEmpty()) {
            lossDescriptionFields = extractMarkdownSingleColumnSection(structuredText, "记录内容字段");
        }
        if (lossDescriptionFields.isEmpty()) {
            lossDescriptionFields = extractMarkdownSingleColumnSection(structuredText, "报耗描述");
        }
        if (lossDescriptionFields.isEmpty()) {
            lossDescriptionFields = extractMarkdownFieldValueSection(structuredText, "报耗描述区");
        }
        if (lossDescriptionFields.isEmpty()) {
            lossDescriptionFields = extractMarkdownFieldValueSection(structuredText, "报损/不合格信息");
        }
        if (lossDescriptionFields.isEmpty()) {
            lossDescriptionFields = extractMarkdownFieldValueSection(structuredText, "不合格信息");
        }
        if (lossDescriptionFields.isEmpty()) {
            lossDescriptionFields = extractMarkdownFieldValueSection(structuredText, "损耗/不合格信息");
        }
        if (lossDescriptionFields.isEmpty()) {
            lossDescriptionFields = extractMarkdownFieldValueSection(structuredText, "主体信息字段");
        }
        if (lossDescriptionFields.isEmpty()) {
            lossDescriptionFields = extractMarkdownBulletSection(structuredText, "报耗描述区域");
        }
        domainResponse.setLossDescriptionFields(lossDescriptionFields);
        int optionCount = countMarkdownDisposalRows(structuredText);
        if (optionCount == 0) {
            optionCount = countPlainTextDisposalRows(structuredText);
        }
        if (optionCount == 0) {
            optionCount = extractMarkdownRepeatedItemCount(structuredText);
        }
        domainResponse.setDisposalOptions(buildBlankDisposalOptions(optionCount));
        domainResponse.setEffectiveDate(extractMarkdownEffectiveDate(structuredText));
        if (!domainResponse.hasLossReportShape()) {
            return null;
        }
        return buildLossReportResponse(domainResponse, "converted_loss_report_markdown");
    }

    private CodexImageResponse buildLossReportResponse(LossReportDomainResponse domainResponse, String issue) {
        CodexImageResponse response = new CodexImageResponse();
        response.setConfidence(domainResponse.getConfidence() == null ? 0.95D : domainResponse.getConfidence());
        response.setIssues(List.of(issue));

        CodexTable table = new CodexTable();
        table.setTitle("生产过程损耗报告单");
        table.setTemplateName("生产过程损耗报告单");
        table.setProductName(StrUtil.blankToDefault(domainResponse.getProductName(), ""));
        table.setRows(buildLossReportRows(domainResponse));
        response.setTables(List.of(table));
        return response;
    }

    private boolean looksLikeLossReportMarkdown(String structuredText) {
        return StrUtil.isNotBlank(structuredText)
                && structuredText.contains("产品名称")
                && structuredText.contains("型号规格")
                && structuredText.contains("批号")
                && structuredText.contains("生产数量")
                && (structuredText.contains("**记录内容字段**")
                || structuredText.contains("**不合格信息**")
                || structuredText.contains("**损耗/不合格信息**")
                || structuredText.contains("**主体信息字段**")
                || structuredText.contains("**报耗描述**")
                || structuredText.contains("**报耗描述区**")
                || structuredText.contains("**报损/不合格信息**")
                || structuredText.contains("**报耗描述区域**")
                || structuredText.contains("结构化字段建议")
                || structuredText.contains("```text"))
                && (structuredText.contains("损耗描述")
                || structuredText.contains("投料描述")
                || structuredText.contains("报耗描述")
                || structuredText.contains("不合格日期"))
                && (structuredText.contains("**异常/处置选项**")
                || structuredText.contains("**处置记录**")
                || structuredText.contains("**处置选项明细**")
                || structuredText.contains("**班次/类别勾选区**")
                || structuredText.contains("**报废/其他明细**")
                || structuredText.contains("**勾选记录区**")
                || structuredText.contains("**处置/报废勾选明细**")
                || structuredText.contains("处置选择项")
                || structuredText.contains("重复处置行数")
                || structuredText.contains("□报废"))
                && structuredText.contains("报废")
                && structuredText.contains("其他");
    }

    private List<String> extractPlainTextLossReportFields(String structuredText) {
        List<String> values = new ArrayList<>();
        boolean inTextBlock = false;
        boolean inLossDescription = false;
        for (String line : structuredText.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("```")) {
                inTextBlock = !inTextBlock;
                continue;
            }
            if (!inTextBlock || StrUtil.isBlank(trimmed) || trimmed.startsWith("|")) {
                continue;
            }
            String normalized = normalizeLossReportFieldLabel(trimmed
                    .replace("：", "")
                    .replace(":", ""));
            if (StrUtil.isBlank(normalized)) {
                continue;
            }
            if ("报耗描述".equals(normalized) || "损耗描述".equals(normalized) || "投料描述".equals(normalized)) {
                inLossDescription = true;
                continue;
            }
            if (!inLossDescription) {
                continue;
            }
            if (normalized.contains("□报废") || normalized.contains("□其他")
                    || normalized.contains("批准人/日期") || normalized.contains("生效日期")) {
                break;
            }
            if ("产品名称".equals(normalized) || "型号规格".equals(normalized)
                    || "批号".equals(normalized) || "生产数量".equals(normalized)) {
                continue;
            }
            values.add(normalized);
        }
        return values;
    }

    private List<String> extractMarkdownSingleColumnSection(String structuredText, String sectionTitle) {
        List<String> values = new ArrayList<>();
        boolean inSection = false;
        for (String line : structuredText.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("**") && trimmed.endsWith("**")) {
                inSection = trimmed.contains(sectionTitle);
                continue;
            }
            if (!inSection || !trimmed.startsWith("|")) {
                continue;
            }
            List<String> cells = parseMarkdownCells(trimmed);
            if (cells.size() != 1
                    || "字段".equals(cells.get(0))
                    || "损耗描述".equals(cells.get(0))
                    || isMarkdownSeparator(cells.get(0))) {
                continue;
            }
            String fieldLabel = normalizeLossReportFieldLabel(cells.get(0));
            if ("损耗描述".equals(fieldLabel)) {
                continue;
            }
            values.add(fieldLabel);
        }
        return values;
    }

    private List<String> extractMarkdownBulletSection(String structuredText, String sectionTitle) {
        List<String> values = new ArrayList<>();
        boolean inSection = false;
        for (String line : structuredText.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("**") && trimmed.endsWith("**")) {
                inSection = trimmed.contains(sectionTitle);
                continue;
            }
            if (!inSection || !trimmed.startsWith("-")) {
                continue;
            }
            String value = normalizeLossReportFieldLabel(trimmed.substring(1).trim()
                    .replace("：", "")
                    .replace(":", ""));
            if (StrUtil.isBlank(value) || "损耗描述".equals(value)) {
                continue;
            }
            values.add(value);
        }
        return values;
    }

    private List<String> extractMarkdownFieldValueSection(String structuredText, String sectionTitle) {
        List<String> values = new ArrayList<>();
        boolean inSection = false;
        for (String line : structuredText.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("**") && trimmed.endsWith("**")) {
                inSection = trimmed.contains(sectionTitle);
                continue;
            }
            if (!inSection || !trimmed.startsWith("|")) {
                continue;
            }
            List<String> cells = parseMarkdownCells(trimmed);
            if (cells.size() < 2
                    || "字段".equals(cells.get(0))
                    || "字段名称".equals(cells.get(0))
                    || "项目".equals(cells.get(0))
                    || isMarkdownSeparator(cells.get(0))) {
                continue;
            }
            String fieldLabel = normalizeLossReportFieldLabel(cells.get(0));
            if ("损耗描述".equals(fieldLabel)) {
                continue;
            }
            values.add(fieldLabel);
        }
        return values;
    }

    private String normalizeLossReportFieldLabel(String text) {
        String normalized = StrUtil.blankToDefault(text, "").trim()
                .replace("：", "")
                .replace(":", "");
        if ("投料描述".equals(normalized) || "报耗描述".equals(normalized)) {
            return "损耗描述";
        }
        return normalized;
    }

    private int countMarkdownDisposalRows(String structuredText) {
        int count = 0;
        boolean inSection = false;
        for (String line : structuredText.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("**") && trimmed.endsWith("**")) {
                inSection = trimmed.contains("异常/处置选项")
                        || trimmed.contains("处置记录")
                        || trimmed.contains("处置选项明细")
                        || trimmed.contains("报废/其他明细")
                        || trimmed.contains("班次/类别勾选区")
                        || trimmed.contains("勾选记录区")
                        || trimmed.contains("处置/报废勾选明细");
                continue;
            }
            if (!inSection || !trimmed.startsWith("|")) {
                continue;
            }
            List<String> cells = parseMarkdownCells(trimmed);
            if (cells.stream().anyMatch(this::isMarkdownSeparator)) {
                continue;
            }
            boolean hasDisposalChoice = cells.stream()
                    .anyMatch(cell -> cell.contains("□") && (cell.contains("报废") || cell.contains("其他")));
            boolean hasBareDisposalChoice = cells.size() >= 2 && cells.get(0).matches("\\d+")
                    && cells.stream().anyMatch(cell -> "□".equals(cell));
            boolean isHeader = cells.stream().anyMatch(cell -> "序号".equals(cell) || "报废".equals(cell) || "其他".equals(cell));
            if ((hasDisposalChoice || hasBareDisposalChoice) && !isHeader) {
                count++;
            }
        }
        return count;
    }

    private int countPlainTextDisposalRows(String structuredText) {
        int count = 0;
        for (String line : structuredText.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.contains("□报废") && trimmed.contains("□其他")) {
                count++;
            }
        }
        return count;
    }

    private int extractMarkdownRepeatedItemCount(String structuredText) {
        for (String line : structuredText.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.contains("行重复项")) {
                continue;
            }
            for (String token : trimmed.split("\\D+")) {
                if (StrUtil.isNotBlank(token)) {
                    return Integer.parseInt(token);
                }
            }
        }
        return 0;
    }

    private List<String> buildSemanticLossDescriptionFields(LossReportSemanticResponse semanticResponse) {
        LossReportSemanticDescription description = semanticResponse.getLossDescription();
        if (description == null) {
            return List.of();
        }
        List<String> fields = new ArrayList<>();
        addIfSemanticFieldPresent(fields, description.getNonconformingDate(), "不合格日期");
        addIfSemanticFieldPresent(fields, description.getProcessName(), "工序名称");
        addIfSemanticFieldPresent(fields, description.getNonconformingQty(), "不合格数量");
        addIfSemanticFieldPresent(fields, description.getNonconformingReason(), "不合格原因");
        addIfSemanticFieldPresent(fields, description.getDisposalMethod(), "处置方式");
        addIfSemanticFieldPresent(fields, description.getProductionOperatorDate(), "生产人员/日期");
        addIfSemanticFieldPresent(fields, description.getInspector(), "检验人员");
        addIfSemanticFieldPresent(fields, description.getConfirmationDate(), "确认日期");
        return fields;
    }

    private void addIfSemanticFieldPresent(List<String> fields, String value, String fieldName) {
        fields.add(fieldName);
    }

    private List<LossReportDisposalOption> buildSemanticDisposalOptions(LossReportSemanticResponse semanticResponse) {
        List<LossReportSemanticScrapItem> scrapItems = safeList(semanticResponse.getScrapItems());
        if (scrapItems.isEmpty()) {
            return List.of();
        }
        List<LossReportDisposalOption> options = new ArrayList<>();
        for (LossReportSemanticScrapItem item : scrapItems) {
            LossReportDisposalOption option = new LossReportDisposalOption();
            option.setScrap(item.getScrap());
            option.setOther(item.getOther());
            option.setOtherText(item.getOtherText());
            options.add(option);
        }
        return options;
    }

    private List<LossReportDisposalOption> buildBlankDisposalOptions(int optionCount) {
        List<LossReportDisposalOption> options = new ArrayList<>();
        for (int index = 0; index < optionCount; index++) {
            options.add(new LossReportDisposalOption());
        }
        return options;
    }

    private List<String> buildChineseLossDescriptionFields(LossReportChineseResponse chineseResponse) {
        LossReportChineseLossInfo lossInfo = chineseResponse.getLossInfo();
        if (lossInfo == null) {
            return List.of();
        }
        List<String> fields = new ArrayList<>();
        fields.add("不合格日期");
        fields.add("工序名称");
        fields.add("不合格数量");
        fields.add("不合格原因");
        fields.add("处置方式");
        fields.add("生产人员/日期");
        fields.add("检验人员");
        fields.add("确认日期");
        return fields;
    }

    private List<LossReportDisposalOption> buildChineseDisposalOptions(LossReportChineseResponse chineseResponse) {
        List<LossReportChineseShiftRecord> shiftRecords = safeList(chineseResponse.getShiftRecords());
        if (shiftRecords.isEmpty()) {
            return List.of();
        }
        List<LossReportDisposalOption> options = new ArrayList<>();
        for (LossReportChineseShiftRecord shiftRecord : shiftRecords) {
            LossReportDisposalOption option = new LossReportDisposalOption();
            option.setScrap("报废".equals(StrUtil.trim(shiftRecord.getShift())));
            option.setOther(StrUtil.isNotBlank(shiftRecord.getOther()));
            option.setOtherText(StrUtil.blankToDefault(shiftRecord.getOther(), ""));
            options.add(option);
        }
        return options;
    }

    private String extractMarkdownEffectiveDate(String structuredText) {
        for (String line : structuredText.split("\\R")) {
            String trimmed = line.trim();
            int index = trimmed.indexOf("生效日期");
            if (index < 0) {
                continue;
            }
            String value = trimmed.substring(index + "生效日期".length()).replace("：", "").replace(":", "").trim();
            return value.replace("|", "").trim();
        }
        return "";
    }

    private List<String> parseMarkdownCells(String rowText) {
        String normalized = rowText.trim();
        if (!normalized.startsWith("|") || !normalized.endsWith("|")) {
            return List.of();
        }
        String body = normalized.substring(1, normalized.length() - 1);
        List<String> cells = new ArrayList<>();
        for (String cell : body.split("\\|", -1)) {
            cells.add(cell.trim());
        }
        return cells;
    }

    private boolean isMarkdownSeparator(String text) {
        return StrUtil.isNotBlank(text) && text.matches(":?-{3,}:?");
    }

    private List<CodexRow> buildLossReportRows(LossReportDomainResponse domainResponse) {
        List<CodexRow> rows = new ArrayList<>();
        rows.add(row(cell(StrUtil.blankToDefault(domainResponse.getCompany(), ""), 1, 8)));
        rows.add(row(
                cell("产品名称", 1, 1), cell(StrUtil.blankToDefault(domainResponse.getProductName(), ""), 1, 1),
                cell("型号规格", 1, 1), cell(StrUtil.blankToDefault(domainResponse.getModelSpecification(), ""), 1, 1),
                cell("批号", 1, 1), cell(StrUtil.blankToDefault(domainResponse.getBatchNumber(), ""), 1, 1),
                cell("生产数量", 1, 1), cell(StrUtil.blankToDefault(domainResponse.getProductionQuantity(), ""), 1, 1)));
        rows.add(row(cell("损耗描述：", 1, 8)));
        for (String field : safeList(domainResponse.getLossDescriptionFields())) {
            rows.add(row(cell(StrUtil.blankToDefault(field, ""), 1, 4), cell("", 1, 4)));
        }
        List<LossReportDisposalOption> disposalOptions = safeList(domainResponse.getDisposalOptions());
        int optionCount = disposalOptions.isEmpty() ? 8 : disposalOptions.size();
        for (int index = 0; index < optionCount; index++) {
            LossReportDisposalOption option = index < disposalOptions.size() ? disposalOptions.get(index) : null;
            rows.add(row(
                    cell(Boolean.TRUE.equals(option == null ? null : option.getScrap()) ? "☑报废" : "□报废", 1, 1),
                    cell(Boolean.TRUE.equals(option == null ? null : option.getOther()) ? "☑其他：" : "□其他：", 1, 1),
                    cell(option == null ? "" : StrUtil.blankToDefault(option.getOtherText(), ""), 1, 6)));
        }
        rows.add(row(cell("批准人/日期：", 1, 4), cell(StrUtil.blankToDefault(domainResponse.getApproverDate(), ""), 1, 4)));
        rows.add(row(cell("生效日期： " + StrUtil.blankToDefault(domainResponse.getEffectiveDate(), ""), 1, 8)));
        return rows;
    }

    private CodexRow row(CodexCell... cells) {
        CodexRow row = new CodexRow();
        row.setCells(List.of(cells));
        return row;
    }

    private CodexCell cell(String text, int rowSpan, int colSpan) {
        CodexCell cell = new CodexCell();
        cell.setText(StrUtil.blankToDefault(text, ""));
        cell.setRowSpan(rowSpan);
        cell.setColSpan(colSpan);
        return cell;
    }

    private <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }

    private List<String> extractBalancedJsonObjectCandidates(String text) {
        List<String> candidates = new ArrayList<>();
        boolean inString = false;
        boolean escaped = false;
        int depth = 0;
        int startIndex = -1;
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (character == '\\') {
                    escaped = true;
                } else if (character == '"') {
                    inString = false;
                }
                continue;
            }
            if (character == '"') {
                inString = true;
                continue;
            }
            if (character == '{') {
                if (depth == 0) {
                    startIndex = index;
                }
                depth++;
                continue;
            }
            if (character == '}' && depth > 0) {
                depth--;
                if (depth == 0 && startIndex >= 0) {
                    candidates.add(text.substring(startIndex, index + 1));
                    startIndex = -1;
                }
            }
        }
        return candidates;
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
            rows = trimTrailingRightEdgeBlankColumns(rows, maxColumnCount);
            maxColumnCount = rows.stream().mapToInt(this::sumColSpan).max().orElse(0);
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

    private List<List<MesProBatchRecordParsedCell>> trimTrailingRightEdgeBlankColumns(
            List<List<MesProBatchRecordParsedCell>> rows, int maxColumnCount) {
        int meaningfulColumnCount = resolveMeaningfulColumnCount(rows);
        if (meaningfulColumnCount <= 0 || meaningfulColumnCount >= maxColumnCount) {
            return rows;
        }
        List<List<MesProBatchRecordParsedCell>> trimmedRows = new ArrayList<>();
        for (List<MesProBatchRecordParsedCell> row : rows) {
            trimmedRows.add(trimTrailingBlankCellsToColumnBudget(row, meaningfulColumnCount));
        }
        return trimmedRows;
    }

    private int resolveMeaningfulColumnCount(List<List<MesProBatchRecordParsedCell>> rows) {
        int meaningfulColumnCount = 0;
        for (List<MesProBatchRecordParsedCell> row : rows) {
            if (row.size() == 1) {
                continue;
            }
            int cursor = 0;
            for (MesProBatchRecordParsedCell cell : row) {
                int colSpan = normalizeSpan(cell.getColSpan());
                if (StrUtil.isNotBlank(cell.getText())) {
                    meaningfulColumnCount = Math.max(meaningfulColumnCount, cursor + colSpan);
                }
                cursor += colSpan;
            }
        }
        return meaningfulColumnCount;
    }

    private List<MesProBatchRecordParsedCell> trimTrailingBlankCellsToColumnBudget(
            List<MesProBatchRecordParsedCell> row, int columnBudget) {
        if (row.isEmpty()) {
            return row;
        }
        int columnCount = sumColSpan(row);
        if (columnCount <= columnBudget) {
            return row;
        }
        if (row.size() == 1 && StrUtil.isNotBlank(row.get(0).getText())) {
            MesProBatchRecordParsedCell cell = row.get(0);
            return List.of(MesProBatchRecordParsedCell.builder()
                    .text(StrUtil.blankToDefault(cell.getText(), ""))
                    .rowSpan(normalizeSpan(cell.getRowSpan()))
                    .colSpan(columnBudget)
                    .build());
        }
        List<MesProBatchRecordParsedCell> trimmedRow = new ArrayList<>(row);
        while (columnCount > columnBudget && !trimmedRow.isEmpty()) {
            int lastIndex = trimmedRow.size() - 1;
            MesProBatchRecordParsedCell lastCell = trimmedRow.get(lastIndex);
            if (StrUtil.isNotBlank(lastCell.getText())) {
                return trimmedRow;
            }
            int colSpan = normalizeSpan(lastCell.getColSpan());
            int overflow = columnCount - columnBudget;
            if (colSpan > overflow) {
                trimmedRow.set(lastIndex, MesProBatchRecordParsedCell.builder()
                        .text(StrUtil.blankToDefault(lastCell.getText(), ""))
                        .rowSpan(normalizeSpan(lastCell.getRowSpan()))
                        .colSpan(colSpan - overflow)
                        .build());
                columnCount = columnBudget;
            } else {
                trimmedRow.remove(lastIndex);
                columnCount -= colSpan;
            }
        }
        return trimmedRow;
    }

    private int sumColSpan(List<MesProBatchRecordParsedCell> row) {
        return row.stream().mapToInt(cell -> normalizeSpan(cell.getColSpan())).sum();
    }

    private int normalizeSpan(Integer span) {
        return span == null || span < 1 ? 1 : span;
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

    private String buildCommandSummary(List<String> command) {
        if (command.isEmpty()) {
            return "";
        }
        List<String> summary = new ArrayList<>();
        int limit = Math.min(command.size(), 10);
        for (int index = 0; index < limit; index++) {
            summary.add(command.get(index));
        }
        if (command.size() > limit) {
            summary.add("...");
        }
        return String.join(" ", summary);
    }

    private String getStdout(Future<String> stdoutFuture, long remainingTimeoutMs)
            throws InterruptedException, IOException, TimeoutException {
        try {
            return stdoutFuture.get(Math.max(1L, remainingTimeoutMs), TimeUnit.MILLISECONDS);
        } catch (ExecutionException ex) {
            throw new IOException("failed_to_read_codex_stdout", ex.getCause());
        }
    }

    private String tryGetStdout(Future<String> stdoutFuture) {
        try {
            return stdoutFuture.get(1000L, TimeUnit.MILLISECONDS);
        } catch (Exception ignored) {
            return "";
        }
    }

    private long elapsedMs(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }

    private long remainingTimeoutMs(long startNanos) {
        return timeoutMs - elapsedMs(startNanos);
    }

    private int sizeOf(List<?> list) {
        return list == null ? 0 : list.size();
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

    @Data
    public static class LossReportDomainResponse {
        private Double confidence;
        private String company;
        @JsonProperty("product_name")
        private String productName;
        @JsonProperty("model_specification")
        private String modelSpecification;
        @JsonProperty("batch_number")
        private String batchNumber;
        @JsonProperty("production_quantity")
        private String productionQuantity;
        @JsonProperty("loss_description_fields")
        private List<String> lossDescriptionFields;
        @JsonProperty("disposal_options")
        private List<LossReportDisposalOption> disposalOptions;
        @JsonProperty("approver_date")
        private String approverDate;
        @JsonProperty("effective_date")
        private String effectiveDate;

        public boolean hasLossReportShape() {
            return StrUtil.isNotBlank(company)
                    || lossDescriptionFields != null && !lossDescriptionFields.isEmpty()
                    || disposalOptions != null && !disposalOptions.isEmpty()
                    || StrUtil.isNotBlank(effectiveDate);
        }
    }

    @Data
    public static class LossReportDisposalOption {
        private Boolean scrap;
        private Boolean other;
        @JsonProperty("other_text")
        private String otherText;
    }

    @Data
    public static class LossReportSemanticResponse {
        private LossReportSemanticBasicInfo basicInfo;
        private LossReportSemanticDescription lossDescription;
        private List<LossReportSemanticScrapItem> scrapItems;
        private LossReportSemanticApproval approval;

        public boolean hasLossReportShape() {
            return basicInfo != null
                    || lossDescription != null
                    || scrapItems != null && !scrapItems.isEmpty()
                    || approval != null;
        }
    }

    @Data
    public static class LossReportSemanticBasicInfo {
        private String productName;
        private String modelSpec;
        private String batchNo;
        private String productionQty;
    }

    @Data
    public static class LossReportSemanticDescription {
        private String description;
        private String nonconformingDate;
        private String processName;
        private String nonconformingQty;
        private String nonconformingReason;
        private String disposalMethod;
        private String productionOperatorDate;
        private String inspector;
        private String confirmationDate;
    }

    @Data
    public static class LossReportSemanticScrapItem {
        private Boolean scrap;
        private Boolean other;
        private String otherText;
    }

    @Data
    public static class LossReportSemanticApproval {
        private String approverDate;
    }

    @Data
    public static class LossReportChineseResponse {
        @JsonProperty("基础信息")
        private LossReportChineseBasicInfo basicInfo;
        @JsonProperty("报损信息")
        private LossReportChineseLossInfo lossInfo;
        @JsonProperty("报耗信息")
        private LossReportChineseLossInfo alternateLossInfo;
        @JsonProperty("班次记录")
        private List<LossReportChineseShiftRecord> shiftRecords;
        @JsonProperty("处置记录")
        private List<LossReportChineseShiftRecord> disposalRecords;
        @JsonProperty("批准信息")
        private LossReportChineseApproval approval;
        @JsonProperty("审批信息")
        private LossReportChineseApproval alternateApproval;
        @JsonProperty("生效日期")
        private String effectiveDate;

        public LossReportChineseLossInfo getLossInfo() {
            return lossInfo == null ? alternateLossInfo : lossInfo;
        }

        public List<LossReportChineseShiftRecord> getShiftRecords() {
            return shiftRecords == null ? disposalRecords : shiftRecords;
        }

        public LossReportChineseApproval getApproval() {
            return approval == null ? alternateApproval : approval;
        }

        public boolean hasLossReportShape() {
            return basicInfo != null
                    || getLossInfo() != null
                    || getShiftRecords() != null && !getShiftRecords().isEmpty()
                    || getApproval() != null
                    || StrUtil.isNotBlank(effectiveDate);
        }
    }

    @Data
    public static class LossReportChineseBasicInfo {
        @JsonProperty("产品名称")
        private String productName;
        @JsonProperty("型号规格")
        private String modelSpecification;
        @JsonProperty("批号")
        private String batchNumber;
        @JsonProperty("生产数量")
        private String productionQuantity;
    }

    @Data
    public static class LossReportChineseLossInfo {
        @JsonProperty("报耗描述")
        private String lossDescription;
        @JsonProperty("损耗描述")
        private String alternateLossDescription;
        @JsonProperty("不合格日期")
        private String nonconformingDate;
        @JsonProperty("工序名称")
        private String processName;
        @JsonProperty("不合格数量")
        private String nonconformingQuantity;
        @JsonProperty("不合格原因")
        private String nonconformingReason;
        @JsonProperty("处置方式")
        private String disposalMethod;
        @JsonProperty("生产人员/日期")
        private String productionOperatorDate;
        @JsonProperty("检验人员")
        private String inspector;
        @JsonProperty("确认日期")
        private String confirmationDate;
    }

    @Data
    public static class LossReportChineseShiftRecord {
        @JsonProperty("班次")
        private String shift;
        @JsonProperty("报废")
        private Boolean scrap;
        @JsonProperty("其他")
        private String other;
    }

    @Data
    public static class LossReportChineseApproval {
        @JsonProperty("批准人/日期")
        private String approverDate;
        @JsonProperty("审批人/日期")
        private String alternateApproverDate;

        public String getApproverDate() {
            return StrUtil.blankToDefault(approverDate, alternateApproverDate);
        }
    }
}
