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
import java.util.Locale;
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
                生成一张横向医疗器械产品展示图，用于产品列表卡片缩略图。
                背景：
                极简圆角卡片风格背景，整体为很浅的冰蓝色到白色渐变，四周有轻微柔和蓝色光晕，背景干净、通透、明亮，带高级医疗科技感。不要真实展台，不要桌面，不要道具，不要复杂场景，不要文字。
                主体：
                """);
        builder.append("主体是“").append(nameCn).append("”。\n");
        if (isGuidewireProduct(nameCn, nameEn)) {
            builder.append("""
                    画面中只有一根指引导丝，完整展示，造型自然弯曲，居中偏上放置，轮廓清晰，质感精致，具有医疗器械产品图风格。若有参考产品图，则以前景产品的真实外形、颜色和结构为准，不要随意改造。
                    """);
        } else {
            builder.append("""
                    画面中只有一个对应的医疗器械产品主体，完整展示，居中偏上放置，轮廓清晰，质感精致，具有医疗器械产品图风格。若有参考产品图，则以前景产品的真实外形、颜色和结构为准，不要随意改造。
                    """);
        }
        builder.append("""
                构图与大小：
                产品大小控制在画面宽度的45%到55%，高度约占画面30%到40%，不要太大，不要贴边，四周保留充足留白，视觉比例接近医疗展厅产品卡片中的缩略图效果。
                风格：
                简洁、克制、现代、专业、柔和打光、轻微悬浮感，高端医疗器械目录图风格。
                避免：
                人物、多个物体、复杂背景、重阴影、夸张反光、文字、logo、水印、产品过大、产品贴边、背景过花。
                约束：
                仅根据“""");
        builder.append(nameCn);
        builder.append("""
                ”对应产品生成单个主体，不要替换为其他产品，不要生成方图，不要输出任何说明文字。
                只进行一次原生图片生成。
                最终只返回一个本地 PNG 绝对路径，不要输出其他内容。
                """);
        return builder.toString().trim();
    }

    private static boolean isGuidewireProduct(String nameCn, String nameEn) {
        return StrUtil.blankToDefault(nameCn, "").contains("导丝")
                || StrUtil.blankToDefault(nameEn, "").toLowerCase(Locale.ROOT).contains("guidewire");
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
