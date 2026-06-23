package cn.iocoder.yudao.module.dcc.service.category;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryApprovalMatrixRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryApprovalMatrixSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryReviewMatrixEffectivePreviewRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryReviewMatrixRowRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryReviewMatrixUserLookupRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryPermissionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileRouteSnapshotDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccApprovalPositionDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccPositionAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryPermissionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileRouteSnapshotMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccApprovalPositionMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccPositionAssignmentMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.service.directory.DccDirectoryAccessPermissionService;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileCategoryPermissionSupport;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileReviewMatrixAccessService;
import cn.iocoder.yudao.module.dcc.service.position.DccApprovalPositionRuntimeResolver;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@Import({
        DccCategoryApprovalMatrixAdminServiceImpl.class,
        DccControlledFileReviewMatrixAccessService.class,
        DccControlledFileCategoryPermissionSupport.class
})
class DccCategoryApprovalMatrixAdminServiceImplTest extends BaseDbUnitTest {

    @Resource
    private DccCategoryApprovalMatrixAdminServiceImpl matrixAdminService;
    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccApprovalPositionMapper positionMapper;
    @Resource
    private DccPositionAssignmentMapper positionAssignmentMapper;
    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileRouteSnapshotMapper routeSnapshotMapper;
    @Resource
    private DccCategoryApprovalRouteMapper routeMapper;
    @Resource
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Resource
    private DccFileCategoryPermissionRuleMapper permissionRuleMapper;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private DccApprovalPositionRuntimeResolver positionRuntimeResolver;
    @MockitoBean
    private PermissionApi permissionApi;
    @MockitoBean
    private DeptApi deptApi;
    @MockitoBean
    private DccDirectoryAccessPermissionService directoryAccessPermissionService;

    @Test
    void saveApprovalMatrix_persistsDerivedFixedFourStages() {
        DccFileCategoryDO category = createCategory("INTAUTH-1", "产品技术要求");
        DccApprovalPositionDO docControl = createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO qms = createPosition("POS-QMS", "QMS");
        DccApprovalPositionDO deptOwner = createPosition("POS-DEPT-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-AUTH-REP", "授权代表");
        positionAssignmentMapper.insert(createUserAssignment(docControl.getId(), 201L));
        positionAssignmentMapper.insert(createUserAssignment(qa.getId(), 202L));
        positionAssignmentMapper.insert(createUserAssignment(qms.getId(), 203L));
        positionAssignmentMapper.insert(createUserAssignment(deptOwner.getId(), 204L));
        positionAssignmentMapper.insert(createUserAssignment(delegate.getId(), 205L));
        stubNonUploaderPositions();
        stubUserNames(201L, 202L, 203L, 204L, 205L);

        DccCategoryApprovalMatrixSaveReqVO reqVO = new DccCategoryApprovalMatrixSaveReqVO();
        reqVO.setEffectiveTime(LocalDateTime.of(2026, 5, 15, 20, 0));
        reqVO.setRemark("seed");
        reqVO.setSignoffPositionIds(List.of(qa.getId(), qms.getId()));
        reqVO.setApprovalPositionIds(List.of(deptOwner.getId(), delegate.getId()));

        DccCategoryApprovalRouteDO route = matrixAdminService.saveApprovalMatrix(category.getId(), reqVO);

        List<DccCategoryApprovalRouteNodeDO> nodes = routeNodeMapper.selectListByRouteId(route.getId()).stream()
                .sorted(Comparator.comparing(DccCategoryApprovalRouteNodeDO::getStageOrder))
                .toList();
        assertEquals(4, nodes.size());
        assertIterableEquals(List.of("DOC_CONTROL_REVIEW", "MATRIX_REVIEW", "MATRIX_APPROVAL", "DOC_CONTROL_APPROVAL"),
                nodes.stream().map(DccCategoryApprovalRouteNodeDO::getStageCode).toList());
        assertIterableEquals(List.of("ANY", "ALL", "ANY", "ANY"),
                nodes.stream().map(DccCategoryApprovalRouteNodeDO::getApproveMethod).toList());
        assertIterableEquals(List.of(Boolean.FALSE, Boolean.TRUE, Boolean.FALSE, Boolean.FALSE),
                nodes.stream().map(DccCategoryApprovalRouteNodeDO::getRequireAllApprovals).toList());
        assertEquals(String.valueOf(docControl.getId()), nodes.get(0).getCandidateSourceIds());
        assertEquals(qa.getId() + "," + qms.getId(), nodes.get(1).getCandidateSourceIds());
        assertEquals(deptOwner.getId() + "," + delegate.getId(), nodes.get(2).getCandidateSourceIds());
        assertEquals(String.valueOf(docControl.getId()), nodes.get(3).getCandidateSourceIds());
    }

