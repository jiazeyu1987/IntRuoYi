package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileSignatureDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileSignatureMapper;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileSignatureModeEnum;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SIGNATURE_EVIDENCE_MISSING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SIGNATURE_LOCKED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SIGNATURE_PERSIST_FAILED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_TASK_PASSWORD_INVALID;

@Service
@Validated
public class DccSignatureVerificationServiceImpl implements DccSignatureVerificationService {

    @Resource
    private AdminUserService adminUserService;
    @Resource
    private DccControlledFileSignatureMapper signatureMapper;
    @Resource
    private DccElectronicSignatureAuthorizationService electronicSignatureAuthorizationService;
    @Resource
    private DccElectronicSignatureFailureAuditService electronicSignatureFailureAuditService;
    @Resource
    private DccControlledFileSignatureEvidenceService signatureEvidenceService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void verifyPasswordAndCreateSignature(Long actorId, Long controlledFileId, String taskId,
                                                 String stageCode, String actionType, String password, String comment) {
        electronicSignatureAuthorizationService.validateElectronicSignatureEnabled(actorId);
        String meaningCode = resolveMeaningCode(stageCode, actionType);
        AdminUserDO user = adminUserService.getUser(actorId);
        if (user == null || StrUtil.isBlank(user.getPassword())
                || !adminUserService.isPasswordMatch(password, user.getPassword())) {
            boolean locked = electronicSignatureFailureAuditService.recordPasswordFailure(DccElectronicSignatureFailureAuditCommand.builder()
                    .targetUserId(actorId)
                    .controlledFileId(controlledFileId)
                    .revisionId(controlledFileId)
                    .taskId(taskId)
                    .actionType(normalizeTaskActionResult(actionType))
                    .meaningCode(meaningCode)
                    .failureMessage("password verification failed")
                    .failedAt(LocalDateTime.now())
                    .build());
            if (locked) {
                throw exception(CONTROLLED_FILE_SIGNATURE_LOCKED);
            }
            throw exception(CONTROLLED_FILE_TASK_PASSWORD_INVALID);
        }
        LocalDateTime signedAt = LocalDateTime.now();
        DccControlledFileSignatureEvidence evidence = signatureEvidenceService.createEvidence(
                DccControlledFileSignatureEvidenceCreateReq.builder()
                        .tenantId(TenantContextHolder.getRequiredTenantId())
                        .controlledFileId(controlledFileId)
                        .taskId(taskId)
                        .taskActionResult(normalizeTaskActionResult(actionType))
                        .meaningCode(meaningCode)
                        .signerUserId(actorId)
                        .signerDeptId(user.getDeptId())
                        .signedAt(signedAt)
                        .reasonText(comment)
                        .controlledCopyHashStatus(DccControlledFileSignatureEvidenceServiceImpl.COPY_HASH_STATUS_NOT_APPLICABLE)
                        .build());
        int inserted = signatureMapper.insert(DccControlledFileSignatureDO.builder()
                .controlledFileId(controlledFileId)
                .revisionId(evidence.getRevisionId())
                .versionNo(evidence.getVersionNo())
                .taskId(taskId)
                .actorId(actorId)
                .actorUsernameSnapshot(user.getUsername())
                .actorNicknameSnapshot(user.getNickname())
                .actorDeptIdSnapshot(user.getDeptId())
                .actionType(actionType)
                .meaningCode(meaningCode)
                .meaningLabel(meaningCode)
                .signatureMode(DccControlledFileSignatureModeEnum.PASSWORD.getCode())
                .passwordVerified(Boolean.TRUE)
                .comment(comment)
                .signedAt(signedAt)
                .sourceFileId(evidence.getSourceFileId())
                .sourceFileHash(evidence.getSourceFileHash())
                .sourceFileHashAlgorithm(evidence.getSourceFileHashAlgorithm())
                .sourceFileHashStatus(evidence.getSourceFileHashStatus())
                .controlledCopyFileId(evidence.getControlledCopyFileId())
                .controlledCopyHash(evidence.getControlledCopyHash())
                .controlledCopyHashAlgorithm(evidence.getControlledCopyHashAlgorithm())
                .controlledCopyHashStatus(evidence.getControlledCopyHashStatus())
                .evidencePayloadVersion(evidence.getEvidencePayloadVersion())
                .evidenceKeyVersion(evidence.getEvidenceKeyVersion())
                .evidenceHash(evidence.getEvidenceHash())
                .evidenceHashAlgorithm(evidence.getEvidenceHashAlgorithm())
                .evidenceStatus(evidence.getEvidenceStatus())
                .build());
        if (inserted <= 0) {
            throw exception(CONTROLLED_FILE_SIGNATURE_PERSIST_FAILED);
        }
    }

    private static String normalizeTaskActionResult(String actionType) {
        if (actionType == null) {
            throw exception(CONTROLLED_FILE_SIGNATURE_EVIDENCE_MISSING);
        }
        return switch (actionType) {
            case "APPROVE" -> "APPROVED";
            case "REJECT" -> "REJECTED";
            case "RETURN" -> "RETURNED";
            case "TRANSFER" -> "TRANSFERRED";
            case "ADD_SIGN" -> "SIGN_ADDED";
            case "DISTRIBUTION_ACK" -> "DISTRIBUTION_ACK";
            case "DISTRIBUTION_SIGN" -> "DISTRIBUTION_SIGN";
            default -> throw exception(CONTROLLED_FILE_SIGNATURE_EVIDENCE_MISSING);
        };
    }

    private static String resolveMeaningCode(String stageCode, String actionType) {
        if (stageCode == null) {
            throw exception(CONTROLLED_FILE_SIGNATURE_EVIDENCE_MISSING);
        }
        String stagePrefix = switch (stageCode) {
            case "DOC_CONTROL_REVIEW" -> "DOC_CONTROL_REVIEW";
            case "MATRIX_REVIEW" -> "MATRIX_REVIEW";
            case "MATRIX_APPROVAL" -> "MATRIX_APPROVAL";
            case "DOC_CONTROL_APPROVAL" -> "DOC_CONTROL_APPROVAL";
            case "DISTRIBUTION" -> "DISTRIBUTION";
            default -> throw exception(CONTROLLED_FILE_SIGNATURE_EVIDENCE_MISSING);
        };
        if ("DISTRIBUTION".equals(stagePrefix)) {
            return switch (actionType) {
                case "DISTRIBUTION_ACK" -> "DISTRIBUTION_ACK";
                case "DISTRIBUTION_SIGN" -> "DISTRIBUTION_SIGN";
                default -> throw exception(CONTROLLED_FILE_SIGNATURE_EVIDENCE_MISSING);
            };
        }
        return stagePrefix + "_" + resolveMeaningSuffix(actionType);
    }

    private static String resolveMeaningSuffix(String actionType) {
        if (actionType == null) {
            throw exception(CONTROLLED_FILE_SIGNATURE_EVIDENCE_MISSING);
        }
        return switch (actionType) {
            case "APPROVE" -> "APPROVE";
            case "REJECT" -> "REJECT";
            case "RETURN" -> "RETURN";
            case "TRANSFER" -> "TRANSFER";
            case "ADD_SIGN" -> "ADD_SIGN";
            default -> throw exception(CONTROLLED_FILE_SIGNATURE_EVIDENCE_MISSING);
        };
    }
}
