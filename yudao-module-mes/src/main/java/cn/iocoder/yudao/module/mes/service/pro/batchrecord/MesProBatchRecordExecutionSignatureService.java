package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.dcc.service.file.DccElectronicSignatureAuthorizationService;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionSignatureDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProBatchRecordExecutionSignatureMapper;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_SIGNATURE_NOT_AUTHORIZED;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PASSWORD_INVALID;
import static cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProBatchRecordExecutionErrorCodeConstants.PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED;

@Service
public class MesProBatchRecordExecutionSignatureService {

    public static final String ACTION_SUBMIT = "SUBMIT";
    public static final String ACTION_APPROVE = "APPROVE";
    public static final String ACTION_REJECT = "REJECT";
    public static final String ACTION_ARCHIVE_SEAL = "ARCHIVE_SEAL";
    public static final String ACTION_FIELD_CHANGE = "FIELD_CHANGE";
    public static final String ACTION_FORM_REVIEW = "FORM_REVIEW";
    public static final String SIGNATURE_MODE_PASSWORD = "PASSWORD";
    public static final String SIGNATURE_TIME_MODE_SERVER = "SERVER_TIME";
    public static final String SIGNATURE_TIME_MODE_USER_SELECTED = "USER_SELECTED";
    public static final String SIGNATURE_TIME_POLICY_VERSION = "EDHR_SIGNATURE_TIME_V1";
    public static final String DEFAULT_SIGNATURE_TIME_ZONE = "Asia/Shanghai";

    @Resource
    private AdminUserService adminUserService;
    @Resource
    private DccElectronicSignatureAuthorizationService authorizationService;
    @Resource
    private MesProBatchRecordExecutionSignatureMapper signatureMapper;

