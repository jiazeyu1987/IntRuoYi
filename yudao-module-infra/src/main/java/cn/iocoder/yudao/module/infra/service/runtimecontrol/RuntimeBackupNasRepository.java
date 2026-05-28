package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasListRespVO;
import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import cn.iocoder.yudao.module.infra.service.file.NasBrowserService;
import cn.iocoder.yudao.module.infra.service.file.NasFileReadResult;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.FILE_NAS_PATH_NOT_DIRECTORY;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.FILE_NAS_PATH_NOT_EXISTS;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_INVALID;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED;

@Component
public class RuntimeBackupNasRepository {

    private final RuntimeControlProperties properties;
    private final NasBrowserService nasBrowserService;

    public RuntimeBackupNasRepository(RuntimeControlProperties properties, NasBrowserService nasBrowserService) {
        this.properties = properties;
        this.nasBrowserService = nasBrowserService;
    }

    public List<BackupPointDir> listBackupPointDirs() {
        String root = backupPointsRoot();
        FileNasListRespVO response = nasBrowserService.listFiles(root);
        return response.getItems().stream()
                .filter(item -> Boolean.TRUE.equals(item.getDir()))
                .map(item -> new BackupPointDir(item.getName(), itemPath(root, item)))
                .sorted(Comparator.comparing(BackupPointDir::backupId).reversed())
                .toList();
    }

    public String backupPointsRoot() {
        String root = properties.getBackupOps().getNasBackupPointsRoot();
        if (StrUtil.isBlank(root)) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "backupOps.nasBackupPointsRoot");
        }
        return normalizeNasPath(root, "backupOps.nasBackupPointsRoot");
    }

    public boolean isRegularFile(String path) {
        String normalized = normalizeNasPath(path, "nasPath");
        String parent = parentPath(normalized);
        String fileName = fileName(normalized);
        try {
            FileNasListRespVO response = nasBrowserService.listFiles(parent);
            return response.getItems().stream()
                    .anyMatch(item -> !Boolean.TRUE.equals(item.getDir()) && fileName.equals(item.getName()));
        } catch (ServiceException ex) {
            if (isMissingPath(ex)) {
                return false;
            }
            throw ex;
        }
    }

    public String readText(String path) {
        String normalized = normalizeNasPath(path, "nasPath");
        NasFileReadResult result = nasBrowserService.readFile(normalized);
        byte[] bytes = Objects.requireNonNull(result.bytes(), "nas file bytes must not be null");
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public String childPath(BackupPointDir backupPointDir, String... segments) {
        return childPath(backupPointDir.path(), segments);
    }

    public String childPath(String basePath, String... segments) {
        List<String> parts = new ArrayList<>();
        appendPathParts(parts, basePath, "basePath");
        for (String segment : segments) {
            appendPathParts(parts, segment, "nasPathSegment");
        }
        return String.join("/", parts);
    }

    private String itemPath(String root, FileNasListRespVO.Item item) {
        if (StrUtil.isNotBlank(item.getPath())) {
            return normalizeNasPath(item.getPath(), "nasItem.path");
        }
        return childPath(root, item.getName());
    }

    private boolean isMissingPath(ServiceException ex) {
        return FILE_NAS_PATH_NOT_EXISTS.getCode().equals(ex.getCode())
                || FILE_NAS_PATH_NOT_DIRECTORY.getCode().equals(ex.getCode());
    }

    private String parentPath(String normalizedPath) {
        int index = normalizedPath.lastIndexOf('/');
        if (index < 0) {
            return "";
        }
        return normalizedPath.substring(0, index);
    }

    private String fileName(String normalizedPath) {
        int index = normalizedPath.lastIndexOf('/');
        if (index < 0) {
            return normalizedPath;
        }
        return normalizedPath.substring(index + 1);
    }

    private String normalizeNasPath(String pathText, String fieldName) {
        List<String> parts = new ArrayList<>();
        appendPathParts(parts, pathText, fieldName);
        if (parts.isEmpty()) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, fieldName);
        }
        return String.join("/", parts);
    }

    private void appendPathParts(List<String> parts, String pathText, String fieldName) {
        String raw = StrUtil.trimToEmpty(pathText).replace("\\", "/");
        if (StrUtil.isBlank(raw)) {
            return;
        }
        for (String part : raw.split("/")) {
            String token = StrUtil.trimToEmpty(part);
            if (StrUtil.isBlank(token) || ".".equals(token)) {
                continue;
            }
            if ("..".equals(token)) {
                throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, fieldName + " 不允许包含 ..");
            }
            parts.add(token);
        }
    }

    public record BackupPointDir(String backupId, String path) {
    }
}
