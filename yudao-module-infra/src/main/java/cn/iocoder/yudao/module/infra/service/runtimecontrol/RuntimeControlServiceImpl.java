package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlActionReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlLogRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOperationRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOverviewRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestartReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRollbackCandidateRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestoreCandidateRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlStatusRespVO;
import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_INVALID;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_INVALID_ACTION;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_INVALID_TARGET;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_LOG_NOT_EXISTS;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_LOG_PATH_INVALID;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_PROD_GUARD_REQUIRED;

@Service
public class RuntimeControlServiceImpl implements RuntimeControlService {

    private static final int OPERATION_HISTORY_LIMIT = 50;
    private static final int DEFAULT_LOG_TAIL_BYTES = 64 * 1024;
    private static final int MAX_LOG_TAIL_BYTES = 256 * 1024;

    private final RuntimeControlProperties properties;
    private final RuntimeControlCommandExecutor commandExecutor;
    private final RuntimeControlOperationStore operationStore;
    private final RuntimeOpsResponsibilityService responsibilityService;
    private final RuntimeOpsCandidateService candidateService;
    private final ExecutorService operationExecutor = Executors.newCachedThreadPool();

    @Autowired
    public RuntimeControlServiceImpl(RuntimeControlProperties properties,
                                     RuntimeControlCommandExecutor commandExecutor,
                                     RuntimeControlOperationStore operationStore,
                                     RuntimeOpsResponsibilityService responsibilityService,
                                     RuntimeOpsCandidateService candidateService) {
        this.properties = properties;
        this.commandExecutor = commandExecutor;
        this.operationStore = operationStore;
        this.responsibilityService = responsibilityService;
        this.candidateService = candidateService;
    }

    public RuntimeControlServiceImpl(RuntimeControlProperties properties,
                                     RuntimeControlCommandExecutor commandExecutor,
                                     RuntimeControlOperationStore operationStore,
                                     RuntimeOpsResponsibilityService responsibilityService) {
        this(properties, commandExecutor, operationStore, responsibilityService,
                new RuntimeOpsCandidateServiceImpl(properties));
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
        String operator = requireOperator(requestedBy, "requestedBy");
        RuntimeControlProperties.Environment environment = properties.getEnvironments().get(reqVO.getEnvironment());
        RuntimeControlProperties.Target target = validateTarget(reqVO.getEnvironment(), reqVO.getComponent());
        validateRestartGuard(reqVO);

        RuntimeControlOperationRespVO operation = new RuntimeControlOperationRespVO();
        operation.setOperationId(UUID.randomUUID().toString());
        operation.setRequestedBy(operator);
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
    public RuntimeControlOperationRespVO executeAction(RuntimeControlActionReqVO reqVO, String requestedBy) {
        String operator = requireOperator(requestedBy, "requestedBy");
        RuntimeControlOperationAction action = RuntimeControlOperationAction.fromAction(reqVO.getAction());
        if (action == null) {
            throw exception(RUNTIME_CONTROL_INVALID_ACTION, reqVO.getAction());
        }
        validateActionGuard(action, reqVO);

        RuntimeControlOperationRespVO operation = new RuntimeControlOperationRespVO();
        operation.setOperationId(UUID.randomUUID().toString());
        operation.setRequestedBy(operator);
        operation.setRequestedAt(LocalDateTime.now());
        operation.setEnvironment(action.getEnvironment());
        operation.setComponent("ops");
        operation.setAction(action.getAction());
        operation.setActionLabel(action.getLabel());
        operation.setParameters(action.safeParameters(reqVO));
        operation.setReason(StrUtil.trim(reqVO.getReason()));
        operation.setStatus("running");
        operation.setSummary(action.getLabel() + " dispatched");
        Path logPath = operationStore.getOperationLogPath(operation.getOperationId());
        operation.setResultLogPath(logPath.toString());
        operationStore.initializeLog(logPath);
        operationStore.save(operation);

        RuntimeControlCommand command = new RuntimeControlCommand(action.getEnvironment(), "ops",
                action.resolveScriptPath(properties), action.buildArguments(reqVO, operation.getRequestedBy(), properties));
        if (action.requiresDetachedLinuxLocalRunner(properties)) {
            operationExecutor.submit(() -> executeDetachedActionCommand(operation.getOperationId(), action, command, logPath));
        } else {
            operationExecutor.submit(() -> executeActionCommand(operation.getOperationId(), action, command, logPath));
        }
        return operation;
    }

    @Override
    public RuntimeControlLogRespVO getOperationLog(String operationId, Integer maxBytes) {
        RuntimeControlOperationRespVO operation = operationStore.findById(operationId);
        if (operation == null) {
            throw exception(RUNTIME_CONTROL_LOG_NOT_EXISTS, operationId);
        }
        Path logPath = validateRegisteredLogPath(operation);
        if (!Files.isRegularFile(logPath)) {
            throw exception(RUNTIME_CONTROL_LOG_NOT_EXISTS, operationId);
        }
        int tailBytes = normalizeTailBytes(maxBytes);
        try {
            byte[] bytes = readTailBytes(logPath, tailBytes);
            long length = Files.size(logPath);
            RuntimeControlLogRespVO respVO = new RuntimeControlLogRespVO();
            respVO.setOperationId(operationId);
            respVO.setStatus(operation.getStatus());
            respVO.setContent(new String(bytes, StandardCharsets.UTF_8));
            respVO.setLength(length);
            respVO.setTruncated(length > bytes.length);
            respVO.setLogPath(logPath.toString());
            return respVO;
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_LOG_NOT_EXISTS, ex.getMessage());
        }
    }

