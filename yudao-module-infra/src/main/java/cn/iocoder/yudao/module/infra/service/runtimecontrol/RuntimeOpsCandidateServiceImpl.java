package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRollbackCandidateRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestoreCandidateRespVO;
import cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_INVALID;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED;

@Service
public class RuntimeOpsCandidateServiceImpl implements RuntimeOpsCandidateService {

    private static final String STATUS_AVAILABLE = "AVAILABLE";
    private static final String STATUS_BLOCKED = "BLOCKED";
    private static final String ROLLBACK_PREFIX = "rollback:";
    private static final String RESTORE_PREFIX = "restore:";

    private final RuntimeControlProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RuntimeOpsCandidateServiceImpl(RuntimeControlProperties properties) {
        this.properties = properties;
    }

    @Override
    public List<RuntimeControlRollbackCandidateRespVO> listRollbackCandidates() {
        return listBackupPointDirs().stream()
                .map(this::buildRollbackCandidate)
                .toList();
    }

    @Override
    public List<RuntimeControlRestoreCandidateRespVO> listRestoreCandidates() {
        return listBackupPointDirs().stream()
                .map(this::buildRestoreCandidate)
                .toList();
    }

    @Override
    public RuntimeControlRollbackCandidateRespVO requireAvailableRollbackCandidate(String candidateId) {
        if (StrUtil.isBlank(candidateId)) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "selectedImageCandidateId");
        }
        RuntimeControlRollbackCandidateRespVO candidate = listRollbackCandidates().stream()
                .filter(item -> candidateId.equals(item.getCandidateId()))
                .findFirst()
                .orElseThrow(() -> exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID,
                        "selectedImageCandidateId 候选不存在：" + candidateId));
        if (!STATUS_AVAILABLE.equals(candidate.getStatus())) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID,
                    "selectedImageCandidateId 候选被阻断：" + String.join("；", candidate.getBlockedReasons()));
        }
        return candidate;
    }

    @Override
    public RuntimeControlRestoreCandidateRespVO requireAvailableRestoreCandidate(String candidateId) {
        if (StrUtil.isBlank(candidateId)) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED, "selectedBackupCandidateId");
        }
        RuntimeControlRestoreCandidateRespVO candidate = listRestoreCandidates().stream()
                .filter(item -> candidateId.equals(item.getCandidateId()))
                .findFirst()
                .orElseThrow(() -> exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID,
                        "selectedBackupCandidateId 候选不存在：" + candidateId));
        if (!STATUS_AVAILABLE.equals(candidate.getStatus())) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID,
                    "selectedBackupCandidateId 候选被阻断：" + String.join("；", candidate.getBlockedReasons()));
        }
        return candidate;
    }

    private RuntimeControlRollbackCandidateRespVO buildRollbackCandidate(Path backupPointDir) {
        String backupId = backupPointDir.getFileName().toString();
        Path manifestPath = manifestPath(backupPointDir);
        List<String> blockedReasons = new ArrayList<>();
        JsonNode manifest = readManifest(backupId, manifestPath, blockedReasons);
        String imageTag = resolveImageTag(backupPointDir, manifest, blockedReasons);

        RuntimeControlRollbackCandidateRespVO candidate = new RuntimeControlRollbackCandidateRespVO();
        candidate.setCandidateId(ROLLBACK_PREFIX + backupId);
        candidate.setBackupId(backupId);
        candidate.setImageTag(imageTag);
        candidate.setManifestPath(manifestPath.toString());
        candidate.setBlockedReasons(blockedReasons);
        candidate.setStatus(blockedReasons.isEmpty() ? STATUS_AVAILABLE : STATUS_BLOCKED);
        return candidate;
    }

    private RuntimeControlRestoreCandidateRespVO buildRestoreCandidate(Path backupPointDir) {
        String backupId = backupPointDir.getFileName().toString();
        Path manifestPath = manifestPath(backupPointDir);
        Path checksumPath = backupPointDir.resolve("manifest").resolve("checksums.txt");
        Path rehearsalReportPath = backupPointDir.resolve("manifest").resolve("rehearsal-report.json");
        Path snapshotPath = backupPointDir.resolve("manifest").resolve("现场快照.md");
        List<String> blockedReasons = new ArrayList<>();
        JsonNode manifest = readManifest(backupId, manifestPath, blockedReasons);
        String imageTag = resolveImageTag(backupPointDir, manifest, blockedReasons);
        requireRegularFile(checksumPath, "缺少 checksum 清单", blockedReasons);
        validateRehearsalReport(rehearsalReportPath, blockedReasons);
        requireRegularFile(snapshotPath, "缺少恢复前现场快照", blockedReasons);

        RuntimeControlRestoreCandidateRespVO candidate = new RuntimeControlRestoreCandidateRespVO();
        candidate.setCandidateId(RESTORE_PREFIX + backupId);
        candidate.setBackupId(backupId);
        candidate.setImageTag(imageTag);
        candidate.setManifestPath(manifestPath.toString());
        candidate.setChecksumPath(checksumPath.toString());
        candidate.setRehearsalReportPath(rehearsalReportPath.toString());
        candidate.setSnapshotPath(snapshotPath.toString());
        candidate.setBlockedReasons(blockedReasons);
        candidate.setStatus(blockedReasons.isEmpty() ? STATUS_AVAILABLE : STATUS_BLOCKED);
        return candidate;
    }

    private List<Path> listBackupPointDirs() {
        Path backupPointsRoot = backupPointsRoot();
        if (!Files.isDirectory(backupPointsRoot) || !Files.isReadable(backupPointsRoot)) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID,
                    "backupPointsRoot 候选目录不存在或不可读：" + backupPointsRoot);
        }
        try (java.util.stream.Stream<Path> stream = Files.list(backupPointsRoot)) {
            return stream.filter(Files::isDirectory)
                    .sorted(Comparator.comparing((Path path) -> path.getFileName().toString()).reversed())
                    .toList();
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "读取候选目录失败：" + ex.getMessage());
        }
    }

    private JsonNode readManifest(String backupId, Path manifestPath, List<String> blockedReasons) {
        if (!Files.isRegularFile(manifestPath)) {
            blockedReasons.add("缺少 manifest.json");
            return null;
        }
        try {
            JsonNode manifest = objectMapper.readTree(manifestPath.toFile());
            String manifestBackupId = text(manifest, "backupId");
            if (StrUtil.isNotBlank(manifestBackupId) && !backupId.equals(manifestBackupId)) {
                blockedReasons.add("manifest backupId 与目录不一致");
            }
            return manifest;
        } catch (IOException ex) {
            blockedReasons.add("manifest.json 解析失败：" + ex.getMessage());
            return null;
        }
    }

    private String resolveImageTag(Path backupPointDir, JsonNode manifest, List<String> blockedReasons) {
        Path imageTagPath = backupPointDir.resolve("deploy").resolve("image-tag.txt");
        String fileImageTag = readTrimmed(imageTagPath);
        String manifestImageTag = manifestImageTag(manifest);
        String imageTag = StrUtil.blankToDefault(manifestImageTag, fileImageTag);
        if (StrUtil.isBlank(imageTag)) {
            blockedReasons.add("缺少镜像标签");
        }
        if (StrUtil.isNotBlank(manifestImageTag) && StrUtil.isNotBlank(fileImageTag)
                && !manifestImageTag.equals(fileImageTag)) {
            blockedReasons.add("manifest.deploy.imageTag 与 deploy/image-tag.txt 不一致");
        }
        return imageTag;
    }

    private String manifestImageTag(JsonNode manifest) {
        if (manifest == null) {
            return "";
        }
        String deployImageTag = text(manifest.at("/deploy"), "imageTag");
        if (StrUtil.isNotBlank(deployImageTag)) {
            return deployImageTag;
        }
        return text(manifest, "imageTag");
    }

    private void validateRehearsalReport(Path rehearsalReportPath, List<String> blockedReasons) {
        if (!Files.isRegularFile(rehearsalReportPath)) {
            blockedReasons.add("缺少恢复演练报告");
            return;
        }
        try {
            JsonNode report = objectMapper.readTree(rehearsalReportPath.toFile());
            String status = StrUtil.blankToDefault(text(report, "status"), "").toUpperCase();
            if (!List.of("PASSED", "PASS", "SUCCESS", "SUCCEEDED").contains(status)) {
                blockedReasons.add("恢复演练未通过");
            }
        } catch (IOException ex) {
            blockedReasons.add("恢复演练报告解析失败：" + ex.getMessage());
        }
    }

    private void requireRegularFile(Path path, String reason, List<String> blockedReasons) {
        if (!Files.isRegularFile(path)) {
            blockedReasons.add(reason);
        }
    }

    private String readTrimmed(Path path) {
        if (!Files.isRegularFile(path)) {
            return "";
        }
        try {
            return Files.readString(path, StandardCharsets.UTF_8).trim();
        } catch (IOException ex) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "读取候选文件失败：" + ex.getMessage());
        }
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode field = node == null ? null : node.get(fieldName);
        return field == null || field.isNull() ? "" : field.asText();
    }

    private Path manifestPath(Path backupPointDir) {
        return backupPointDir.resolve("manifest").resolve("manifest.json");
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
}
