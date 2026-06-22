package cn.iocoder.yudao.module.dcc.service.category;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryApprovalMatrixRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryApprovalMatrixSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.category.vo.DccCategoryReviewMatrixRowRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryPermissionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccApprovalPositionDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryPermissionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccApprovalPositionMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(DccCategoryApprovalMatrixAdminServiceImpl.class)
class DccCategoryApprovalMatrixAdminServiceImplTest extends BaseDbUnitTest {

    @Resource
    private DccCategoryApprovalMatrixAdminServiceImpl matrixAdminService;
    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccApprovalPositionMapper positionMapper;
    @Resource
    private DccCategoryApprovalRouteMapper routeMapper;
    @Resource
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Resource
    private DccFileCategoryPermissionRuleMapper permissionRuleMapper;

    @Test
    void saveApprovalMatrix_persistsDerivedFixedFourStages() {
        DccFileCategoryDO category = createCategory("INTAUTH-1", "产品技术要求");
        DccApprovalPositionDO docControl = createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO qms = createPosition("POS-QMS", "QMS");
        DccApprovalPositionDO deptOwner = createPosition("POS-DEPT-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-AUTH-REP", "授权代表");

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
    void deleteApprovalMatrix_deactivatesActiveRouteAndRemovesReviewApproveRules() {
        DccFileCategoryDO category = createCategory("INTAUTH-7", "包装规范");
        DccApprovalPositionDO docControl = createPosition("POS-DOC", "文控");
        DccApprovalPositionDO qa = createPosition("POS-QA", "QA");
        DccApprovalPositionDO qms = createPosition("POS-QMS", "QMS");
        DccApprovalPositionDO owner = createPosition("POS-OWNER", "编制部门负责人");
        DccApprovalPositionDO delegate = createPosition("POS-DELEGATE", "授权代表");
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
