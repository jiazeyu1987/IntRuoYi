package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.instance.BpmProcessInstanceCancelReqVO;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceService;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileSubmitReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileWithdrawReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryDirectoryBindingDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileRouteSnapshotDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccPositionAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryDirectoryBindingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileRouteSnapshotMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccPositionAssignmentMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
import cn.iocoder.yudao.module.dcc.enums.DccAccessTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.service.directory.DccDirectoryAccessPermissionService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_ROUTE_NOT_CONFIGURED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_WITHDRAW_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_DIRECTORY_BINDING_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.ROUTE_PREVIEW_APPROVER_NOT_FOUND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DccControlledFileWorkflowServiceImplTest extends BaseMockitoUnitTest {

    @Mock
    private DccFileCategoryMapper categoryMapper;
    @Mock
    private DccCategoryDirectoryBindingMapper categoryDirectoryBindingMapper;
    @Mock
    private DccCategoryApprovalRouteMapper routeMapper;
    @Mock
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Mock
    private DccPositionAssignmentMapper positionAssignmentMapper;
    @Mock
    private DccControlledFileMapper controlledFileMapper;
    @Mock
    private DccControlledFileRouteSnapshotMapper routeSnapshotMapper;
    @Mock
    private BpmProcessInstanceApi bpmProcessInstanceApi;
    @Mock
    private BpmProcessInstanceService bpmProcessInstanceService;
    @Mock
    private AdminUserApi adminUserApi;
    @Mock
    private DccDirectoryAccessPermissionService directoryAccessPermissionService;

    @InjectMocks
    private DccControlledFileWorkflowServiceImpl workflowService;

    @Test
    void submitControlledFile_success() {
        DccControlledFileSubmitReqVO reqVO = new DccControlledFileSubmitReqVO();
        reqVO.setCategoryId(10L);
        reqVO.setOriginalFileId(100L);
        reqVO.setTitle("SOP-001");
        reqVO.setVersionNo("V1.0");
        reqVO.setEffectiveDate(LocalDate.of(2026, 5, 13));
        reqVO.setRemark("首次受控发布");

        when(categoryMapper.selectById(10L)).thenReturn(DccFileCategoryDO.builder()
                .id(10L).code("SOP").name("作业指导书").active(Boolean.TRUE).source("LOCAL").build());
        when(categoryDirectoryBindingMapper.selectActiveByCategoryId(10L)).thenReturn(
                DccCategoryDirectoryBindingDO.builder().id(1L).categoryId(10L).directoryId(20L).active(Boolean.TRUE).build());
        when(routeMapper.selectLatestActiveByCategoryId(10L)).thenReturn(
                DccCategoryApprovalRouteDO.builder().id(30L).categoryId(10L).versionNo(2).active(Boolean.TRUE).effectiveTime(LocalDateTime.now()).build());
        when(routeNodeMapper.selectListByRouteId(30L)).thenReturn(List.of(
                DccCategoryApprovalRouteNodeDO.builder()
                        .id(40L).routeId(30L).stageNo(1).stageName("QA审核")
                        .candidateSourceType("POSITION").candidateSourceId(50L)
                        .approveMethod("ALL").approveRatio(100).required(Boolean.TRUE).sort(1).build()));
        when(positionAssignmentMapper.selectActiveListByPositionId(50L)).thenReturn(List.of(
                DccPositionAssignmentDO.builder().id(60L).positionId(50L).assignmentType("POST").systemPostId(500L).active(Boolean.TRUE).build()));
        when(adminUserApi.getUserListByPostIds(List.of(500L))).thenReturn(List.of(
                new AdminUserRespDTO().setId(200L)));
        doAnswer(invocation -> {
            DccControlledFileDO file = invocation.getArgument(0);
            file.setId(900L);
            return 1;
        }).when(controlledFileMapper).insert(any(DccControlledFileDO.class));
        when(bpmProcessInstanceApi.createProcessInstance(any(Long.class), any())).thenReturn("proc-1");

        Long fileId = workflowService.submitControlledFile(99L, reqVO);

        assertEquals(900L, fileId);
        ArgumentCaptor<DccControlledFileDO> fileCaptor = ArgumentCaptor.forClass(DccControlledFileDO.class);
        verify(controlledFileMapper).insert(fileCaptor.capture());
        assertEquals(20L, fileCaptor.getValue().getDirectoryId());
        assertEquals(DccControlledFileStatusEnum.APPROVING.getStatus(), fileCaptor.getValue().getStatus());
        assertEquals(LocalDate.of(2026, 5, 13), fileCaptor.getValue().getEffectiveDate());
        assertEquals("首次受控发布", fileCaptor.getValue().getRemark());
        verify(routeSnapshotMapper).insert(any(DccControlledFileRouteSnapshotDO.class));
        verify(bpmProcessInstanceApi).createProcessInstance(any(Long.class), any());
        verify(controlledFileMapper).updateById(any(DccControlledFileDO.class));
    }

    @Test
    void submitControlledFile_categoryMissing_throwsNotExists() {
        DccControlledFileSubmitReqVO reqVO = new DccControlledFileSubmitReqVO();
        reqVO.setCategoryId(10L);

        when(categoryMapper.selectById(10L)).thenReturn(null);

        assertServiceException(() -> workflowService.submitControlledFile(99L, reqVO), FILE_CATEGORY_NOT_EXISTS);
    }

    @Test
    void submitControlledFile_bindingMissing_throwsNotExists() {
        DccControlledFileSubmitReqVO reqVO = new DccControlledFileSubmitReqVO();
        reqVO.setCategoryId(10L);
        when(categoryMapper.selectById(10L)).thenReturn(DccFileCategoryDO.builder()
                .id(10L).active(Boolean.TRUE).source("LOCAL").build());
        when(categoryDirectoryBindingMapper.selectActiveByCategoryId(10L)).thenReturn(null);

        assertServiceException(() -> workflowService.submitControlledFile(99L, reqVO), FILE_CATEGORY_DIRECTORY_BINDING_NOT_EXISTS);
    }

    @Test
    void submitControlledFile_routeMissing_throwsNotConfigured() {
        DccControlledFileSubmitReqVO reqVO = new DccControlledFileSubmitReqVO();
        reqVO.setCategoryId(10L);
        when(categoryMapper.selectById(10L)).thenReturn(DccFileCategoryDO.builder()
                .id(10L).active(Boolean.TRUE).source("LOCAL").build());
        when(categoryDirectoryBindingMapper.selectActiveByCategoryId(10L)).thenReturn(
                DccCategoryDirectoryBindingDO.builder().id(1L).categoryId(10L).directoryId(20L).active(Boolean.TRUE).build());
        when(routeMapper.selectLatestActiveByCategoryId(10L)).thenReturn(null);

        assertServiceException(() -> workflowService.submitControlledFile(99L, reqVO), CONTROLLED_FILE_ROUTE_NOT_CONFIGURED);
    }

    @Test
    void submitControlledFile_positionHasNoResolvedUsers_throwsApproverMissing() {
        DccControlledFileSubmitReqVO reqVO = new DccControlledFileSubmitReqVO();
        reqVO.setCategoryId(10L);
        when(categoryMapper.selectById(10L)).thenReturn(DccFileCategoryDO.builder()
                .id(10L).active(Boolean.TRUE).source("LOCAL").build());
        when(categoryDirectoryBindingMapper.selectActiveByCategoryId(10L)).thenReturn(
                DccCategoryDirectoryBindingDO.builder().id(1L).categoryId(10L).directoryId(20L).active(Boolean.TRUE).build());
        when(routeMapper.selectLatestActiveByCategoryId(10L)).thenReturn(
                DccCategoryApprovalRouteDO.builder().id(30L).categoryId(10L).versionNo(2).active(Boolean.TRUE).build());
        when(routeNodeMapper.selectListByRouteId(30L)).thenReturn(List.of(
                DccCategoryApprovalRouteNodeDO.builder()
                        .id(40L).routeId(30L).stageNo(1).stageName("QA审核")
                        .candidateSourceType("POSITION").candidateSourceId(50L)
                        .approveMethod("ALL").approveRatio(100).required(Boolean.TRUE).sort(1).build()));
        when(positionAssignmentMapper.selectActiveListByPositionId(50L)).thenReturn(List.of());

        assertServiceException(() -> workflowService.submitControlledFile(99L, reqVO), ROUTE_PREVIEW_APPROVER_NOT_FOUND);
        verify(bpmProcessInstanceApi, never()).createProcessInstance(any(Long.class), any());
    }

    @Test
    void withdrawControlledFile_success() {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .id(900L)
                .requesterId(99L)
                .processInstanceId("proc-1")
                .status(DccControlledFileStatusEnum.APPROVING.getStatus())
                .build();
        when(controlledFileMapper.selectById(900L)).thenReturn(file);

        DccControlledFileWithdrawReqVO reqVO = new DccControlledFileWithdrawReqVO();
        reqVO.setReason("不再提交");

        workflowService.withdrawControlledFile(99L, 900L, reqVO);

        verify(bpmProcessInstanceService).cancelProcessInstanceByStartUser(any(Long.class), any(BpmProcessInstanceCancelReqVO.class));
        ArgumentCaptor<DccControlledFileDO> updateCaptor = ArgumentCaptor.forClass(DccControlledFileDO.class);
        verify(controlledFileMapper).updateById(updateCaptor.capture());
        assertEquals(DccControlledFileStatusEnum.WITHDRAWN.getStatus(), updateCaptor.getValue().getStatus());
        assertEquals("不再提交", updateCaptor.getValue().getRejectReason());
    }

    @Test
    void withdrawControlledFile_notOwner_throws() {
        when(controlledFileMapper.selectById(900L)).thenReturn(DccControlledFileDO.builder()
                .id(900L).requesterId(100L).processInstanceId("proc-1")
                .status(DccControlledFileStatusEnum.APPROVING.getStatus()).build());
        DccControlledFileWithdrawReqVO reqVO = new DccControlledFileWithdrawReqVO();
        reqVO.setReason("不再提交");

        assertServiceException(() -> workflowService.withdrawControlledFile(99L, 900L, reqVO), CONTROLLED_FILE_WITHDRAW_NOT_ALLOWED);
    }

    @Test
    void getControlledFile_success() {
        DccControlledFileDO file = DccControlledFileDO.builder()
                .id(900L)
                .title("SOP-001")
                .status(DccControlledFileStatusEnum.APPROVING.getStatus())
                .effectiveDate(LocalDate.of(2026, 5, 30))
                .remark("发布前审核")
                .build();
        when(controlledFileMapper.selectById(900L)).thenReturn(file);
        when(routeSnapshotMapper.selectListByControlledFileId(900L)).thenReturn(List.of(
                DccControlledFileRouteSnapshotDO.builder().id(1L).controlledFileId(900L).stageNo(1).resolvedUserIds("200").build()));

        DccControlledFileRespVO respVO = workflowService.getControlledFile(900L);

        assertEquals(900L, respVO.getId());
        assertEquals(LocalDate.of(2026, 5, 30), respVO.getEffectiveDate());
        assertEquals("发布前审核", respVO.getRemark());
        assertNotNull(respVO.getRouteSnapshots());
        assertEquals(1, respVO.getRouteSnapshots().size());
    }

    @Test
    void getControlledFilePage_success() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        reqVO.setRequesterId(99L);
        reqVO.setDirectoryId(20L);
        PageResult<DccControlledFileDO> pageResult = new PageResult<>(List.of(
                DccControlledFileDO.builder()
                        .id(1L)
                        .directoryId(20L)
                        .title("A")
                        .status(DccControlledFileStatusEnum.APPROVING.getStatus())
                        .effectiveDate(LocalDate.of(2026, 6, 1))
                        .remark("目录过滤验证")
                        .build()), 1L);
        when(controlledFileMapper.selectWorkflowPage(reqVO)).thenReturn(pageResult);

        PageResult<DccControlledFileRespVO> actual = workflowService.getControlledFilePage(99L, reqVO);

        assertEquals(1L, actual.getTotal());
        assertEquals(1, actual.getList().size());
        assertEquals("A", actual.getList().get(0).getTitle());
        assertEquals(20L, actual.getList().get(0).getDirectoryId());
        assertEquals(LocalDate.of(2026, 6, 1), actual.getList().get(0).getEffectiveDate());
        assertEquals("目录过滤验证", actual.getList().get(0).getRemark());
        verify(controlledFileMapper).selectWorkflowPage(reqVO);
    }

    @Test
    void getControlledFilePage_browserUnauthorizedDirectory_returnsEmpty() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        reqVO.setDirectoryId(30L);
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(false);
        when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.QUERY))
                .thenReturn(java.util.Set.of(20L));

        PageResult<DccControlledFileRespVO> actual = workflowService.getControlledFilePage(99L, reqVO);

        assertEquals(0L, actual.getTotal());
        assertEquals(0, actual.getList().size());
        verify(controlledFileMapper, never()).selectWorkflowPage(reqVO, java.util.Set.of(20L));
    }

    @Test
    void getControlledFilePage_browserAuthorizedDirectories_filtersByPermission() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        java.util.Set<Long> visibleDirectoryIds = java.util.Set.of(20L, 21L);
        PageResult<DccControlledFileDO> pageResult = new PageResult<>(List.of(
                DccControlledFileDO.builder().id(2L).directoryId(20L).title("B").status(DccControlledFileStatusEnum.STAMPED.getStatus()).build()
        ), 1L);
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(false);
        when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.QUERY))
                .thenReturn(visibleDirectoryIds);
        when(controlledFileMapper.selectWorkflowPage(reqVO, visibleDirectoryIds)).thenReturn(pageResult);

        PageResult<DccControlledFileRespVO> actual = workflowService.getControlledFilePage(99L, reqVO);

        assertEquals(1L, actual.getTotal());
        assertEquals("B", actual.getList().get(0).getTitle());
        verify(controlledFileMapper).selectWorkflowPage(reqVO, visibleDirectoryIds);
    }

    @Test
    void getControlledFile_notExists_throws() {
        when(controlledFileMapper.selectById(900L)).thenReturn(null);

        assertServiceException(() -> workflowService.getControlledFile(900L), CONTROLLED_FILE_NOT_EXISTS);
    }

    @Test
    void getControlledFilePage_returnsSameListWhenEmpty() {
        DccControlledFilePageReqVO reqVO = new DccControlledFilePageReqVO();
        java.util.Set<Long> visibleDirectoryIds = java.util.Set.of(20L);
        PageResult<DccControlledFileDO> pageResult = PageResult.empty(0L);
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(99L)).thenReturn(false);
        when(directoryAccessPermissionService.getAuthorizedDirectoryIds(99L, DccAccessTypeEnum.QUERY))
                .thenReturn(visibleDirectoryIds);
        when(controlledFileMapper.selectWorkflowPage(reqVO, visibleDirectoryIds)).thenReturn(pageResult);

        PageResult<DccControlledFileRespVO> actual = workflowService.getControlledFilePage(99L, reqVO);

        assertEquals(0L, actual.getTotal());
        assertEquals(0, actual.getList().size());
    }
}
