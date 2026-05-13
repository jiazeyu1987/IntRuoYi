package cn.iocoder.yudao.module.dcc.service.file;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.bpm.api.event.BpmProcessInstanceStatusEvent;
import cn.iocoder.yudao.module.bpm.enums.task.BpmProcessInstanceStatusEnum;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryDistributionRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.category.DccFileCategoryTrainingRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccDirectoryAccessRuleDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileAccessLogDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDistributionDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileDistributionRecipientDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMasterDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileMessageJobDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileTrainingAssignmentDO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileTrainingDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryDistributionRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.category.DccFileCategoryTrainingRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.directory.DccDirectoryAccessRuleMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileAccessLogMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileDistributionMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileDistributionRecipientMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMasterMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileMessageJobMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileTrainingAssignmentMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileTrainingMapper;
import cn.iocoder.yudao.module.dcc.enums.DccAccessResultEnum;
import cn.iocoder.yudao.module.dcc.enums.DccAccessSubjectTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccAccessTypeEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileDistributionStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileMasterStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileMessageJobStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import cn.iocoder.yudao.module.dcc.enums.DccControlledFileTrainingStatusEnum;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_ACCESS_DENIED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_STAMP_GENERATION_FAILED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.CONTROLLED_FILE_STAMP_RETRY_NOT_ALLOWED;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.FILE_CATEGORY_NOT_EXISTS;

@Service
public class DccControlledFileFinalizationServiceImpl implements DccControlledFileFinalizationService {

    static final String MESSAGE_BUSINESS_TYPE_DISTRIBUTION = "DISTRIBUTION";
    static final String MESSAGE_BUSINESS_TYPE_TRAINING = "TRAINING";
    static final String MESSAGE_TEMPLATE_DISTRIBUTION = "dcc_distribution";
    static final String MESSAGE_TEMPLATE_TRAINING = "dcc_training";

    private static final Set<String> WITHDRAW_EVENT_STATUSES = Set.of(
            DccControlledFileStatusEnum.PENDING_DOC_CONTROL_REVIEW.getStatus(),
            DccControlledFileStatusEnum.PENDING_MATRIX_REVIEW.getStatus(),
            DccControlledFileStatusEnum.PENDING_MATRIX_APPROVAL.getStatus(),
            DccControlledFileStatusEnum.PENDING_DOC_CONTROL_APPROVAL.getStatus(),
            DccControlledFileStatusEnum.APPROVING.getStatus()
    );

    @Resource
    private TransactionTemplate transactionTemplate;
    @Resource
    private DccControlledFileMapper controlledFileMapper;
    @Resource
    private DccControlledFileMasterMapper controlledFileMasterMapper;
    @Resource
    private DccControlledFileDistributionMapper distributionMapper;
    @Resource
    private DccControlledFileDistributionRecipientMapper distributionRecipientMapper;
    @Resource
    private DccControlledFileTrainingMapper trainingMapper;
    @Resource
    private DccControlledFileTrainingAssignmentMapper trainingAssignmentMapper;
    @Resource
    private DccControlledFileMessageJobMapper messageJobMapper;
    @Resource
    private DccFileCategoryMapper categoryMapper;
    @Resource
    private DccFileCategoryDistributionRuleMapper distributionRuleMapper;
    @Resource
    private DccFileCategoryTrainingRuleMapper trainingRuleMapper;
    @Resource
    private DccControlledFileAccessLogMapper accessLogMapper;
    @Resource
    private DccDirectoryAccessRuleMapper accessRuleMapper;
    @Resource
    private FileMapper fileMapper;
    @Resource
    private FileService fileService;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private PermissionApi permissionApi;

    @Override
    public void handleProcessInstanceStatusChanged(BpmProcessInstanceStatusEvent event) {
        Long fileId = Long.valueOf(event.getBusinessKey());
        DccControlledFileDO file = controlledFileMapper.selectById(fileId);
        if (file == null) {
            return;
        }
        if (BpmProcessInstanceStatusEnum.APPROVE.getStatus().equals(event.getStatus())) {
            runFinalizationWithFailureHandling(fileId);
            return;
        }
        if (BpmProcessInstanceStatusEnum.REJECT.getStatus().equals(event.getStatus())) {
            controlledFileMapper.updateById(DccControlledFileDO.builder()
                    .id(fileId)
                    .status(DccControlledFileStatusEnum.REJECTED.getStatus())
                    .rejectedTime(LocalDateTime.now())
                    .rejectReason(event.getReason())
                    .build());
            return;
        }
        if (BpmProcessInstanceStatusEnum.CANCEL.getStatus().equals(event.getStatus())
                && WITHDRAW_EVENT_STATUSES.contains(file.getStatus())) {
            controlledFileMapper.updateById(DccControlledFileDO.builder()
                    .id(fileId)
                    .status(DccControlledFileStatusEnum.WITHDRAWN.getStatus())
                    .rejectReason(event.getReason())
                    .build());
        }
    }

