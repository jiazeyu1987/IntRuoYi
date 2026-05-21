package cn.iocoder.yudao.module.showroom.cover;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.ai.framework.ai.config.YudaoAiProperties;
import cn.iocoder.yudao.module.infra.api.file.FileApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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

    private final FileApi fileApi;
    private final YudaoAiProperties yudaoAiProperties;

    public ShowroomProductCoverImageService(FileApi fileApi, YudaoAiProperties yudaoAiProperties) {
        this.fileApi = fileApi;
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
        String filePath = fileApi.createFile(content, buildFileName(productCode), IMAGE_DIRECTORY, IMAGE_TYPE);
        if (StrUtil.isBlank(filePath)) {
            throw new IllegalStateException(ERROR_CODE + ": uploaded product cover path is empty");
        }
        return filePath;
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
            Path generatedFile = Path.of(generatedPathText);
            if (!generatedFile.isAbsolute()) {
                throw new IllegalStateException(ERROR_CODE + ": generated product cover path must be absolute");
            }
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

    private static String buildFileName(String productCode) {
        return "product-" + productCode + "-cover.png";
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
        throw new IllegalStateException(ERROR_CODE + ": codex cli command is required");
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
                你是一名医疗器械展厅封面图生成助手。
                任务：根据用户提供的真实产品资料，生成一张用于企业展厅后台的产品封面图。
                约束：
                1. 只能依据给定资料抽取视觉主题，不得编造注册证编号、疗效参数、具体尺寸或未提供的技术细节
                2. 画面不包含任何文字、字母、Logo、水印、商标、UI控件或说明块
                3. 画面风格为专业、干净、医疗器械展厅封面，高级感，突出单一产品主题
                4. 如果资料不足以确定真实器械外观，则生成概念化医疗器械封面主视觉，不要伪造可识别的精密结构
                5. 必须使用原生图片生成能力，且只生成一次
                6. 不得使用代码、SVG、shell 绘图、Python 绘图或外部网页服务代替图片生成
                7. 最终回复只能是一行绝对本地文件路径，指向实际存在的 PNG 图片文件，不能输出解释文字
                产品资料：
                """);
        appendLine(builder, "产品编码", productCode);
        appendLine(builder, "中文名称", nameCn);
        appendLine(builder, "英文名称", nameEn);
        appendLine(builder, "所属公司", normalizeCompany(fields.get("owner_company_id")));
        appendLine(builder, "产品归属/类型", normalizeProductOwnerType(fields.get("product_owner_type")));
        appendLine(builder, "生命周期", normalizeLifecycleStage(fields.get("lifecycle_stage")));
        appendLine(builder, "目标市场", fields.get("target_market"));
        appendLine(builder, "管线布局", fields.get("pipeline_layout"));
        appendLine(builder, "适应症", fields.get("indication_content"));
        appendLine(builder, "核心卖点", fields.get("core_selling_points"));
        appendLine(builder, "型号规格", fields.get("model_specification"));
        appendLine(builder, "注册证", fields.get("registration_certificate"));
        appendLine(builder, "临床效果", fields.get("clinical_effect"));
        appendLine(builder, "FIM状态", fields.get("fim_status"));
        builder.append("""
                
                输出要求：
                - 只生成封面主视觉，不要附加标题文字
                - 不要拼贴多图，不要信息图，不要说明性排版
                - 画面适合展厅产品详情封面使用
                - Use native image generation exactly once.
                - Reply with exactly one absolute local filesystem path to the generated PNG file and nothing else.
                """);
        return builder.toString().trim();
    }

    private static void appendLine(StringBuilder builder, String label, String value) {
        if (StrUtil.isBlank(value)) {
            return;
        }
        builder.append(label).append('：').append(value.trim()).append('\n');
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
}
