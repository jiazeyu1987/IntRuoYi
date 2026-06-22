package cn.iocoder.yudao.module.dcc.service.category;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ErrorCode;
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
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStageCodeEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CATEGORY_APPROVAL_MATRIX_APPROVAL_COUNT_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CATEGORY_APPROVAL_MATRIX_DOC_CONTROL_POSITION_MISSING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CATEGORY_APPROVAL_MATRIX_POSITION_INACTIVE_OR_MISSING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CATEGORY_APPROVAL_MATRIX_SIGNOFF_EMPTY;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_NOT_EXISTS;

@Service
@Validated
public class DccCategoryApprovalMatrixAdminServiceImpl implements DccCategoryApprovalMatrixAdminService {

    public static final ErrorCode CATEGORY_APPROVAL_MATRIX_SIGNOFF_EMPTY =
            cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CATEGORY_APPROVAL_MATRIX_SIGNOFF_EMPTY;
    public static final ErrorCode CATEGORY_APPROVAL_MATRIX_APPROVAL_COUNT_INVALID =
            cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CATEGORY_APPROVAL_MATRIX_APPROVAL_COUNT_INVALID;
    public static final ErrorCode CATEGORY_APPROVAL_MATRIX_DOC_CONTROL_POSITION_MISSING =
            cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CATEGORY_APPROVAL_MATRIX_DOC_CONTROL_POSITION_MISSING;

    private static final String DOC_CONTROL_POSITION_NAME = "文控";

    private static final Map<Integer, FixedStageDefinition> FIXED_STAGE_MAP = List.of(
            new FixedStageDefinition(1, DccControlledFileStageCodeEnum.DOC_CONTROL_REVIEW.getCode(), "文控审核", 1,
                    "ANY", false),
            new FixedStageDefinition(2, DccControlledFileStageCodeEnum.MATRIX_REVIEW.getCode(), "审核会签", 2,
                    "ALL", true),
            new FixedStageDefinition(3, DccControlledFileStageCodeEnum.MATRIX_APPROVAL.getCode(), "批准", 3,
                    "ANY", false),
            new FixedStageDefinition(4, DccControlledFileStageCodeEnum.DOC_CONTROL_APPROVAL.getCode(), "文控批准", 4,
                    "ANY", false)
    ).stream().collect(Collectors.toMap(FixedStageDefinition::stageNo, Function.identity()));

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

    @Override
    public DccCategoryApprovalMatrixRespVO getApprovalMatrix(Long categoryId) {
        validateCategoryExists(categoryId);
        DccCategoryApprovalRouteDO route = routeMapper.selectLatestActiveByCategoryId(categoryId);
        DccCategoryApprovalMatrixRespVO respVO = new DccCategoryApprovalMatrixRespVO();
        respVO.setCategoryId(categoryId);
        respVO.setSignoffPositionIds(List.of());
        respVO.setApprovalPositionIds(List.of());
        if (route == null) {
            return respVO;
        }
        List<DccCategoryApprovalRouteNodeDO> nodes = routeNodeMapper.selectListByRouteId(route.getId()).stream()
                .sorted(Comparator.comparing(DccCategoryApprovalRouteNodeDO::getStageOrder,
                                Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccCategoryApprovalRouteNodeDO::getSort, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccCategoryApprovalRouteNodeDO::getStageNo))
                .toList();
        respVO.setRouteVersionNo(route.getVersionNo());
        respVO.setEffectiveTime(route.getEffectiveTime());
        respVO.setRemark(route.getRemark());
        respVO.setSignoffPositionIds(readCandidateSourceIds(findNode(nodes, 2)));
        respVO.setApprovalPositionIds(readCandidateSourceIds(findNode(nodes, 3)));
        return respVO;
    }