    @Test
    void saveApprovalMatrix_missingSignoffPositions_failFast() {
        DccFileCategoryDO category = createCategory("INTAUTH-2", "生产用设备清单");
        createPosition("POS-DOC", "文控");
        DccApprovalPositionDO deptOwner = createPosition("POS-DEPT-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-AUTH-REP", "授权代表");

        DccCategoryApprovalMatrixSaveReqVO reqVO = new DccCategoryApprovalMatrixSaveReqVO();
        reqVO.setEffectiveTime(LocalDateTime.of(2026, 5, 15, 20, 0));
        reqVO.setSignoffPositionIds(List.of());
        reqVO.setApprovalPositionIds(List.of(deptOwner.getId(), delegate.getId()));

        assertServiceException(() -> matrixAdminService.saveApprovalMatrix(category.getId(), reqVO),
                DccCategoryApprovalMatrixAdminServiceImpl.CATEGORY_APPROVAL_MATRIX_SIGNOFF_EMPTY);
    }

    @Test
    void saveApprovalMatrix_approvalStageMustContainExactlyTwoPositions() {
        DccFileCategoryDO category = createCategory("INTAUTH-3", "检验用设备清单");
        createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO deptOwner = createPosition("POS-DEPT-OWNER", "编制部门负责人");

        DccCategoryApprovalMatrixSaveReqVO reqVO = new DccCategoryApprovalMatrixSaveReqVO();
        reqVO.setEffectiveTime(LocalDateTime.of(2026, 5, 15, 20, 0));
        reqVO.setSignoffPositionIds(List.of(qa.getId()));
        reqVO.setApprovalPositionIds(List.of(deptOwner.getId()));

        assertServiceException(() -> matrixAdminService.saveApprovalMatrix(category.getId(), reqVO),
                DccCategoryApprovalMatrixAdminServiceImpl.CATEGORY_APPROVAL_MATRIX_APPROVAL_COUNT_INVALID);
    }

    @Test
    void getApprovalMatrix_readsLatestDerivedSelections() {
        DccFileCategoryDO category = createCategory("INTAUTH-4", "说明书");
        DccApprovalPositionDO docControl = createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO qms = createPosition("POS-QMS", "QMS");
        DccApprovalPositionDO deptOwner = createPosition("POS-DEPT-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-AUTH-REP", "授权代表");
        DccCategoryApprovalRouteDO route = DccCategoryApprovalRouteDO.builder()
                .id(randomLongId())
                .categoryId(category.getId())
                .versionNo(3)
                .active(Boolean.TRUE)
                .effectiveTime(LocalDateTime.of(2026, 5, 16, 8, 0))
                .remark("seed")
                .build();
        routeMapper.insert(route);
        routeNodeMapper.insert(createRouteNode(route.getId(), 1, "DOC_CONTROL_REVIEW", "文控审核", docControl.getId(), List.of(docControl.getId()), "ANY", false));
        routeNodeMapper.insert(createRouteNode(route.getId(), 2, "MATRIX_REVIEW", "审核会签", qa.getId(), List.of(qa.getId(), qms.getId()), "ALL", true));
        routeNodeMapper.insert(createRouteNode(route.getId(), 3, "MATRIX_APPROVAL", "批准", deptOwner.getId(), List.of(deptOwner.getId(), delegate.getId()), "ANY", false));
        routeNodeMapper.insert(createRouteNode(route.getId(), 4, "DOC_CONTROL_APPROVAL", "文控批准", docControl.getId(), List.of(docControl.getId()), "ANY", false));

        DccCategoryApprovalMatrixRespVO respVO = matrixAdminService.getApprovalMatrix(category.getId());

        assertEquals("2026-05-16T08:00", respVO.getEffectiveTime().toString());
        assertEquals(List.of(qa.getId(), qms.getId()), respVO.getSignoffPositionIds());
        assertEquals(List.of(deptOwner.getId(), delegate.getId()), respVO.getApprovalPositionIds());
    }

