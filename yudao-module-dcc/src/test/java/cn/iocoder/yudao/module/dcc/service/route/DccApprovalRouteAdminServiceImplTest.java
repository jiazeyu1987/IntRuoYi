package cn.iocoder.yudao.module.dcc.service.route;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.route.vo.DccApprovalRouteNodeSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.route.vo.DccApprovalRoutePreviewReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.route.vo.DccApprovalRoutePreviewRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccApprovalPositionDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccApprovalPositionMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
import cn.iocoder.yudao.module.dcc.enums.DccApprovalModeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccApproverTypeEnum;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.ROUTE_PREVIEW_APPROVER_NOT_FOUND;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Import(DccApprovalRouteAdminServiceImpl.class)
class DccApprovalRouteAdminServiceImplTest extends BaseDbUnitTest {

    @Resource
    private DccApprovalRouteAdminServiceImpl routeAdminService;
    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccApprovalPositionMapper positionMapper;
    @Resource
    private DccCategoryApprovalRouteMapper routeMapper;
    @Resource
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;

    @Test
    void testPreviewRoute_categoryMissing_throwsNotExists() {
        DccApprovalRoutePreviewReqVO reqVO = new DccApprovalRoutePreviewReqVO();
        reqVO.setCategoryId(randomLongId());

        assertServiceException(() -> routeAdminService.previewRoute(reqVO), FILE_CATEGORY_NOT_EXISTS);
    }

    @Test
    void testPreviewRoute_positionWithoutAssignments_throwsApproverMissing() {
        DccFileCategoryDO category = DccFileCategoryDO.builder()
                .id(randomLongId())
                .code("SOP")
                .name("作业指导书")
                .parentId(null)
                .active(Boolean.TRUE)
                .sort(1)
                .source("LOCAL")
                .remark("category")
                .build();
        categoryMapper.insert(category);

        DccApprovalPositionDO position = DccApprovalPositionDO.builder()
                .id(randomLongId())
                .code("QA_REVIEW")
                .name("QA审核")
                .active(Boolean.TRUE)
                .source("LOCAL")
                .remark("position")
                .build();
        positionMapper.insert(position);

        DccCategoryApprovalRouteDO route = DccCategoryApprovalRouteDO.builder()
                .id(randomLongId())
                .categoryId(category.getId())
                .versionNo(1)
                .active(Boolean.TRUE)
                .effectiveTime(LocalDateTime.now())
                .remark("route")
                .build();
        routeMapper.insert(route);

        DccCategoryApprovalRouteNodeDO node = DccCategoryApprovalRouteNodeDO.builder()
                .id(randomLongId())
                .routeId(route.getId())
                .stageNo(1)
                .stageName("QA审核")
                .candidateSourceType("POSITION")
                .candidateSourceId(position.getId())
                .approveMethod("ALL")
                .approveRatio(100)
                .required(Boolean.TRUE)
                .sort(1)
                .build();
        routeNodeMapper.insert(node);

        DccApprovalRoutePreviewReqVO reqVO = new DccApprovalRoutePreviewReqVO();
        reqVO.setCategoryId(category.getId());

        assertServiceException(() -> routeAdminService.previewRoute(reqVO), ROUTE_PREVIEW_APPROVER_NOT_FOUND);
    }

    @Test
    void testPreviewRoute_userNode_success() {
        DccFileCategoryDO category = DccFileCategoryDO.builder()
                .id(randomLongId())
                .code("FORM")
                .name("记录表单")
                .parentId(null)
                .active(Boolean.TRUE)
                .sort(1)
                .source("LOCAL")
                .remark("category")
                .build();
        categoryMapper.insert(category);

        DccCategoryApprovalRouteDO route = DccCategoryApprovalRouteDO.builder()
                .id(randomLongId())
                .categoryId(category.getId())
                .versionNo(1)
                .active(Boolean.TRUE)
                .effectiveTime(LocalDateTime.now())
                .remark("route")
                .build();
        routeMapper.insert(route);

        DccCategoryApprovalRouteNodeDO node = DccCategoryApprovalRouteNodeDO.builder()
                .id(randomLongId())
                .routeId(route.getId())
                .stageNo(1)
                .stageName("文控审核")
                .candidateSourceType("USER")
                .candidateSourceId(200L)
                .approveMethod("ANY")
                .approveRatio(null)
                .required(Boolean.TRUE)
                .sort(1)
                .build();
        routeNodeMapper.insert(node);

        DccApprovalRoutePreviewReqVO reqVO = new DccApprovalRoutePreviewReqVO();
        reqVO.setCategoryId(category.getId());

        List<DccApprovalRoutePreviewRespVO> preview = routeAdminService.previewRoute(reqVO);

        assertEquals(1, preview.size());
        assertEquals(1, preview.get(0).getStageNo());
        assertEquals(DccApprovalModeEnum.ANY_ONE.getMode(), preview.get(0).getApprovalMode());
        assertEquals(DccApproverTypeEnum.USER.getType(), preview.get(0).getApproverType());
        assertEquals(List.of(200L), preview.get(0).getResolvedUserIds());
    }
}