    @Override
    public List<DccCategoryReviewMatrixRowRespVO> getReviewMatrixRows(String code, String name, Boolean active,
                                                                      Boolean configured) {
        Map<Long, String> positionNameMap = positionMapper.selectList().stream()
                .filter(item -> Boolean.TRUE.equals(item.getActive()))
                .collect(Collectors.toMap(DccApprovalPositionDO::getId, DccApprovalPositionDO::getName,
                        (left, right) -> left));
        return categoryMapper.selectList().stream()
                .filter(item -> matchesKeyword(item.getCode(), code))
                .filter(item -> matchesKeyword(item.getName(), name))
                .filter(item -> active == null || Objects.equals(item.getActive(), active))
                .map(item -> buildReviewMatrixRow(item, positionNameMap))
                .filter(item -> configured == null || Objects.equals(item.getConfigured(), configured))
                .sorted(Comparator.comparing(DccCategoryReviewMatrixRowRespVO::getCode, Comparator.nullsLast(String::compareTo))
                        .thenComparing(DccCategoryReviewMatrixRowRespVO::getCategoryId, Comparator.nullsLast(Long::compareTo)))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DccCategoryApprovalRouteDO saveApprovalMatrix(Long categoryId, DccCategoryApprovalMatrixSaveReqVO reqVO) {
        validateCategoryExists(categoryId);
        List<Long> signoffPositionIds = normalizePositionIds(reqVO.getSignoffPositionIds());
        List<Long> approvalPositionIds = normalizePositionIds(reqVO.getApprovalPositionIds());
        if (signoffPositionIds.isEmpty()) {
            throw exception(CATEGORY_APPROVAL_MATRIX_SIGNOFF_EMPTY);
        }
        if (approvalPositionIds.size() != 2) {
            throw exception(CATEGORY_APPROVAL_MATRIX_APPROVAL_COUNT_INVALID);
        }
        DccApprovalPositionDO docControlPosition = resolveDocControlPosition();
        validatePositionsExist(signoffPositionIds);
        validatePositionsExist(approvalPositionIds);
        removeMatrixManagedPermissionRules(categoryId);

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

        routeMapper.selectList(DccCategoryApprovalRouteDO::getCategoryId, categoryId).stream()
                .filter(item -> !item.getId().equals(route.getId()) && Boolean.TRUE.equals(item.getActive()))
                .forEach(item -> routeMapper.updateById(DccCategoryApprovalRouteDO.builder()
                        .id(item.getId())
                        .active(Boolean.FALSE)
                        .build()));

        insertDerivedNode(route.getId(), 1, List.of(docControlPosition.getId()));
        insertDerivedNode(route.getId(), 2, signoffPositionIds);
        insertDerivedNode(route.getId(), 3, approvalPositionIds);
        insertDerivedNode(route.getId(), 4, List.of(docControlPosition.getId()));
        return route;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteApprovalMatrix(Long categoryId) {
        validateCategoryExists(categoryId);
        routeMapper.selectList(DccCategoryApprovalRouteDO::getCategoryId, categoryId).stream()
                .filter(item -> Boolean.TRUE.equals(item.getActive()))
                .forEach(item -> routeMapper.updateById(DccCategoryApprovalRouteDO.builder()
                        .id(item.getId())
                        .active(Boolean.FALSE)
                        .build()));
        removeMatrixManagedPermissionRules(categoryId);
    }

    private DccCategoryReviewMatrixRowRespVO buildReviewMatrixRow(DccFileCategoryDO category,
                                                                  Map<Long, String> positionNameMap) {
        DccCategoryApprovalRouteDO route = routeMapper.selectLatestActiveByCategoryId(category.getId());
        DccCategoryReviewMatrixRowRespVO row = new DccCategoryReviewMatrixRowRespVO();
        row.setCategoryId(category.getId());
        row.setCode(category.getCode());
        row.setName(category.getName());
        row.setActive(category.getActive());
        row.setConfigured(route != null);
        row.setSignoffPositionIds(List.of());
        row.setApprovalPositionIds(List.of());
        row.setSignoffPositionNames(List.of());
        row.setApprovalPositionNames(List.of());
        if (route == null) {
            return row;
        }
        List<DccCategoryApprovalRouteNodeDO> nodes = routeNodeMapper.selectListByRouteId(route.getId()).stream()
                .sorted(Comparator.comparing(DccCategoryApprovalRouteNodeDO::getStageOrder,
                                Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccCategoryApprovalRouteNodeDO::getSort, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccCategoryApprovalRouteNodeDO::getStageNo))
                .toList();
        List<Long> signoffPositionIds = readCandidateSourceIds(findNode(nodes, 2));
        List<Long> approvalPositionIds = readCandidateSourceIds(findNode(nodes, 3));
        row.setRouteVersionNo(route.getVersionNo());
        row.setEffectiveTime(route.getEffectiveTime());
        row.setRemark(route.getRemark());
        row.setSignoffPositionIds(signoffPositionIds);
        row.setApprovalPositionIds(approvalPositionIds);
        row.setSignoffPositionNames(resolvePositionNames(signoffPositionIds, positionNameMap));
        row.setApprovalPositionNames(resolvePositionNames(approvalPositionIds, positionNameMap));
        return row;
    }

    private void insertDerivedNode(Long routeId, Integer stageNo, List<Long> candidateSourceIds) {
        FixedStageDefinition stage = FIXED_STAGE_MAP.get(stageNo);
        routeNodeMapper.insert(DccCategoryApprovalRouteNodeDO.builder()
                .routeId(routeId)
                .stageNo(stage.stageNo())
                .stageCode(stage.stageCode())
                .stageName(stage.stageName())
                .stageOrder(stage.stageOrder())
                .candidateSourceType("POSITION")
                .candidateSourceId(candidateSourceIds.get(0))
                .candidateSourceIds(joinIds(candidateSourceIds))
                .approveMethod(stage.approveMethod())
                .approveRatio("ALL".equals(stage.approveMethod()) ? 100 : null)
                .requireAllApprovals(stage.requireAllApprovals())
                .required(Boolean.TRUE)
                .sort(stage.stageOrder())
                .build());
    }

    private DccCategoryApprovalRouteNodeDO findNode(List<DccCategoryApprovalRouteNodeDO> nodes, Integer stageNo) {
        return nodes.stream()
                .filter(item -> stageNo.equals(item.getStageNo()))
                .findFirst()
                .orElse(null);
    }

    private List<Long> readCandidateSourceIds(DccCategoryApprovalRouteNodeDO node) {
        if (node == null || StrUtil.isBlank(node.getCandidateSourceIds())) {
            return List.of();
        }
        return StrUtil.split(node.getCandidateSourceIds(), ',').stream()
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .map(Long::valueOf)
                .toList();
    }

    private List<Long> normalizePositionIds(List<Long> positionIds) {
        if (positionIds == null) {
            return List.of();
        }
        return new ArrayList<>(new LinkedHashSet<>(positionIds));
    }

    private List<String> resolvePositionNames(List<Long> positionIds, Map<Long, String> positionNameMap) {
        return positionIds.stream()
                .map(id -> positionNameMap.getOrDefault(id, "岗位#" + id))
                .toList();
    }

    private String joinIds(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private boolean matchesKeyword(String actual, String keyword) {
        if (StrUtil.isBlank(keyword)) {
            return true;
        }
        return StrUtil.containsIgnoreCase(StrUtil.blankToDefault(actual, ""), StrUtil.trim(keyword));
    }

    private void validatePositionsExist(List<Long> positionIds) {
        Map<Long, DccApprovalPositionDO> positionMap = positionMapper.selectList().stream()
                .filter(item -> Boolean.TRUE.equals(item.getActive()))
                .collect(Collectors.toMap(DccApprovalPositionDO::getId, Function.identity(), (left, right) -> left));
        boolean missingPosition = positionIds.stream().anyMatch(id -> !positionMap.containsKey(id));
        if (missingPosition) {
            throw exception(CATEGORY_APPROVAL_MATRIX_POSITION_INACTIVE_OR_MISSING);
        }
    }

    private DccApprovalPositionDO resolveDocControlPosition() {
        return positionMapper.selectList().stream()
                .filter(item -> Boolean.TRUE.equals(item.getActive()))
                .filter(item -> DOC_CONTROL_POSITION_NAME.equals(item.getName()))
                .min(Comparator.comparing(DccApprovalPositionDO::getId))
                .orElseThrow(() -> exception(CATEGORY_APPROVAL_MATRIX_DOC_CONTROL_POSITION_MISSING));
    }

    private DccFileCategoryDO validateCategoryExists(Long categoryId) {
        DccFileCategoryDO category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw exception(FILE_CATEGORY_NOT_EXISTS);
        }
        return category;
    }

    private void removeMatrixManagedPermissionRules(Long categoryId) {
        permissionRuleMapper.delete(new LambdaQueryWrapperX<DccFileCategoryPermissionRuleDO>()
                .eq(DccFileCategoryPermissionRuleDO::getCategoryId, categoryId)
                .in(DccFileCategoryPermissionRuleDO::getActionType, Set.of("REVIEW", "APPROVE")));
    }

    private record FixedStageDefinition(Integer stageNo, String stageCode, String stageName, Integer stageOrder,
                                        String approveMethod, boolean requireAllApprovals) {
    }
}
