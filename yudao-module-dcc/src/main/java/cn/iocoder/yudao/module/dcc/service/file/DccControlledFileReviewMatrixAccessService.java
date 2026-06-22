package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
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
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class DccControlledFileReviewMatrixAccessService {

    @Resource
    private DccCategoryApprovalRouteMapper routeMapper;
    @Resource
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Resource
    private DccPositionAssignmentMapper positionAssignmentMapper;
    @Resource
    private DccApprovalPositionRuntimeResolver positionRuntimeResolver;
    @Resource
    private AdminUserApi adminUserApi;

    public boolean canAccessCurrentReviewMatrix(Long userId, DccControlledFileDO file) {
        if (userId == null || file == null || file.getCategoryId() == null) {
            return false;
        }
        return resolveCurrentReviewMatrixUserIds(file).contains(userId);
    }

    public Set<Long> resolveCurrentReviewMatrixUserIds(DccControlledFileDO file) {
        if (file == null || file.getCategoryId() == null) {
            return Set.of();
        }
        DccCategoryApprovalRouteDO route = routeMapper.selectLatestActiveByCategoryId(file.getCategoryId());
        if (route == null) {
            return Set.of();
        }
        LinkedHashSet<Long> resolvedUserIds = new LinkedHashSet<>();
        routeNodeMapper.selectListByRouteId(route.getId()).forEach(node ->
                resolvedUserIds.addAll(resolveRouteNodeUsers(node, file.getRequesterId())));
        return resolvedUserIds;
    }

    private List<Long> resolveRouteNodeUsers(DccCategoryApprovalRouteNodeDO routeNode, Long submitterUserId) {
        if (routeNode == null) {
            return List.of();
        }
        List<Long> candidateSourceIds = readCandidateSourceIds(routeNode.getCandidateSourceIds(),
                routeNode.getCandidateSourceId());
        if ("USER".equalsIgnoreCase(routeNode.getCandidateSourceType())) {
            return candidateSourceIds;
        }
        if (!"POSITION".equalsIgnoreCase(routeNode.getCandidateSourceType())) {
            return List.of();
        }
        LinkedHashSet<Long> userIds = new LinkedHashSet<>();
        for (Long positionId : candidateSourceIds) {
            if (positionRuntimeResolver.isUploaderDerivedPosition(positionId)) {
                userIds.addAll(positionRuntimeResolver.resolveUserIds(positionId, submitterUserId, false));
                continue;
            }
            positionAssignmentMapper.selectActiveListByPositionId(positionId).stream()
                    .flatMap(assignment -> resolveAssignmentUsers(assignment).stream())
                    .forEach(userIds::add);
        }
        return new ArrayList<>(userIds);
    }

    private List<Long> resolveAssignmentUsers(DccPositionAssignmentDO assignment) {
        if (assignment == null) {
            return List.of();
        }
        if (assignment.getUserId() != null) {
            return List.of(assignment.getUserId());
        }
        if ("POST".equalsIgnoreCase(assignment.getAssignmentType()) && assignment.getSystemPostId() != null) {
            return adminUserApi.getUserListByPostIds(List.of(assignment.getSystemPostId())).stream()
                    .map(AdminUserRespDTO::getId)
                    .filter(Objects::nonNull)
                    .toList();
        }
        return List.of();
    }

    private List<Long> readCandidateSourceIds(String candidateSourceIds, Long candidateSourceId) {
        if (StrUtil.isNotBlank(candidateSourceIds)) {
            return Arrays.stream(candidateSourceIds.split(","))
                    .map(String::trim)
                    .filter(StrUtil::isNotBlank)
                    .map(Long::valueOf)
                    .toList();
        }
        return candidateSourceId == null ? List.of() : List.of(candidateSourceId);
    }

}
