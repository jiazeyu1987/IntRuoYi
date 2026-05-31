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
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
    private static final String ADMIN_FILE_URL_PREFIX = "/admin-api/infra/file/";
    private static final Pattern ADMIN_FILE_URL_PATTERN = Pattern.compile(
            "^/admin-api/infra/file/(\\d+)/get/(.+)$");
    private static final Pattern IMPORTED_COVER_HASHED_FILE_NAME_PATTERN = Pattern.compile(
            "^product-.+-imported-cover-([0-9a-f]{16})\\.[A-Za-z0-9]+$");

    private final FileService fileService;
    private final YudaoAiProperties yudaoAiProperties;

    public ShowroomProductCoverImageService(FileService fileService, YudaoAiProperties yudaoAiProperties) {
        this.fileService = fileService;
        this.yudaoAiProperties = yudaoAiProperties;
    }

    public String generateCoverImage(String productCode, String promptText) {
        if (StrUtil.isBlank(productCode)) {
            throw new IllegalStateException(ERROR_CODE + ": product code is required");
        }
        if (StrUtil.isBlank(promptText)) {
            throw new IllegalStateException(ERROR_CODE + ": rendered prompt text is required");
        }

        Path generatedFile = generateImageWithCodex(promptText.trim());
        byte[] content = readGeneratedImageBytes(generatedFile);
        Long fileId = fileService.createFileAndReturnId(content, buildFileName(productCode), IMAGE_DIRECTORY, IMAGE_TYPE);
        if (fileId == null) {
            throw new IllegalStateException(ERROR_CODE + ": uploaded product cover file id is empty");
        }
        FileDO file = fileService.getFile(fileId);
        return buildProxyFileUrl(file);
    }

    public String uploadImportedCoverImage(String productCode, byte[] content, String fileExtension, String mimeType) {
        if (StrUtil.isBlank(productCode)) {
            throw new IllegalStateException(ERROR_CODE + ": product code is required");
        }
        if (content == null || content.length == 0) {
            throw new IllegalStateException(ERROR_CODE + ": imported product cover image is empty");
        }
        if (StrUtil.isBlank(fileExtension)) {
            throw new IllegalStateException(ERROR_CODE + ": imported product cover image extension is required");
        }
        if (StrUtil.isBlank(mimeType)) {
            throw new IllegalStateException(ERROR_CODE + ": imported product cover image mime type is required");
        }
        String normalizedExtension = fileExtension.trim().toLowerCase();
        if (normalizedExtension.startsWith(".")) {
            normalizedExtension = normalizedExtension.substring(1);
        }
        Long fileId = fileService.createFileAndReturnId(content,
                buildImportedCoverFileName(productCode, content, normalizedExtension),
                IMAGE_DIRECTORY, mimeType.trim());
        if (fileId == null) {
            throw new IllegalStateException(ERROR_CODE + ": uploaded imported product cover file id is empty");
        }
        FileDO file = fileService.getFile(fileId);
        return buildProxyFileUrl(file);
    }

    public boolean importedCoverImageMatchesCurrentCover(String currentCoverImageUrl, byte[] importedContent) {
        if (StrUtil.isBlank(currentCoverImageUrl) || importedContent == null || importedContent.length == 0) {
            return false;
        }
        AdminFileUrl adminFileUrl = parseAdminFileUrl(currentCoverImageUrl);
        if (adminFileUrl == null) {
            return false;
        }
        try {
            byte[] currentContent = fileService.getFileContent(adminFileUrl.configId(), adminFileUrl.path());
            if (currentContent == null || currentContent.length == 0) {
                throw new IllegalStateException(ERROR_CODE + ": current product cover image is empty: "
                        + currentCoverImageUrl);
            }
            return MessageDigest.isEqual(currentContent, importedContent);
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException(ERROR_CODE + ": failed to read current product cover image: "
                    + currentCoverImageUrl, exception);
        }
    }

    public boolean importedCoverImageUrlMatchesContentHash(String currentCoverImageUrl, byte[] importedContent) {
        if (StrUtil.isBlank(currentCoverImageUrl) || importedContent == null || importedContent.length == 0) {
            return false;
        }
        AdminFileUrl adminFileUrl = parseAdminFileUrl(currentCoverImageUrl);
        if (adminFileUrl == null) {
            return false;
        }
        String fileName = fileNameOf(adminFileUrl.path());
        Matcher matcher = IMPORTED_COVER_HASHED_FILE_NAME_PATTERN.matcher(fileName);
        return matcher.matches() && matcher.group(1).equals(contentHashPrefix(importedContent));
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

    private static String buildImportedCoverFileName(String productCode, byte[] content, String extension) {
        return "product-" + productCode.trim() + "-imported-cover-" + contentHashPrefix(content) + "." + extension;
    }

    private static AdminFileUrl parseAdminFileUrl(String currentCoverImageUrl) {
        String normalizedUrl = currentCoverImageUrl.trim();
        int adminUrlStart = normalizedUrl.indexOf(ADMIN_FILE_URL_PREFIX);
        if (adminUrlStart < 0) {
            return null;
        }
        String adminUrl = normalizedUrl.substring(adminUrlStart);
        Matcher matcher = ADMIN_FILE_URL_PATTERN.matcher(adminUrl);
        if (!matcher.matches()) {
            throw new IllegalStateException(ERROR_CODE + ": current product cover image url is invalid: "
                    + currentCoverImageUrl);
        }
        Long configId = Long.valueOf(matcher.group(1));
        String path = URLDecoder.decode(matcher.group(2), StandardCharsets.UTF_8);
        if (StrUtil.isBlank(path)) {
            throw new IllegalStateException(ERROR_CODE + ": current product cover image path is empty: "
                    + currentCoverImageUrl);
        }
        return new AdminFileUrl(configId, path);
    }

    private static String fileNameOf(String path) {
        int separatorIndex = path.lastIndexOf('/');
        return separatorIndex >= 0 ? path.substring(separatorIndex + 1) : path;
    }

    private static String contentHashPrefix(byte[] content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
            StringBuilder builder = new StringBuilder(16);
            for (int index = 0; index < 8; index++) {
                builder.append(String.format("%02x", digest[index]));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(ERROR_CODE + ": SHA-256 digest algorithm is unavailable", exception);
        }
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

    private record AdminFileUrl(Long configId, String path) {
    }
}
