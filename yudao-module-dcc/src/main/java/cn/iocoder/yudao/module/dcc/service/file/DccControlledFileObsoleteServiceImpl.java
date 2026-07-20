package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileObsoleteReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDistributionRecipientDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMasterDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMessageJobDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileObsoleteAuditDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileTrainingAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileDistributionMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileDistributionRecipientMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMasterMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMessageJobMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileObsoleteAuditMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileTrainingAssignmentMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileTrainingMapper;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileMasterStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileMessageJobStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccFileCategoryPermissionActionEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_OBSOLETE_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_OBSOLETE_REASON_REQUIRED;

@Service
@Validated
public class DccControlledFileObsoleteServiceImpl implements DccControlledFileObsoleteService {

    static final String MESSAGE_BUSINESS_TYPE_OBSOLETE = "OBSOLETE";
    private static final String MESSAGE_TEMPLATE_OBSOLETE = "dcc_obsolete";

    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileMasterMapper controlledFileMasterMapper;
    @Resource
    private DccControlledFileObsoleteAuditMapper obsoleteAuditMapper;
    @Resource
    private DccControlledFileDistributionMapper distributionMapper;
    @Resource
    private DccControlledFileDistributionRecipientMapper distributionRecipientMapper;
    @Resource
    private DccControlledFileTrainingMapper trainingMapper;
    @Resource
    private DccControlledFileTrainingAssignmentMapper trainingAssignmentMapper;
    @Resource
    private DccControlledFileMessageJobMapper messageJobMapper;
    @Resource
    private DccControlledFileCategoryPermissionSupport permissionSupport;
    @Resource
    private DccControlledFileMessageDeliveryService messageDeliveryService;
    @Resource
    private DccObsoleteFileStorageService obsoleteFileStorageService;
    @Resource
    private DccControlledContentAdapter platformAdapter;
    @Resource
    private DccControlledFileFormActionPendingService formActionPendingService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void obsoleteControlledFile(Long userId, Long id, DccControlledFileObsoleteReqVO reqVO) {
        formActionPendingService.requireNoOpenObsoleteAction(id);
        obsoleteControlledFileInternal(userId, id, reqVO, "dcc-obsolete:" + id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void obsoleteControlledFileFromApprovedForm(Long userId, Long id, DccControlledFileObsoleteReqVO reqVO,
            String idempotencyKey) {
        String eventKey = StrUtil.isBlank(idempotencyKey) ? "dcc-obsolete-form:" + id
                : "dcc-obsolete-form:" + idempotencyKey;
        obsoleteControlledFileInternal(userId, id, reqVO, eventKey);
    }

    private void obsoleteControlledFileInternal(Long userId, Long id, DccControlledFileObsoleteReqVO reqVO,
            String platformEventKey) {
        if (reqVO == null || StrUtil.isBlank(reqVO.getReason())) {
            throw exception(CONTROLLED_FILE_OBSOLETE_REASON_REQUIRED);
        }
        DccControlledFileDO file = controlledFileMapper.selectById(id);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        if (!DccControlledFileStatusEnum.ACTIVE.getStatus().equals(file.getStatus())
                || !permissionSupport.hasCategoryPermission(file.getCategoryId(), userId,
                DccFileCategoryPermissionActionEnum.OBSOLETE)) {
            throw exception(CONTROLLED_FILE_OBSOLETE_NOT_ALLOWED);
        }

        obsoleteFileStorageService.moveControlledFileArtifactsToObsoleteFolder(file);

        LocalDateTime now = LocalDateTime.now();
        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(file.getId())
                .status(DccControlledFileStatusEnum.OBSOLETE.getStatus())
                .obsoletedBy(userId)
                .obsoletedTime(now)
                .obsoleteReason(reqVO.getReason())
                .build());

        obsoleteAuditMapper.insert(DccControlledFileObsoleteAuditDO.builder()
                .controlledFileId(file.getId())
                .operatorId(userId)
                .obsoleteReason(reqVO.getReason())
                .statusBefore(file.getStatus())
                .statusAfter(DccControlledFileStatusEnum.OBSOLETE.getStatus())
                .build());

        DccControlledFileMasterDO master = file.getMasterId() == null ? null : controlledFileMasterMapper.selectById(file.getMasterId());
        if (master != null && file.getId().equals(master.getCurrentActiveControlledFileId())) {
            controlledFileMasterMapper.updateById(DccControlledFileMasterDO.builder()
                    .id(master.getId())
                    .currentActiveControlledFileId(null)
                    .status(DccControlledFileMasterStatusEnum.OBSOLETE_CHAIN.getCode())
                    .build());
        }

        for (Long recipientUserId : resolveAffectedRecipientUserIds(file.getId())) {
            DccControlledFileMessageJobDO messageJob = DccControlledFileMessageJobDO.builder()
                    .businessType(MESSAGE_BUSINESS_TYPE_OBSOLETE)
                    .businessId(file.getId())
                    .templateCode(MESSAGE_TEMPLATE_OBSOLETE)
                    .recipientUserId(recipientUserId)
                    .status(DccControlledFileMessageJobStatusEnum.PENDING.getCode())
                    .build();
            int inserted = messageJobMapper.insert(messageJob);
            if (inserted <= 0) {
                throw new IllegalStateException("Failed to persist obsolete notification");
            }
            messageDeliveryService.dispatchMessageJob(messageJob, buildObsoleteNotifyParams(file, reqVO.getReason()));
        }
        platformAdapter.recordObsoleted(file, userId, reqVO.getReason(), platformEventKey);
    }

    private Map<String, Object> buildObsoleteNotifyParams(DccControlledFileDO file, String obsoleteReason) {
        Map<String, Object> params = new java.util.LinkedHashMap<>();
        params.put("title", StrUtil.blankToDefault(file.getTitle(), file.getFileName()));
        params.put("version", StrUtil.blankToDefault(file.getVersionNo(), "-"));
        params.put("reason", StrUtil.blankToDefault(obsoleteReason, "-"));
        return params;
    }

    private Set<Long> resolveAffectedRecipientUserIds(Long controlledFileId) {
        Set<Long> userIds = new LinkedHashSet<>();
        distributionMapper.selectListByControlledFileId(controlledFileId).forEach(distribution ->
                distributionRecipientMapper.selectListByDistributionId(distribution.getId()).stream()
                        .map(DccControlledFileDistributionRecipientDO::getUserId)
                        .forEach(userIds::add));
        trainingMapper.selectListByControlledFileId(controlledFileId).forEach(training ->
                trainingAssignmentMapper.selectListByTrainingId(training.getId()).stream()
                        .map(DccControlledFileTrainingAssignmentDO::getUserId)
                        .forEach(userIds::add));
        return userIds;
    }
}