    @Test
    void listReviewMatrixRows_returnsConfiguredAndUnconfiguredCategories() {
        DccFileCategoryDO configured = createCategory("INTAUTH-5", "作业指导书");
        DccFileCategoryDO unconfigured = createCategory("INTAUTH-6", "检验记录");
        DccApprovalPositionDO docControl = createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO qms = createPosition("POS-QMS", "QMS");
        DccApprovalPositionDO owner = createPosition("POS-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-DELEGATE", "授权代表");
        positionAssignmentMapper.insert(createUserAssignment(docControl.getId(), 201L));
        positionAssignmentMapper.insert(createUserAssignment(qa.getId(), 202L));
        positionAssignmentMapper.insert(createUserAssignment(qms.getId(), 203L));
        positionAssignmentMapper.insert(createUserAssignment(owner.getId(), 204L));
        positionAssignmentMapper.insert(createUserAssignment(delegate.getId(), 205L));
        stubNonUploaderPositions();
        stubUserNames(201L, 202L, 203L, 204L, 205L);
        DccCategoryApprovalMatrixSaveReqVO reqVO = new DccCategoryApprovalMatrixSaveReqVO();
        reqVO.setEffectiveTime(LocalDateTime.of(2026, 6, 22, 9, 0));
        reqVO.setRemark("matrix");
        reqVO.setSignoffPositionIds(List.of(qa.getId(), qms.getId()));
        reqVO.setApprovalPositionIds(List.of(owner.getId(), delegate.getId()));
        matrixAdminService.saveApprovalMatrix(configured.getId(), reqVO);

        List<DccCategoryReviewMatrixRowRespVO> rows = matrixAdminService.getReviewMatrixRows("INTAUTH", null, null,
                null);

        assertEquals(2, rows.size());
        DccCategoryReviewMatrixRowRespVO configuredRow = rows.stream()
                .filter(item -> configured.getId().equals(item.getCategoryId()))
                .findFirst()
                .orElseThrow();
        DccCategoryReviewMatrixRowRespVO unconfiguredRow = rows.stream()
                .filter(item -> unconfigured.getId().equals(item.getCategoryId()))
                .findFirst()
                .orElseThrow();
        assertTrue(Boolean.TRUE.equals(configuredRow.getConfigured()));
        assertEquals(List.of("QA", "QMS"), configuredRow.getSignoffPositionNames());
        assertEquals(List.of("编制部门负责人", "授权代表"), configuredRow.getApprovalPositionNames());
        assertEquals(1, configuredRow.getRouteVersionNo());
        assertFalse(Boolean.TRUE.equals(unconfiguredRow.getConfigured()));
        assertEquals(List.of(), unconfiguredRow.getSignoffPositionIds());
        assertEquals(List.of(), unconfiguredRow.getApprovalPositionIds());
    }

