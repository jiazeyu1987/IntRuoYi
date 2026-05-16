package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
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
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SIGNATURE_NOT_AUTHORIZED;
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void verifyPasswordAndCreateSignature(Long actorId, Long controlledFileId, String taskId,
                                                 String actionType, String password, String comment) {
        if (!electronicSignatureAuthorizationService.isElectronicSignatureEnabled(actorId)) {
            throw exception(CONTROLLED_FILE_SIGNATURE_NOT_AUTHORIZED);
        }
        AdminUserDO user = adminUserService.getUser(actorId);
        if (user == null || StrUtil.isBlank(user.getPassword())
                || !adminUserService.isPasswordMatch(password, user.getPassword())) {
            throw exception(CONTROLLED_FILE_TASK_PASSWORD_INVALID);
        }
        int inserted = signatureMapper.insert(DccControlledFileSignatureDO.builder()
                .controlledFileId(controlledFileId)
                .taskId(taskId)
                .actorId(actorId)
                .actionType(actionType)
                .signatureMode(DccControlledFileSignatureModeEnum.PASSWORD.getCode())
                .passwordVerified(Boolean.TRUE)
                .comment(comment)
                .signedAt(LocalDateTime.now())
                .build());
        if (inserted <= 0) {
            throw exception(CONTROLLED_FILE_SIGNATURE_PERSIST_FAILED);
        }
    }
}
