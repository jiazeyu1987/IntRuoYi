package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOperationRespVO;
import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_OPERATION_STORE_FAILED;

@Component
public class RuntimeControlOperationStore {

    private final RuntimeControlProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    public RuntimeControlOperationStore(RuntimeControlProperties properties) {
        this.properties = properties;
    }

    public Path getOperationPath(String operationId) {
        return stateDir().resolve(operationId + ".json");
    }

    public void save(RuntimeControlOperationRespVO operation) {
        try {
            Files.createDirectories(stateDir());
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(getOperationPath(operation.getOperationId()).toFile(), operation);
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_OPERATION_STORE_FAILED, ex.getMessage());
        }
    }

    public List<RuntimeControlOperationRespVO> listLatest(int limit) {
        try {
            if (!Files.isDirectory(stateDir())) {
                return List.of();
            }
            return Files.list(stateDir())
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted(Comparator.comparing((Path path) -> path.toFile().lastModified()).reversed())
                    .limit(limit)
                    .map(this::read)
                    .toList();
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_OPERATION_STORE_FAILED, ex.getMessage());
        }
    }

    public RuntimeControlOperationRespVO findLatest(String environment, String component) {
        return listLatest(200).stream()
                .filter(operation -> environment.equals(operation.getEnvironment())
                        && component.equals(operation.getComponent()))
                .findFirst()
                .orElse(null);
    }

    private RuntimeControlOperationRespVO read(Path path) {
        try {
            return objectMapper.readValue(path.toFile(), RuntimeControlOperationRespVO.class);
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_OPERATION_STORE_FAILED, ex.getMessage());
        }
    }

    private Path stateDir() {
        return Path.of(properties.getStateDir()).normalize();
    }
}
