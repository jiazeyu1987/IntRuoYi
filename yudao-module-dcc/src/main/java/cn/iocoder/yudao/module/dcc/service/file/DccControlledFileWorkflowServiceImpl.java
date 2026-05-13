package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.api.task.dto.BpmProcessInstanceCreateReqDTO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.instance.BpmProcessInstanceCancelReqVO;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceService;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRouteSnapshotRespVO;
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
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_CATEGORY_DISABLED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_ROUTE_NOT_CONFIGURED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_WITHDRAW_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_DIRECTORY_BINDING_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.ROUTE_PREVIEW_APPROVER_NOT_FOUND;

@Service
@Validated
public class DccControlledFileWorkflowServiceImpl implements DccControlledFileWorkflowService {

    public static final String BPM_PROCESS_DEFINITION_KEY = "dcc-controlled-file-approval";

    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccCategoryDirectoryBindingMapper categoryDirectoryBindingMapper;
    @Resource
    private DccCategoryApprovalRouteMapper routeMapper;
    @Resource
    private DccCategoryApprovalRouteNodeMapper routeNodeMapper;
    @Resource
    private DccPositionAssignmentMapper positionAssignmentMapper;
    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileRouteSnapshotMapper routeSnapshotMapper;
    @Resource
    private BpmProcessInstanceApi bpmProcessInstanceApi;
    @Resource
    private BpmProcessInstanceService bpmProcessInstanceService;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private DccDirectoryAccessPermissionService directoryAccessPermissionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitControlledFile(Long userId, DccControlledFileSubmitReqVO reqVO) {
        DccFileCategoryDO category = validateCategory(reqVO.getCategoryId());
        DccCategoryDirectoryBindingDO binding = categoryDirectoryBindingMapper.selectActiveByCategoryId(category.getId());
        if (binding == null) {
            throw exception(FILE_CATEGORY_DIRECTORY_BINDING_NOT_EXISTS);
        }
        DccCategoryApprovalRouteDO route = routeMapper.selectLatestActiveByCategoryId(category.getId());
        if (route == null) {
            throw exception(CONTROLLED_FILE_ROUTE_NOT_CONFIGURED);
        }
        List<DccCategoryApprovalRouteNodeDO> routeNodes = routeNodeMapper.selectListByRouteId(route.getId());
        if (routeNodes.isEmpty()) {
            throw exception(CONTROLLED_FILE_ROUTE_NOT_CONFIGURED);
        }

        DccControlledFileDO file = DccControlledFileDO.builder()
                .categoryId(category.getId())
                .directoryId(binding.getDirectoryId())
                .originalFileId(reqVO.getOriginalFileId())
                .title(reqVO.getTitle())
                .versionNo(reqVO.getVersionNo())
                .effectiveDate(reqVO.getEffectiveDate())
                .remark(reqVO.getRemark())
                .status(DccControlledFileStatusEnum.APPROVING.getStatus())
                .requesterId(userId)
                .processDefinitionKey(BPM_PROCESS_DEFINITION_KEY)
                .submittedTime(LocalDateTime.now())
                .build();
        controlledFileMapper.insert(file);

        for (DccCategoryApprovalRouteNodeDO routeNode : routeNodes) {
            List<Long> resolvedUserIds = resolveApprovers(routeNode);
            routeSnapshotMapper.insert(DccControlledFileRouteSnapshotDO.builder()
                    .controlledFileId(file.getId())
                    .routeVersionNo(route.getVersionNo())
                    .stageNo(routeNode.getStageNo())
                    .candidateSourceType(routeNode.getCandidateSourceType())
                    .candidateSourceId(routeNode.getCandidateSourceId())
                    .resolvedUserIds(resolvedUserIds.stream().map(String::valueOf).collect(Collectors.joining(",")))
                    .approveMethod(routeNode.getApproveMethod())
                    .approveRatio(routeNode.getApproveRatio())
                    .build());
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("controlledFileId", file.getId());
        variables.put("categoryId", file.getCategoryId());
        variables.put("directoryId", file.getDirectoryId());
        String processInstanceId = bpmProcessInstanceApi.createProcessInstance(userId, new BpmProcessInstanceCreateReqDTO()
                .setProcessDefinitionKey(BPM_PROCESS_DEFINITION_KEY)
                .setBusinessKey(String.valueOf(file.getId()))
                .setVariables(variables));

        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(file.getId())
                .processInstanceId(processInstanceId)
                .build());
        return file.getId();
    }

    @Override
    public PageResult<DccControlledFileRespVO> getControlledFilePage(Long userId, DccControlledFilePageReqVO reqVO) {
        PageResult<DccControlledFileDO> pageResult;
        if (directoryAccessPermissionService.hasDirectoryManagementPermission(userId)
                || (reqVO.getRequesterId() != null && reqVO.getRequesterId().equals(userId))) {
            pageResult = controlledFileMapper.selectWorkflowPage(reqVO);
        } else {
            java.util.Set<Long> visibleDirectoryIds = directoryAccessPermissionService.getAuthorizedDirectoryIds(userId, DccAccessTypeEnum.QUERY);
            if (visibleDirectoryIds.isEmpty()
                    || (reqVO.getDirectoryId() != null && !visibleDirectoryIds.contains(reqVO.getDirectoryId()))) {
                return PageResult.empty(0L);
            }
            pageResult = controlledFileMapper.selectWorkflowPage(reqVO, visibleDirectoryIds);
        }
        return new PageResult<>(convertList(pageResult.getList(), this::toRespVO), pageResult.getTotal());
    }

