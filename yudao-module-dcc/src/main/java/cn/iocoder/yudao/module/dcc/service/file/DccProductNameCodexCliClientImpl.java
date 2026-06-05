package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_CONFIG_MISSING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED;

@Service
public class DccProductNameCodexCliClientImpl implements DccProductNameCodexCliClient {

    private static final int OUTPUT_WAIT_SECONDS = 5;
    private static final int MAX_ERROR_DETAIL_LENGTH = 1000;

    private final DccProductNameRecognitionProperties properties;

    public DccProductNameCodexCliClientImpl(DccProductNameRecognitionProperties properties) {
        this.properties = properties;
    }

    @Override
    public String recognizeProductName(DccProductNameRecognitionCommand command) {
        List<String> codexCliCommand = normalizeRequiredCommand();
        int timeoutSeconds = normalizeTimeoutSeconds();

        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("dcc-product-name-recognition-");
            String sourceFileName = safeFileName(command.sourceFileName());
            Files.write(tempDir.resolve(sourceFileName), command.sourceContent());
            Path outputFile = tempDir.resolve("codex-product-name-output.json");

            Process process = startCodexProcess(codexCliCommand, tempDir, outputFile);
            CompletableFuture<String> stdoutFuture = readAsync(process.getInputStream());
            CompletableFuture<String> stderrFuture = readAsync(process.getErrorStream());
            try (OutputStream stdin = process.getOutputStream()) {
                stdin.write(buildPrompt(command, sourceFileName).getBytes(StandardCharsets.UTF_8));
            }

            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                        "Codex CLI timed out after " + timeoutSeconds + " seconds");
            }
            String stdout = readFuture(stdoutFuture, "stdout");
            String stderr = readFuture(stderrFuture, "stderr");
            if (process.exitValue() != 0) {
                throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                        "Codex CLI exited with code " + process.exitValue() + detailSuffix(stdout, stderr));
            }
            if (!Files.exists(outputFile)) {
                throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                        "Codex CLI did not create output-last-message file");
            }
            return parseProductName(Files.readString(outputFile, StandardCharsets.UTF_8));
        } catch (ServiceException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "interrupted while waiting for Codex CLI");
        } catch (IOException ex) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "Codex CLI file operation failed: " + StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()));
        } finally {
            deleteTempDirectory(tempDir);
        }
    }

    private List<String> normalizeRequiredCommand() {
        String command = StrUtil.trimToNull(properties.getCodexCliCommand());
        if (command == null) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_CONFIG_MISSING,
                    "codex-cli-command is required");
        }
        if (command.startsWith("\"") && command.endsWith("\"") && command.length() > 1) {
            command = command.substring(1, command.length() - 1);
        }
        return splitCommandLine(command);
    }

    private int normalizeTimeoutSeconds() {
        Integer configuredTimeoutSeconds = properties.getTimeoutSeconds();
        if (configuredTimeoutSeconds == null || configuredTimeoutSeconds <= 0) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_CONFIG_MISSING,
                    "timeout-seconds must be greater than 0");
        }
        return configuredTimeoutSeconds;
    }

    private Process startCodexProcess(List<String> codexCliCommand, Path tempDir, Path outputFile) {
        List<String> commandLine = new ArrayList<>(codexCliCommand);
        commandLine.addAll(List.of(
                "--ask-for-approval",
                "never",
                "exec",
                "--skip-git-repo-check",
                "--ephemeral",
                "--ignore-rules",
                "--sandbox",
                "read-only",
                "--output-last-message",
                outputFile.toString(),
                "-C",
                tempDir.toString(),
                "-"));
        try {
            return new ProcessBuilder(commandLine)
                    .directory(tempDir.toFile())
                    .start();
        } catch (IOException ex) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "failed to start Codex CLI command " + codexCliCommand + ": "
                            + StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()));
        }
    }

    private String buildPrompt(DccProductNameRecognitionCommand command, String sourceFileName) {
        return """
                你是 DCC 文件产品名称识别助手。请读取当前目录下的源文件并识别这份文件对应的产品名称。

                源文件名：%s
                文件 MIME 类型：%s
                受控文件 ID：%s

                要求：
                1. 必须从文件内容中识别产品名称，可以查看表头、产品信息、样品信息、正文、页眉页脚或表格字段。
                2. 不要从文件名猜测产品名称。
                3. 只输出严格 JSON，格式必须是 {"productName":"识别出的产品名称"}。
                4. 如果无法从文件内容确认产品名称，输出 {"productName":""}。
                5. 禁止输出 Markdown、代码块、解释文字或额外字段。
                """.formatted(sourceFileName,
                StrUtil.blankToDefault(command.contentType(), "-"),
                command.controlledFileId());
    }

    private String parseProductName(String output) {
        ProductNamePayload payload;
        try {
            payload = JsonUtils.parseObject(StrUtil.trim(output), ProductNamePayload.class);
        } catch (RuntimeException ex) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "Codex CLI returned non-JSON product-name payload");
        }
        if (payload == null) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "Codex CLI returned empty output");
        }
        return StrUtil.trimToNull(payload.getProductName());
    }

    private CompletableFuture<String> readAsync(InputStream inputStream) {
        return CompletableFuture.supplyAsync(() -> {
            try (InputStream stream = inputStream) {
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        });
    }

    private String readFuture(CompletableFuture<String> future, String streamName) {
        try {
            return future.get(OUTPUT_WAIT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "interrupted while reading Codex CLI " + streamName);
        } catch (ExecutionException ex) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "failed to read Codex CLI " + streamName + ": "
                            + StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()));
        } catch (TimeoutException ex) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "timed out while reading Codex CLI " + streamName);
        }
    }

    private String detailSuffix(String stdout, String stderr) {
        String detail = StrUtil.trimToEmpty(stderr);
        if (StrUtil.isBlank(detail)) {
            detail = StrUtil.trimToEmpty(stdout);
        }
        if (StrUtil.isBlank(detail)) {
            return "";
        }
        return ": " + abbreviate(detail.replaceAll("\\s+", " "));
    }

    private String abbreviate(String value) {
        if (value.length() <= MAX_ERROR_DETAIL_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_ERROR_DETAIL_LENGTH) + "...";
    }

    private String safeFileName(String fileName) {
        String resolved = StrUtil.blankToDefault(fileName, "source-file");
        resolved = resolved.replace('\\', '/');
        int lastSeparator = resolved.lastIndexOf('/');
        if (lastSeparator >= 0) {
            resolved = resolved.substring(lastSeparator + 1);
        }
        resolved = resolved.replaceAll("[<>:\"/\\\\|?*\\p{Cntrl}]", "_");
        return StrUtil.blankToDefault(StrUtil.trim(resolved), "source-file");
    }

    private void deleteTempDirectory(Path tempDir) {
        if (tempDir == null || !Files.exists(tempDir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(tempDir)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ex) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_FAILED,
                    "temporary file cleanup failed: "
                            + StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()));
        }
    }

    private List<String> splitCommandLine(String commandLine) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < commandLine.length(); i++) {
            char ch = commandLine.charAt(i);
            if (ch == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (Character.isWhitespace(ch) && !inQuotes) {
                if (current.length() > 0) {
                    parts.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }
            current.append(ch);
        }
        if (current.length() > 0) {
            parts.add(current.toString());
        }
        if (parts.isEmpty()) {
            throw exception(CONTROLLED_FILE_PRODUCT_NAME_RECOGNITION_CONFIG_MISSING,
                    "codex-cli-command is required");
        }
        return parts;
    }

    private static final class ProductNamePayload {
        private String productName;

        public String getProductName() {
            return productName;
        }

        public void setProductName(String productName) {
            this.productName = productName;
        }
    }
}
