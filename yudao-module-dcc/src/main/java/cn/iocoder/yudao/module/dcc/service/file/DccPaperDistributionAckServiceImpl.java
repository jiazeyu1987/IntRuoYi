package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDistributionDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileDistributionMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileDistributionStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccDistributionMediumEnum;
import cn.iocoder.yudao.module.dcc.enums.DccFileCategoryPermissionActionEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Set;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_DISTRIBUTION_ACK_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;

@Service
@Validated
public class DccPaperDistributionAckServiceImpl implements DccPaperDistributionAckService {

    private static final Set<String> ACK_ALLOWED_FILE_STATUSES = Set.of(
            DccControlledFileStatusEnum.ACTIVE.getStatus(),
            DccControlledFileStatusEnum.SUPERSEDED.getStatus(),
            DccControlledFileStatusEnum.OBSOLETE.getStatus()
    );

    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileDistributionMapper distributionMapper;
    @Resource
    private DccControlledFileCategoryPermissionSupport permissionSupport;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void acknowledgePaperDistribution(Long userId, Long controlledFileId, Long distributionId) {
        DccControlledFileDO file = controlledFileMapper.selectById(controlledFileId);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        if (!ACK_ALLOWED_FILE_STATUSES.contains(file.getStatus())
                || !permissionSupport.hasCategoryPermission(file.getCategoryId(), userId,
                DccFileCategoryPermissionActionEnum.DISTRIBUTE)) {
            throw exception(CONTROLLED_FILE_DISTRIBUTION_ACK_NOT_ALLOWED);
        }
        DccControlledFileDistributionDO distribution = distributionMapper.selectById(distributionId);
        if (distribution == null
                || !controlledFileId.equals(distribution.getControlledFileId())
                || !DccDistributionMediumEnum.PAPER.getCode().equals(distribution.getDistributionMedium())) {
            throw exception(CONTROLLED_FILE_DISTRIBUTION_ACK_NOT_ALLOWED);
        }
        if (DccControlledFileDistributionStatusEnum.ACKNOWLEDGED.getCode().equals(distribution.getStatus())) {
            return;
        }
        LocalDateTime acknowledgedAt = LocalDateTime.now();
        distributionMapper.updateById(DccControlledFileDistributionDO.builder()
                .id(distribution.getId())
                .status(DccControlledFileDistributionStatusEnum.ACKNOWLEDGED.getCode())
                .acknowledgedBy(userId)
                .acknowledgedAt(acknowledgedAt)
                .build());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recoverPaperDistribution(Long userId, Long controlledFileId, Long distributionId) {
        DccControlledFileDO file = controlledFileMapper.selectById(controlledFileId);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        if (!ACK_ALLOWED_FILE_STATUSES.contains(file.getStatus())
                || !permissionSupport.hasCategoryPermission(file.getCategoryId(), userId,
                DccFileCategoryPermissionActionEnum.DISTRIBUTE)) {
            throw exception(CONTROLLED_FILE_DISTRIBUTION_ACK_NOT_ALLOWED);
        }
        DccControlledFileDistributionDO distribution = distributionMapper.selectById(distributionId);
        if (distribution == null
                || !controlledFileId.equals(distribution.getControlledFileId())
                || !DccDistributionMediumEnum.PAPER.getCode().equals(distribution.getDistributionMedium())
                || !DccControlledFileDistributionStatusEnum.ACKNOWLEDGED.getCode().equals(distribution.getStatus())) {
            throw exception(CONTROLLED_FILE_DISTRIBUTION_ACK_NOT_ALLOWED);
        }
        LocalDateTime recoveredAt = LocalDateTime.now();
        distributionMapper.updateById(DccControlledFileDistributionDO.builder()
                .id(distribution.getId())
                .status(DccControlledFileDistributionStatusEnum.RECOVERED.getCode())
                .recoveredBy(userId)
                .recoveredAt(recoveredAt)
                .build());
    }
}
