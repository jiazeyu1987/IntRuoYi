package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_COMMAND_FAILED;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_SCRIPT_NOT_EXISTS;

@Component
public class RuntimeControlCommandExecutorImpl implements RuntimeControlCommandExecutor {

    private static final Duration STATUS_COMMAND_TIMEOUT = Duration.ofSeconds(20);
    private static final Duration RESTART_COMMAND_TIMEOUT = Duration.ofMinutes(5);
    private static final Duration OPERATION_COMMAND_TIMEOUT = Duration.ofHours(2);

    @Resource
    private RuntimeControlProperties properties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public RuntimeControlStatusResult queryStatus(RuntimeControlCommand command) {
        try {
            String output = execute(command, true, null, STATUS_COMMAND_TIMEOUT);
            if (StrUtil.isBlank(output)) {
                return RuntimeControlStatusResult.error("Status script returned empty output");
            }
            return objectMapper.readValue(output, RuntimeControlStatusResult.class);
        } catch (Exception ex) {
            return RuntimeControlStatusResult.error(ex.getMessage());
        }
    }

    @Override
    public void restart(RuntimeControlCommand command) {
        execute(command, false, null, RESTART_COMMAND_TIMEOUT);
    }

    @Override
    public void executeOperation(RuntimeControlCommand command, Path logPath) {
        execute(command, false, logPath, OPERATION_COMMAND_TIMEOUT);
    }

    private String execute(RuntimeControlCommand command, boolean captureOutput, Path logPath, Duration timeout) {
        Path script = resolveScript(command.getScriptPath());
        if (!Files.isRegularFile(script)) {
            throw exception(RUNTIME_CONTROL_SCRIPT_NOT_EXISTS, script.toString());
        }
        List<String> commandLine = new ArrayList<>();
        commandLine.add("powershell.exe");
        commandLine.add("-NoProfile");
        commandLine.add("-ExecutionPolicy");
        commandLine.add("Bypass");
        commandLine.add("-File");
        commandLine.add(script.toString());
        commandLine.addAll(command.getArguments());
        ProcessBuilder processBuilder = new ProcessBuilder(commandLine);
        processBuilder.directory(Path.of(properties.getRepoRoot()).toFile());
        processBuilder.redirectErrorStream(true);
        prepareOperationLog(command, logPath, commandLine);
        if (logPath != null) {
            processBuilder.redirectOutput(ProcessBuilder.Redirect.appendTo(logPath.toFile()));
        }
        try {
            Process process = processBuilder.start();
            boolean finished = process.waitFor(timeout.toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw exception(RUNTIME_CONTROL_COMMAND_FAILED, "Command timed out");
            }
            String output = logPath == null
                    ? new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8)
                    : "";
            if (process.exitValue() != 0) {
                throw exception(RUNTIME_CONTROL_COMMAND_FAILED,
                        logPath == null ? output : ("exitCode=" + process.exitValue() + ", log=" + logPath));
            }
            return captureOutput ? output : "";
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_COMMAND_FAILED, ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw exception(RUNTIME_CONTROL_COMMAND_FAILED, "Command interrupted");
        }
    }

    private void prepareOperationLog(RuntimeControlCommand command, Path logPath, List<String> commandLine) {
        if (logPath == null) {
            return;
        }
        try {
            Files.createDirectories(logPath.getParent());
            String header = """
                    # Runtime Control Operation
                    environment=%s
                    component=%s
                    script=%s
                    command=%s

                    """.formatted(command.getEnvironment(), command.getComponent(), command.getScriptPath(),
                    String.join(" ", commandLine));
            Files.writeString(logPath, header, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_COMMAND_FAILED, ex.getMessage());
        }
    }

    private Path resolveScript(String scriptPath) {
        Path path = Path.of(scriptPath);
        if (path.isAbsolute()) {
            return path.normalize();
        }
        return Path.of(properties.getRepoRoot()).resolve(scriptPath).normalize();
    }
}
