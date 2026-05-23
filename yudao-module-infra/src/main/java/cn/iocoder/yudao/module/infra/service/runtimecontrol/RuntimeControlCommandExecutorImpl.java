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

    @Resource
    private RuntimeControlProperties properties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public RuntimeControlStatusResult queryStatus(RuntimeControlCommand command) {
        try {
            String output = execute(command, true);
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
        execute(command, false);
    }

    private String execute(RuntimeControlCommand command, boolean captureOutput) {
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
        try {
            Process process = processBuilder.start();
            Duration timeout = captureOutput ? STATUS_COMMAND_TIMEOUT : RESTART_COMMAND_TIMEOUT;
            boolean finished = process.waitFor(timeout.toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw exception(RUNTIME_CONTROL_COMMAND_FAILED, "Command timed out");
            }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (process.exitValue() != 0) {
                throw exception(RUNTIME_CONTROL_COMMAND_FAILED, output);
            }
            return captureOutput ? output : "";
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_COMMAND_FAILED, ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw exception(RUNTIME_CONTROL_COMMAND_FAILED, "Command interrupted");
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
