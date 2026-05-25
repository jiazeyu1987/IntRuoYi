package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDistributionDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileDistributionMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileDistributionStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccDistributionMediumEnum;
import cn.iocoder.yudao.module.dcc.enums.DccFileCategoryPermissionActionEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_DISTRIBUTION_ACK_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccPaperDistributionAckServiceTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileMapper controlledFileMapper;
    @Mock
    private DccControlledFileDistributionMapper distributionMapper;
    @Mock
    private DccControlledFileCategoryPermissionSupport permissionSupport;

    @InjectMocks
    private DccPaperDistributionAckServiceImpl ackService;

    @Test
    void acknowledgePaperDistribution_success_updatesStatus() {
        when(controlledFileMapper.selectById(900L)).thenReturn(DccControlledFileDO.builder()
                .id(900L)
                .categoryId(10L)
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(distributionMapper.selectById(301L)).thenReturn(DccControlledFileDistributionDO.builder()
                .id(301L)
                .controlledFileId(900L)
                .departmentId(100L)
                .distributionMedium(DccDistributionMediumEnum.PAPER.getCode())
                .status(DccControlledFileDistributionStatusEnum.PENDING.getCode())
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.DISTRIBUTE))
                .thenReturn(true);

        ackService.acknowledgePaperDistribution(99L, 900L, 301L);

        ArgumentCaptor<DccControlledFileDistributionDO> captor =
                ArgumentCaptor.forClass(DccControlledFileDistributionDO.class);
        verify(distributionMapper).updateById(captor.capture());
        assertEquals(301L, captor.getValue().getId());
        assertEquals(DccControlledFileDistributionStatusEnum.ACKNOWLEDGED.getCode(), captor.getValue().getStatus());
        assertEquals(Long.valueOf(99L), captor.getValue().getAcknowledgedBy());
        assertNotNull(captor.getValue().getAcknowledgedAt());
    }

    @Test
    void acknowledgePaperDistribution_nonPaperDistribution_throws() {
        when(controlledFileMapper.selectById(901L)).thenReturn(DccControlledFileDO.builder()
                .id(901L)
                .categoryId(10L)
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(distributionMapper.selectById(302L)).thenReturn(DccControlledFileDistributionDO.builder()
                .id(302L)
                .controlledFileId(901L)
                .departmentId(100L)
                .distributionMedium(DccDistributionMediumEnum.PUBLIC_FOLDER.getCode())
                .status(DccControlledFileDistributionStatusEnum.PENDING.getCode())
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.DISTRIBUTE))
                .thenReturn(true);

        assertServiceException(() -> ackService.acknowledgePaperDistribution(99L, 901L, 302L),
                CONTROLLED_FILE_DISTRIBUTION_ACK_NOT_ALLOWED);
        verify(distributionMapper, never()).updateById(org.mockito.ArgumentMatchers.any(DccControlledFileDistributionDO.class));
    }

    @Test
    void acknowledgePaperDistribution_withoutDistributePermission_throws() {
        when(controlledFileMapper.selectById(902L)).thenReturn(DccControlledFileDO.builder()
                .id(902L)
                .categoryId(10L)
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.DISTRIBUTE))
                .thenReturn(false);

        assertServiceException(() -> ackService.acknowledgePaperDistribution(99L, 902L, 303L),
                CONTROLLED_FILE_DISTRIBUTION_ACK_NOT_ALLOWED);
    }

    @Test
    void acknowledgePaperDistribution_fileMissing_throws() {
        when(controlledFileMapper.selectById(903L)).thenReturn(null);

        assertServiceException(() -> ackService.acknowledgePaperDistribution(99L, 903L, 304L),
                CONTROLLED_FILE_NOT_EXISTS);
    }

    @Test
    void recoverPaperDistribution_success_updatesRecoveredFields() {
        when(controlledFileMapper.selectById(904L)).thenReturn(DccControlledFileDO.builder()
                .id(904L)
                .categoryId(10L)
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(distributionMapper.selectById(305L)).thenReturn(DccControlledFileDistributionDO.builder()
                .id(305L)
                .controlledFileId(904L)
                .departmentId(100L)
                .distributionMedium(DccDistributionMediumEnum.PAPER.getCode())
                .status(DccControlledFileDistributionStatusEnum.ACKNOWLEDGED.getCode())
                .acknowledgedBy(98L)
                .acknowledgedAt(LocalDateTime.now().minusDays(1))
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.DISTRIBUTE))
                .thenReturn(true);

        ackService.recoverPaperDistribution(99L, 904L, 305L);

        ArgumentCaptor<DccControlledFileDistributionDO> captor =
                ArgumentCaptor.forClass(DccControlledFileDistributionDO.class);
        verify(distributionMapper).updateById(captor.capture());
        assertEquals(305L, captor.getValue().getId());
        assertEquals(DccControlledFileDistributionStatusEnum.RECOVERED.getCode(), captor.getValue().getStatus());
        assertEquals(Long.valueOf(99L), captor.getValue().getRecoveredBy());
        assertNotNull(captor.getValue().getRecoveredAt());
    }

    @Test
    void recoverPaperDistribution_beforeIssue_throws() {
        when(controlledFileMapper.selectById(905L)).thenReturn(DccControlledFileDO.builder()
                .id(905L)
                .categoryId(10L)
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .build());
        when(distributionMapper.selectById(306L)).thenReturn(DccControlledFileDistributionDO.builder()
                .id(306L)
                .controlledFileId(905L)
                .departmentId(100L)
                .distributionMedium(DccDistributionMediumEnum.PAPER.getCode())
                .status(DccControlledFileDistributionStatusEnum.PENDING.getCode())
                .build());
        when(permissionSupport.hasCategoryPermission(10L, 99L, DccFileCategoryPermissionActionEnum.DISTRIBUTE))
                .thenReturn(true);

        assertServiceException(() -> ackService.recoverPaperDistribution(99L, 905L, 306L),
                CONTROLLED_FILE_DISTRIBUTION_ACK_NOT_ALLOWED);
    }
}
