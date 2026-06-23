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
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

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
        return resolveCurrentReviewMatrixAccessDetails(file).subjects().stream()
                .map(ReviewMatrixAccessSubject::userId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public ReviewMatrixAccessResolution resolveCurrentReviewMatrixAccessDetails(DccControlledFileDO file) {
        if (file == null || file.getCategoryId() == null) {
            return new ReviewMatrixAccessResolution(null, null, List.of(), List.of());
        }
        DccCategoryApprovalRouteDO route = routeMapper.selectLatestActiveByCategoryId(file.getCategoryId());
        if (route == null) {
            return new ReviewMatrixAccessResolution(null, null, List.of(),
                    List.of(new ReviewMatrixAccessRisk("MATRIX_NOT_CONFIGURED",
                            "当前文件类型未配置生效审阅矩阵，普通查阅权限无法解析。")));
        }
        return resolveRouteNodeAccessDetails(route.getId(), route.getVersionNo(),
                routeNodeMapper.selectListByRouteId(route.getId()), file.getRequesterId(), false);
    }

    public ReviewMatrixAccessResolution previewReviewMatrixAccessDetails(Long requesterUserId,
                                                                        List<DccCategoryApprovalRouteNodeDO> routeNodes) {
        return resolveRouteNodeAccessDetails(null, null, routeNodes, requesterUserId, true);
    }

    private ReviewMatrixAccessResolution resolveRouteNodeAccessDetails(Long routeId, Integer routeVersionNo,
                                                                      List<DccCategoryApprovalRouteNodeDO> routeNodes,
                                                                      Long requesterUserId,
                                                                      boolean previewMode) {
        List<ReviewMatrixAccessSubject> subjects = new ArrayList<>();
        List<ReviewMatrixAccessRisk> risks = new ArrayList<>();
        if (routeNodes == null) {
            routeNodes = List.of();
        }
        routeNodes.forEach(node ->
                subjects.addAll(resolveRouteNodeSubjects(node, requesterUserId, risks, previewMode)));
        Map<Long, String> userNameMap = resolveUserNameMap(subjects.stream()
                .map(ReviewMatrixAccessSubject::userId)
                .filter(Objects::nonNull)
                .distinct()
                .toList());
        List<ReviewMatrixAccessSubject> namedSubjects = subjects.stream()
                .map(subject -> new ReviewMatrixAccessSubject(subject.userId(),
                        userNameMap.get(subject.userId()),
                        subject.source(),
                        subject.stageNo(),
                        subject.stageName(),
                        subject.positionId(),
                        subject.positionName(),
                        subject.reason()))
                .toList();
        if (namedSubjects.isEmpty()) {
            risks.add(new ReviewMatrixAccessRisk("MATRIX_NO_RESOLVED_USER",
                    "当前审阅矩阵未解析到任何实际用户，普通查阅权限将无人可用。"));
        }
        return new ReviewMatrixAccessResolution(routeId, routeVersionNo, namedSubjects, risks);
    }

    private List<Long> resolveRouteNodeUsers(DccCategoryApprovalRouteNodeDO routeNode, Long submitterUserId) {
        return resolveRouteNodeSubjects(routeNode, submitterUserId, new ArrayList<>(), false).stream()
                .map(ReviewMatrixAccessSubject::userId)
                .toList();
    }

    private List<ReviewMatrixAccessSubject> resolveRouteNodeSubjects(DccCategoryApprovalRouteNodeDO routeNode,
                                                                     Long submitterUserId,
                                                                     List<ReviewMatrixAccessRisk> risks,
                                                                     boolean previewMode) {
        if (routeNode == null) {
            return List.of();
        }
        List<Long> candidateSourceIds = readCandidateSourceIds(routeNode.getCandidateSourceIds(),
                routeNode.getCandidateSourceId());
        if ("USER".equalsIgnoreCase(routeNode.getCandidateSourceType())) {
            return candidateSourceIds.stream()
                    .map(userId -> buildSubject(userId, routeNode, null,
                            "当前审阅矩阵阶段直接指定用户"))
                    .toList();
        }
        if (!"POSITION".equalsIgnoreCase(routeNode.getCandidateSourceType())) {
            return List.of();
        }
        List<ReviewMatrixAccessSubject> subjects = new ArrayList<>();
        for (Long positionId : candidateSourceIds) {
            List<Long> resolvedUserIds;
            if (positionRuntimeResolver.isUploaderDerivedPosition(positionId)) {
                resolvedUserIds = positionRuntimeResolver.resolveUserIds(positionId, submitterUserId, previewMode);
                if (resolvedUserIds.isEmpty()) {
                    risks.add(new ReviewMatrixAccessRisk("POSITION_EMPTY",
                            "阶段“" + StrUtil.blankToDefault(routeNode.getStageName(), String.valueOf(routeNode.getStageNo()))
                                    + "”的上传人派生岗位 " + positionId + " 未解析到用户。"));
                }
                resolvedUserIds.stream()
                        .map(userId -> buildSubject(userId, routeNode, positionId,
                                "当前审阅矩阵阶段通过上传人派生岗位解析"))
                        .forEach(subjects::add);
                continue;
            }
            resolvedUserIds = positionAssignmentMapper.selectActiveListByPositionId(positionId).stream()
                    .flatMap(assignment -> resolveAssignmentUsers(assignment).stream())
                    .distinct()
                    .toList();
            if (resolvedUserIds.isEmpty()) {
                risks.add(new ReviewMatrixAccessRisk("POSITION_EMPTY",
                        "阶段“" + StrUtil.blankToDefault(routeNode.getStageName(), String.valueOf(routeNode.getStageNo()))
                                + "”配置的岗位 " + positionId + " 未分配任何有效用户。"));
            }
            resolvedUserIds.stream()
                    .map(userId -> buildSubject(userId, routeNode, positionId,
                            "当前审阅矩阵阶段通过 DCC 岗位分配解析"))
                    .forEach(subjects::add);
        }
        return subjects;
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

    private ReviewMatrixAccessSubject buildSubject(Long userId, DccCategoryApprovalRouteNodeDO routeNode,
                                                   Long positionId, String reason) {
        return new ReviewMatrixAccessSubject(userId,
                null,
                "CURRENT_REVIEW_MATRIX",
                routeNode.getStageNo(),
                routeNode.getStageName(),
                positionId,
                positionId == null ? null : "岗位#" + positionId,
                reason);
    }

    private Map<Long, String> resolveUserNameMap(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return adminUserApi.getUserList(userIds).stream()
                .filter(user -> user.getId() != null)
                .collect(Collectors.toMap(AdminUserRespDTO::getId,
                        user -> StrUtil.blankToDefault(user.getNickname(), "用户#" + user.getId()),
                        (left, right) -> left));
    }

    public record ReviewMatrixAccessResolution(Long routeId,
                                               Integer routeVersionNo,
                                               List<ReviewMatrixAccessSubject> subjects,
                                               List<ReviewMatrixAccessRisk> risks) {
    }

    public record ReviewMatrixAccessSubject(Long userId,
                                            String userName,
                                            String source,
                                            Integer stageNo,
                                            String stageName,
                                            Long positionId,
                                            String positionName,
                                            String reason) {
    }

    public record ReviewMatrixAccessRisk(String code, String message) {
    }

}