    @Transactional(rollbackFor = Exception.class)
    public Long recordSubmitSignature(Long executionId, String password, String comment) {
        return recordSignature(executionId, password, comment, ACTION_SUBMIT);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long recordSubmitSignature(Long executionId, String password, String comment,
                                      MesProBatchRecordExecutionSignatureTimeCommand signatureTimeCommand) {
        return recordSignature(executionId, password, comment, ACTION_SUBMIT, signatureTimeCommand);
    }

    @Transactional(rollbackFor = Exception.class)
    public void attachSubmitSignatureProcessInstance(Long signatureId, Long executionId, String processInstanceId) {
        if (signatureId == null || executionId == null || StrUtil.isBlank(processInstanceId)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
        MesProBatchRecordExecutionSignatureDO signature = signatureMapper.selectById(signatureId);
        if (signature == null || !executionId.equals(signature.getExecutionId())
                || !StrUtil.equals(ACTION_SUBMIT, signature.getActionType())) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
        int updated = signatureMapper.updateById(new MesProBatchRecordExecutionSignatureDO()
                .setId(signatureId)
                .setProcessInstanceId(processInstanceId));
        if (updated <= 0) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Long recordApprovalSignature(MesProBatchRecordExecutionApprovalSignatureCommand command) {
        String actionType = ACTION_APPROVE.equals(command.getApprovalResult()) ? ACTION_APPROVE : ACTION_REJECT;
        return recordSignature(command.getExecutionId(), command.getPassword(), command.getComment(), actionType,
                command.getProcessInstanceId(), command.getBpmTaskId(), command.getBpmTaskDefinitionKey(),
                command.getBpmTaskName(), command.getSignatureCellKey(), command.getSignatureRowIndex(),
                command.getSignatureColumnIndex(), command.getReviewSourceType(), command.getReviewSourceId(),
                command.getReviewSourceName(), command.getApprovalResult(), command.getReason(),
                command.getFieldAuditRevision(), command.getFieldAuditHeadHash(), command.getCellValuesHash(),
                command.getSignatureTimeCommand());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long recordArchiveSealSignature(Long executionId, String password, String comment) {
        return recordSignature(executionId, password, comment, ACTION_ARCHIVE_SEAL);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long recordArchiveSealSignature(Long executionId, String password, String comment,
                                           MesProBatchRecordExecutionSignatureTimeCommand signatureTimeCommand) {
        return recordSignature(executionId, password, comment, ACTION_ARCHIVE_SEAL, signatureTimeCommand);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long recordFormReviewSignature(Long executionId, String password, String comment,
                                          Long fieldAuditRevision, String fieldAuditHeadHash, String cellValuesHash) {
        return recordFormReviewSignature(executionId, password, comment, fieldAuditRevision, fieldAuditHeadHash,
                cellValuesHash, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long recordFormReviewSignature(Long executionId, String password, String comment,
                                          Long fieldAuditRevision, String fieldAuditHeadHash, String cellValuesHash,
                                          MesProBatchRecordExecutionSignatureTimeCommand signatureTimeCommand) {
        if (fieldAuditRevision == null || StrUtil.isBlank(fieldAuditHeadHash) || StrUtil.isBlank(cellValuesHash)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
        return recordSignature(executionId, password, comment, ACTION_FORM_REVIEW,
                null, null, null, null, null, null, null, null, null, null, null, null,
                fieldAuditRevision, fieldAuditHeadHash, cellValuesHash, signatureTimeCommand);
    }

    @Transactional(rollbackFor = Exception.class)
    public void bindSignatureFieldAuditEvidence(Long signatureId, Long executionId, Long fieldAuditRevision,
                                                String fieldAuditHeadHash, String cellValuesHash) {
        if (signatureId == null || executionId == null || fieldAuditRevision == null
                || StrUtil.isBlank(fieldAuditHeadHash) || StrUtil.isBlank(cellValuesHash)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
        MesProBatchRecordExecutionSignatureDO signature = signatureMapper.selectById(signatureId);
        if (signature == null || !executionId.equals(signature.getExecutionId())) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
        int updated = signatureMapper.updateById(new MesProBatchRecordExecutionSignatureDO()
                .setId(signatureId)
                .setFieldAuditRevision(fieldAuditRevision)
                .setFieldAuditHeadHash(fieldAuditHeadHash)
                .setCellValuesHash(cellValuesHash));
        if (updated <= 0) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public MesProBatchRecordExecutionFieldAuditSignatureResult recordFieldChangeSignature(
            MesProBatchRecordExecutionFieldAuditSignatureCommand command) {
        Long actorId = SecurityFrameworkUtils.getLoginUserId();
        if (actorId == null || !authorizationService.isElectronicSignatureEnabled(actorId)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_NOT_AUTHORIZED);
        }
        AdminUserDO user = adminUserService.getUser(actorId);
        if (user == null || StrUtil.isBlank(user.getPassword())
                || !adminUserService.isPasswordMatch(command.getPassword(), user.getPassword())) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PASSWORD_INVALID);
        }
        LocalDateTime signedAt = nowAtDatabasePrecision();
        SignatureTimeEvidence signatureTimeEvidence =
                buildSignatureTimeEvidence(command.getExecutionId(), ACTION_FIELD_CHANGE, actorId, signedAt,
                        command.getSignatureTimeCommand());
        MesProBatchRecordExecutionSignatureDO signature = MesProBatchRecordExecutionSignatureDO.builder()
                .executionId(command.getExecutionId())
                .actorId(actorId)
                .actionType(ACTION_FIELD_CHANGE)
                .signatureMode(SIGNATURE_MODE_PASSWORD)
                .passwordVerified(Boolean.TRUE)
                .comment(StrUtil.blankToDefault(StrUtil.trim(command.getReasonText()), null))
                .signedAt(signedAt)
                .selectedSignedAt(signatureTimeEvidence.selectedSignedAt())
                .signatureDisplayAt(signatureTimeEvidence.signatureDisplayAt())
                .signatureTimeMode(signatureTimeEvidence.signatureTimeMode())
                .selectedTimeZone(signatureTimeEvidence.selectedTimeZone())
                .selectedTimeReason(signatureTimeEvidence.selectedTimeReason())
                .selectedTimePolicyVersion(signatureTimeEvidence.selectedTimePolicyVersion())
                .selectedTimeAuditHash(signatureTimeEvidence.selectedTimeAuditHash())
                .reason(command.getReasonText())
                .actorName(user.getNickname())
                .reasonCategory(command.getReasonCategory())
                .signatureChallengeHash(command.getSignatureChallengeHash())
                .build();
        int inserted = signatureMapper.insert(signature);
        if (inserted <= 0) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
        return new MesProBatchRecordExecutionFieldAuditSignatureResult()
                .setSignatureId(signature.getId())
                .setActorId(actorId)
                .setActorName(user.getNickname())
                .setSignedAt(signedAt)
                .setSelectedSignedAt(signatureTimeEvidence.selectedSignedAt())
                .setSignatureDisplayAt(signatureTimeEvidence.signatureDisplayAt())
                .setSignatureTimeMode(signatureTimeEvidence.signatureTimeMode())
                .setSelectedTimeZone(signatureTimeEvidence.selectedTimeZone())
                .setSelectedTimeReason(signatureTimeEvidence.selectedTimeReason())
                .setSelectedTimePolicyVersion(signatureTimeEvidence.selectedTimePolicyVersion())
                .setSelectedTimeAuditHash(signatureTimeEvidence.selectedTimeAuditHash());
    }

    @Transactional(rollbackFor = Exception.class)
    public void attachFieldChangeSignature(MesProBatchRecordExecutionFieldAuditSignatureAttachCommand command) {
        if (command.getSignatureId() == null || command.getExecutionId() == null
                || command.getAuditBatchId() == null || StrUtil.isBlank(command.getSignatureChallengeHash())
                || command.getFieldAuditRevision() == null || StrUtil.isBlank(command.getFieldAuditHeadHash())
                || StrUtil.isBlank(command.getCellValuesHash())) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
        MesProBatchRecordExecutionSignatureDO signature = signatureMapper.selectById(command.getSignatureId());
        if (signature == null || !command.getExecutionId().equals(signature.getExecutionId())
                || !StrUtil.equals(ACTION_FIELD_CHANGE, signature.getActionType())) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
        int updated = signatureMapper.updateById(new MesProBatchRecordExecutionSignatureDO()
                .setId(command.getSignatureId())
                .setAuditBatchId(command.getAuditBatchId())
                .setSignatureChallengeHash(command.getSignatureChallengeHash())
                .setFieldAuditRevision(command.getFieldAuditRevision())
                .setFieldAuditHeadHash(command.getFieldAuditHeadHash())
                .setCellValuesHash(command.getCellValuesHash()));
        if (updated <= 0) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
    }

    private Long recordSignature(Long executionId, String password, String comment, String actionType) {
        return recordSignature(executionId, password, comment, actionType, null);
    }

    private Long recordSignature(Long executionId, String password, String comment, String actionType,
                                 MesProBatchRecordExecutionSignatureTimeCommand signatureTimeCommand) {
        return recordSignature(executionId, password, comment, actionType,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                signatureTimeCommand);
    }

    private Long recordSignature(Long executionId, String password, String comment, String actionType,
                                 String processInstanceId, String bpmTaskId, String bpmTaskDefinitionKey,
                                 String bpmTaskName, String signatureCellKey, Integer signatureRowIndex,
                                 Integer signatureColumnIndex, String reviewSourceType, Long reviewSourceId,
                                 String reviewSourceName, String approvalResult, String reason,
                                 Long fieldAuditRevision, String fieldAuditHeadHash, String cellValuesHash) {
        return recordSignature(executionId, password, comment, actionType, processInstanceId, bpmTaskId,
                bpmTaskDefinitionKey, bpmTaskName, signatureCellKey, signatureRowIndex, signatureColumnIndex,
                reviewSourceType, reviewSourceId, reviewSourceName, approvalResult, reason, fieldAuditRevision,
                fieldAuditHeadHash, cellValuesHash, null);
    }

    private Long recordSignature(Long executionId, String password, String comment, String actionType,
                                 String processInstanceId, String bpmTaskId, String bpmTaskDefinitionKey,
                                 String bpmTaskName, String signatureCellKey, Integer signatureRowIndex,
                                 Integer signatureColumnIndex, String reviewSourceType, Long reviewSourceId,
                                 String reviewSourceName, String approvalResult, String reason,
                                 Long fieldAuditRevision, String fieldAuditHeadHash, String cellValuesHash,
                                 MesProBatchRecordExecutionSignatureTimeCommand signatureTimeCommand) {
        Long actorId = SecurityFrameworkUtils.getLoginUserId();
        if (actorId == null || !authorizationService.isElectronicSignatureEnabled(actorId)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_NOT_AUTHORIZED);
        }
        AdminUserDO user = adminUserService.getUser(actorId);
        if (user == null || StrUtil.isBlank(user.getPassword())
                || !adminUserService.isPasswordMatch(password, user.getPassword())) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PASSWORD_INVALID);
        }
        LocalDateTime signedAt = nowAtDatabasePrecision();
        SignatureTimeEvidence signatureTimeEvidence =
                buildSignatureTimeEvidence(executionId, actionType, actorId, signedAt, signatureTimeCommand);
        MesProBatchRecordExecutionSignatureDO signature = MesProBatchRecordExecutionSignatureDO.builder()
                .executionId(executionId)
                .actorId(actorId)
                .actionType(actionType)
                .signatureMode(SIGNATURE_MODE_PASSWORD)
                .passwordVerified(Boolean.TRUE)
                .comment(StrUtil.blankToDefault(StrUtil.trim(comment), null))
                .signedAt(signedAt)
                .selectedSignedAt(signatureTimeEvidence.selectedSignedAt())
                .signatureDisplayAt(signatureTimeEvidence.signatureDisplayAt())
                .signatureTimeMode(signatureTimeEvidence.signatureTimeMode())
                .selectedTimeZone(signatureTimeEvidence.selectedTimeZone())
                .selectedTimeReason(signatureTimeEvidence.selectedTimeReason())
                .selectedTimePolicyVersion(signatureTimeEvidence.selectedTimePolicyVersion())
                .selectedTimeAuditHash(signatureTimeEvidence.selectedTimeAuditHash())
                .processInstanceId(processInstanceId)
                .bpmTaskId(bpmTaskId)
                .bpmTaskDefinitionKey(bpmTaskDefinitionKey)
                .bpmTaskName(bpmTaskName)
                .signatureCellKey(signatureCellKey)
                .signatureRowIndex(signatureRowIndex)
                .signatureColumnIndex(signatureColumnIndex)
                .reviewSourceType(reviewSourceType)
                .reviewSourceId(reviewSourceId)
                .reviewSourceName(reviewSourceName)
                .approvalResult(approvalResult)
                .reason(StrUtil.blankToDefault(StrUtil.trim(reason), null))
                .actorName(user.getNickname())
                .fieldAuditRevision(fieldAuditRevision)
                .fieldAuditHeadHash(fieldAuditHeadHash)
                .cellValuesHash(cellValuesHash)
                .build();
        int inserted = signatureMapper.insert(signature);
        if (inserted <= 0) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
        return signature.getId();
    }

    private SignatureTimeEvidence buildSignatureTimeEvidence(
            Long executionId,
            String actionType,
            Long actorId,
            LocalDateTime signedAt,
            MesProBatchRecordExecutionSignatureTimeCommand command) {
        LocalDateTime selectedSignedAt = command == null ? null : command.getSelectedSignedAt();
        String signatureTimeMode = selectedSignedAt == null
                ? SIGNATURE_TIME_MODE_SERVER : SIGNATURE_TIME_MODE_USER_SELECTED;
        LocalDateTime displayAt = selectedSignedAt == null
                ? signedAt : selectedSignedAt.truncatedTo(ChronoUnit.SECONDS);
        String selectedTimeZone = DEFAULT_SIGNATURE_TIME_ZONE;
        String selectedTimeReason = "";
        if (selectedSignedAt != null) {
            selectedTimeZone = StrUtil.trim(command.getSelectedTimeZone());
            selectedTimeReason = StrUtil.trim(command.getSelectedTimeReason());
            if (StrUtil.isBlank(selectedTimeZone) || StrUtil.isBlank(selectedTimeReason)) {
                throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
            }
        }
        String auditHash = DigestUtil.sha256Hex(String.join("|",
                SIGNATURE_TIME_POLICY_VERSION,
                value(executionId),
                value(actionType),
                value(actorId),
                value(signedAt),
                signatureTimeMode,
                value(displayAt),
                value(selectedSignedAt == null ? null : selectedSignedAt.truncatedTo(ChronoUnit.SECONDS)),
                value(selectedTimeZone),
                value(selectedTimeReason)));
        return new SignatureTimeEvidence(
                selectedSignedAt == null ? null : selectedSignedAt.truncatedTo(ChronoUnit.SECONDS),
                displayAt,
                signatureTimeMode,
                selectedTimeZone,
                selectedTimeReason,
                SIGNATURE_TIME_POLICY_VERSION,
                auditHash);
    }

    private String value(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private LocalDateTime nowAtDatabasePrecision() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    private record SignatureTimeEvidence(LocalDateTime selectedSignedAt,
                                         LocalDateTime signatureDisplayAt,
                                         String signatureTimeMode,
                                         String selectedTimeZone,
                                         String selectedTimeReason,
                                         String selectedTimePolicyVersion,
                                         String selectedTimeAuditHash) {
    }
}
