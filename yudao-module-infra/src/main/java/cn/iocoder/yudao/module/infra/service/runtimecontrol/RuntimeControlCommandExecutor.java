package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import java.nio.file.Path;

public interface RuntimeControlCommandExecutor {

    RuntimeControlStatusResult queryStatus(RuntimeControlCommand command);

    void restart(RuntimeControlCommand command);

    void executeOperation(RuntimeControlCommand command, Path logPath);

    void executeDetachedOperation(RuntimeControlCommand command, Path logPath, String operationId, String successSummary);
}
