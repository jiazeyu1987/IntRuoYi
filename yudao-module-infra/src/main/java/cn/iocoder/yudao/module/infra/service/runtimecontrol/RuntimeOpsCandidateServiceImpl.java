package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRollbackCandidateRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestoreCandidateRespVO;
import cn.iocoder.yudao.module.infra.service.file.NasBrowserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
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

    private final RuntimeBackupNasRepository backupRepository;
    private final RuntimeReleasePackageNasRepository releasePackageRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public RuntimeOpsCandidateServiceImpl(RuntimeBackupNasRepository backupRepository,
                                          RuntimeReleasePackageNasRepository releasePackageRepository) {
        this.backupRepository = backupRepository;
        this.releasePackageRepository = releasePackageRepository;
    }

    RuntimeOpsCandidateServiceImpl(cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties properties,
                                   NasBrowserService nasBrowserService) {
        this(new RuntimeBackupNasRepository(properties, nasBrowserService),
                new RuntimeReleasePackageNasRepository(properties, nasBrowserService));
    }

    @Override
    public List<RuntimeControlRollbackCandidateRespVO> listRollbackCandidates() {
        return releasePackageRepository.listReleasePackageDirs().stream()
                .map(this::buildRollbackCandidate)
                .toList();
    }

    @Override
    public List<RuntimeControlRestoreCandidateRespVO> listRestoreCandidates() {
        return backupRepository.listBackupPointDirs().stream()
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

    private RuntimeControlRollbackCandidateRespVO buildRollbackCandidate(
            RuntimeReleasePackageNasRepository.ReleasePackageDir releasePackageDir) {
        String directoryName = releasePackageDir.directoryName();
        String manifestPath = releasePackageManifestPath(releasePackageDir);
        String prodHistoryPath = releasePackageRepository.childPath(releasePackageDir, "prod-latest.json");
        List<String> blockedReasons = new ArrayList<>();
        JsonNode manifest = readReleaseManifest(directoryName, manifestPath, blockedReasons);
        String releaseTag = releaseTag(directoryName, manifest);
        String imageTag = releasePackageImageTag(directoryName, manifest, blockedReasons);
        validateProdHistory(directoryName, prodHistoryPath, blockedReasons);

        RuntimeControlRollbackCandidateRespVO candidate = new RuntimeControlRollbackCandidateRespVO();
        candidate.setCandidateId(ROLLBACK_PREFIX + directoryName);
        candidate.setBackupId(directoryName);
        candidate.setReleaseTag(releaseTag);
        candidate.setImageTag(imageTag);
        candidate.setManifestPath(manifestPath);
        candidate.setProdHistoryPath(prodHistoryPath);
        candidate.setBlockedReasons(blockedReasons);
        candidate.setStatus(blockedReasons.isEmpty() ? STATUS_AVAILABLE : STATUS_BLOCKED);
        return candidate;
    }

    private void validateProdHistory(String directoryName, String prodHistoryPath, List<String> blockedReasons) {
        if (!releasePackageRepository.isRegularFile(prodHistoryPath)) {
            blockedReasons.add("缺少正式服发布历史记录");
            return;
        }
        try {
            JsonNode history = objectMapper.readTree(releasePackageRepository.readText(prodHistoryPath));
            String packageDirectoryName = text(history, "packageDirectoryName");
            if (StrUtil.isBlank(packageDirectoryName)) {
                blockedReasons.add("prod-latest.json 缺少 packageDirectoryName");
            } else if (!directoryName.equals(packageDirectoryName)) {
                blockedReasons.add("prod-latest packageDirectoryName 与目录不一致");
            }
            String environment = text(history, "environment");
            if (StrUtil.isNotBlank(environment) && !"prod".equals(environment)) {
                blockedReasons.add("prod-latest environment 不是 prod");
            }
        } catch (ServiceException ex) {
            blockedReasons.add("正式服发布历史读取失败：" + ex.getMessage());
        } catch (IOException ex) {
            blockedReasons.add("正式服发布历史解析失败：" + ex.getMessage());
        }
    }

    private JsonNode readReleaseManifest(String directoryName, String manifestPath, List<String> blockedReasons) {
        if (!releasePackageRepository.isRegularFile(manifestPath)) {
            blockedReasons.add("缺少 release-manifest.json");
            return null;
        }
        try {
            JsonNode manifest = objectMapper.readTree(releasePackageRepository.readText(manifestPath));
            String packageDirectoryName = text(manifest, "packageDirectoryName");
            if (StrUtil.isNotBlank(packageDirectoryName) && !directoryName.equals(packageDirectoryName)) {
                blockedReasons.add("release-manifest packageDirectoryName 与目录不一致");
            }
            return manifest;
        } catch (ServiceException ex) {
            blockedReasons.add("release-manifest.json 读取失败：" + ex.getMessage());
            return null;
        } catch (IOException ex) {
            blockedReasons.add("release-manifest.json 解析失败：" + ex.getMessage());
            return null;
        }
    }

    private String releaseTag(String directoryName, JsonNode manifest) {
        String releaseTag = text(manifest, "releaseTag");
        if (StrUtil.isNotBlank(releaseTag)) {
            return releaseTag;
        }
        return directoryName;
    }

    private String releasePackageImageTag(String directoryName, JsonNode manifest, List<String> blockedReasons) {
        String packageDirectoryName = text(manifest, "packageDirectoryName");
        if (StrUtil.isBlank(packageDirectoryName)) {
            blockedReasons.add("release-manifest.json 缺少 packageDirectoryName");
            return "";
        }
        if (!directoryName.equals(packageDirectoryName)) {
            return "";
        }
        return packageDirectoryName;
    }

    private RuntimeControlRestoreCandidateRespVO buildRestoreCandidate(RuntimeBackupNasRepository.BackupPointDir backupPointDir) {
        String backupId = backupPointDir.backupId();
        String manifestPath = manifestPath(backupPointDir);
        String checksumPath = backupRepository.childPath(backupPointDir, "manifest", "checksums.txt");
        String rehearsalReportPath = backupRepository.childPath(backupPointDir, "manifest", "rehearsal-report.json");
        String snapshotPath = backupRepository.childPath(backupPointDir, "manifest", "现场快照.md");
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
        candidate.setManifestPath(manifestPath);
        candidate.setChecksumPath(checksumPath);
        candidate.setRehearsalReportPath(rehearsalReportPath);
        candidate.setSnapshotPath(snapshotPath);
        candidate.setBlockedReasons(blockedReasons);
        candidate.setStatus(blockedReasons.isEmpty() ? STATUS_AVAILABLE : STATUS_BLOCKED);
        return candidate;
    }

    private JsonNode readManifest(String backupId, String manifestPath, List<String> blockedReasons) {
        if (!backupRepository.isRegularFile(manifestPath)) {
            blockedReasons.add("缺少 manifest.json");
            return null;
        }
        try {
            JsonNode manifest = objectMapper.readTree(backupRepository.readText(manifestPath));
            String manifestBackupId = text(manifest, "backupId");
            if (StrUtil.isNotBlank(manifestBackupId) && !backupId.equals(manifestBackupId)) {
                blockedReasons.add("manifest backupId 与目录不一致");
            }
            return manifest;
        } catch (ServiceException ex) {
            blockedReasons.add("manifest.json 读取失败：" + ex.getMessage());
            return null;
        } catch (IOException ex) {
            blockedReasons.add("manifest.json 解析失败：" + ex.getMessage());
            return null;
        }
    }

    private String resolveImageTag(RuntimeBackupNasRepository.BackupPointDir backupPointDir,
                                   JsonNode manifest, List<String> blockedReasons) {
        String imageTagPath = backupRepository.childPath(backupPointDir, "deploy", "image-tag.txt");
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

    private void validateRehearsalReport(String rehearsalReportPath, List<String> blockedReasons) {
        if (!backupRepository.isRegularFile(rehearsalReportPath)) {
            blockedReasons.add("缺少恢复演练报告");
            return;
        }
        try {
            JsonNode report = objectMapper.readTree(backupRepository.readText(rehearsalReportPath));
            String status = StrUtil.blankToDefault(text(report, "status"), "").toUpperCase();
            if (!List.of("PASSED", "PASS", "SUCCESS", "SUCCEEDED").contains(status)) {
                blockedReasons.add("恢复演练未通过");
            }
        } catch (ServiceException ex) {
            blockedReasons.add("恢复演练报告读取失败：" + ex.getMessage());
        } catch (IOException ex) {
            blockedReasons.add("恢复演练报告解析失败：" + ex.getMessage());
        }
    }

    private void requireRegularFile(String path, String reason, List<String> blockedReasons) {
        if (!backupRepository.isRegularFile(path)) {
            blockedReasons.add(reason);
        }
    }

    private String readTrimmed(String path) {
        if (!backupRepository.isRegularFile(path)) {
            return "";
        }
        try {
            return backupRepository.readText(path).trim();
        } catch (ServiceException ex) {
            throw exception(RUNTIME_CONTROL_ACTION_PARAMETER_INVALID, "读取候选文件失败：" + ex.getMessage());
        }
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode field = node == null ? null : node.get(fieldName);
        return field == null || field.isNull() ? "" : field.asText();
    }

    private String manifestPath(RuntimeBackupNasRepository.BackupPointDir backupPointDir) {
        return backupRepository.childPath(backupPointDir, "manifest", "manifest.json");
    }

    private String releasePackageManifestPath(RuntimeReleasePackageNasRepository.ReleasePackageDir releasePackageDir) {
        return releasePackageRepository.childPath(releasePackageDir, "release-manifest.json");
    }
}
