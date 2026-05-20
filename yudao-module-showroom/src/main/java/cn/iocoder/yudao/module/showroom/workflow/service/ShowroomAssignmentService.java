package cn.iocoder.yudao.module.showroom.workflow.service;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanyDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanyRevision;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomCompanySnapshot;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductDraft;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductRevision;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductSnapshot;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomPersistentContentService;
import cn.iocoder.yudao.module.showroom.dal.dataobject.workflow.ShowroomFieldAssignmentDO;
import cn.iocoder.yudao.module.showroom.dal.mysql.workflow.ShowroomFieldAssignmentMapper;
import cn.iocoder.yudao.module.showroom.foundation.contract.ShowroomRoleModelContract;
import cn.iocoder.yudao.module.showroom.foundation.meta.ShowroomFieldCatalog;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentCreate;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentDetail;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomAssignmentSubmitResult;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequest;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequestItem;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomFieldAssignment;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomWorkflowStart;
import cn.iocoder.yudao.module.system.api.notify.NotifyMessageSendApi;
import cn.iocoder.yudao.module.system.api.notify.dto.NotifySendSingleToUserReqDTO;
import cn.iocoder.yudao.module.system.dal.dataobject.dept.DeptDO;
import cn.iocoder.yudao.module.system.dal.dataobject.notify.NotifyMessageDO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.UserRoleDO;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.dal.mysql.dept.DeptMapper;
import cn.iocoder.yudao.module.system.dal.mysql.notify.NotifyMessageMapper;
import cn.iocoder.yudao.module.system.dal.mysql.permission.RoleMapper;
import cn.iocoder.yudao.module.system.dal.mysql.permission.UserRoleMapper;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ShowroomAssignmentService {

    private static final String STATUS_OPEN = "OPEN";
    private static final String STATUS_AUTO_SUBMITTED = "AUTO_SUBMITTED";
    private static final String TARGET_PRODUCT = "PRODUCT";
    private static final String TARGET_COMPANY = "COMPANY";
    private static final String ASSIGNMENT_TEMPLATE_CODE = "SHOWROOM_ASSIGNMENT";
    private static final Set<String> COMPANY_EDITABLE_FIELDS = Set.of(
            "development_history",
            "park_introduction",
            "incubation_platform",
            "subsidiary_overview",
            "stock_info",
            "core_manufacturing_capability",
            "honors_awards"
    );

    private final ShowroomFieldAssignmentMapper assignmentMapper;
    private final ShowroomPersistentWorkflowService workflowService;
    private final ShowroomApprovalActorResolver approvalActorResolver;
    private final ShowroomPersistentContentService contentService;
    private final AdminUserMapper adminUserMapper;
    private final DeptMapper deptMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final NotifyMessageMapper notifyMessageMapper;
    private final NotifyMessageSendApi notifyMessageSendApi;

    public ShowroomAssignmentService(ShowroomFieldAssignmentMapper assignmentMapper,
                                     ShowroomPersistentWorkflowService workflowService,
                                     ShowroomApprovalActorResolver approvalActorResolver,
                                     ShowroomPersistentContentService contentService,
                                     AdminUserMapper adminUserMapper,
                                     DeptMapper deptMapper,
                                     RoleMapper roleMapper,
                                     UserRoleMapper userRoleMapper,
                                     NotifyMessageMapper notifyMessageMapper,
                                     NotifyMessageSendApi notifyMessageSendApi) {
        this.assignmentMapper = assignmentMapper;
        this.workflowService = workflowService;
        this.approvalActorResolver = approvalActorResolver;
        this.contentService = contentService;
        this.adminUserMapper = adminUserMapper;
        this.deptMapper = deptMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.notifyMessageMapper = notifyMessageMapper;
        this.notifyMessageSendApi = notifyMessageSendApi;
    }

    @Transactional(rollbackFor = Exception.class)
    public ShowroomFieldAssignment createAssignment(ShowroomAssignmentCreate create) {
        requireNonNull(create, "SHOWROOM_REQUIRED_FIELD_MISSING: assignment create payload is required");
        validateEditableField(create.targetType(), create.fieldCode());
        requireNonNull(create.targetId(), "SHOWROOM_TARGET_NOT_FOUND: assignment target id is required");
        requireNonNull(create.assigneeUserId(), "SHOWROOM_ROLE_BINDING_MISSING: assignment assignee is required");
        requireNonNull(create.assignedBy(), "SHOWROOM_ROLE_BINDING_MISSING: assignment creator is required");
        requireEditorAssignee(create.assigneeUserId());
        requireTargetExists(create.targetType(), create.targetId());

        Long notifyMessageId = sendAssignmentNotify(create);
        LocalDateTime now = LocalDateTime.now();
        ShowroomFieldAssignmentDO assignment = ShowroomFieldAssignmentDO.builder()
                .targetType(create.targetType())
                .targetId(create.targetId())
                .fieldCode(create.fieldCode())
                .assigneeUserId(create.assigneeUserId())
                .assignedBy(create.assignedBy())
                .status(STATUS_OPEN)
                .notifyMessageId(notifyMessageId)
                .createdAt(now)
                .build();
        assignmentMapper.insert(assignment);
        return toAssignment(assignment);
    }

    public ShowroomAssignmentDetail getAssignment(Long assignmentId) {
        return toDetail(requireAssignment(assignmentId));
    }

    public List<ShowroomAssignmentDetail> pageAssignments(String targetType, Long targetId, Long assigneeUserId,
                                                          String status, Integer pageNo, Integer pageSize) {
        List<ShowroomFieldAssignmentDO> assignments = assignmentMapper.selectList().stream()
                .filter(assignment -> targetType == null || targetType.equals(assignment.getTargetType()))
                .filter(assignment -> targetId == null || targetId.equals(assignment.getTargetId()))
                .filter(assignment -> assigneeUserId == null || assigneeUserId.equals(assignment.getAssigneeUserId()))
                .filter(assignment -> status == null || status.equals(assignment.getStatus()))
                .sorted((left, right) -> {
                    LocalDateTime leftCreatedAt = left.getCreatedAt();
                    LocalDateTime rightCreatedAt = right.getCreatedAt();
                    if (leftCreatedAt == null && rightCreatedAt == null) {
                        return Long.compare(right.getId(), left.getId());
                    }
                    if (leftCreatedAt == null) {
                        return 1;
                    }
                    if (rightCreatedAt == null) {
                        return -1;
                    }
                    int compare = rightCreatedAt.compareTo(leftCreatedAt);
                    return compare != 0 ? compare : Long.compare(right.getId(), left.getId());
                })
                .toList();
        return page(assignments, pageNo, pageSize).stream()
                .map(this::toDetail)
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public ShowroomAssignmentSubmitResult completeAndSubmit(Long assignmentId, String fieldValue, Long operatorUserId,
                                                            Long ignoredGaoxinUserId) {
        ShowroomFieldAssignmentDO assignment = requireAssignment(assignmentId);
        if (!STATUS_OPEN.equals(assignment.getStatus())) {
            throw new IllegalStateException("SHOWROOM_ASSIGNED_FIELD_AUTO_SUBMIT_FAILED: assignment is not open");
        }
        if (!assignment.getAssigneeUserId().equals(operatorUserId)) {
            throw new IllegalStateException("SHOWROOM_ROLE_BINDING_MISSING: assignment can only be completed by assignee");
        }
        requireText(fieldValue, "SHOWROOM_REQUIRED_FIELD_MISSING: assigned field value is required");
        Long publicityApproverUserId = approvalActorResolver.resolvePublicityApproverUserId();

        SubmissionRoute route = resolveSubmissionRoute(operatorUserId);
        String oldFieldValue = resolveFieldValue(assignment.getTargetType(), assignment.getFieldCode(),
                assignment.getTargetId(), null);
        Long savedRevisionId = saveAssignedFieldDraft(assignment, fieldValue);
        ShowroomChangeRequest changeRequest = workflowService.submit(new ShowroomWorkflowStart(
                assignment.getTargetType(),
                assignment.getTargetId(),
                savedRevisionId,
                assignment.getFieldCode(),
                "ASSIGNMENT_AUTO_SUBMIT",
                operatorUserId,
                route.submitterDeptId(),
                route.supervisorUserId(),
                publicityApproverUserId,
                assignment.getId(),
                List.of(new ShowroomChangeRequestItem(assignment.getFieldCode(), jsonValue(oldFieldValue),
                        jsonValue(fieldValue)))
        ));

        LocalDateTime now = LocalDateTime.now();
        assignment.setStatus(STATUS_AUTO_SUBMITTED);
        assignment.setLastSavedRevisionId(savedRevisionId);
        assignment.setLastChangeRequestId(changeRequest.changeRequestId());
        assignment.setLatestAutoSavedAt(now);
        assignment.setSubmittedAt(now);
        assignmentMapper.updateById(assignment);
        return new ShowroomAssignmentSubmitResult(toAssignment(assignment), changeRequest);
    }

    private void requireTargetExists(String targetType, Long targetId) {
        if (TARGET_PRODUCT.equals(targetType)) {
            contentService.getProduct(targetId);
            return;
        }
        if (TARGET_COMPANY.equals(targetType)) {
            contentService.getCompany(targetId);
            return;
        }
        throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: unsupported assignment target " + targetType);
    }

    private void requireEditorAssignee(Long assigneeUserId) {
        AdminUserDO assignee = adminUserMapper.selectById(assigneeUserId);
        if (assignee == null || !CommonStatusEnum.isEnable(assignee.getStatus())) {
            throw new IllegalStateException("SHOWROOM_ROLE_BINDING_MISSING: assignment assignee must be an enabled editor");
        }
        List<Long> roleIds = userRoleMapper.selectListByUserId(assigneeUserId).stream()
                .map(UserRoleDO::getRoleId)
                .toList();
        if (roleIds.isEmpty()) {
            throw new IllegalStateException("SHOWROOM_ROLE_BINDING_MISSING: assignment assignee must have editor role");
        }
        boolean editorRoleMatched = roleMapper.selectList(RoleDO::getId, roleIds).stream()
                .filter(role -> CommonStatusEnum.isEnable(role.getStatus()))
                .anyMatch(role -> ShowroomRoleModelContract.editorRoleCode().equals(role.getCode()));
        if (!editorRoleMatched) {
            throw new IllegalStateException("SHOWROOM_ROLE_BINDING_MISSING: assignment assignee must have editor role");
        }
    }

    private SubmissionRoute resolveSubmissionRoute(Long operatorUserId) {
        AdminUserDO submitter = adminUserMapper.selectById(operatorUserId);
        if (submitter == null || !CommonStatusEnum.isEnable(submitter.getStatus())) {
            throw new IllegalStateException("SHOWROOM_ROLE_BINDING_MISSING: assignment assignee must be an enabled editor");
        }
        if (submitter.getDeptId() == null) {
            // User-approved showroom-specific branch: assignees without a department skip supervisor review and go to publicity approval.
            return new SubmissionRoute(null, null);
        }
        DeptDO dept = deptMapper.selectById(submitter.getDeptId());
        if (dept == null || dept.getLeaderUserId() == null) {
            throw new IllegalStateException("SHOWROOM_DEPT_SUPERVISOR_MISSING: department leader is required");
        }
        return new SubmissionRoute(submitter.getDeptId(), dept.getLeaderUserId());
    }

    private Long saveAssignedFieldDraft(ShowroomFieldAssignmentDO assignment, String fieldValue) {
        if (TARGET_PRODUCT.equals(assignment.getTargetType())) {
            ShowroomProductSnapshot snapshot = contentService.getProduct(assignment.getTargetId());
            ShowroomProductRevision revision = contentService.getCurrentOrLatestProductRevision(assignment.getTargetId());
            Map<String, String> fields = new LinkedHashMap<>(revision.fields());
            String nameCn = revision.nameCn();
            String nameEn = revision.nameEn();
            if ("name_cn".equals(assignment.getFieldCode())) {
                nameCn = fieldValue;
            } else if ("name_en".equals(assignment.getFieldCode())) {
                nameEn = fieldValue;
            } else {
                fields.put(assignment.getFieldCode(), fieldValue);
            }
            ShowroomProductRevision saved = contentService.saveProductDraft(new ShowroomProductDraft(
                    assignment.getTargetId(),
                    snapshot.productCode(),
                    nameCn,
                    nameEn,
                    fields
            ));
            return saved.revisionId();
        }
        if (TARGET_COMPANY.equals(assignment.getTargetType())) {
            ShowroomCompanySnapshot snapshot = contentService.getCompany(assignment.getTargetId());
            ShowroomCompanyRevision revision = snapshot.currentRevisionId()
                    .map(contentService::getCompanyRevision)
                    .orElseGet(() -> contentService.findCurrentOrLatestCompanyRevision()
                            .filter(candidate -> candidate.companyId().equals(assignment.getTargetId()))
                            .orElseThrow(() -> new IllegalStateException(
                                    "SHOWROOM_TARGET_NOT_FOUND: company revision not found")));
            Map<String, String> fields = new LinkedHashMap<>(revision.fields());
            fields.put(assignment.getFieldCode(), fieldValue);
            ShowroomCompanyRevision saved = contentService.saveCompanyDraft(new ShowroomCompanyDraft(
                    assignment.getTargetId(),
                    snapshot.companyType(),
                    snapshot.displayName(),
                    fields
            ));
            return saved.revisionId();
        }
        throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: unsupported assignment target "
                + assignment.getTargetType());
    }

    private Long sendAssignmentNotify(ShowroomAssignmentCreate create) {
        NotifySendSingleToUserReqDTO reqDTO = new NotifySendSingleToUserReqDTO();
        reqDTO.setUserId(create.assigneeUserId());
        reqDTO.setTemplateCode(ASSIGNMENT_TEMPLATE_CODE);
        reqDTO.setTemplateParams(Map.of(
                "fieldCode", create.fieldCode(),
                "targetType", create.targetType(),
                "targetId", create.targetId(),
                "assignedBy", create.assignedBy()
        ));
        try {
            Long notifyMessageId = notifyMessageSendApi.sendSingleMessageToAdmin(reqDTO);
            if (notifyMessageId == null) {
                throw new IllegalStateException("SHOWROOM_NOTIFY_SEND_FAILED: notify message was not created");
            }
            if (notifyMessageMapper.selectById(notifyMessageId) == null) {
                throw new IllegalStateException("SHOWROOM_NOTIFY_SEND_FAILED: persisted notify message is required");
            }
            return notifyMessageId;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new IllegalStateException("SHOWROOM_NOTIFY_SEND_FAILED: " + ex.getMessage(), ex);
        }
    }

    private ShowroomFieldAssignmentDO requireAssignment(Long assignmentId) {
        requireNonNull(assignmentId, "SHOWROOM_TARGET_NOT_FOUND: assignment id is required");
        ShowroomFieldAssignmentDO assignment = assignmentMapper.selectById(assignmentId);
        if (assignment == null) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: assignment not found");
        }
        return assignment;
    }

    private ShowroomAssignmentDetail toDetail(ShowroomFieldAssignmentDO assignment) {
        NotifyMessageDO notifyMessage = notifyMessageMapper.selectById(assignment.getNotifyMessageId());
        if (notifyMessage == null) {
            throw new IllegalStateException("SHOWROOM_NOTIFY_SEND_FAILED: linked notify message not found");
        }
        String latestChangeRequestStatus = assignment.getLastChangeRequestId() == null ? null
                : workflowService.getChangeRequest(assignment.getLastChangeRequestId()).status();
        return new ShowroomAssignmentDetail(assignment.getId(), assignment.getTargetType(), assignment.getTargetId(),
                assignment.getFieldCode(), assignment.getAssigneeUserId(), assignment.getAssignedBy(),
                assignment.getStatus(), assignment.getNotifyMessageId(), notifyMessage.getTemplateCode(),
                notifyMessage.getTemplateContent(), resolveCurrentDraftValue(assignment),
                assignment.getLastSavedRevisionId(), assignment.getLastChangeRequestId(), latestChangeRequestStatus);
    }

    private String resolveCurrentDraftValue(ShowroomFieldAssignmentDO assignment) {
        Long revisionId = assignment.getLastSavedRevisionId();
        return resolveFieldValue(assignment.getTargetType(), assignment.getFieldCode(), assignment.getTargetId(), revisionId);
    }

    private String resolveFieldValue(String targetType, String fieldCode, Long targetId, Long revisionId) {
        if (TARGET_PRODUCT.equals(targetType)) {
            ShowroomProductRevision revision = revisionId == null
                    ? contentService.getCurrentOrLatestProductRevision(targetId)
                    : contentService.getProductRevision(revisionId);
            if ("name_cn".equals(fieldCode)) {
                return revision.nameCn();
            }
            if ("name_en".equals(fieldCode)) {
                return revision.nameEn();
            }
            return revision.fields().get(fieldCode);
        }
        if (TARGET_COMPANY.equals(targetType)) {
            ShowroomCompanyRevision revision = revisionId == null
                    ? contentService.findCurrentOrLatestCompanyRevision()
                    .filter(candidate -> candidate.companyId().equals(targetId))
                    .orElseThrow(() -> new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: company revision not found"))
                    : contentService.getCompanyRevision(revisionId);
            return revision.fields().get(fieldCode);
        }
        throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: unsupported assignment target " + targetType);
    }

    private static ShowroomFieldAssignment toAssignment(ShowroomFieldAssignmentDO assignment) {
        return new ShowroomFieldAssignment(assignment.getId(), assignment.getTargetType(), assignment.getTargetId(),
                assignment.getFieldCode(), assignment.getAssigneeUserId(), assignment.getAssignedBy(),
                assignment.getStatus(), assignment.getNotifyMessageId(), assignment.getLastSavedRevisionId(),
                assignment.getLastChangeRequestId());
    }

    private static void validateEditableField(String targetType, String fieldCode) {
        requireText(targetType, "SHOWROOM_TARGET_NOT_FOUND: assignment target type is required");
        requireText(fieldCode, "SHOWROOM_TARGET_NOT_FOUND: assignment field code is required");
        if (TARGET_PRODUCT.equals(targetType)) {
            ShowroomFieldCatalog.productField(fieldCode);
            return;
        }
        if (TARGET_COMPANY.equals(targetType) && COMPANY_EDITABLE_FIELDS.contains(fieldCode)) {
            return;
        }
        throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: assignment field is not editable");
    }

    private static String jsonValue(String value) {
        return value == null ? null : "\"" + value.replace("\"", "\\\"") + "\"";
    }

    private static <T> List<T> page(List<T> values, Integer pageNo, Integer pageSize) {
        int resolvedPageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int resolvedPageSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 20);
        int fromIndex = Math.min((resolvedPageNo - 1) * resolvedPageSize, values.size());
        int toIndex = Math.min(fromIndex + resolvedPageSize, values.size());
        return values.subList(fromIndex, toIndex);
    }

    private static void requireNonNull(Object value, String message) {
        if (value == null) {
            throw new IllegalStateException(message);
        }
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(message);
        }
        return value;
    }

    private record SubmissionRoute(Long submitterDeptId, Long supervisorUserId) {
    }

}
