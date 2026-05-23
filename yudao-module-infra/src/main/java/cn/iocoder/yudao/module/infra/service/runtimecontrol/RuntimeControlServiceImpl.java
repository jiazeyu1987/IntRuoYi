package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOperationRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOverviewRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestartReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlStatusRespVO;
import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_INVALID_TARGET;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_PROD_GUARD_REQUIRED;

@Service
public class RuntimeControlServiceImpl implements RuntimeControlService {

    private static final int OPERATION_HISTORY_LIMIT = 50;

    private final RuntimeControlProperties properties;
    private final RuntimeControlCommandExecutor commandExecutor;
    private final RuntimeControlOperationStore operationStore;

    public RuntimeControlServiceImpl(RuntimeControlProperties properties,
                                     RuntimeControlCommandExecutor commandExecutor,
                                     RuntimeControlOperationStore operationStore) {
        this.properties = properties;
        this.commandExecutor = commandExecutor;
        this.operationStore = operationStore;
    }

    @Override
    public RuntimeControlOverviewRespVO getOverview() {
        RuntimeControlOverviewRespVO respVO = new RuntimeControlOverviewRespVO();
        respVO.setEnvironments(List.copyOf(properties.getEnvironments().keySet()));
        respVO.setComponents(properties.getComponents());
        respVO.setStatuses(queryStatusesConcurrently());
        return respVO;
    }

    private Map<String, Map<String, RuntimeControlStatusRespVO>> queryStatusesConcurrently() {
        List<StatusTask> tasks = new ArrayList<>();
        properties.getEnvironments().forEach((environmentKey, environment) -> {
            for (String component : properties.getComponents()) {
                RuntimeControlProperties.Target target = validateTarget(environmentKey, component);
                RuntimeControlCommand command = new RuntimeControlCommand(environmentKey, component,
                        target.getStatusScript(), target.buildStatusArguments(environment));
                tasks.add(new StatusTask(environmentKey, component, target, command));
            }
        });

        ExecutorService executorService = Executors.newFixedThreadPool(tasks.size());
        try {
            List<StatusResult> results = tasks.stream()
                    .map(task -> CompletableFuture.supplyAsync(() -> new StatusResult(task.environment(),
                            task.component(), buildStatus(task.environment(), task.component(), task.target(),
                            commandExecutor.queryStatus(task.command()))), executorService))
                    .map(CompletableFuture::join)
                    .sorted(Comparator.comparingInt((StatusResult result) -> environmentIndex(result.environment()))
                            .thenComparingInt(result -> properties.getComponents().indexOf(result.component())))
                    .toList();

            Map<String, Map<String, RuntimeControlStatusRespVO>> statuses = new LinkedHashMap<>();
            properties.getEnvironments().keySet().forEach(environmentKey ->
                    statuses.put(environmentKey, new LinkedHashMap<>()));
            results.forEach(result -> statuses.get(result.environment()).put(result.component(), result.status()));
            return statuses;
        } finally {
            executorService.shutdownNow();
        }
    }

    private int environmentIndex(String environment) {
        return new ArrayList<>(properties.getEnvironments().keySet()).indexOf(environment);
    }

    @Override
    public RuntimeControlOperationRespVO restart(RuntimeControlRestartReqVO reqVO, String requestedBy) {
        RuntimeControlProperties.Environment environment = properties.getEnvironments().get(reqVO.getEnvironment());
        RuntimeControlProperties.Target target = validateTarget(reqVO.getEnvironment(), reqVO.getComponent());
        validateRestartGuard(reqVO);

        RuntimeControlOperationRespVO operation = new RuntimeControlOperationRespVO();
        operation.setOperationId(UUID.randomUUID().toString());
        operation.setRequestedBy(StrUtil.blankToDefault(requestedBy, "unknown"));
        operation.setRequestedAt(LocalDateTime.now());
        operation.setEnvironment(reqVO.getEnvironment());
        operation.setComponent(reqVO.getComponent());
        operation.setReason(StrUtil.trim(reqVO.getReason()));
        operation.setStatus("running");
        operation.setSummary("Restart dispatched");
        operation.setResultLogPath(operationStore.getOperationPath(operation.getOperationId()).toString());
        operationStore.save(operation);

        RuntimeControlCommand command = new RuntimeControlCommand(reqVO.getEnvironment(), reqVO.getComponent(),
                target.getRestartScript(), target.buildRestartArguments(environment, operation.getResultLogPath()));
        commandExecutor.restart(command);
        return operation;
    }

    @Override
    public List<RuntimeControlOperationRespVO> getOperations() {
        return operationStore.listLatest(OPERATION_HISTORY_LIMIT);
    }

    private RuntimeControlStatusRespVO buildStatus(String environment, String component,
                                                   RuntimeControlProperties.Target target,
                                                   RuntimeControlStatusResult statusResult) {
        RuntimeControlStatusRespVO respVO = new RuntimeControlStatusRespVO();
        respVO.setStatus(statusResult.getStatus());
        respVO.setHttpStatus(statusResult.getHttpStatus());
        respVO.setRuntimeState(statusResult.getRuntimeState());
        respVO.setUrl(target.getUrl());
        respVO.setPort(target.getPort());
        respVO.setActionEnabled(target.isActionEnabled() && StrUtil.isBlank(statusResult.getBlockedReason()));
        respVO.setBlockedReason(StrUtil.blankToDefault(target.getBlockedReason(), statusResult.getBlockedReason()));
        respVO.setLastOperation(operationStore.findLatest(environment, component));
        return respVO;
    }

    private RuntimeControlProperties.Target validateTarget(String environment, String component) {
        RuntimeControlProperties.Target target = properties.getTarget(environment, component);
        if (target == null) {
            throw exception(RUNTIME_CONTROL_INVALID_TARGET, environment, component);
        }
        return target;
    }

    private void validateRestartGuard(RuntimeControlRestartReqVO reqVO) {
        if (!"prod".equals(reqVO.getEnvironment())) {
            if (StrUtil.isBlank(reqVO.getReason())) {
                throw exception(RUNTIME_CONTROL_PROD_GUARD_REQUIRED);
            }
            return;
        }
        if (StrUtil.isBlank(reqVO.getReason()) || !"PROD".equals(reqVO.getProdConfirmText())) {
            throw exception(RUNTIME_CONTROL_PROD_GUARD_REQUIRED);
        }
    }

    private record StatusTask(String environment, String component, RuntimeControlProperties.Target target,
                              RuntimeControlCommand command) {
    }

    private record StatusResult(String environment, String component, RuntimeControlStatusRespVO status) {
    }
}
