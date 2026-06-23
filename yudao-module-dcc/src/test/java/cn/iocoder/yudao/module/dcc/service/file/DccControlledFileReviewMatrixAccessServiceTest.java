package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccPositionAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccPositionAssignmentMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
import cn.iocoder.yudao.module.dcc.service.position.DccApprovalPositionRuntimeResolver;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class DccControlledFileReviewMatrixAccessServiceTest extends BaseMockitoUnitTest {

    @Mock
    private DccCategoryApprovalRouteMapper routeMapper;
    @Mock
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Mock
    private DccPositionAssignmentMapper positionAssignmentMapper;
    @Mock
    private DccApprovalPositionRuntimeResolver positionRuntimeResolver;
    @Mock
    private AdminUserApi adminUserApi;

    @InjectMocks
    private DccControlledFileReviewMatrixAccessService accessService;

    @Test
    void canAccessCurrentReviewMatrix_resolvesAssignedPostsUsersAndUploaderDerivedParticipants() {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .categoryId(10L)
                .requesterId(88L)
                .build();
        when(routeMapper.selectLatestActiveByCategoryId(10L)).thenReturn(DccCategoryApprovalRouteDO.builder()
                .id(100L)
                .categoryId(10L)
                .active(Boolean.TRUE)
                .build());
        when(routeNodeMapper.selectListByRouteId(100L)).thenReturn(List.of(
                DccCategoryApprovalRouteNodeDO.builder()
                        .id(201L)
                        .routeId(100L)
                        .stageNo(1)
                        .candidateSourceType("POSITION")
                        .candidateSourceId(50L)
                        .candidateSourceIds("50")
                        .build(),
                DccCategoryApprovalRouteNodeDO.builder()
                        .id(202L)
                        .routeId(100L)
                        .stageNo(2)
                        .candidateSourceType("POSITION")
                        .candidateSourceId(51L)
                        .candidateSourceIds("51")
                        .build(),
                DccCategoryApprovalRouteNodeDO.builder()
                        .id(203L)
                        .routeId(100L)
                        .stageNo(3)
                        .candidateSourceType("USER")
                        .candidateSourceId(301L)
                        .candidateSourceIds("301")
                        .build()));
        when(positionRuntimeResolver.isUploaderDerivedPosition(50L)).thenReturn(true);
        when(positionRuntimeResolver.resolveUserIds(50L, 88L, false)).thenReturn(List.of(200L));
        when(positionRuntimeResolver.isUploaderDerivedPosition(51L)).thenReturn(false);
        when(positionAssignmentMapper.selectActiveListByPositionId(51L)).thenReturn(List.of(
                DccPositionAssignmentDO.builder()
                        .id(401L)
                        .positionId(51L)
                        .assignmentType("POST")
                        .systemPostId(601L)
                        .active(Boolean.TRUE)
                        .build()));
        when(adminUserApi.getUserListByPostIds(List.of(601L))).thenReturn(List.of(
                new AdminUserRespDTO().setId(201L),
                new AdminUserRespDTO().setId(202L)));

        Set<Long> result = accessService.resolveCurrentReviewMatrixUserIds(file);

        assertEquals(Set.of(200L, 201L, 202L, 301L), result);
        assertTrue(accessService.canAccessCurrentReviewMatrix(201L, file));
        assertFalse(accessService.canAccessCurrentReviewMatrix(999L, file));
    }

    @Test
    void resolveCurrentReviewMatrixAccessDetails_explainsSubjectsAndEmptyPositions() {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .categoryId(20L)
                .requesterId(99L)
                .build();
        when(routeMapper.selectLatestActiveByCategoryId(20L)).thenReturn(DccCategoryApprovalRouteDO.builder()
                .id(200L)
                .categoryId(20L)
                .versionNo(4)
                .active(Boolean.TRUE)
                .build());
        when(routeNodeMapper.selectListByRouteId(200L)).thenReturn(List.of(
                DccCategoryApprovalRouteNodeDO.builder()
                        .id(301L)
                        .routeId(200L)
                        .stageNo(2)
                        .stageName("审核会签")
                        .candidateSourceType("POSITION")
                        .candidateSourceId(71L)
                        .candidateSourceIds("71,72")
                        .build()));
        when(positionRuntimeResolver.isUploaderDerivedPosition(71L)).thenReturn(false);
        when(positionRuntimeResolver.isUploaderDerivedPosition(72L)).thenReturn(false);
        when(positionAssignmentMapper.selectActiveListByPositionId(71L)).thenReturn(List.of(
                DccPositionAssignmentDO.builder()
                        .id(501L)
                        .positionId(71L)
                        .assignmentType("USER")
                        .userId(401L)
                        .active(Boolean.TRUE)
                        .build()));
        when(positionAssignmentMapper.selectActiveListByPositionId(72L)).thenReturn(List.of());
        when(adminUserApi.getUserList(List.of(401L))).thenReturn(List.of(new AdminUserRespDTO()
                .setId(401L)
                .setNickname("会签用户")));

        DccControlledFileReviewMatrixAccessService.ReviewMatrixAccessResolution result =
                accessService.resolveCurrentReviewMatrixAccessDetails(file);

        assertEquals(1, result.subjects().size());
        assertEquals(401L, result.subjects().get(0).userId());
        assertEquals("会签用户", result.subjects().get(0).userName());
        assertEquals(2, result.subjects().get(0).stageNo());
        assertEquals(71L, result.subjects().get(0).positionId());
        assertEquals("CURRENT_REVIEW_MATRIX", result.subjects().get(0).source());
        assertTrue(result.risks().stream().anyMatch(risk ->
                "POSITION_EMPTY".equals(risk.code()) && risk.message().contains("72")));
    }
}
