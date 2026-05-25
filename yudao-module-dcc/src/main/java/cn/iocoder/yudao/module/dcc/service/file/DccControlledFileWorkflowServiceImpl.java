package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.api.task.dto.BpmProcessInstanceCreateReqDTO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.instance.BpmProcessInstanceCancelReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskApproveReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskRejectReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskReturnReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskSignCreateReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskTransferReqVO;
import cn.iocoder.yudao.module.bpm.enums.task.BpmTaskSignTypeEnum;
import cn.iocoder.yudao.module.bpm.framework.flowable.core.enums.BpmnVariableConstants;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceService;
import cn.iocoder.yudao.module.bpm.service.task.BpmTaskService;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileApproveTaskReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileCreateSignTaskReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRejectTaskReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileReturnTaskReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRoutePreviewRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRouteSnapshotRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileSubmitReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileTransferTaskReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileWithdrawReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccCategoryDirectoryBindingDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryPermissionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMasterDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileRouteSnapshotDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.position.DccPositionAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteNodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccCategoryDirectoryBindingMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryPermissionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccFileDirectoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMasterMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileRouteSnapshotMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.position.DccPositionAssignmentMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.route.DccCategoryApprovalRouteNodeMapper;
import cn.iocoder.yudao.module.dcc.enums.DccAccessTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccAccessSubjectTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileProcessTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStageCodeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileMasterStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFilePreviewKindEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccFileCategoryPermissionActionEnum;
import cn.iocoder.yudao.module.dcc.service.directory.DccDirectoryAccessPermissionService;
import cn.iocoder.yudao.module.dcc.service.position.DccApprovalPositionRuntimeResolver;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import org.flowable.task.api.Task;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_CATEGORY_DISABLED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_DRAWING_PDF_REQUIRED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_FILE_NUMBER_CONFLICT;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PRODUCT_CODE_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_PROCESS_TYPE_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_ROUTE_NOT_CONFIGURED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_STAMPED_PDF_REQUIRED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SUBMIT_DIRECTORY_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SUBMIT_DIRECTORY_NOT_LEAF;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_SUBMIT_REQUIRED_METADATA_MISSING;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_TASK_ACTION_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_TASK_TARGET_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_TRAINING_RECORD_REQUIRED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_VERSION_INVALID;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_VERSION_NOT_GREATER;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_WITHDRAW_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_DIRECTORY_BINDING_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.ROUTE_PREVIEW_APPROVER_NOT_FOUND;

@Service
@Validated
public class DccControlledFileWorkflowServiceImpl implements DccControlledFileWorkflowService {

    public static final String BPM_PROCESS_DEFINITION_KEY = "dcc-controlled-file-approval";

    private static final Set<String> WITHDRAW_ALLOWED_STATUSES = Set.of(
            DccControlledFileStatusEnum.PENDING_DOC_CONTROL_REVIEW.getStatus(),
            DccControlledFileStatusEnum.PENDING_MATRIX_REVIEW.getStatus(),
            DccControlledFileStatusEnum.PENDING_MATRIX_APPROVAL.getStatus(),
            DccControlledFileStatusEnum.PENDING_DOC_CONTROL_APPROVAL.getStatus()
    );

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
    private DccFileDirectoryMapper directoryMapper;
    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileMasterMapper controlledFileMasterMapper;
    @Resource
    private DccControlledFileRouteSnapshotMapper routeSnapshotMapper;
    @Resource
    private DccFileCategoryPermissionRuleMapper permissionRuleMapper;
    @Resource
    private FileMapper fileMapper;
    @Resource
    private BpmProcessInstanceApi bpmProcessInstanceApi;
    @Resource
    private BpmProcessInstanceService bpmProcessInstanceService;
    @Resource
    private BpmTaskService bpmTaskService;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private DccDirectoryAccessPermissionService directoryAccessPermissionService;
    @Resource
    private PermissionApi permissionApi;
    @Resource
    private DccSignatureVerificationService signatureVerificationService;
    @Resource
    private DccApprovalPositionRuntimeResolver positionRuntimeResolver;
    @Resource
    private DccControlledFileFinalizationService finalizationService;

