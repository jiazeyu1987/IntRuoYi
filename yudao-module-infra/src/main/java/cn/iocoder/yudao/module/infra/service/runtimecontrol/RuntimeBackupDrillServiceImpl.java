package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlBackupPointRespVO;
import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_INVALID;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED;

@Service
public class RuntimeBackupDrillServiceImpl implements RuntimeBackupDrillService {

    private static final String STATUS_RECOVERABLE = "RECOVERABLE";
    private static final String STATUS_UNRECOVERABLE = "UNRECOVERABLE";

    private final RuntimeControlProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RuntimeBackupDrillServiceImpl(RuntimeControlProperties properties) {
        this.properties = properties;
    }

    @Override
    public List<RuntimeControlBackupPointRespVO> listBackupPoints() {
        return listBackupPointDirs().stream()
                .map(this::buildBackupPoint)
                .toList();
    }

    @Override
    public RuntimeControlBackupPointRespVO getBackupPoint(String backupId) {
        if (StrUtil.isBlank(backupId)) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "backupId");
        }
        if (backupId.contains("..") || backupId.contains("/") || backupId.contains("\\")) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "backupId 不合法：" + backupId);
        }
        return listBackupPoints().stream()
                .filter(backupPoint -> backupId.equals(backupPoint.getBackupId()))
                .findFirst()
                .orElseThrow(() -> exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "备份点不存在：" + backupId));
    }

    private RuntimeControlBackupPointRespVO buildBackupPoint(Path backupPointDir) {
        String backupId = backupPointDir.getFileName().toString();
        Path manifestPath = backupPointDir.resolve("manifest").resolve("manifest.json");
        Path checksumPath = backupPointDir.resolve("manifest").resolve("checksums.txt");
        Path rehearsalReportPath = backupPointDir.resolve("manifest").resolve("rehearsal-report.json");
        Path snapshotPath = backupPointDir.resolve("manifest").resolve("现场快照.md");
        List<String> reasons = new ArrayList<>();

        readManifest(backupId, manifestPath, reasons);
        validateChecksum(checksumPath, reasons);
        LocalDateTime lastVerifiedAt = validateRehearsalReport(rehearsalReportPath, reasons);
        validateSnapshot(snapshotPath, reasons);

        RuntimeControlBackupPointRespVO backupPoint = new RuntimeControlBackupPointRespVO();
        backupPoint.setBackupId(backupId);
        backupPoint.setManifestPath(manifestPath.toString());
        backupPoint.setChecksumPath(checksumPath.toString());
        backupPoint.setRehearsalReportPath(rehearsalReportPath.toString());
        backupPoint.setSnapshotPath(snapshotPath.toString());
        backupPoint.setLastVerifiedAt(lastVerifiedAt);
        backupPoint.setUnrecoverableReasons(reasons);
        backupPoint.setRecoverabilityStatus(reasons.isEmpty() ? STATUS_RECOVERABLE : STATUS_UNRECOVERABLE);
        return backupPoint;
    }

    private void readManifest(String backupId, Path manifestPath, List<String> reasons) {
        if (!Files.isRegularFile(manifestPath)) {
            reasons.add("manifest.json 缺失");
            return;
        }
        try {
            JsonNode manifest = objectMapper.readTree(manifestPath.toFile());
            String manifestBackupId = text(manifest, "backupId");
            if (StrUtil.isNotBlank(manifestBackupId) && !backupId.equals(manifestBackupId)) {
                reasons.add("manifest backupId 与目录不一致");
            }
        } catch (IOException ex) {
            reasons.add("manifest.json 解析失败：" + ex.getMessage());
        }
    }

    private void validateChecksum(Path checksumPath, List<String> reasons) {
        if (!Files.isRegularFile(checksumPath)) {
            reasons.add("checksum 清单缺失");
            return;
        }
        try {
            if (Files.readString(checksumPath, StandardCharsets.UTF_8).isBlank()) {
                reasons.add("checksum 清单为空");
            }
        } catch (IOException ex) {
            reasons.add("checksum 清单读取失败：" + ex.getMessage());
        }
    }

    private LocalDateTime validateRehearsalReport(Path rehearsalReportPath, List<String> reasons) {
        if (!Files.isRegularFile(rehearsalReportPath)) {
            reasons.add("恢复演练报告缺失");
            return null;
        }
        try {
            JsonNode report = objectMapper.readTree(rehearsalReportPath.toFile());
            String status = StrUtil.blankToDefault(text(report, "status"), "").toUpperCase();
            if (!List.of("PASSED", "PASS", "SUCCESS", "SUCCEEDED").contains(status)) {
                reasons.add("恢复演练未通过");
            }
            LocalDateTime verifiedAt = parseVerifiedAt(report, reasons);
            if (verifiedAt == null) {
                reasons.add("恢复演练报告缺少最近验证时间");
            }
            return verifiedAt;
        } catch (IOException ex) {
            reasons.add("恢复演练报告解析失败：" + ex.getMessage());
            return null;
        }
    }

    private LocalDateTime parseVerifiedAt(JsonNode report, List<String> reasons) {
        String value = firstText(report, List.of("verifiedAt", "completedAt", "finishedAt", "sampledAt"));
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException ex) {
            reasons.add("恢复演练最近验证时间解析失败：" + ex.getMessage());
            return null;
        }
    }

    private void validateSnapshot(Path snapshotPath, List<String> reasons) {
        if (!Files.isRegularFile(snapshotPath)) {
            reasons.add("恢复前现场快照缺失");
        }
    }

    private List<Path> listBackupPointDirs() {
        Path backupPointsRoot = backupPointsRoot();
        if (!Files.isDirectory(backupPointsRoot) || !Files.isReadable(backupPointsRoot)) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID,
                    "backupPointsRoot 目录不存在或不可读：" + backupPointsRoot);
        }
        try (java.util.stream.Stream<Path> stream = Files.list(backupPointsRoot)) {
            return stream.filter(Files::isDirectory)
                    .sorted(Comparator.comparing((Path path) -> path.getFileName().toString()).reversed())
                    .toList();
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "读取备份点目录失败：" + ex.getMessage());
        }
    }

    private Path backupPointsRoot() {
        Path configPath = backupOpsConfigPath();
        if (!Files.isRegularFile(configPath) || !Files.isReadable(configPath)) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID,
                    "backup-ops 配置文件不存在或不可读：" + configPath);
        }
        try {
            JsonNode root = objectMapper.readTree(configPath.toFile());
            String backupPointsRoot = text(root.at("/servers/test"), "backupPointsRoot");
            if (StrUtil.isBlank(backupPointsRoot)) {
                throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "servers.test.backupPointsRoot");
            }
            return Path.of(backupPointsRoot).normalize();
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID,
                    "backup-ops 配置解析失败：" + ex.getMessage());
        }
    }

    private Path backupOpsConfigPath() {
        RuntimeControlProperties.BackupOps backupOps = properties.getBackupOps();
        String configPath = backupOps.isLinuxLocal() ? backupOps.getLinuxConfigPath() : backupOps.getConfigPath();
        if (StrUtil.isBlank(configPath)) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "backupOps.configPath");
        }
        Path path = Path.of(configPath);
        if (path.isAbsolute()) {
            return path.normalize();
        }
        return Path.of(properties.getRepoRoot()).resolve(path).normalize();
    }

    private String firstText(JsonNode node, List<String> fieldNames) {
        for (String fieldName : fieldNames) {
            String value = text(node, fieldName);
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        return "";
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode field = node == null ? null : node.get(fieldName);
        return field == null || field.isNull() ? "" : field.asText();
    }
}