    @Override
    public void retryStamp(Long id) {
        DccControlledFileDO file = controlledFileMapper.selectById(id);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        if (!DccControlledFileStatusEnum.FINALIZATION_FAILED.getStatus().equals(file.getStatus())) {
            throw exception(CONTROLLED_FILE_STAMP_RETRY_NOT_ALLOWED);
        }
        runFinalizationWithFailureHandling(id);
    }

    @Override
    public DccControlledFileBinary readPreviewFile(Long userId, Long id) {
        return readBinary(userId, id, DccAccessTypeEnum.PREVIEW);
    }

    @Override
    public DccControlledFileBinary readDownloadFile(Long userId, Long id) {
        return readBinary(userId, id, DccAccessTypeEnum.DOWNLOAD);
    }

    private void runFinalizationWithFailureHandling(Long fileId) {
        try {
            transactionTemplate.executeWithoutResult(status -> finalizeRevision(fileId));
        } catch (RuntimeException ex) {
            String failureReason = resolveFailureReason(ex);
            transactionTemplate.executeWithoutResult(status -> markFinalizationFailed(fileId, failureReason));
            throw toFinalizationException(failureReason, ex);
        }
    }

    private void finalizeRevision(Long fileId) {
        DccControlledFileDO file = controlledFileMapper.selectById(fileId);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        Long publishedFileId = resolvePublishedFileId(file);
        DccControlledFileMasterDO master = controlledFileMasterMapper.selectById(file.getMasterId());
        if (master == null) {
            throw new IllegalStateException("Controlled file master is missing for finalization");
        }
        if (DccControlledFileStatusEnum.ACTIVE.getStatus().equals(file.getStatus())
                && Objects.equals(master.getCurrentActiveControlledFileId(), file.getId())
                && file.getPublishedFileId() != null) {
            return;
        }
        DccFileCategoryDO category = categoryMapper.selectById(file.getCategoryId());
        if (category == null) {
            throw exception(FILE_CATEGORY_NOT_EXISTS);
        }

        createDistributionRecords(file, category);
        createTrainingRecords(file, category);
        supersedePreviousActiveRevision(master, file.getId());

        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(file.getId())
                .publishedFileId(publishedFileId)
                .approvedTime(LocalDateTime.now())
                .publishedTime(LocalDateTime.now())
                .status(DccControlledFileStatusEnum.ACTIVE.getStatus())
                .finalizationError("")
                .build());
        controlledFileMasterMapper.updateById(DccControlledFileMasterDO.builder()
                .id(master.getId())
                .currentActiveControlledFileId(file.getId())
                .status(DccControlledFileMasterStatusEnum.ACTIVE_CHAIN.getCode())
                .build());
    }

    private Long resolvePublishedFileId(DccControlledFileDO file) {
        Long publishedFileId = file.getSourceFileId() != null ? file.getSourceFileId() : file.getOriginalFileId();
        if (publishedFileId == null) {
            throw new IllegalStateException("Controlled file source PDF is missing for finalization");
        }
        return publishedFileId;
    }

    private void createDistributionRecords(DccControlledFileDO file, DccFileCategoryDO category) {
        if (!Boolean.TRUE.equals(category.getDistributionRequired())) {
            return;
        }
        List<DccFileCategoryDistributionRuleDO> rules = distributionRuleMapper
                .selectList(DccFileCategoryDistributionRuleDO::getCategoryId, category.getId()).stream()
                .filter(rule -> Boolean.TRUE.equals(rule.getActive()))
                .toList();
        if (rules.isEmpty()) {
            throw new IllegalStateException("Missing required distribution departments");
        }
        for (DccFileCategoryDistributionRuleDO rule : rules) {
            if (rule.getDepartmentId() == null) {
                throw new IllegalStateException("Distribution rule department is missing");
            }
            DccControlledFileDistributionDO distribution = DccControlledFileDistributionDO.builder()
                    .controlledFileId(file.getId())
                    .departmentId(rule.getDepartmentId())
                    .status(DccControlledFileDistributionStatusEnum.PENDING.getCode())
                    .build();
            distributionMapper.insert(distribution);
            List<Long> recipientUserIds = resolveDepartmentUserIds(rule.getDepartmentId(),
                    "distribution recipients");
            for (Long recipientUserId : recipientUserIds) {
                DccControlledFileMessageJobDO messageJob = createMessageJob(
                        MESSAGE_BUSINESS_TYPE_DISTRIBUTION, distribution.getId(),
                        MESSAGE_TEMPLATE_DISTRIBUTION, recipientUserId);
                distributionRecipientMapper.insert(DccControlledFileDistributionRecipientDO.builder()
                        .distributionId(distribution.getId())
                        .userId(recipientUserId)
                        .messageJobId(messageJob.getId())
                        .build());
            }
        }
    }

    private void createTrainingRecords(DccControlledFileDO file, DccFileCategoryDO category) {
        if (!Boolean.TRUE.equals(category.getTrainingRequired())) {
            return;
        }
        List<DccFileCategoryTrainingRuleDO> rules = trainingRuleMapper
                .selectList(DccFileCategoryTrainingRuleDO::getCategoryId, category.getId()).stream()
                .filter(rule -> Boolean.TRUE.equals(rule.getActive()))
                .toList();
        if (rules.isEmpty()) {
            throw new IllegalStateException("Missing required training departments");
        }
        for (DccFileCategoryTrainingRuleDO rule : rules) {
            if (rule.getDepartmentId() == null) {
                throw new IllegalStateException("Training rule department is missing");
            }
            DccControlledFileTrainingDO training = DccControlledFileTrainingDO.builder()
                    .controlledFileId(file.getId())
                    .departmentId(rule.getDepartmentId())
                    .status(DccControlledFileTrainingStatusEnum.PENDING.getCode())
                    .build();
            trainingMapper.insert(training);
            List<Long> assigneeUserIds = resolveDepartmentUserIds(rule.getDepartmentId(),
                    "training assignees");
            for (Long assigneeUserId : assigneeUserIds) {
                DccControlledFileMessageJobDO messageJob = createMessageJob(
                        MESSAGE_BUSINESS_TYPE_TRAINING, training.getId(),
                        MESSAGE_TEMPLATE_TRAINING, assigneeUserId);
                trainingAssignmentMapper.insert(DccControlledFileTrainingAssignmentDO.builder()
                        .trainingId(training.getId())
                        .userId(assigneeUserId)
                        .messageJobId(messageJob.getId())
                        .status(DccControlledFileTrainingStatusEnum.PENDING.getCode())
                        .build());
            }
        }
    }

    private List<Long> resolveDepartmentUserIds(Long departmentId, String businessContext) {
        List<Long> userIds = adminUserApi.getUserListByDeptIds(List.of(departmentId)).stream()
                .map(AdminUserRespDTO::getId)
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new))
                .stream()
                .toList();
        if (userIds.isEmpty()) {
            throw new IllegalStateException("Unable to resolve " + businessContext + " for department " + departmentId);
        }
        return userIds;
    }

    private DccControlledFileMessageJobDO createMessageJob(String businessType, Long businessId,
                                                           String templateCode, Long recipientUserId) {
        DccControlledFileMessageJobDO messageJob = DccControlledFileMessageJobDO.builder()
                .businessType(businessType)
                .businessId(businessId)
                .templateCode(templateCode)
                .recipientUserId(recipientUserId)
                .status(DccControlledFileMessageJobStatusEnum.PENDING.getCode())
                .build();
        messageJobMapper.insert(messageJob);
        return messageJob;
    }

    private void supersedePreviousActiveRevision(DccControlledFileMasterDO master, Long newActiveFileId) {
        Long previousActiveId = master.getCurrentActiveControlledFileId();
        if (previousActiveId == null || Objects.equals(previousActiveId, newActiveFileId)) {
            return;
        }
        DccControlledFileDO previousActive = controlledFileMapper.selectById(previousActiveId);
        if (previousActive == null) {
            throw new IllegalStateException("Previous active revision is missing for supersession");
        }
        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(previousActiveId)
                .status(DccControlledFileStatusEnum.SUPERSEDED.getStatus())
                .supersededByFileId(newActiveFileId)
                .build());
    }

    private void markFinalizationFailed(Long fileId, String reason) {
        controlledFileMapper.updateById(DccControlledFileDO.builder()
                .id(fileId)
                .status(DccControlledFileStatusEnum.FINALIZATION_FAILED.getStatus())
                .finalizationError(reason)
                .build());
    }

    private String resolveFailureReason(RuntimeException ex) {
        if (ex instanceof ServiceException serviceException) {
            return StrUtil.blankToDefault(serviceException.getMessage(), "Controlled file finalization failed");
        }
        return StrUtil.blankToDefault(ex.getMessage(), "Controlled file finalization failed");
    }

    private ServiceException toFinalizationException(String reason, RuntimeException ex) {
        if (ex instanceof ServiceException serviceException
                && Objects.equals(serviceException.getCode(), CONTROLLED_FILE_STAMP_GENERATION_FAILED.getCode())) {
            return serviceException;
        }
        return new ServiceException(CONTROLLED_FILE_STAMP_GENERATION_FAILED.getCode(), reason);
    }

    private DccControlledFileBinary readBinary(Long userId, Long id, DccAccessTypeEnum accessType) {
        DccControlledFileDO file = controlledFileMapper.selectById(id);
        if (file == null) {
            throw exception(CONTROLLED_FILE_NOT_EXISTS);
        }
        if (!canAccess(userId, file, accessType)) {
            recordAccess(file.getId(), userId, accessType, false, "ACCESS_DENIED");
            throw exception(CONTROLLED_FILE_ACCESS_DENIED);
        }
        FileDO publishedFile = fileMapper.selectById(file.getPublishedFileId());
        if (publishedFile == null) {
            recordAccess(file.getId(), userId, accessType, false, "PUBLISHED_FILE_MISSING");
            throw exception(CONTROLLED_FILE_ACCESS_DENIED);
        }
        try {
            byte[] content = fileService.getFileContent(publishedFile.getConfigId(), publishedFile.getPath());
            recordAccess(file.getId(), userId, accessType, true, "OK");
            return new DccControlledFileBinary(publishedFile.getName(), publishedFile.getType(), content);
        } catch (Exception ex) {
            recordAccess(file.getId(), userId, accessType, false, ex.getMessage());
            throw exception(CONTROLLED_FILE_ACCESS_DENIED);
        }
    }

    private boolean canAccess(Long userId, DccControlledFileDO file, DccAccessTypeEnum accessType) {
        boolean previewAllowed = DccAccessTypeEnum.PREVIEW == accessType
                && Set.of(DccControlledFileStatusEnum.ACTIVE.getStatus(),
                DccControlledFileStatusEnum.SUPERSEDED.getStatus()).contains(file.getStatus());
        boolean downloadAllowed = DccAccessTypeEnum.DOWNLOAD == accessType
                && DccControlledFileStatusEnum.ACTIVE.getStatus().equals(file.getStatus());
        if ((!previewAllowed && !downloadAllowed) || file.getPublishedFileId() == null) {
            return false;
        }
        AdminUserRespDTO user = adminUserApi.getUser(userId);
        if (user == null) {
            return false;
        }
        List<DccDirectoryAccessRuleDO> rules = accessRuleMapper.selectListByDirectoryId(file.getDirectoryId());
        return rules.stream()
                .filter(rule -> Boolean.TRUE.equals(rule.getActive()))
                .filter(rule -> matchesSubject(rule, userId, user))
                .anyMatch(rule -> accessType == DccAccessTypeEnum.PREVIEW
                        ? Boolean.TRUE.equals(rule.getCanPreview())
                        : Boolean.TRUE.equals(rule.getCanDownload()));
    }

    private boolean matchesSubject(DccDirectoryAccessRuleDO rule, Long userId, AdminUserRespDTO user) {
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
        return String.valueOf(expected.getType()).equals(actual) || expected.name().equalsIgnoreCase(actual);
    }

    private void recordAccess(Long fileId, Long userId, DccAccessTypeEnum accessType, boolean allowed, String reason) {
        accessLogMapper.insert(DccControlledFileAccessLogDO.builder()
                .controlledFileId(fileId)
                .userId(userId)
                .actionType(accessType.name())
                .result(allowed ? DccAccessResultEnum.ALLOWED.name() : DccAccessResultEnum.DENIED.name())
                .reason(reason)
                .build());
    }
}