    @Test
    void listReviewMatrixRows_returnsViewSubjectsDownloadSummaryAndRisks() {
        DccFileCategoryDO category = createCategory("INTAUTH-8", "质量手册");
        DccApprovalPositionDO docControl = createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO qms = createPosition("POS-QMS", "QMS");
        DccApprovalPositionDO owner = createPosition("POS-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-DELEGATE", "授权代表");
        DccCategoryApprovalRouteDO route = DccCategoryApprovalRouteDO.builder()
                .id(randomLongId())
                .categoryId(category.getId())
                .versionNo(1)
                .active(Boolean.TRUE)
                .effectiveTime(LocalDateTime.of(2026, 6, 22, 11, 0))
                .remark("matrix")
                .build();
        routeMapper.insert(route);
        routeNodeMapper.insert(createRouteNode(route.getId(), 1, "DOC_CONTROL_REVIEW", "文控审核",
                docControl.getId(), List.of(docControl.getId()), "ANY", false));
        routeNodeMapper.insert(createRouteNode(route.getId(), 2, "MATRIX_REVIEW", "审核会签",
                qa.getId(), List.of(qa.getId(), qms.getId()), "ALL", true));
        routeNodeMapper.insert(createRouteNode(route.getId(), 3, "MATRIX_APPROVAL", "批准",
                owner.getId(), List.of(owner.getId(), delegate.getId()), "ANY", false));
        routeNodeMapper.insert(createRouteNode(route.getId(), 4, "DOC_CONTROL_APPROVAL", "文控批准",
                docControl.getId(), List.of(docControl.getId()), "ANY", false));
        positionAssignmentMapper.insert(DccPositionAssignmentDO.builder()
                .id(randomLongId())
                .positionId(docControl.getId())
                .assignmentType("USER")
                .userId(201L)
                .active(Boolean.TRUE)
                .build());
        positionAssignmentMapper.insert(DccPositionAssignmentDO.builder()
                .id(randomLongId())
                .positionId(qa.getId())
                .assignmentType("USER")
                .userId(202L)
                .active(Boolean.TRUE)
                .build());
        positionAssignmentMapper.insert(DccPositionAssignmentDO.builder()
                .id(randomLongId())
                .positionId(owner.getId())
                .assignmentType("USER")
                .userId(203L)
                .active(Boolean.TRUE)
                .build());
        when(positionRuntimeResolver.isUploaderDerivedPosition(anyLong())).thenReturn(false);
        when(adminUserApi.getUserList(anyList())).thenReturn(List.of(
                new AdminUserRespDTO().setId(201L).setNickname("文控A"),
                new AdminUserRespDTO().setId(202L).setNickname("会签A"),
                new AdminUserRespDTO().setId(203L).setNickname("批准A")));
        permissionRuleMapper.insert(DccFileCategoryPermissionRuleDO.builder()
                .id(randomLongId())
                .categoryId(category.getId())
                .actionType("DOWNLOAD")
                .subjectType("USER")
                .subjectId(203L)
                .active(Boolean.TRUE)
                .remark("download")
                .build());

        DccCategoryReviewMatrixRowRespVO row = matrixAdminService.getReviewMatrixRows("INTAUTH-8", null, null,
                        null)
                .get(0);

        assertEquals(List.of("文控A", "会签A", "批准A"), row.getViewSubjects().stream()
                .map(DccCategoryReviewMatrixRowRespVO.Subject::getUserName)
                .toList());
        assertEquals("当前审阅矩阵参与人可浏览、查看详情和预览已发布受控副本", row.getViewRuleSummary());
        assertEquals("进行中文件待审原件预览继续按提交时 route snapshot 参与人放行", row.getPendingPreviewRuleSummary());
        assertEquals(List.of("USER#203"), row.getDownloadRuleSubjects());
        assertTrue(row.getRisks().stream().anyMatch(risk -> "POSITION_EMPTY".equals(risk.getCode())));
    }