    @Override
    public List<RuntimeControlOperationRespVO> getOperations() {
        return operationStore.listLatest(OPERATION_HISTORY_LIMIT);
    }

    private void executeActionCommand(String operationId, RuntimeControlOperationAction action,
                                      RuntimeControlCommand command, Path logPath) {
        try {
            commandExecutor.executeOperation(command, logPath);
            operationStore.updateStatus(operationId, "succeeded", action.getLabel() + " completed");
        } catch (RuntimeException ex) {
            operationStore.updateStatus(operationId, "failed", StrUtil.blankToDefault(ex.getMessage(), "Operation failed"));
            throw ex;
        }
    }

    private void executeDetachedActionCommand(String operationId, RuntimeControlOperationAction action,
                                             RuntimeControlCommand command, Path logPath) {
        try {
            commandExecutor.executeDetachedOperation(command, logPath, operationId, action.getLabel() + " completed");
        } catch (RuntimeException ex) {
            operationStore.updateStatus(operationId, "failed", StrUtil.blankToDefault(ex.getMessage(), "Operation failed"));
            throw ex;
        }
    }

    private RuntimeControlStatusRespVO buildStatus(String environment, String component,
                                                   RuntimeControlProperties.Target target,
                                                   RuntimeControlStatusResult statusResult) {
        RuntimeControlStatusRespVO respVO = new RuntimeControlStatusRespVO();
        respVO.setStatus(statusResult.getStatus());
        respVO.setHttpStatus(statusResult.getHttpStatus());
        respVO.setRuntimeState(statusResult.getRuntimeState());
        respVO.setUrl(resolveStatusUrl(environment, component, target, statusResult));
        respVO.setPort(resolveStatusPort(environment, component, target, statusResult));
        respVO.setActionEnabled(target.isActionEnabled() && StrUtil.isBlank(statusResult.getBlockedReason()));
        respVO.setBlockedReason(StrUtil.blankToDefault(target.getBlockedReason(), statusResult.getBlockedReason()));
        respVO.setLastOperation(operationStore.findLatest(environment, component));
        return respVO;
    }

    private String resolveStatusUrl(String environment, String component, RuntimeControlProperties.Target target,
                                    RuntimeControlStatusResult statusResult) {
        if (!"local".equals(environment)) {
            return target.getUrl();
        }
        if ("intruoyi-backend".equals(component) && statusResult.getBackendPort() != null) {
            return "http://127.0.0.1:" + statusResult.getBackendPort() + "/actuator/health";
        }
        if (("intruoyi-frontend".equals(component) || "intruoyi-full".equals(component))
                && statusResult.getFrontendPort() != null) {
            return "http://127.0.0.1:" + statusResult.getFrontendPort() + "/";
        }
        return target.getUrl();
    }

    private Integer resolveStatusPort(String environment, String component, RuntimeControlProperties.Target target,
                                      RuntimeControlStatusResult statusResult) {
        if (!"local".equals(environment)) {
            return target.getPort();
        }
        if ("intruoyi-backend".equals(component) && statusResult.getBackendPort() != null) {
            return statusResult.getBackendPort();
        }
        if ("intruoyi-frontend".equals(component) && statusResult.getFrontendPort() != null) {
            return statusResult.getFrontendPort();
        }
        return target.getPort();
    }

