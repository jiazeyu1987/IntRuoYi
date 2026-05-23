package cn.iocoder.yudao.module.infra.service.runtimecontrol;

public interface RuntimeControlCommandExecutor {

    RuntimeControlStatusResult queryStatus(RuntimeControlCommand command);

    void restart(RuntimeControlCommand command);
}