    @Test
    void previewApprovalMatrix_returnsEffectiveUsersStagePreviewAndExplicitRisks() {
        DccFileCategoryDO category = createCategory("INTAUTH-9", "程序文件");
        DccApprovalPositionDO docControl = createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO qms = createPosition("POS-QMS", "QMS");
        DccApprovalPositionDO owner = createPosition("POS-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-DELEGATE", "授权代表");
        positionAssignmentMapper.insert(createUserAssignment(docControl.getId(), 201L));
        positionAssignmentMapper.insert(createUserAssignment(qa.getId(), 202L));
        positionAssignmentMapper.insert(createUserAssignment(owner.getId(), 203L));
        controlledFileMapper.insert(createPendingFile(category.getId(), 301L));
        routeSnapshotMapper.insert(DccControlledFileRouteSnapshotDO.builder()
                .id(randomLongId())
                .controlledFileId(301L)
                .routeVersionNo(1)
                .stageNo(2)
                .stageCode("MATRIX_REVIEW")
                .stageName("审核会签")
                .stageOrder(2)
                .candidateSourceType("POSITION")
                .candidateSourceId(qa.getId())
                .candidateSourceIds(String.valueOf(qa.getId()))
                .resolvedUserIds("999")
                .approveMethod("ALL")
                .requireAllApprovals(Boolean.TRUE)
                .build());
        when(positionRuntimeResolver.isUploaderDerivedPosition(anyLong())).thenReturn(false);
        when(adminUserApi.getUserList(anyList())).thenReturn(List.of(
                new AdminUserRespDTO().setId(201L).setNickname("文控A"),
                new AdminUserRespDTO().setId(202L).setNickname("会签A"),
                new AdminUserRespDTO().setId(203L).setNickname("批准A")));

        DccCategoryApprovalMatrixSaveReqVO reqVO = new DccCategoryApprovalMatrixSaveReqVO();
        reqVO.setEffectiveTime(LocalDateTime.of(2026, 6, 23, 9, 0));
        reqVO.setRemark("preview");
        reqVO.setSignoffPositionIds(List.of(qa.getId(), qms.getId()));
        reqVO.setApprovalPositionIds(List.of(owner.getId(), delegate.getId()));

        DccCategoryReviewMatrixEffectivePreviewRespVO preview = matrixAdminService
                .previewApprovalMatrix(category.getId(), reqVO);

        assertEquals(List.of(1, 2, 3, 4), preview.getStages().stream()
                .map(DccCategoryReviewMatrixEffectivePreviewRespVO.StagePreview::getStageNo)
                .toList());
        assertEquals(List.of("文控A", "会签A", "批准A"), preview.getViewSubjects().stream()
                .map(DccCategoryReviewMatrixEffectivePreviewRespVO.Subject::getUserName)
                .toList());
        assertTrue(preview.getRisks().stream().anyMatch(risk ->
                "POSITION_EMPTY".equals(risk.getCode()) && Boolean.TRUE.equals(risk.getBlocking())));
        assertTrue(preview.getRisks().stream().anyMatch(risk ->
                "SNAPSHOT_DRIFT".equals(risk.getCode()) && "WARNING".equals(risk.getSeverity())));
    }

