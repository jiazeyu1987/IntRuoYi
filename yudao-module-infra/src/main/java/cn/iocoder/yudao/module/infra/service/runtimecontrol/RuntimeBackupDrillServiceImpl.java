package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlBackupPointRespVO;
import cn.iocoder.yudao.module.infra.service.file.NasBrowserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_INVALID;
import static cn.iocoder.yudao.module.infra.enums.ErrorCodeConstants.RUNTIME_CONTROL_ACTION_PARAMETER_REQUIRED;

@Service
public class RuntimeBackupDrillServiceImpl implements RuntimeBackupDrillService {

    private static final String STATUS_RECOVERABLE = "RECOVERABLE";
    private static final String STATUS_UNRECOVERABLE = "UNRECOVERABLE";

    private final RuntimeBackupNasRepository backupRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public RuntimeBackupDrillServiceImpl(RuntimeBackupNasRepository backupRepository) {
        this.backupRepository = backupRepository;
    }

    RuntimeBackupDrillServiceImpl(cn.iocoder.yudao.module.infra.framework.runtimecontrol.config.RuntimeControlProperties properties,
                                  NasBrowserService nasBrowserService) {
        this(new RuntimeBackupNasRepository(properties, nasBrowserService));
    }

    @Override
    public List<RuntimeControlBackupPointRespVO> listBackupPoints() {
        return backupRepository.listBackupPointDirs().stream()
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

    private RuntimeControlBackupPointRespVO buildBackupPoint(RuntimeBackupNasRepository.BackupPointDir backupPointDir) {
        String backupId = backupPointDir.backupId();
        String manifestPath = backupRepository.childPath(backupPointDir, "manifest", "manifest.json");
        String checksumPath = backupRepository.childPath(backupPointDir, "manifest", "checksums.txt");
        String rehearsalReportPath = backupRepository.childPath(backupPointDir, "manifest", "rehearsal-report.json");
        String snapshotPath = backupRepository.childPath(backupPointDir, "manifest", "现场快照.md");
        List<String> reasons = new ArrayList<>();

        readManifest(backupId, manifestPath, reasons);
        validateChecksum(checksumPath, reasons);
        LocalDateTime lastVerifiedAt = validateRehearsalReport(rehearsalReportPath, reasons);
        validateSnapshot(snapshotPath, reasons);

        RuntimeControlBackupPointRespVO backupPoint = new RuntimeControlBackupPointRespVO();
        backupPoint.setBackupId(backupId);
        backupPoint.setManifestPath(manifestPath);
        backupPoint.setChecksumPath(checksumPath);
        backupPoint.setRehearsalReportPath(rehearsalReportPath);
        backupPoint.setSnapshotPath(snapshotPath);
        backupPoint.setLastVerifiedAt(lastVerifiedAt);
        backupPoint.setUnrecoverableReasons(reasons);
        backupPoint.setRecoverabilityStatus(reasons.isEmpty() ? STATUS_RECOVERABLE : STATUS_UNRECOVERABLE);
        return backupPoint;
    }

    private void readManifest(String backupId, String manifestPath, List<String> reasons) {
        if (!backupRepository.isRegularFile(manifestPath)) {
            reasons.add("manifest.json 缺失");
            return;
        }
        try {
            JsonNode manifest = objectMapper.readTree(backupRepository.readText(manifestPath));
            String manifestBackupId = text(manifest, "backupId");
            if (StrUtil.isNotBlank(manifestBackupId) && !backupId.equals(manifestBackupId)) {
                reasons.add("manifest backupId 与目录不一致");
            }
        } catch (ServiceException ex) {
            reasons.add("manifest.json 读取失败：" + ex.getMessage());
        } catch (IOException ex) {
            reasons.add("manifest.json 解析失败：" + ex.getMessage());
        }
    }

    private void validateChecksum(String checksumPath, List<String> reasons) {
        if (!backupRepository.isRegularFile(checksumPath)) {
            reasons.add("checksum 清单缺失");
            return;
        }
        try {
            if (backupRepository.readText(checksumPath).isBlank()) {
                reasons.add("checksum 清单为空");
            }
        } catch (ServiceException ex) {
            reasons.add("checksum 清单读取失败：" + ex.getMessage());
        }
    }

    private LocalDateTime validateRehearsalReport(String rehearsalReportPath, List<String> reasons) {
        if (!backupRepository.isRegularFile(rehearsalReportPath)) {
            reasons.add("恢复演练报告缺失");
            return null;
        }
        try {
            JsonNode report = objectMapper.readTree(backupRepository.readText(rehearsalReportPath));
            String status = StrUtil.blankToDefault(text(report, "status"), "").toUpperCase();
            if (!List.of("PASSED", "PASS", "SUCCESS", "SUCCEEDED").contains(status)) {
                reasons.add("恢复演练未通过");
            }
            LocalDateTime verifiedAt = parseVerifiedAt(report, reasons);
            if (verifiedAt == null) {
                reasons.add("恢复演练报告缺少最近验证时间");
            }
            return verifiedAt;
        } catch (ServiceException ex) {
            reasons.add("恢复演练报告读取失败：" + ex.getMessage());
            return null;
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

    private void validateSnapshot(String snapshotPath, List<String> reasons) {
        if (!backupRepository.isRegularFile(snapshotPath)) {
            reasons.add("恢复前现场快照缺失");
        }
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