    private RuntimeControlProperties.Target validateTarget(String environment, String component) {
        RuntimeControlProperties.Target target = properties.getTarget(environment, component);
        if (target == null) {
            throw exception(RUNTIME_CONTROL_INVALID_TARGET, environment, component);
        }
        return target;
    }

    private String requireOperator(String operator, String fieldName) {
        if (StrUtil.isBlank(operator)) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, fieldName);
        }
        return StrUtil.trim(operator);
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

    private void validateActionGuard(RuntimeControlOperationAction action, RuntimeControlActionReqVO reqVO) {
        if (StrUtil.isBlank(reqVO.getReason())) {
            throw exception(RUNTIME_CONTROL_PROD_GUARD_REQUIRED);
        }
        if (action.isProdConfirmRequired() && !"PROD".equals(reqVO.getProdConfirmText())) {
            throw exception(RUNTIME_CONTROL_PROD_GUARD_REQUIRED);
        }
        if (action.requiresPublishScope()) {
            if (StrUtil.isBlank(reqVO.getPublishScope())) {
                throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "publishScope");
            }
            if (!action.supportsPublishScope(reqVO.getPublishScope())) {
                throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "publishScope");
            }
        } else if (StrUtil.isNotBlank(reqVO.getPublishScope())) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "publishScope");
        }
        if (action.requiresSelectedImageCandidateId() && StrUtil.isBlank(reqVO.getSelectedImageCandidateId())) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "selectedImageCandidateId");
        }
        if (action.requiresSelectedBackupCandidateId() && StrUtil.isBlank(reqVO.getSelectedBackupCandidateId())) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "selectedBackupCandidateId");
        }
        if (action == RuntimeControlOperationAction.ROLLBACK_APP && StrUtil.isNotBlank(reqVO.getSelectedImageTag())) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "selectedImageTag 只能由服务端候选解析");
        }
        if (action == RuntimeControlOperationAction.RESTORE_DATA && StrUtil.isNotBlank(reqVO.getSelectedBackupId())) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "selectedBackupId 只能由服务端候选解析");
        }
        if (action.requiresResponsibilityGate()) {
            responsibilityService.validateRequiredOwners(action.getEnvironment(), action.getAction());
        }
        if (action == RuntimeControlOperationAction.ROLLBACK_APP) {
            RuntimeControlRollbackCandidateRespVO candidate =
                    candidateService.requireAvailableRollbackCandidate(reqVO.getSelectedImageCandidateId());
            reqVO.setSelectedImageTag(candidate.getImageTag());
        }
        if (action == RuntimeControlOperationAction.RESTORE_DATA) {
            RuntimeControlRestoreCandidateRespVO candidate =
                    candidateService.requireAvailableRestoreCandidate(reqVO.getSelectedBackupCandidateId());
            reqVO.setSelectedBackupId(candidate.getBackupId());
        }
    }

    private Path validateRegisteredLogPath(RuntimeControlOperationRespVO operation) {
        if (StrUtil.isBlank(operation.getResultLogPath())) {
            throw exception(RUNTIME_CONTROL_LOG_NOT_EXISTS, operation.getOperationId());
        }
        Path stateDir = operationStore.getStateDir().toAbsolutePath().normalize();
        Path logPath = Path.of(operation.getResultLogPath()).toAbsolutePath().normalize();
        if (!logPath.startsWith(stateDir)) {
            throw exception(RUNTIME_CONTROL_LOG_PATH_INVALID, operation.getResultLogPath());
        }
        return logPath;
    }

    private int normalizeTailBytes(Integer maxBytes) {
        if (maxBytes == null || maxBytes <= 0) {
            return DEFAULT_LOG_TAIL_BYTES;
        }
        return Math.min(maxBytes, MAX_LOG_TAIL_BYTES);
    }

    private byte[] readTailBytes(Path logPath, int maxBytes) throws IOException {
        long length = Files.size(logPath);
        if (length <= maxBytes) {
            return Files.readAllBytes(logPath);
        }
        try (java.io.InputStream inputStream = Files.newInputStream(logPath)) {
            inputStream.skipNBytes(length - maxBytes);
            return inputStream.readAllBytes();
        }
    }

    private record StatusTask(String environment, String component, RuntimeControlProperties.Target target,
                              RuntimeControlCommand command) {
    }

    private record StatusResult(String environment, String component, RuntimeControlStatusRespVO status) {
    }
}