    @Test
    void saveApprovalMatrix_blocksWhenEffectivePreviewHasBlockingRisks() {
        DccFileCategoryDO category = createCategory("INTAUTH-10", "作业规程");
        createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO qms = createPosition("POS-QMS", "QMS");
        DccApprovalPositionDO owner = createPosition("POS-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-DELEGATE", "授权代表");
        when(positionRuntimeResolver.isUploaderDerivedPosition(anyLong())).thenReturn(false);
        when(adminUserApi.getUserList(anyList())).thenReturn(List.of());

        DccCategoryApprovalMatrixSaveReqVO reqVO = new DccCategoryApprovalMatrixSaveReqVO();
        reqVO.setEffectiveTime(LocalDateTime.of(2026, 6, 23, 10, 0));
        reqVO.setRemark("blocked");
        reqVO.setSignoffPositionIds(List.of(qa.getId(), qms.getId()));
        reqVO.setApprovalPositionIds(List.of(owner.getId(), delegate.getId()));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> matrixAdminService.saveApprovalMatrix(category.getId(), reqVO));
        assertEquals(DccCategoryApprovalMatrixAdminServiceImpl.CATEGORY_APPROVAL_MATRIX_EFFECTIVE_ACCESS_BLOCKED.getCode(),
                exception.getCode());
        assertTrue(exception.getMessage().contains("当前审阅矩阵未解析到任何实际用户")
                || exception.getMessage().contains("未分配任何有效用户"));
    }

    @Test
    void getUserReviewMatrixAccess_returnsCategoryCapabilitiesSourcesAndDownloadRuleReason() {
        DccFileCategoryDO category = createCategory("INTAUTH-11", "外来文件");
        DccApprovalPositionDO docControl = createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO owner = createPosition("POS-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-DELEGATE", "授权代表");
        positionAssignmentMapper.insert(createUserAssignment(docControl.getId(), 201L));
        positionAssignmentMapper.insert(createUserAssignment(qa.getId(), 202L));
        positionAssignmentMapper.insert(createUserAssignment(owner.getId(), 203L));
        positionAssignmentMapper.insert(createUserAssignment(delegate.getId(), 204L));
        when(positionRuntimeResolver.isUploaderDerivedPosition(anyLong())).thenReturn(false);
        when(adminUserApi.getUserList(anyList())).thenReturn(List.of(
                new AdminUserRespDTO().setId(201L).setNickname("文控A"),
                new AdminUserRespDTO().setId(202L).setNickname("会签A"),
                new AdminUserRespDTO().setId(203L).setNickname("批准A"),
                new AdminUserRespDTO().setId(204L).setNickname("授权代表A")));
        when(adminUserApi.getUser(201L)).thenReturn(new AdminUserRespDTO().setId(201L)
                .setNickname("文控A")
                .setDeptId(10L)
                .setPostIds(Set.of()));
        when(permissionApi.getUserRoleIdListByRoleIds(anyList())).thenReturn(Set.of());
        when(deptApi.getChildDeptList(anyLong())).thenReturn(List.of());
        when(directoryAccessPermissionService.hasDirectoryManagementPermission(201L)).thenReturn(false);
        permissionRuleMapper.insert(DccFileCategoryPermissionRuleDO.builder()
                .id(randomLongId())
                .categoryId(category.getId())
                .actionType("DOWNLOAD")
                .subjectType("USER")
                .subjectId(201L)
                .active(Boolean.TRUE)
                .remark("download")
                .build());
        DccCategoryApprovalMatrixSaveReqVO reqVO = new DccCategoryApprovalMatrixSaveReqVO();
        reqVO.setEffectiveTime(LocalDateTime.of(2026, 6, 23, 11, 0));
        reqVO.setRemark("lookup");
        reqVO.setSignoffPositionIds(List.of(qa.getId()));
        reqVO.setApprovalPositionIds(List.of(owner.getId(), delegate.getId()));
        matrixAdminService.saveApprovalMatrix(category.getId(), reqVO);

        List<DccCategoryReviewMatrixUserLookupRespVO> items = matrixAdminService.getUserReviewMatrixAccess(201L);

        assertEquals(1, items.size());
        DccCategoryReviewMatrixUserLookupRespVO item = items.get(0);
        assertEquals(category.getId(), item.getCategoryId());
        assertEquals("YES", item.getBrowseStatus());
        assertEquals("CURRENT_REVIEW_MATRIX", item.getBrowseSource());
        assertEquals("YES", item.getPublishedPreviewStatus());
        assertEquals("CONDITIONAL", item.getPendingPreviewStatus());
        assertEquals("ROUTE_SNAPSHOT", item.getPendingPreviewSource());
        assertEquals("CONDITIONAL", item.getDownloadStatus());
        assertEquals("DOWNLOAD_RULE", item.getDownloadSource());
    }

    @Test
    void deleteApprovalMatrix_deactivatesActiveRouteAndRemovesReviewApproveRules() {
        DccFileCategoryDO category = createCategory("INTAUTH-7", "包装规范");
        DccApprovalPositionDO docControl = createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO qms = createPosition("POS-QMS", "QMS");
        DccApprovalPositionDO owner = createPosition("POS-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-DELEGATE", "授权代表");
        positionAssignmentMapper.insert(createUserAssignment(docControl.getId(), 201L));
        positionAssignmentMapper.insert(createUserAssignment(qa.getId(), 202L));
        positionAssignmentMapper.insert(createUserAssignment(qms.getId(), 203L));
        positionAssignmentMapper.insert(createUserAssignment(owner.getId(), 204L));
        positionAssignmentMapper.insert(createUserAssignment(delegate.getId(), 205L));
        stubNonUploaderPositions();
        stubUserNames(201L, 202L, 203L, 204L, 205L);
        DccCategoryApprovalMatrixSaveReqVO reqVO = new DccCategoryApprovalMatrixSaveReqVO();
        reqVO.setEffectiveTime(LocalDateTime.of(2026, 6, 22, 10, 0));
        reqVO.setRemark("matrix");
        reqVO.setSignoffPositionIds(List.of(qa.getId(), qms.getId()));
        reqVO.setApprovalPositionIds(List.of(owner.getId(), delegate.getId()));
        DccCategoryApprovalRouteDO route = matrixAdminService.saveApprovalMatrix(category.getId(), reqVO);
        permissionRuleMapper.insert(DccFileCategoryPermissionRuleDO.builder()
                .id(randomLongId())
                .categoryId(category.getId())
                .actionType("REVIEW")
                .subjectType("USER")
                .subjectId(101L)
                .active(Boolean.TRUE)
                .remark("legacy-review")
                .build());
        permissionRuleMapper.insert(DccFileCategoryPermissionRuleDO.builder()
                .id(randomLongId())
                .categoryId(category.getId())
                .actionType("APPROVE")
                .subjectType("USER")
                .subjectId(102L)
                .active(Boolean.TRUE)
                .remark("legacy-approve")
                .build());
        permissionRuleMapper.insert(DccFileCategoryPermissionRuleDO.builder()
                .id(randomLongId())
                .categoryId(category.getId())
                .actionType("VIEW")
                .subjectType("USER")
                .subjectId(103L)
                .active(Boolean.TRUE)
                .remark("keep-view")
                .build());

        matrixAdminService.deleteApprovalMatrix(category.getId());

        DccCategoryApprovalRouteDO savedRoute = routeMapper.selectById(route.getId());
        assertFalse(Boolean.TRUE.equals(savedRoute.getActive()));
        assertEquals(1, permissionRuleMapper.selectList(DccFileCategoryPermissionRuleDO::getCategoryId, category.getId()).size());
        assertEquals(List.of("VIEW"), permissionRuleMapper.selectList(DccFileCategoryPermissionRuleDO::getCategoryId, category.getId()).stream()
                .map(DccFileCategoryPermissionRuleDO::getActionType)
                .toList());
    }

    private DccFileCategoryDO createCategory(String code, String name) {
        DccFileCategoryDO category = DccFileCategoryDO.builder()
                .id(randomLongId())
                .code(code)
                .name(name)
                .active(Boolean.TRUE)
                .sort(1)
                .source("LOCAL")
                .remark("seed")
                .description(name)
                .distributionRequired(Boolean.FALSE)
                .trainingRequired(Boolean.FALSE)
                .build();
        categoryMapper.insert(category);
        return category;
    }

    private DccApprovalPositionDO createPosition(String code, String name) {
        DccApprovalPositionDO position = DccApprovalPositionDO.builder()
                .id(randomLongId())
                .code(code)
                .name(name)
                .active(Boolean.TRUE)
                .source("LOCAL")
                .remark("seed")
                .build();
        positionMapper.insert(position);
        return position;
    }

    private DccPositionAssignmentDO createUserAssignment(Long positionId, Long userId) {
        return DccPositionAssignmentDO.builder()
                .id(randomLongId())
                .positionId(positionId)
                .assignmentType("USER")
                .userId(userId)
                .active(Boolean.TRUE)
                .build();
    }

    private DccControlledFileDO createPendingFile(Long categoryId, Long fileId) {
        return DccControlledFileDO.builder()
                .id(fileId)
                .masterId(fileId)
                .categoryId(categoryId)
                .directoryId(20L)
                .sourceFileId(499L)
                .requesterId(88L)
                .submitterId(88L)
                .originalFileId(500L)
                .fileName("pending-file.docx")
                .title("Pending file")
                .fileNumber("SOP-PENDING")
                .needTraining(Boolean.FALSE)
                .processType("CREATE")
                .versionNo("1.0")
                .status(DccControlledFileStatusEnum.PENDING_MATRIX_REVIEW.getStatus())
                .build();
    }

    private void stubNonUploaderPositions() {
        when(positionRuntimeResolver.isUploaderDerivedPosition(anyLong())).thenReturn(false);
    }

    private void stubUserNames(Long... userIds) {
        when(adminUserApi.getUserList(anyList())).thenReturn(Arrays.stream(userIds)
                .map(id -> new AdminUserRespDTO().setId(id).setNickname("用户#" + id))
                .toList());
    }

    private DccCategoryApprovalRouteNodeDO createRouteNode(Long routeId, int stageNo, String stageCode, String stageName,
                                                           Long candidateSourceId, List<Long> candidateSourceIds,
                                                           String approveMethod, boolean requireAllApprovals) {
        return DccCategoryApprovalRouteNodeDO.builder()
                .id(randomLongId())
                .routeId(routeId)
                .stageNo(stageNo)
                .stageCode(stageCode)
                .stageName(stageName)
                .stageOrder(stageNo)
                .candidateSourceType("POSITION")
                .candidateSourceId(candidateSourceId)
                .candidateSourceIds(candidateSourceIds.stream().map(String::valueOf).reduce((left, right) -> left + "," + right).orElse(""))
                .approveMethod(approveMethod)
                .approveRatio("ALL".equals(approveMethod) ? 100 : null)
                .requireAllApprovals(requireAllApprovals)
                .required(Boolean.TRUE)
                .sort(stageNo)
                .build();
    }
}
