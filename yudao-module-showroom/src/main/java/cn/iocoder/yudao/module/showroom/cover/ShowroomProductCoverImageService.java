package cn.iocoder.yudao.module.showroom.cover;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 展厅产品 AI 封面生成服务。
 */
@Service
@Slf4j
public class ShowroomProductCoverImageService {

    private static final String ERROR_CODE = "SHOWROOM_COVER_GENERATION_FAILED";
    private static final String IMAGE_DIRECTORY = "showroom/product/cover";
    private static final String IMAGE_TYPE = "image/png";
    private static final long CODEX_TIMEOUT_DEFAULT_MS = 240000L;
    private static final int CODEX_BATCH_PARALLELISM_MAX = 8;

    private final FileService fileService;
    private final YudaoAiProperties yudaoAiProperties;

    public ShowroomProductCoverImageService(FileService fileService, YudaoAiProperties yudaoAiProperties) {
        this.fileService = fileService;
        this.yudaoAiProperties = yudaoAiProperties;
    }

    public String generateCoverImage(String productCode, String nameCn, String nameEn, Map<String, String> fields) {
        if (StrUtil.isBlank(productCode)) {
            throw new IllegalStateException(ERROR_CODE + ": product code is required");
        }
        if (StrUtil.isBlank(nameCn)) {
            throw new IllegalStateException(ERROR_CODE + ": product chinese name is required");
        }
        if (StrUtil.isBlank(nameEn)) {
            throw new IllegalStateException(ERROR_CODE + ": product english name is required");
        }
        if (fields == null) {
            throw new IllegalStateException(ERROR_CODE + ": product fields are required");
        }

        Path generatedFile = generateImageWithCodex(buildPrompt(productCode.trim(), nameCn.trim(), nameEn.trim(), fields));
        byte[] content = readGeneratedImageBytes(generatedFile);
        Long fileId = fileService.createFileAndReturnId(content, buildFileName(productCode), IMAGE_DIRECTORY, IMAGE_TYPE);
        if (fileId == null) {
            throw new IllegalStateException(ERROR_CODE + ": uploaded product cover file id is empty");
        }
        FileDO file = fileService.getFile(fileId);
        return buildProxyFileUrl(file);
    }

    public int resolveBatchParallelism() {
        YudaoAiProperties.CodexCli codexCli = yudaoAiProperties.getCodexCli();
        Integer parallelism = resolveCodexCliParallelism(codexCli);
        if (parallelism == null) {
            return CODEX_BATCH_PARALLELISM_MAX;
        }
        if (parallelism <= 0) {
            throw new IllegalStateException(ERROR_CODE + ": codex cli parallelism must be greater than 0");
        }
        return Math.min(parallelism, CODEX_BATCH_PARALLELISM_MAX);
    }

    private Path generateImageWithCodex(String promptText) {
        YudaoAiProperties.CodexCli codexCli = yudaoAiProperties.getCodexCli();
        String command = resolveCodexCommand(codexCli);
        long timeoutMs = resolveTimeoutMs(codexCli);
        String workingDirectory = resolveWorkingDirectory(codexCli);
        Path outputFile = null;
        try {
            outputFile = Files.createTempFile("codex-cli-cover-path-", ".txt");
            ProcessBuilder processBuilder = new ProcessBuilder(buildCommand(command, codexCli, outputFile));
            processBuilder.redirectErrorStream(true);
            processBuilder.directory(Path.of(workingDirectory).toFile());

            Process process = processBuilder.start();
            try (OutputStreamWriter writer = new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8)) {
                writer.write(promptText);
            }

            String stdout = readStdout(process);
            boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new IllegalStateException(ERROR_CODE + ": local codex cli timed out after " + timeoutMs + " ms");
            }
            if (process.exitValue() != 0) {
                throw new IllegalStateException(ERROR_CODE + ": local codex cli failed with exit code "
                        + process.exitValue() + ", stdout: " + trimForError(stdout));
            }

