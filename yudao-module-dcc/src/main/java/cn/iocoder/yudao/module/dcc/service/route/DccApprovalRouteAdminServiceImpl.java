package cn.iocoder.yudao.module.dcc.service.route;

import cn.iocoder.yudao.framework.common.util.collection.CollectionUtils;
import cn.iocoder.yudao.module.dcc.controller.admin.route.vo.DccApprovalRouteNodeSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.route.vo.DccApprovalRoutePreviewReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.route.vo.DccApprovalRoutePreviewRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.route.vo.DccApprovalRouteSaveReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccPositionAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccPositionAssignmentMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
import cn.iocoder.yudao.module.dcc.enums.DccApprovalModeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccApproverTypeEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Comparator;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.APPROVAL_ROUTE_NODE_EMPTY;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.ROUTE_PREVIEW_APPROVER_NOT_FOUND;

@Service
@Validated
public class DccApprovalRouteAdminServiceImpl implements DccApprovalRouteAdminService {

    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccCategoryApprovalRouteMapper routeMapper;
    @Resource
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Resource
    private DccPositionAssignmentMapper positionAssignmentMapper;

    @Override
    public List<DccCategoryApprovalRouteDO> getRoutes(Long categoryId) {
        validateCategoryExists(categoryId);
        return routeMapper.selectList(DccCategoryApprovalRouteDO::getCategoryId, categoryId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DccCategoryApprovalRouteDO saveRoute(Long categoryId, DccApprovalRouteSaveReqVO reqVO) {
        validateCategoryExists(categoryId);
        if (reqVO.getNodes() == null || reqVO.getNodes().isEmpty()) {
            throw exception(APPROVAL_ROUTE_NODE_EMPTY);
        }
        Integer maxVersion = routeMapper.selectList(DccCategoryApprovalRouteDO::getCategoryId, categoryId).stream()
                .map(DccCategoryApprovalRouteDO::getVersionNo)
                .max(Integer::compareTo)
                .orElse(0);
        DccCategoryApprovalRouteDO route = DccCategoryApprovalRouteDO.builder()
                .categoryId(categoryId)
                .versionNo(maxVersion + 1)
                .active(Boolean.TRUE)
                .effectiveTime(reqVO.getEffectiveTime())
                .remark(reqVO.getRemark())
                .build();
        routeMapper.insert(route);

        List<DccCategoryApprovalRouteDO> oldRoutes = routeMapper.selectList(DccCategoryApprovalRouteDO::getCategoryId, categoryId);
        oldRoutes.stream()
                .filter(item -> !item.getId().equals(route.getId()) && Boolean.TRUE.equals(item.getActive()))
                .forEach(item -> routeMapper.updateById(DccCategoryApprovalRouteDO.builder()
                        .id(item.getId())
                        .active(Boolean.FALSE)
                        .build()));

        CollectionUtils.convertList(reqVO.getNodes(), nodeReq -> toRouteNode(route.getId(), nodeReq))
                .forEach(routeNodeMapper::insert);
        return route;
    }

    @Override
    public List<DccApprovalRoutePreviewRespVO> previewRoute(DccApprovalRoutePreviewReqVO reqVO) {
        validateCategoryExists(reqVO.getCategoryId());
        DccCategoryApprovalRouteDO route = routeMapper.selectList(DccCategoryApprovalRouteDO::getCategoryId, reqVO.getCategoryId()).stream()
                .filter(item -> Boolean.TRUE.equals(item.getActive()))
                .max(Comparator.comparing(DccCategoryApprovalRouteDO::getVersionNo))
                .orElseThrow(() -> exception(cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.APPROVAL_ROUTE_NOT_EXISTS));
        List<DccCategoryApprovalRouteNodeDO> nodes = routeNodeMapper.selectList(DccCategoryApprovalRouteNodeDO::getRouteId, route.getId()).stream()
                .sorted(Comparator.comparing(DccCategoryApprovalRouteNodeDO::getSort).thenComparing(DccCategoryApprovalRouteNodeDO::getStageNo))
                .toList();
        if (nodes.isEmpty()) {
            throw exception(APPROVAL_ROUTE_NODE_EMPTY);
        }
        return CollectionUtils.convertList(nodes, this::previewNode);
    }

    private DccApprovalRoutePreviewRespVO previewNode(DccCategoryApprovalRouteNodeDO node) {
        List<Long> resolvedUserIds;
        Integer approverType;
        Integer approvalMode;
        if ("USER".equals(node.getCandidateSourceType())) {
            resolvedUserIds = List.of(node.getCandidateSourceId());
            approverType = DccApproverTypeEnum.USER.getType();
        } else {
            resolvedUserIds = positionAssignmentMapper.selectList(DccPositionAssignmentDO::getPositionId, node.getCandidateSourceId()).stream()
                    .filter(item -> Boolean.TRUE.equals(item.getActive()) && item.getUserId() != null)
                    .map(DccPositionAssignmentDO::getUserId)
                    .distinct()
                    .toList();
            approverType = DccApproverTypeEnum.POSITION.getType();
        }
        if (resolvedUserIds.isEmpty()) {
            throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
        }
        approvalMode = "ANY".equals(node.getApproveMethod()) ? DccApprovalModeEnum.ANY_ONE.getMode()
                : DccApprovalModeEnum.ALL_REQUIRED.getMode();
        DccApprovalRoutePreviewRespVO respVO = new DccApprovalRoutePreviewRespVO();
        respVO.setStageNo(node.getStageNo());
        respVO.setStageName(node.getStageName());
        respVO.setApprovalMode(approvalMode);
        respVO.setApproverType(approverType);
        respVO.setApproverRefId(node.getCandidateSourceId());
        respVO.setResolvedUserIds(resolvedUserIds);
        return respVO;
    }

    private DccCategoryApprovalRouteNodeDO toRouteNode(Long routeId, DccApprovalRouteNodeSaveReqVO reqVO) {
        return DccCategoryApprovalRouteNodeDO.builder()
                .routeId(routeId)
                .stageNo(reqVO.getStageNo())
                .stageName(reqVO.getStageName())
                .candidateSourceType(reqVO.getCandidateSourceType())
                .candidateSourceId(reqVO.getCandidateSourceId())
                .approveMethod(reqVO.getApproveMethod())
                .approveRatio(reqVO.getApproveRatio())
                .required(reqVO.getRequired())
                .sort(reqVO.getSort())
                .build();
    }

    private DccFileCategoryDO validateCategoryExists(Long categoryId) {
        DccFileCategoryDO category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw exception(FILE_CATEGORY_NOT_EXISTS);
        }
        return category;
    }
}