    @Override
    public List<DccControlledFileRoutePreviewRespVO> previewRoute(Long userId, Long categoryId) {
        validateCategory(categoryId);
        return convertList(resolveRoute(categoryId, userId).nodes(), this::toRoutePreviewRespVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitControlledFile(Long userId, DccControlledFileSubmitReqVO reqVO) {
        PreparedSubmitContext context = prepareSubmitContext(reqVO, true, true);
        ResolvedRoute resolvedRoute = applySelectedSignoffUsers(
                resolveRoute(context.category().getId(), userId), reqVO.getSelectedSignoffUserIds());
        DccControlledFileDO file = insertControlledFile(context, userId,
                toPendingStatus(resolvedRoute.nodes().get(0).stageNo()), BPM_PROCESS_DEFINITION_KEY);

        for (ResolvedRouteNode routeNode : resolvedRoute.nodes()) {
            routeSnapshotMapper.insert(DccControlledFileRouteSnapshotDO.builder()
                    .controlledFileId(file.getId())
                    .routeVersionNo(resolvedRoute.route().getVersionNo())
                    .stageNo(routeNode.stageNo())
                    .stageCode(routeNode.stageCode())
                    .stageName(routeNode.stageName())
                    .stageOrder(routeNode.stageOrder())
                    .candidateSourceType(routeNode.candidateSourceType())
                    .candidateSourceId(routeNode.candidateSourceId())
                    .candidateSourceIds(joinIds(routeNode.candidateSourceIds()))
                    .resolvedUserIds(routeNode.resolvedUserIds().stream().map(String::valueOf).collect(Collectors.joining(",")))
                    .approveMethod(routeNode.approveMethod())
                    .approveRatio(routeNode.approveRatio())
                    .requireAllApprovals(routeNode.requireAllApprovals())
                    .build());
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("controlledFileId", file.getId());
        variables.put("categoryId", file.getCategoryId());
        variables.put("directoryId", file.getDirectoryId());
        Map<String, List<Long>> startUserSelectAssignees = buildStartUserSelectAssigneeMap(resolvedRoute.nodes());
        variables.put(BpmnVariableConstants.PROCESS_INSTANCE_VARIABLE_START_USER_SELECT_ASSIGNEES,
                startUserSelectAssignees);
        variables.put(BpmnVariableConstants.PROCESS_INSTANCE_VARIABLE_APPROVE_USER_SELECT_ASSIGNEES,
                buildApproveUserSelectAssigneeMap(resolvedRoute.nodes()));
        String processInstanceId = bpmProcessInstanceApi.createProcessInstance(userId, new BpmProcessInstanceCreateReqDTO()
                .setProcessDefinitionKey(BPM_PROCESS_DEFINITION_KEY)
                .setBusinessKey(String.valueOf(file.getId()))
                .setStartUserSelectAssignees(startUserSelectAssignees)
                .setVariables(variables));
        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(file.getId())
                .processInstanceId(processInstanceId)
                .build());
        return file.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitControlledFileWithoutApproval(Long userId, DccControlledFileSubmitReqVO reqVO) {
        replaceExistingVersionOneForNasTransfer(reqVO);
        PreparedSubmitContext context = prepareSubmitContext(reqVO, false, false);
        DccControlledFileDO file = insertControlledFile(context, userId,
                DccControlledFileStatusEnum.FINALIZING.getStatus(), null);
        finalizationService.activateWithoutApproval(file.getId(), true);
        return file.getId();
    }

    @Override
    public PageResult<DccControlledFileRespVO> getControlledFilePage(Long userId, DccControlledFilePageReqVO reqVO) {
        Set<Long> requestedDirectoryIds = resolveRequestedDirectoryIds(reqVO);
        PageResult<DccControlledFileDO> pageResult;
        if (directoryAccessPermissionService.hasDirectoryManagementPermission(userId)
                || (reqVO.getRequesterId() != null && reqVO.getRequesterId().equals(userId))) {
            if (requestedDirectoryIds != null) {
                if (requestedDirectoryIds.isEmpty()) {
                    return PageResult.empty(0L);
                }
                pageResult = controlledFileMapper.selectWorkflowPage(buildPageReqWithoutDirectory(reqVO), requestedDirectoryIds);
            } else {
                pageResult = controlledFileMapper.selectWorkflowPage(reqVO);
            }
        } else {
            java.util.Set<Long> visibleDirectoryIds = directoryAccessPermissionService.getAuthorizedDirectoryIds(userId, DccAccessTypeEnum.QUERY);
            if (visibleDirectoryIds.isEmpty()) {
                return PageResult.empty(0L);
            }
            if (requestedDirectoryIds != null) {
                Set<Long> effectiveDirectoryIds = requestedDirectoryIds.stream()
                        .filter(visibleDirectoryIds::contains)
                        .collect(Collectors.toSet());
                if (effectiveDirectoryIds.isEmpty()) {
                    return PageResult.empty(0L);
                }
                pageResult = controlledFileMapper.selectWorkflowPage(buildPageReqWithoutDirectory(reqVO), effectiveDirectoryIds);
            } else {
                if (reqVO.getDirectoryId() != null && !visibleDirectoryIds.contains(reqVO.getDirectoryId())) {
                    return PageResult.empty(0L);
                }
                pageResult = controlledFileMapper.selectWorkflowPage(reqVO, visibleDirectoryIds);
            }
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
                || !WITHDRAW_ALLOWED_STATUSES.contains(file.getStatus())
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveTask(Long userId, Long id, DccControlledFileApproveTaskReqVO reqVO) {
        ValidatedTaskActionContext context = validateTaskAction(userId, id, reqVO.getTaskId());
        persistDocControlApprovalArtifactsIfRequired(context, reqVO);
        Set<String> beforeRunningTaskIds = bpmTaskService.getRunningTaskListByProcessInstanceId(
                        context.file().getProcessInstanceId(), null, null)
                .stream()
                .map(Task::getId)
                .collect(Collectors.toSet());
        signatureVerificationService.verifyPasswordAndCreateSignature(userId, id, reqVO.getTaskId(),
                "APPROVE", reqVO.getPassword(), reqVO.getReason());
        List<DccControlledFileRouteSnapshotDO> routeSnapshots = routeSnapshotMapper.selectListByControlledFileId(id);
        bpmTaskService.approveTask(userId, new BpmTaskApproveReqVO()
                .setId(reqVO.getTaskId())
                .setReason(reqVO.getReason())
                .setNextAssignees(buildStageAssigneeMapFromSnapshots(routeSnapshots)));
        syncStatusAfterApprove(context.file(), context.stageCode(), beforeRunningTaskIds,
                reqVO.getTaskId(), context.taskDefinitionKey());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectTask(Long userId, Long id, DccControlledFileRejectTaskReqVO reqVO) {
        validateTaskAction(userId, id, reqVO.getTaskId());
        signatureVerificationService.verifyPasswordAndCreateSignature(userId, id, reqVO.getTaskId(),
                "REJECT", reqVO.getPassword(), reqVO.getReason());
        bpmTaskService.rejectTask(userId, new BpmTaskRejectReqVO()
                .setId(reqVO.getTaskId())
                .setReason(reqVO.getReason()));
        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(id)
                .status(DccControlledFileStatusEnum.REJECTED.getStatus())
                .rejectedTime(LocalDateTime.now())
                .rejectReason(reqVO.getReason())
                .build());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnTask(Long userId, Long id, DccControlledFileReturnTaskReqVO reqVO) {
        ValidatedTaskActionContext context = validateTaskAction(userId, id, reqVO.getTaskId());
        DccControlledFileRouteSnapshotDO targetSnapshot = validateReturnTarget(context, reqVO.getTargetTaskDefinitionKey());
        signatureVerificationService.verifyPasswordAndCreateSignature(userId, id, reqVO.getTaskId(),
                "RETURN", reqVO.getPassword(), reqVO.getReason());
        bpmTaskService.returnTask(userId, new BpmTaskReturnReqVO()
                .setId(reqVO.getTaskId())
                .setTargetTaskDefinitionKey(reqVO.getTargetTaskDefinitionKey())
                .setReason(reqVO.getReason()));
        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(id)
                .status(toPendingStatus(resolveTaskStage(targetSnapshot.getStageCode())))
                .rejectReason("有流程回退，需处理：" + reqVO.getReason())
                .build());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferTask(Long userId, Long id, DccControlledFileTransferTaskReqVO reqVO) {
        ValidatedTaskActionContext context = validateTaskAction(userId, id, reqVO.getTaskId());
        requireExistingUsers(List.of(reqVO.getAssigneeUserId()));
        signatureVerificationService.verifyPasswordAndCreateSignature(userId, id, reqVO.getTaskId(),
                "TRANSFER", reqVO.getPassword(), reqVO.getReason());
        bpmTaskService.transferTask(userId, new BpmTaskTransferReqVO()
                .setId(reqVO.getTaskId())
                .setAssigneeUserId(reqVO.getAssigneeUserId())
                .setReason(reqVO.getReason()));
        updateStageResolvedUsers(context.stageSnapshot(), replaceCurrentUserWithAssignee(
                parseResolvedUserIdsInOrder(context.stageSnapshot()), userId, reqVO.getAssigneeUserId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createSignTask(Long userId, Long id, DccControlledFileCreateSignTaskReqVO reqVO) {
        ValidatedTaskActionContext context = validateTaskAction(userId, id, reqVO.getTaskId());
        if (BpmTaskSignTypeEnum.of(reqVO.getType()) == null) {
            throw exception(CONTROLLED_FILE_TASK_TARGET_INVALID);
        }
        requireExistingUsers(reqVO.getUserIds());
        signatureVerificationService.verifyPasswordAndCreateSignature(userId, id, reqVO.getTaskId(),
                "ADD_SIGN", reqVO.getPassword(), reqVO.getReason());
        bpmTaskService.createSignTask(userId, new BpmTaskSignCreateReqVO()
                .setId(reqVO.getTaskId())
                .setUserIds(reqVO.getUserIds())
                .setType(reqVO.getType())
                .setReason(reqVO.getReason()));
        LinkedHashSet<Long> resolvedUserIds = parseResolvedUserIdsInOrder(context.stageSnapshot());
        resolvedUserIds.addAll(reqVO.getUserIds());
        updateStageResolvedUsers(context.stageSnapshot(), resolvedUserIds);
    }

    private void persistDocControlApprovalArtifactsIfRequired(ValidatedTaskActionContext context,
                                                              DccControlledFileApproveTaskReqVO reqVO) {
        if (context.stageCode() != DccControlledFileStageCodeEnum.DOC_CONTROL_APPROVAL) {
            return;
        }
        FileDO stampedPdf = validateFileExists(reqVO.getStampedPdfFileId(), CONTROLLED_FILE_STAMPED_PDF_REQUIRED);
        if (DccControlledFilePreviewKindEnum.resolve(stampedPdf.getName(), stampedPdf.getType())
                != DccControlledFilePreviewKindEnum.PDF) {
            throw exception(CONTROLLED_FILE_STAMPED_PDF_REQUIRED);
        }
        Long trainingRecordFileId = reqVO.getTrainingRecordFileId();
        if (Boolean.TRUE.equals(context.file().getNeedTraining()) && trainingRecordFileId == null) {
            throw exception(CONTROLLED_FILE_TRAINING_RECORD_REQUIRED);
        }
        if (trainingRecordFileId != null) {
            validateFileExists(trainingRecordFileId, CONTROLLED_FILE_TRAINING_RECORD_REQUIRED);
        }
        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(context.file().getId())
                .publishedFileId(stampedPdf.getId())
                .stampedFileId(stampedPdf.getId())
                .trainingRecordFileId(trainingRecordFileId)
                .stampedTime(LocalDateTime.now())
                .build());
    }

    private FileDO validateFileExists(Long fileId, ErrorCode errorCode) {
        if (fileId == null) {
            throw exception(errorCode);
        }
        FileDO file = fileMapper.selectById(fileId);
        if (file == null) {
            throw exception(errorCode);
        }
        return file;
    }

    private DccControlledFileRouteSnapshotDO validateReturnTarget(ValidatedTaskActionContext context,
                                                                  String targetTaskDefinitionKey) {
        DccControlledFileStageCodeEnum targetStage = Arrays.stream(DccControlledFileStageCodeEnum.values())
                .filter(stageCode -> StrUtil.equals(stageCode.getCode(), targetTaskDefinitionKey))
                .findFirst()
                .orElseThrow(() -> exception(CONTROLLED_FILE_TASK_TARGET_INVALID));
        DccControlledFileRouteSnapshotDO targetSnapshot = routeSnapshotMapper.selectListByControlledFileId(context.file().getId()).stream()
                .filter(snapshot -> StrUtil.equals(snapshot.getStageCode(), targetStage.getCode()))
                .findFirst()
                .orElseThrow(() -> exception(CONTROLLED_FILE_TASK_TARGET_INVALID));
        Integer currentOrder = context.stageSnapshot().getStageOrder();
        Integer targetOrder = targetSnapshot.getStageOrder();
        if (currentOrder != null && targetOrder != null && targetOrder >= currentOrder) {
            throw exception(CONTROLLED_FILE_TASK_TARGET_INVALID);
        }
        return targetSnapshot;
    }

    private void requireExistingUsers(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
        }
        List<Long> normalizedUserIds = userIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (normalizedUserIds.size() != userIds.size()) {
            throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
        }
        Set<Long> existingUserIds = adminUserApi.getUserList(normalizedUserIds).stream()
                .map(AdminUserRespDTO::getId)
                .collect(Collectors.toSet());
        if (!existingUserIds.containsAll(normalizedUserIds)) {
            throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
        }
    }

    private LinkedHashSet<Long> replaceCurrentUserWithAssignee(LinkedHashSet<Long> resolvedUserIds,
                                                               Long currentUserId, Long assigneeUserId) {
        LinkedHashSet<Long> updatedUserIds = new LinkedHashSet<>();
        updatedUserIds.add(assigneeUserId);
        resolvedUserIds.stream()
                .filter(userId -> !Objects.equals(userId, currentUserId))
                .forEach(updatedUserIds::add);
        return updatedUserIds;
    }

    private void updateStageResolvedUsers(DccControlledFileRouteSnapshotDO snapshot, LinkedHashSet<Long> resolvedUserIds) {
        routeSnapshotMapper.updateById(DccControlledFileRouteSnapshotDO.builder()
                .id(snapshot.getId())
                .resolvedUserIds(joinIds(new ArrayList<>(resolvedUserIds)))
                .build());
    }

    private void validateSubmitRequest(DccControlledFileSubmitReqVO reqVO) {
        if (reqVO == null
                || reqVO.getCategoryId() == null
                || reqVO.getOriginalFileId() == null
                || StrUtil.isBlank(reqVO.getFileName())
                || StrUtil.isBlank(reqVO.getFileNumber())
                || reqVO.getDirectoryId() == null
                || StrUtil.isBlank(reqVO.getVersionNo())
                || reqVO.getEffectiveDate() == null) {
            throw exception(CONTROLLED_FILE_SUBMIT_REQUIRED_METADATA_MISSING);
        }
        normalizeProcessType(reqVO.getProcessType());
    }

    private void validateScreenshotSubmitMetadata(DccControlledFileSubmitReqVO reqVO) {
        if (!isValidProductCode(reqVO.getProductCode())) {
            throw exception(CONTROLLED_FILE_PRODUCT_CODE_INVALID);
        }
        if (isDrawingSource(reqVO) && reqVO.getDrawingPdfFileId() == null) {
            throw exception(CONTROLLED_FILE_DRAWING_PDF_REQUIRED);
        }
    }

    private Long validateSelectedDirectory(Long bindingDirectoryId, Long selectedDirectoryId, boolean requireLeaf) {
        List<DccFileDirectoryDO> directories = directoryMapper.selectEnabledList();
        boolean bindingExists = directories.stream().anyMatch(item -> Objects.equals(item.getId(), bindingDirectoryId));
        if (!bindingExists) {
            throw exception(CONTROLLED_FILE_SUBMIT_DIRECTORY_INVALID);
        }
        Map<Long, List<DccFileDirectoryDO>> childrenByParentId = groupChildrenByParentId(directories);
        java.util.LinkedHashSet<Long> subtreeIds = new java.util.LinkedHashSet<>();
        collectDirectoryIds(bindingDirectoryId, childrenByParentId, subtreeIds);
        if (subtreeIds.isEmpty() || !subtreeIds.contains(selectedDirectoryId)) {
            throw exception(CONTROLLED_FILE_SUBMIT_DIRECTORY_INVALID);
        }
        if (requireLeaf && childrenByParentId.containsKey(selectedDirectoryId)) {
            throw exception(CONTROLLED_FILE_SUBMIT_DIRECTORY_NOT_LEAF);
        }
        return selectedDirectoryId;
    }

    private PreparedSubmitContext prepareSubmitContext(DccControlledFileSubmitReqVO reqVO, boolean requireLeafDirectory,
                                                       boolean requireScreenshotMetadata) {
        validateSubmitRequest(reqVO);
        if (requireScreenshotMetadata) {
            validateScreenshotSubmitMetadata(reqVO);
        }
        DccControlledFileVersion requestedVersion = parseVersion(reqVO.getVersionNo());
        DccFileCategoryDO category = validateCategory(reqVO.getCategoryId());
        DccCategoryDirectoryBindingDO binding = categoryDirectoryBindingMapper.selectActiveByCategoryId(category.getId());
        if (binding == null) {
            throw exception(FILE_CATEGORY_DIRECTORY_BINDING_NOT_EXISTS);
        }
        Long selectedDirectoryId = validateSelectedDirectory(binding.getDirectoryId(), reqVO.getDirectoryId(), requireLeafDirectory);
        DccControlledFileMasterDO master = loadOrCreateMaster(reqVO);
        validateVersionChain(master.getId(), requestedVersion);
        return new PreparedSubmitContext(category, master, selectedDirectoryId, reqVO);
    }

    private DccControlledFileDO insertControlledFile(PreparedSubmitContext context, Long userId,
                                                     String status, String processDefinitionKey) {
        String processType = normalizeProcessType(context.reqVO().getProcessType());
        DccControlledFileDO file = DccControlledFileDO.builder()
                .masterId(context.master().getId())
                .categoryId(context.category().getId())
                .directoryId(context.selectedDirectoryId())
                .sourceFileId(context.reqVO().getSourceFileId() == null
                        ? context.reqVO().getOriginalFileId()
                        : context.reqVO().getSourceFileId())
                .originalFileId(context.reqVO().getOriginalFileId())
                .drawingPdfFileId(context.reqVO().getDrawingPdfFileId())
                .fileName(context.reqVO().getFileName())
                .title(context.reqVO().getFileName())
                .fileNumber(context.reqVO().getFileNumber())
                .productCode(StrUtil.trimToNull(context.reqVO().getProductCode()))
                .needTraining(Boolean.TRUE.equals(context.reqVO().getNeedTraining()))
                .processType(processType)
                .versionNo(context.reqVO().getVersionNo())
                .effectiveDate(context.reqVO().getEffectiveDate())
                .remark(context.reqVO().getRemark())
                .status(status)
                .submitterId(userId)
                .requesterId(userId)
                .processDefinitionKey(processDefinitionKey)
                .submittedTime(LocalDateTime.now())
                .build();
        controlledFileMapper.insert(file);
        return file;
    }

    private String normalizeProcessType(String processType) {
        String normalizedProcessType = StrUtil.blankToDefault(processType,
                DccControlledFileProcessTypeEnum.CONTROLLED_FILE.getCode());
        if (!DccControlledFileProcessTypeEnum.isValid(normalizedProcessType)) {
            throw exception(CONTROLLED_FILE_PROCESS_TYPE_INVALID);
        }
        return normalizedProcessType;
    }

    private DccControlledFileMasterDO loadOrCreateMaster(DccControlledFileSubmitReqVO reqVO) {
        DccControlledFileMasterDO master = controlledFileMasterMapper.selectOne(
                DccControlledFileMasterDO::getCategoryId, reqVO.getCategoryId(),
                DccControlledFileMasterDO::getFileName, reqVO.getFileName());
        if (master == null) {
            master = DccControlledFileMasterDO.builder()
                    .categoryId(reqVO.getCategoryId())
                    .fileName(reqVO.getFileName())
                    .fileNumber(reqVO.getFileNumber())
                    .status(DccControlledFileMasterStatusEnum.ACTIVE_CHAIN.getCode())
                    .build();
            controlledFileMasterMapper.insert(master);
            return master;
        }
        if (!StrUtil.equals(master.getFileNumber(), reqVO.getFileNumber())) {
            throw exception(CONTROLLED_FILE_FILE_NUMBER_CONFLICT);
        }
        return master;
    }

    private boolean isValidProductCode(String productCode) {
        return StrUtil.isNotBlank(productCode) && productCode.matches("[A-Za-z0-9]{14}");
    }

    private boolean isDrawingSource(DccControlledFileSubmitReqVO reqVO) {
        String sourceName = StrUtil.blankToDefault(reqVO.getSourceFileName(), reqVO.getFileName());
        String lowerName = StrUtil.emptyToDefault(sourceName, "").toLowerCase();
        return lowerName.endsWith(".dwg")
                || lowerName.endsWith(".sldprt")
                || lowerName.endsWith(".sldasm")
                || lowerName.endsWith(".slddrw");
    }

    private void replaceExistingVersionOneForNasTransfer(DccControlledFileSubmitReqVO reqVO) {
        if (!StrUtil.equalsIgnoreCase(reqVO.getVersionNo(), "V1.0")) {
            return;
        }
        DccControlledFileMasterDO master = controlledFileMasterMapper.selectOne(
                DccControlledFileMasterDO::getCategoryId, reqVO.getCategoryId(),
                DccControlledFileMasterDO::getFileName, reqVO.getFileName());
        if (master == null || !StrUtil.equals(master.getFileNumber(), reqVO.getFileNumber())) {
            return;
        }
        List<DccControlledFileDO> chainFiles = controlledFileMapper.selectListByMasterId(master.getId());
        if (chainFiles.size() != 1) {
            return;
        }
        DccControlledFileDO existing = chainFiles.get(0);
        DccControlledFileVersion existingVersion = DccControlledFileVersion.parse(existing.getVersionNo());
        DccControlledFileVersion targetVersion = DccControlledFileVersion.parse("V1.0");
        if (existingVersion == null || targetVersion == null || existingVersion.compareTo(targetVersion) != 0) {
            return;
        }
        routeSnapshotMapper.delete(DccControlledFileRouteSnapshotDO::getControlledFileId, existing.getId());
        controlledFileMapper.deleteById(existing.getId());
        controlledFileMasterMapper.update(null, new UpdateWrapper<DccControlledFileMasterDO>()
                .eq("id", master.getId())
                .set("current_active_controlled_file_id", null));
    }

    private void validateVersionChain(Long masterId, DccControlledFileVersion requestedVersion) {
        List<DccControlledFileDO> chainFiles = controlledFileMapper.selectList(DccControlledFileDO::getMasterId, masterId);
        DccControlledFileVersion maxVersion = chainFiles.stream()
                .map(DccControlledFileDO::getVersionNo)
                .map(this::parseVersion)
                .max(DccControlledFileVersion::compareTo)
                .orElse(null);
        if (maxVersion != null && requestedVersion.compareTo(maxVersion) <= 0) {
            throw exception(CONTROLLED_FILE_VERSION_NOT_GREATER);
        }
    }

    private DccControlledFileVersion parseVersion(String rawVersion) {
        DccControlledFileVersion version = DccControlledFileVersion.parse(rawVersion);
        if (version == null) {
            throw exception(CONTROLLED_FILE_VERSION_INVALID);
        }
        return version;
    }

    private record PreparedSubmitContext(DccFileCategoryDO category,
                                         DccControlledFileMasterDO master,
                                         Long selectedDirectoryId,
                                         DccControlledFileSubmitReqVO reqVO) {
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

    private Set<Long> resolveRequestedDirectoryIds(DccControlledFilePageReqVO reqVO) {
        if (!Boolean.TRUE.equals(reqVO.getIncludeDescendantDirectories()) || reqVO.getDirectoryId() == null) {
            return null;
        }
        Map<Long, List<DccFileDirectoryDO>> childrenByParentId = groupChildrenByParentId(directoryMapper.selectEnabledList());
        if (!childrenByParentId.containsKey(reqVO.getDirectoryId())
                && childrenByParentId.values().stream().flatMap(List::stream).noneMatch(item -> Objects.equals(item.getId(), reqVO.getDirectoryId()))) {
            return Set.of();
        }
        java.util.LinkedHashSet<Long> directoryIds = new java.util.LinkedHashSet<>();
        collectDirectoryIds(reqVO.getDirectoryId(), childrenByParentId, directoryIds);
        return directoryIds;
    }

    private void collectDirectoryIds(Long directoryId,
                                     Map<Long, List<DccFileDirectoryDO>> childrenByParentId,
                                     java.util.LinkedHashSet<Long> container) {
        if (directoryId == null || !container.add(directoryId)) {
            return;
        }
        for (DccFileDirectoryDO child : childrenByParentId.getOrDefault(directoryId, List.of())) {
            collectDirectoryIds(child.getId(), childrenByParentId, container);
        }
    }

    private DccControlledFilePageReqVO buildPageReqWithoutDirectory(DccControlledFilePageReqVO reqVO) {
        DccControlledFilePageReqVO sanitizedReqVO = new DccControlledFilePageReqVO();
        sanitizedReqVO.setPageNo(reqVO.getPageNo());
        sanitizedReqVO.setPageSize(reqVO.getPageSize());
        sanitizedReqVO.setCategoryId(reqVO.getCategoryId());
        sanitizedReqVO.setRequesterId(reqVO.getRequesterId());
        sanitizedReqVO.setStatus(reqVO.getStatus());
        sanitizedReqVO.setProcessType(reqVO.getProcessType());
        sanitizedReqVO.setIncludeDescendantDirectories(reqVO.getIncludeDescendantDirectories());
        return sanitizedReqVO;
    }

    private Map<Long, List<DccFileDirectoryDO>> groupChildrenByParentId(List<DccFileDirectoryDO> directories) {
        Map<Long, List<DccFileDirectoryDO>> childrenByParentId = new java.util.LinkedHashMap<>();
        for (DccFileDirectoryDO directory : directories) {
            childrenByParentId.computeIfAbsent(directory.getParentId(), key -> new java.util.ArrayList<>())
                    .add(directory);
        }
        return childrenByParentId;
    }

    private ResolvedRoute resolveRoute(Long categoryId, Long submitterUserId) {
        DccCategoryApprovalRouteDO route = routeMapper.selectLatestActiveByCategoryId(categoryId);
        if (route == null) {
            throw exception(CONTROLLED_FILE_ROUTE_NOT_CONFIGURED);
        }
        List<DccCategoryApprovalRouteNodeDO> routeNodes = routeNodeMapper.selectListByRouteId(route.getId()).stream()
                .sorted(Comparator.comparing(DccCategoryApprovalRouteNodeDO::getStageOrder, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccCategoryApprovalRouteNodeDO::getSort, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccCategoryApprovalRouteNodeDO::getStageNo))
                .toList();
        if (routeNodes.isEmpty()) {
            throw exception(CONTROLLED_FILE_ROUTE_NOT_CONFIGURED);
        }
        List<ResolvedRouteNode> resolvedNodes = routeNodes.stream()
                .map(routeNode -> resolveRouteNode(routeNode, submitterUserId))
                .toList();
        if (toPendingStatus(resolvedNodes.get(0).stageNo()) == null) {
            throw exception(CONTROLLED_FILE_ROUTE_NOT_CONFIGURED);
        }
        return new ResolvedRoute(route, resolvedNodes);
    }

    private ResolvedRoute applySelectedSignoffUsers(ResolvedRoute resolvedRoute, List<Long> selectedSignoffUserIds) {
        if (selectedSignoffUserIds == null || selectedSignoffUserIds.isEmpty()) {
            return resolvedRoute;
        }
        LinkedHashSet<Long> normalizedUserIds = selectedSignoffUserIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (normalizedUserIds.size() != selectedSignoffUserIds.size()) {
            throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
        }
        requireExistingUsers(normalizedUserIds);
        List<ResolvedRouteNode> updatedNodes = new ArrayList<>();
        boolean replaced = false;
        for (ResolvedRouteNode node : resolvedRoute.nodes()) {
            if (DccControlledFileStageCodeEnum.MATRIX_REVIEW.getCode().equals(node.stageCode())) {
                updatedNodes.add(new ResolvedRouteNode(
                        node.stageNo(),
                        node.stageCode(),
                        node.stageName(),
                        node.stageOrder(),
                        node.candidateSourceType(),
                        node.candidateSourceId(),
                        node.candidateSourceIds(),
                        node.approveMethod(),
                        node.approveRatio(),
                        node.requireAllApprovals(),
                        new ArrayList<>(normalizedUserIds)));
                replaced = true;
                continue;
            }
            updatedNodes.add(node);
        }
        if (!replaced) {
            throw exception(CONTROLLED_FILE_ROUTE_NOT_CONFIGURED);
        }
        return new ResolvedRoute(resolvedRoute.route(), updatedNodes);
    }

    private ResolvedRouteNode resolveRouteNode(DccCategoryApprovalRouteNodeDO routeNode, Long submitterUserId) {
        List<Long> resolvedUserIds = resolveApprovers(routeNode, submitterUserId);
        return new ResolvedRouteNode(
                routeNode.getStageNo(),
                routeNode.getStageCode(),
                routeNode.getStageName(),
                routeNode.getStageOrder(),
                routeNode.getCandidateSourceType(),
                routeNode.getCandidateSourceId(),
                readCandidateSourceIds(routeNode.getCandidateSourceIds(), routeNode.getCandidateSourceId()),
                routeNode.getApproveMethod(),
                routeNode.getApproveRatio(),
                routeNode.getRequireAllApprovals(),
                resolvedUserIds
        );
    }

    private List<Long> resolveApprovers(DccCategoryApprovalRouteNodeDO routeNode, Long submitterUserId) {
        List<Long> candidateSourceIds = readCandidateSourceIds(routeNode.getCandidateSourceIds(), routeNode.getCandidateSourceId());
        if ("USER".equalsIgnoreCase(routeNode.getCandidateSourceType())) {
            return candidateSourceIds;
        }
        if (!"POSITION".equalsIgnoreCase(routeNode.getCandidateSourceType())) {
            throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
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
        if (userIds.isEmpty()) {
            throw exception(ROUTE_PREVIEW_APPROVER_NOT_FOUND);
        }
        return new ArrayList<>(userIds);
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

    private ValidatedTaskActionContext validateTaskAction(Long userId, Long controlledFileId, String taskId) {
        DccControlledFileDO file = controlledFileMapper.selectById(controlledFileId);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        if (!StrUtil.equals(file.getProcessDefinitionKey(), BPM_PROCESS_DEFINITION_KEY)
                || StrUtil.isBlank(file.getProcessInstanceId())) {
            throw exception(CONTROLLED_FILE_TASK_ACTION_NOT_ALLOWED);
        }
        Task task = bpmTaskService.validateTask(userId, taskId);
        if (!StrUtil.equals(file.getProcessInstanceId(), task.getProcessInstanceId())) {
            throw exception(CONTROLLED_FILE_TASK_ACTION_NOT_ALLOWED);
        }
        DccControlledFileStageCodeEnum stageCode = resolveCurrentTaskStage(task.getTaskDefinitionKey(), file.getStatus());
        if (!StrUtil.equals(file.getStatus(), toPendingStatus(stageCode))) {
            throw exception(CONTROLLED_FILE_TASK_ACTION_NOT_ALLOWED);
        }
        DccControlledFileRouteSnapshotDO stageSnapshot = routeSnapshotMapper.selectListByControlledFileId(controlledFileId).stream()
                .filter(snapshot -> StrUtil.equals(snapshot.getStageCode(), stageCode.getCode()))
                .findFirst()
                .orElseThrow(() -> exception(CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED));
        if (!parseResolvedUserIds(stageSnapshot).contains(userId)) {
            throw exception(CONTROLLED_FILE_TASK_ACTION_NOT_ALLOWED);
        }
        validateStagePermission(file.getCategoryId(), userId, stageCode);
        return new ValidatedTaskActionContext(file, stageCode, task.getTaskDefinitionKey(), stageSnapshot);
    }

    private void validateStagePermission(Long categoryId, Long userId, DccControlledFileStageCodeEnum stageCode) {
        AdminUserRespDTO user = adminUserApi.getUser(userId);
        if (user == null) {
            throw exception(CONTROLLED_FILE_TASK_ACTION_NOT_ALLOWED);
        }
        String actionType = toPermissionAction(stageCode).getCode();
        boolean matched = permissionRuleMapper.selectList(DccFileCategoryPermissionRuleDO::getCategoryId, categoryId).stream()
                .filter(rule -> Boolean.TRUE.equals(rule.getActive()))
                .filter(rule -> StrUtil.equalsIgnoreCase(rule.getActionType(), actionType))
                .anyMatch(rule -> matchesPermissionSubject(rule, userId, user));
        if (!matched) {
            throw exception(CONTROLLED_FILE_TASK_ACTION_NOT_ALLOWED);
        }
    }

    private boolean matchesPermissionSubject(DccFileCategoryPermissionRuleDO rule, Long userId, AdminUserRespDTO user) {
        String subjectType = rule.getSubjectType();
        if (matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.USER) && userId.equals(rule.getSubjectId())) {
            return true;
        }
        if (matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.DEPT)
                && user.getDeptId() != null && user.getDeptId().equals(rule.getSubjectId())) {
            return true;
        }
        if (matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.POSITION)
                && user.getPostIds() != null && user.getPostIds().contains(rule.getSubjectId())) {
            return true;
        }
        return matchesSubjectType(subjectType, DccAccessSubjectTypeEnum.ROLE)
                && permissionApi.getUserRoleIdListByRoleIds(List.of(rule.getSubjectId())).contains(userId);
    }

    private boolean matchesSubjectType(String actual, DccAccessSubjectTypeEnum expected) {
        return StrUtil.equals(actual, String.valueOf(expected.getType()))
                || StrUtil.equalsIgnoreCase(actual, expected.name());
    }

    private void syncStatusAfterApprove(DccControlledFileDO file, DccControlledFileStageCodeEnum currentStageCode,
                                        Set<String> beforeRunningTaskIds, String currentTaskId,
                                        String currentTaskDefinitionKey) {
        List<DccControlledFileStageCodeEnum> configuredStageCodes = routeSnapshotMapper.selectListByControlledFileId(file.getId()).stream()
                .sorted(Comparator.comparing(DccControlledFileRouteSnapshotDO::getStageOrder,
                                Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccControlledFileRouteSnapshotDO::getStageNo, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(DccControlledFileRouteSnapshotDO::getId, Comparator.nullsLast(Long::compareTo)))
                .map(DccControlledFileRouteSnapshotDO::getStageCode)
                .filter(StrUtil::isNotBlank)
                .map(this::resolveTaskStage)
                .distinct()
                .toList();
        int currentStageIndex = configuredStageCodes.indexOf(currentStageCode);
        if (currentStageIndex < 0) {
            throw exception(CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED);
        }
        List<Task> runningTasks = bpmTaskService.getRunningTaskListByProcessInstanceId(file.getProcessInstanceId(), null, null);
        if (runningTasks.isEmpty()) {
            if (currentStageIndex != configuredStageCodes.size() - 1) {
                throw exception(CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED);
            }
            // The publish listener owns the terminal status transition. Persisting FINALIZING here
            // can win the commit race and overwrite the listener's later ACTIVE update.
            return;
        }
        boolean explicitStageTasks = runningTasks.stream()
                .map(Task::getTaskDefinitionKey)
                .allMatch(this::isExplicitStageTaskDefinitionKey);
        boolean genericCurrentTask = StrUtil.equalsIgnoreCase(currentTaskDefinitionKey, "approveTask");
        if (explicitStageTasks && !genericCurrentTask) {
            LinkedHashSet<DccControlledFileStageCodeEnum> runningStageCodes = runningTasks.stream()
                    .map(task -> resolveTaskStage(task.getTaskDefinitionKey()))
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (runningStageCodes.size() != 1) {
                throw exception(CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED);
            }
            DccControlledFileStageCodeEnum runningStageCode = runningStageCodes.iterator().next();
            DccControlledFileStageCodeEnum expectedStageCode = runningStageCode == currentStageCode
                    ? currentStageCode
                    : resolveNextConfiguredStage(configuredStageCodes, currentStageIndex);
            if (runningStageCode != expectedStageCode) {
                throw exception(CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED);
            }
            String nextStatus = toPendingStatus(runningStageCode);
            if (nextStatus == null) {
                throw exception(CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED);
            }
            if (!StrUtil.equals(nextStatus, file.getStatus()) || runningStageCode != currentStageCode) {
                controlledFileMapper.updateById(DccControlledFileDO.builder()
                        .id(file.getId())
                        .status(nextStatus)
                        .build());
            }
            return;
        }
        Set<String> previousSiblingTaskIds = beforeRunningTaskIds.stream()
                .filter(taskId -> !StrUtil.equals(taskId, currentTaskId))
                .collect(Collectors.toSet());
        boolean stillInCurrentStage = runningTasks.stream()
                .map(Task::getId)
                .anyMatch(previousSiblingTaskIds::contains);
        if (stillInCurrentStage) {
            return;
        }
        DccControlledFileStageCodeEnum nextStageCode = resolveNextConfiguredStage(configuredStageCodes, currentStageIndex);
        String nextStatus = toPendingStatus(nextStageCode);
        if (nextStatus == null) {
            throw exception(CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED);
        }
        if (!StrUtil.equals(nextStatus, file.getStatus())) {
            controlledFileMapper.updateById(DccControlledFileDO.builder()
                    .id(file.getId())
                    .status(nextStatus)
                    .build());
        }
    }

    private DccControlledFileStageCodeEnum resolveNextConfiguredStage(List<DccControlledFileStageCodeEnum> configuredStageCodes,
                                                                      int currentStageIndex) {
        if (currentStageIndex < 0 || currentStageIndex >= configuredStageCodes.size() - 1) {
            throw exception(CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED);
        }
        return configuredStageCodes.get(currentStageIndex + 1);
    }

    private String toPendingStatus(Integer stageNo) {
        if (stageNo == null) {
            return null;
        }
        return switch (stageNo) {
            case 1 -> DccControlledFileStatusEnum.PENDING_DOC_CONTROL_REVIEW.getStatus();
            case 2 -> DccControlledFileStatusEnum.PENDING_MATRIX_REVIEW.getStatus();
            case 3 -> DccControlledFileStatusEnum.PENDING_MATRIX_APPROVAL.getStatus();
            case 4 -> DccControlledFileStatusEnum.PENDING_DOC_CONTROL_APPROVAL.getStatus();
            default -> null;
        };
    }

    private String toPendingStatus(DccControlledFileStageCodeEnum stageCode) {
        if (stageCode == null) {
            return null;
        }
        return switch (stageCode) {
            case DOC_CONTROL_REVIEW -> DccControlledFileStatusEnum.PENDING_DOC_CONTROL_REVIEW.getStatus();
            case MATRIX_REVIEW -> DccControlledFileStatusEnum.PENDING_MATRIX_REVIEW.getStatus();
            case MATRIX_APPROVAL -> DccControlledFileStatusEnum.PENDING_MATRIX_APPROVAL.getStatus();
            case DOC_CONTROL_APPROVAL -> DccControlledFileStatusEnum.PENDING_DOC_CONTROL_APPROVAL.getStatus();
        };
    }

    private DccControlledFileStageCodeEnum resolveTaskStage(String taskDefinitionKey) {
        return Arrays.stream(DccControlledFileStageCodeEnum.values())
                .filter(stageCode -> StrUtil.equals(stageCode.getCode(), taskDefinitionKey))
                .findFirst()
                .orElseThrow(() -> exception(CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED));
    }

    private boolean isExplicitStageTaskDefinitionKey(String taskDefinitionKey) {
        return Arrays.stream(DccControlledFileStageCodeEnum.values())
                .anyMatch(stageCode -> StrUtil.equals(stageCode.getCode(), taskDefinitionKey));
    }

    private DccControlledFileStageCodeEnum resolveCurrentTaskStage(String taskDefinitionKey, String currentFileStatus) {
        if (Arrays.stream(DccControlledFileStageCodeEnum.values()).anyMatch(stageCode -> StrUtil.equals(stageCode.getCode(), taskDefinitionKey))) {
            return resolveTaskStage(taskDefinitionKey);
        }
        DccControlledFileStageCodeEnum stageFromStatus = resolveStageCodeByStatus(currentFileStatus);
        if (stageFromStatus != null && StrUtil.equalsIgnoreCase(taskDefinitionKey, "approveTask")) {
            return stageFromStatus;
        }
        throw exception(CONTROLLED_FILE_TASK_STAGE_UNSUPPORTED);
    }

    private DccControlledFileStageCodeEnum resolveStageCodeByStatus(String status) {
        if (!StrUtil.isNotBlank(status)) {
            return null;
        }
        return switch (status) {
            case "PENDING_DOC_CONTROL_REVIEW" -> DccControlledFileStageCodeEnum.DOC_CONTROL_REVIEW;
            case "PENDING_MATRIX_REVIEW" -> DccControlledFileStageCodeEnum.MATRIX_REVIEW;
            case "PENDING_MATRIX_APPROVAL" -> DccControlledFileStageCodeEnum.MATRIX_APPROVAL;
            case "PENDING_DOC_CONTROL_APPROVAL" -> DccControlledFileStageCodeEnum.DOC_CONTROL_APPROVAL;
            default -> null;
        };
    }

    private Set<Long> parseResolvedUserIds(DccControlledFileRouteSnapshotDO snapshot) {
        return parseResolvedUserIdsInOrder(snapshot);
    }

    private LinkedHashSet<Long> parseResolvedUserIdsInOrder(DccControlledFileRouteSnapshotDO snapshot) {
        if (snapshot == null || StrUtil.isBlank(snapshot.getResolvedUserIds())) {
            return new LinkedHashSet<>();
        }
        return Arrays.stream(snapshot.getResolvedUserIds().split(","))
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .map(Long::valueOf)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private DccFileCategoryPermissionActionEnum toPermissionAction(DccControlledFileStageCodeEnum stageCode) {
        return switch (stageCode) {
            case DOC_CONTROL_REVIEW, MATRIX_REVIEW -> DccFileCategoryPermissionActionEnum.REVIEW;
            case MATRIX_APPROVAL, DOC_CONTROL_APPROVAL -> DccFileCategoryPermissionActionEnum.APPROVE;
        };
    }

    private DccControlledFileRespVO toRespVO(DccControlledFileDO file) {
        DccControlledFileRespVO respVO = new DccControlledFileRespVO();
        respVO.setId(file.getId());
        respVO.setCategoryId(file.getCategoryId());
        respVO.setDirectoryId(file.getDirectoryId());
        respVO.setSourceFileId(file.getSourceFileId());
        respVO.setOriginalFileId(file.getOriginalFileId());
        respVO.setDrawingPdfFileId(file.getDrawingPdfFileId());
        respVO.setTrainingRecordFileId(file.getTrainingRecordFileId());
        respVO.setStampedFileId(file.getStampedFileId());
        respVO.setTitle(file.getTitle());
        respVO.setVersionNo(file.getVersionNo());
        respVO.setProductCode(file.getProductCode());
        respVO.setNeedTraining(file.getNeedTraining());
        respVO.setProcessType(file.getProcessType());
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
        respVO.setStageCode(snapshot.getStageCode());
        respVO.setStageName(snapshot.getStageName());
        respVO.setStageOrder(snapshot.getStageOrder());
        respVO.setCandidateSourceType(snapshot.getCandidateSourceType());
        respVO.setCandidateSourceId(snapshot.getCandidateSourceId());
        respVO.setCandidateSourceIds(readCandidateSourceIds(snapshot.getCandidateSourceIds(), snapshot.getCandidateSourceId()));
        respVO.setApproveMethod(snapshot.getApproveMethod());
        respVO.setApproveRatio(snapshot.getApproveRatio());
        respVO.setRequireAllApprovals(snapshot.getRequireAllApprovals());
        respVO.setResolvedUserIds(StrUtil.isBlank(snapshot.getResolvedUserIds())
                ? List.of()
                : Arrays.stream(snapshot.getResolvedUserIds().split(",")).map(Long::valueOf).toList());
        return respVO;
    }

    private DccControlledFileRoutePreviewRespVO toRoutePreviewRespVO(ResolvedRouteNode node) {
        DccControlledFileRoutePreviewRespVO respVO = new DccControlledFileRoutePreviewRespVO();
        respVO.setStageNo(node.stageNo());
        respVO.setStageCode(node.stageCode());
        respVO.setStageName(node.stageName());
        respVO.setStageOrder(node.stageOrder());
        respVO.setCandidateSourceType(node.candidateSourceType());
        respVO.setCandidateSourceId(node.candidateSourceId());
        respVO.setCandidateSourceIds(node.candidateSourceIds());
        respVO.setApproveMethod(node.approveMethod());
        respVO.setApproveRatio(node.approveRatio());
        respVO.setRequireAllApprovals(node.requireAllApprovals());
        respVO.setResolvedUserIds(node.resolvedUserIds());
        return respVO;
    }

    private record ResolvedRoute(DccCategoryApprovalRouteDO route, List<ResolvedRouteNode> nodes) {
    }

    private record ResolvedRouteNode(Integer stageNo, String stageCode, String stageName, Integer stageOrder,
                                     String candidateSourceType, Long candidateSourceId, List<Long> candidateSourceIds, String approveMethod,
                                     Integer approveRatio, Boolean requireAllApprovals, List<Long> resolvedUserIds) {
    }

    private record ValidatedTaskActionContext(DccControlledFileDO file, DccControlledFileStageCodeEnum stageCode,
                                              String taskDefinitionKey,
                                              DccControlledFileRouteSnapshotDO stageSnapshot) {
    }

    private List<Long> readCandidateSourceIds(String candidateSourceIds, Long fallbackId) {
        if (StrUtil.isNotBlank(candidateSourceIds)) {
            return Arrays.stream(candidateSourceIds.split(","))
                    .map(String::trim)
                    .filter(StrUtil::isNotBlank)
                    .map(Long::valueOf)
                    .toList();
        }
        return fallbackId == null ? List.of() : List.of(fallbackId);
    }

    private String joinIds(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private Map<String, List<Long>> buildStartUserSelectAssigneeMap(List<ResolvedRouteNode> nodes) {
        return nodes.stream()
                .filter(node -> DccControlledFileStageCodeEnum.DOC_CONTROL_REVIEW.getCode().equals(node.stageCode()))
                .collect(Collectors.toMap(ResolvedRouteNode::stageCode,
                        ResolvedRouteNode::resolvedUserIds, (left, right) -> left, HashMap::new));
    }

    private Map<String, List<Long>> buildApproveUserSelectAssigneeMap(List<ResolvedRouteNode> nodes) {
        return nodes.stream()
                .filter(node -> !DccControlledFileStageCodeEnum.DOC_CONTROL_REVIEW.getCode().equals(node.stageCode()))
                .collect(Collectors.toMap(ResolvedRouteNode::stageCode,
                ResolvedRouteNode::resolvedUserIds, (left, right) -> left, HashMap::new));
    }

    private Map<String, List<Long>> buildStageAssigneeMapFromSnapshots(List<DccControlledFileRouteSnapshotDO> snapshots) {
        return snapshots.stream()
                .filter(snapshot -> StrUtil.isNotBlank(snapshot.getStageCode()))
                .collect(Collectors.toMap(DccControlledFileRouteSnapshotDO::getStageCode,
                        snapshot -> List.copyOf(parseResolvedUserIds(snapshot)), (left, right) -> left, HashMap::new));
    }
}
