package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.util.StrUtil;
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
    public static final String SIGNATURE_MODE_PASSWORD = "PASSWORD";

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
                command.getBpmTaskName(), command.getApprovalResult(), command.getReason());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long recordArchiveSealSignature(Long executionId, String password, String comment) {
        return recordSignature(executionId, password, comment, ACTION_ARCHIVE_SEAL);
    }

    private Long recordSignature(Long executionId, String password, String comment, String actionType) {
        return recordSignature(executionId, password, comment, actionType,
                null, null, null, null, null, null);
    }

    private Long recordSignature(Long executionId, String password, String comment, String actionType,
                                 String processInstanceId, String bpmTaskId, String bpmTaskDefinitionKey,
                                 String bpmTaskName, String approvalResult, String reason) {
        Long actorId = SecurityFrameworkUtils.getLoginUserId();
        if (actorId == null || !authorizationService.isElectronicSignatureEnabled(actorId)) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_NOT_AUTHORIZED);
        }
        AdminUserDO user = adminUserService.getUser(actorId);
        if (user == null || StrUtil.isBlank(user.getPassword())
                || !adminUserService.isPasswordMatch(password, user.getPassword())) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PASSWORD_INVALID);
        }
        MesProBatchRecordExecutionSignatureDO signature = MesProBatchRecordExecutionSignatureDO.builder()
                .executionId(executionId)
                .actorId(actorId)
                .actionType(actionType)
                .signatureMode(SIGNATURE_MODE_PASSWORD)
                .passwordVerified(Boolean.TRUE)
                .comment(StrUtil.blankToDefault(StrUtil.trim(comment), null))
                .signedAt(LocalDateTime.now())
                .processInstanceId(processInstanceId)
                .bpmTaskId(bpmTaskId)
                .bpmTaskDefinitionKey(bpmTaskDefinitionKey)
                .bpmTaskName(bpmTaskName)
                .approvalResult(approvalResult)
                .reason(StrUtil.blankToDefault(StrUtil.trim(reason), null))
                .actorName(user.getNickname())
                .build();
        int inserted = signatureMapper.insert(signature);
        if (inserted <= 0) {
            throw exception(PRO_BATCH_RECORD_EXECUTION_SIGNATURE_PERSIST_FAILED);
        }
        return signature.getId();
    }
}
