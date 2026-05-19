package cn.iocoder.yudao.module.dcc.service.route;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.framework.common.util.collection.CollectionUtils;
import cn.hutool.core.util.StrUtil;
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
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStageCodeEnum;
import cn.iocoder.yudao.module.dcc.service.position.DccApprovalPositionRuntimeResolver;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.APPROVAL_ROUTE_NODE_EMPTY;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.ROUTE_PREVIEW_APPROVER_NOT_FOUND;

@Service
@Validated
public class DccApprovalRouteAdminServiceImpl implements DccApprovalRouteAdminService {

    static final ErrorCode APPROVAL_ROUTE_FIXED_STAGE_INVALID =
            new ErrorCode(1_080_000_103, "审批路线必须完整覆盖文控审核、会签审核、会签批准、文控批准四个固定阶段");

    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccCategoryApprovalRouteMapper routeMapper;
    @Resource
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Resource
    private DccPositionAssignmentMapper positionAssignmentMapper;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private DccApprovalPositionRuntimeResolver positionRuntimeResolver;

    private static final Map<Integer, FixedStageDefinition> FIXED_STAGE_MAP = List.of(
            new FixedStageDefinition(1, DccControlledFileStageCodeEnum.DOC_CONTROL_REVIEW.getCode(), 1, false),
            new FixedStageDefinition(2, DccControlledFileStageCodeEnum.MATRIX_REVIEW.getCode(), 2, true),
            new FixedStageDefinition(3, DccControlledFileStageCodeEnum.MATRIX_APPROVAL.getCode(), 3, false),
            new FixedStageDefinition(4, DccControlledFileStageCodeEnum.DOC_CONTROL_APPROVAL.getCode(), 4, false)
    ).stream().collect(Collectors.toMap(FixedStageDefinition::stageNo, Function.identity()));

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
        validateFixedStages(reqVO.getNodes());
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
                .sorted(Comparator.comparing(DccCategoryApprovalRouteNodeDO::getStageOrder, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccCategoryApprovalRouteNodeDO::getSort)
                        .thenComparing(DccCategoryApprovalRouteNodeDO::getStageNo))
                .toList();
        if (nodes.isEmpty()) {
            throw exception(APPROVAL_ROUTE_NODE_EMPTY);
        }
        validateFixedStages(nodes.stream().map(node -> {
            DccApprovalRouteNodeSaveReqVO reqNode = new DccApprovalRouteNodeSaveReqVO();
            reqNode.setStageNo(node.getStageNo());
            reqNode.setStageName(node.getStageName());
            reqNode.setCandidateSourceType(node.getCandidateSourceType());
            reqNode.setCandidateSourceId(node.getCandidateSourceId());
            reqNode.setApproveMethod(node.getApproveMethod());
            reqNode.setApproveRatio(node.getApproveRatio());
            reqNode.setRequired(node.getRequired());
            reqNode.setSort(node.getSort());
            return reqNode;
        }).toList());
        return CollectionUtils.convertList(nodes, this::previewNode);
    }

    private DccApprovalRoutePreviewRespVO previewNode(DccCategoryApprovalRouteNodeDO node) {
        List<Long> candidateSourceIds = readCandidateSourceIds(node.getCandidateSourceIds(), node.getCandidateSourceId());
        List<Long> resolvedUserIds;
        Integer approvalMode;
        if ("USER".equals(node.getCandidateSourceType())) {
            resolvedUserIds = candidateSourceIds;
        } else {
            if (!"POSITION".equalsIgnoreCase(node.getCandidateSourceType())) {
                throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
            }
            boolean hasUploaderDerivedPosition = candidateSourceIds.stream()
                    .anyMatch(positionRuntimeResolver::isUploaderDerivedPosition);
            LinkedHashSet<Long> previewUserIds = new LinkedHashSet<>();
            for (Long positionId : candidateSourceIds) {
                if (positionRuntimeResolver.isUploaderDerivedPosition(positionId)) {
                    previewUserIds.addAll(positionRuntimeResolver.resolveUserIds(positionId, null, true));
                    continue;
                }
                positionAssignmentMapper.selectActiveListByPositionId(positionId).stream()
                        .flatMap(item -> resolveAssignmentUsers(item).stream())
                        .forEach(previewUserIds::add);
            }
            resolvedUserIds = new ArrayList<>(previewUserIds);
            if (resolvedUserIds.isEmpty() && !hasUploaderDerivedPosition) {
                throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
            }
        }
        if (resolvedUserIds.isEmpty() && !"POSITION".equalsIgnoreCase(node.getCandidateSourceType())) {
            throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
        }
        approvalMode = "ANY".equals(node.getApproveMethod()) ? DccApprovalModeEnum.ANY_ONE.getMode()
                : DccApprovalModeEnum.ALL_REQUIRED.getMode();
        DccApprovalRoutePreviewRespVO respVO = new DccApprovalRoutePreviewRespVO();
        respVO.setStageNo(node.getStageNo());
        respVO.setStageCode(node.getStageCode());
        respVO.setStageName(node.getStageName());
        respVO.setStageOrder(node.getStageOrder());
        respVO.setApprovalMode(approvalMode);
        respVO.setCandidateSourceType(node.getCandidateSourceType());
        respVO.setCandidateSourceIds(candidateSourceIds);
        respVO.setRequireAllApprovals(node.getRequireAllApprovals());
        respVO.setResolvedUserIds(resolvedUserIds);
        return respVO;
    }

    private DccCategoryApprovalRouteNodeDO toRouteNode(Long routeId, DccApprovalRouteNodeSaveReqVO reqVO) {
        FixedStageDefinition stageDefinition = getFixedStage(reqVO.getStageNo());
        return DccCategoryApprovalRouteNodeDO.builder()
                .routeId(routeId)
                .stageNo(reqVO.getStageNo())
                .stageCode(stageDefinition.stageCode())
                .stageName(reqVO.getStageName())
                .stageOrder(stageDefinition.stageOrder())
                .candidateSourceType(reqVO.getCandidateSourceType())
                .candidateSourceId(reqVO.getCandidateSourceId())
                .candidateSourceIds(String.valueOf(reqVO.getCandidateSourceId()))
                .approveMethod(reqVO.getApproveMethod())
                .approveRatio(reqVO.getApproveRatio())
                .requireAllApprovals(stageDefinition.requireAllApprovals())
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

    private void validateFixedStages(List<DccApprovalRouteNodeSaveReqVO> nodes) {
        List<Integer> stageNos = nodes.stream()
                .map(DccApprovalRouteNodeSaveReqVO::getStageNo)
                .distinct()
                .sorted()
                .toList();
        if (!stageNos.equals(List.of(1, 2, 3, 4))) {
            throw exception(APPROVAL_ROUTE_FIXED_STAGE_INVALID);
        }
        nodes.forEach(node -> getFixedStage(node.getStageNo()));
    }

    private FixedStageDefinition getFixedStage(Integer stageNo) {
        FixedStageDefinition stageDefinition = FIXED_STAGE_MAP.get(stageNo);
        if (stageDefinition == null) {
            throw exception(APPROVAL_ROUTE_FIXED_STAGE_INVALID);
        }
        return stageDefinition;
    }

    private List<Long> resolveAssignmentUsers(DccPositionAssignmentDO assignment) {
        if (assignment.getUserId() != null) {
            return List.of(assignment.getUserId());
        }
        if ("POST".equalsIgnoreCase(assignment.getAssignmentType()) && assignment.getSystemPostId() != null) {
            return adminUserApi.getUserListByPostIds(List.of(assignment.getSystemPostId())).stream()
                    .map(AdminUserRespDTO::getId)
                    .toList();
        }
        return List.of();
    }

    private List<Long> readCandidateSourceIds(String candidateSourceIds, Long candidateSourceId) {
        if (StrUtil.isNotBlank(candidateSourceIds)) {
            return List.of(candidateSourceIds.split(",")).stream()
                    .map(String::trim)
                    .filter(StrUtil::isNotBlank)
                    .map(Long::valueOf)
                    .toList();
        }
        return candidateSourceId == null ? List.of() : List.of(candidateSourceId);
    }

    private record FixedStageDefinition(Integer stageNo, String stageCode, Integer stageOrder,
                                        boolean requireAllApprovals) {
    }
}