    @Override
    public DccControlledFileRespVO getControlledFile(Long id) {
        DccControlledFileDO file = controlledFileMapper.selectById(id);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        DccControlledFileRespVO respVO = toRespVO(file);
        respVO.setRouteSnapshots(convertList(routeSnapshotMapper.selectListByControlledFileId(id), this::toSnapshotRespVO));
        return respVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawControlledFile(Long userId, Long id, DccControlledFileWithdrawReqVO reqVO) {
        DccControlledFileDO file = controlledFileMapper.selectById(id);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        if (!userId.equals(file.getRequesterId())
                || !DccControlledFileStatusEnum.APPROVING.getStatus().equals(file.getStatus())
                || StrUtil.isBlank(file.getProcessInstanceId())) {
            throw exception(CONTROLLED_FILE_WITHDRAW_NOT_ALLOWED);
        }
        bpmProcessInstanceService.cancelProcessInstanceByStartUser(userId,
                new BpmProcessInstanceCancelReqVO().setId(file.getProcessInstanceId()).setReason(reqVO.getReason()));
        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(file.getId())
                .status(DccControlledFileStatusEnum.WITHDRAWN.getStatus())
                .rejectReason(reqVO.getReason())
                .build());
    }

    private DccFileCategoryDO validateCategory(Long categoryId) {
        DccFileCategoryDO category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw exception(FILE_CATEGORY_NOT_EXISTS);
        }
        if (!Boolean.TRUE.equals(category.getActive())) {
            throw exception(CONTROLLED_FILE_CATEGORY_DISABLED);
        }
        return category;
    }

    private List<Long> resolveApprovers(DccCategoryApprovalRouteNodeDO routeNode) {
        if ("USER".equalsIgnoreCase(routeNode.getCandidateSourceType())) {
            return List.of(routeNode.getCandidateSourceId());
        }
        if (!"POSITION".equalsIgnoreCase(routeNode.getCandidateSourceType())) {
            throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
        }
        List<DccPositionAssignmentDO> assignments = positionAssignmentMapper.selectActiveListByPositionId(routeNode.getCandidateSourceId());
        List<Long> userIds = assignments.stream()
                .flatMap(assignment -> resolveAssignmentUsers(assignment).stream())
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
        }
        return userIds;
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

    private DccControlledFileRespVO toRespVO(DccControlledFileDO file) {
        DccControlledFileRespVO respVO = new DccControlledFileRespVO();
        respVO.setId(file.getId());
        respVO.setCategoryId(file.getCategoryId());
        respVO.setDirectoryId(file.getDirectoryId());
        respVO.setOriginalFileId(file.getOriginalFileId());
        respVO.setStampedFileId(file.getStampedFileId());
        respVO.setTitle(file.getTitle());
        respVO.setVersionNo(file.getVersionNo());
        respVO.setEffectiveDate(file.getEffectiveDate());
        respVO.setRemark(file.getRemark());
        respVO.setStatus(file.getStatus());
        respVO.setRequesterId(file.getRequesterId());
        respVO.setProcessInstanceId(file.getProcessInstanceId());
        respVO.setProcessDefinitionKey(file.getProcessDefinitionKey());
        respVO.setSubmittedTime(file.getSubmittedTime());
        respVO.setApprovedTime(file.getApprovedTime());
        respVO.setRejectedTime(file.getRejectedTime());
        respVO.setStampedTime(file.getStampedTime());
        respVO.setRejectReason(file.getRejectReason());
        return respVO;
    }

    private DccControlledFileRouteSnapshotRespVO toSnapshotRespVO(DccControlledFileRouteSnapshotDO snapshot) {
        DccControlledFileRouteSnapshotRespVO respVO = new DccControlledFileRouteSnapshotRespVO();
        respVO.setId(snapshot.getId());
        respVO.setRouteVersionNo(snapshot.getRouteVersionNo());
        respVO.setStageNo(snapshot.getStageNo());
        respVO.setCandidateSourceType(snapshot.getCandidateSourceType());
        respVO.setCandidateSourceId(snapshot.getCandidateSourceId());
        respVO.setApproveMethod(snapshot.getApproveMethod());
        respVO.setApproveRatio(snapshot.getApproveRatio());
        respVO.setResolvedUserIds(StrUtil.isBlank(snapshot.getResolvedUserIds())
                ? List.of()
                : Arrays.stream(snapshot.getResolvedUserIds().split(",")).map(Long::valueOf).toList());
        return respVO;
    }
}