            String generatedPathText = readGeneratedPath(outputFile);
            Path generatedFile = resolveGeneratedPath(generatedPathText);
            if (!Files.isRegularFile(generatedFile)) {
                throw new IllegalStateException(ERROR_CODE + ": generated product cover file does not exist: "
                        + generatedFile);
            }
            if (!generatedFile.getFileName().toString().toLowerCase().endsWith(".png")) {
                throw new IllegalStateException(ERROR_CODE + ": generated product cover file must be png: "
                        + generatedFile);
            }
            return generatedFile;
        } catch (IOException e) {
            throw new IllegalStateException(ERROR_CODE + ": failed to execute local codex cli command `" + command + "`", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ERROR_CODE + ": interrupted while waiting for local codex cli", e);
        } finally {
            if (outputFile != null) {
                try {
                    Files.deleteIfExists(outputFile);
                } catch (IOException e) {
                    log.warn("Failed to delete temporary codex cli output file {}", outputFile, e);
                }
            }
        }
    }

    private static byte[] readGeneratedImageBytes(Path generatedFile) {
        try {
            byte[] content = Files.readAllBytes(generatedFile);
            if (content.length == 0) {
                throw new IllegalStateException(ERROR_CODE + ": generated product cover file is empty: " + generatedFile);
            }
            return content;
        } catch (IOException e) {
            throw new IllegalStateException(ERROR_CODE + ": failed to read generated product cover file: " + generatedFile, e);
        }
    }

    private static String readGeneratedPath(Path outputFile) throws IOException {
        if (!Files.isRegularFile(outputFile)) {
            throw new IllegalStateException(ERROR_CODE + ": codex cli output path file was not created");
        }
        String content = Files.readString(outputFile, StandardCharsets.UTF_8).trim();
        if (content.isEmpty()) {
            throw new IllegalStateException(ERROR_CODE + ": codex cli returned blank generated path");
        }
        for (String line : content.split("\\R")) {
            if (StrUtil.isNotBlank(line)) {
                return line.trim();
            }
        }
        throw new IllegalStateException(ERROR_CODE + ": codex cli returned blank generated path");
    }

    private static Path resolveGeneratedPath(String generatedPathText) {
        try {
            Path generatedFile = Path.of(generatedPathText);
            if (!generatedFile.isAbsolute()) {
                throw new IllegalStateException(ERROR_CODE + ": generated product cover path must be absolute");
            }
            return generatedFile;
        } catch (InvalidPathException exception) {
            throw new IllegalStateException(ERROR_CODE + ": " + generatedPathText, exception);
        }
    }

    private static String buildFileName(String productCode) {
        return "product-" + productCode + "-cover.png";
    }

    private static String buildProxyFileUrl(FileDO file) {
        if (file == null) {
            throw new IllegalStateException(ERROR_CODE + ": uploaded product cover file record not found");
        }
        if (file.getConfigId() == null) {
            throw new IllegalStateException(ERROR_CODE + ": uploaded product cover file config id is empty");
        }
        if (StrUtil.isBlank(file.getPath())) {
            throw new IllegalStateException(ERROR_CODE + ": uploaded product cover file path is empty");
        }
        return "/admin-api/infra/file/" + file.getConfigId() + "/get/" + file.getPath();
    }

    private static List<String> buildCommand(String command, YudaoAiProperties.CodexCli codexCli, Path outputFile) {
        List<String> commandLine = new ArrayList<>();
        commandLine.add(command);
        commandLine.add("exec");
        commandLine.add("-");
        commandLine.add("--skip-git-repo-check");
        commandLine.add("--dangerously-bypass-approvals-and-sandbox");
        commandLine.add("--ephemeral");
        commandLine.add("--output-last-message");
        commandLine.add(outputFile.toString());
        if (codexCli != null && StrUtil.isNotBlank(codexCli.getModel())) {
            commandLine.add("-m");
            commandLine.add(codexCli.getModel().trim());
        }
        if (codexCli != null && StrUtil.isNotBlank(codexCli.getWorkingDirectory())) {
            commandLine.add("-C");
            commandLine.add(codexCli.getWorkingDirectory().trim());
        }
        return commandLine;
    }

    private static String resolveCodexCommand(YudaoAiProperties.CodexCli codexCli) {
        if (codexCli != null && StrUtil.isNotBlank(codexCli.getCommand())) {
            return codexCli.getCommand().trim();
        }
        String osName = System.getProperty("os.name", "").toLowerCase();
        return osName.contains("win") ? "codex.cmd" : "codex";
    }

    private static long resolveTimeoutMs(YudaoAiProperties.CodexCli codexCli) {
        if (codexCli != null && codexCli.getTimeoutMs() != null && codexCli.getTimeoutMs() > 0) {
            return codexCli.getTimeoutMs();
        }
        return CODEX_TIMEOUT_DEFAULT_MS;
    }

    private static String resolveWorkingDirectory(YudaoAiProperties.CodexCli codexCli) {
        if (codexCli != null && StrUtil.isNotBlank(codexCli.getWorkingDirectory())) {
            return codexCli.getWorkingDirectory().trim();
        }
        return System.getProperty("user.dir");
    }

    private static String readStdout(Process process) throws IOException {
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

    private static String buildPrompt(String productCode, String nameCn, String nameEn, Map<String, String> fields) {
        StringBuilder builder = new StringBuilder();
        builder.append("""
                Create a square image of a single premium medical-device showroom cover based only on the provided product facts.
                Scene: a clean medical showroom or concept product-visual environment that supports one clear hero product, with uncluttered background and strong depth.
                Style: polished cinematic product illustration for an enterprise medical showroom cover, premium, clean, trustworthy, and visually specific.
                Composition: centered or slightly dynamic hero shot, readable silhouette, no collage, no infographic layout, no UI blocks.
                Lighting and mood: bright, clinical, refined, high-end, with controlled contrast and realistic materials.
                """);
        builder.append("Details:\n");
        appendPromptLine(builder, "Product code", productCode);
        appendPromptLine(builder, "Chinese name", nameCn);
        appendPromptLine(builder, "English name", nameEn);
        appendPromptLine(builder, "Owner company", normalizeCompany(fields.get("owner_company_id")));
        appendPromptLine(builder, "Product owner type", normalizeProductOwnerType(fields.get("product_owner_type")));
        appendPromptLine(builder, "Lifecycle stage", normalizeLifecycleStage(fields.get("lifecycle_stage")));
        appendPromptLine(builder, "Target market", fields.get("target_market"));
        appendPromptLine(builder, "Pipeline layout", fields.get("pipeline_layout"));
        appendPromptLine(builder, "Indication content", fields.get("indication_content"));
        appendPromptLine(builder, "Core selling points", fields.get("core_selling_points"));
        appendPromptLine(builder, "Model specification", fields.get("model_specification"));
        appendPromptLine(builder, "Registration certificate", fields.get("registration_certificate"));
        appendPromptLine(builder, "Clinical effect", fields.get("clinical_effect"));
        appendPromptLine(builder, "FIM status", fields.get("fim_status"));
        builder.append("""
                Constraints:
                - Use only the provided facts as visual inspiration. Do not invent registration numbers, efficacy claims, dimensions, components, or unseen technical structures.
                - If the real device appearance is still unclear, create a concept medical-device hero visual instead of fabricating a precise device structure.
                - No text in the image unless it is part of unavoidable abstract texture, and no readable letters, logos, watermarks, brands, badges, or UI overlays.
                - The result must be suitable as a showroom product cover image.
                - Use native image generation exactly once.
                - Reply with exactly one absolute local filesystem path to the generated PNG file and nothing else.
                Avoid: watermark, random logos, distorted text, extra fingers, unintended branding.
                """);
        return builder.toString().trim();
    }

    private static void appendPromptLine(StringBuilder builder, String label, String value) {
        if (StrUtil.isBlank(value)) {
            return;
        }
        builder.append("- ").append(label).append(": ").append(value.trim()).append('\n');
    }

    private static String normalizeCompany(String value) {
        return StrUtil.blankToDefault(value, "");
    }

    private static String normalizeProductOwnerType(String value) {
        if ("YINGTAI".equalsIgnoreCase(value)) {
            return "瑛泰医疗";
        }
        if ("SUBSIDIARY".equalsIgnoreCase(value)) {
            return "瑛泰医疗子公司";
        }
        return StrUtil.blankToDefault(value, "");
    }

    private static String normalizeLifecycleStage(String value) {
        if ("REGISTERED".equalsIgnoreCase(value)) {
            return "已注册";
        }
        if ("R_AND_D".equalsIgnoreCase(value)) {
            return "研发中";
        }
        return StrUtil.blankToDefault(value, "");
    }

    private static String trimForError(String stdout) {
        return StrUtil.maxLength(StrUtil.blankToDefault(stdout, ""), 4000);
    }

    private static Integer resolveCodexCliParallelism(YudaoAiProperties.CodexCli codexCli) {
        if (codexCli == null) {
            return CODEX_BATCH_PARALLELISM_MAX;
        }
        try {
            Object value = codexCli.getClass().getMethod("getParallelism").invoke(codexCli);
            if (value instanceof Number number) {
                return number.intValue();
            }
            if (value instanceof String text && StrUtil.isNotBlank(text)) {
                return Integer.parseInt(text.trim());
            }
            return CODEX_BATCH_PARALLELISM_MAX;
        } catch (ReflectiveOperationException ignored) {
            return CODEX_BATCH_PARALLELISM_MAX;
        }
    }
}
