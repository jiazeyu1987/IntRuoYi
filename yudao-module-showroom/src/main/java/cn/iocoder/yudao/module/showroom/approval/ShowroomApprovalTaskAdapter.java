package cn.iocoder.yudao.module.showroom.approval;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalModuleCode;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskCapability;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskViewType;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskQueryContext;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskSummary;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskTimelineEntry;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskTimelineQueryContext;
import cn.iocoder.yudao.module.bpm.approval.service.provider.ApprovalTaskProvider;
import cn.iocoder.yudao.module.showroom.workflow.model.ShowroomChangeRequest;
import cn.iocoder.yudao.module.showroom.workflow.service.ShowroomWorkflowFacade;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class ShowroomApprovalTaskAdapter implements ApprovalTaskProvider {

    private static final String SOURCE_TASK_TYPE = "SHOWROOM_CHANGE_REQUEST";
    private static final Set<ApprovalTaskViewType> SUPPORTED_VIEWS = Set.of(
            ApprovalTaskViewType.TODO,
            ApprovalTaskViewType.DONE,
            ApprovalTaskViewType.MY_INITIATED,
            ApprovalTaskViewType.SIGNATURE_PENDING
    );
    private static final Set<ApprovalTaskCapability> CAPABILITIES = Set.of(
            ApprovalTaskCapability.NOTIFICATION,
            ApprovalTaskCapability.AUDIT,
            ApprovalTaskCapability.SIGNATURE_AUTHORIZATION,
            ApprovalTaskCapability.EVIDENCE_LEDGER
    );

    private final ShowroomWorkflowFacade workflowFacade;

    public ShowroomApprovalTaskAdapter(ShowroomWorkflowFacade workflowFacade) {
        this.workflowFacade = workflowFacade;
    }

    @Override
    public ApprovalModuleCode getModuleCode() {
        return ApprovalModuleCode.SHOWROOM;
    }

    @Override
    public String getModuleName() {
        return "Showroom 审批";
    }

    @Override
    public String getProviderCode() {
        return "showroom-approval";
    }

    @Override
    public String getProviderVersion() {
        return "phase1";
    }

    @Override
    public Set<ApprovalTaskViewType> getSupportedViewTypes() {
        return SUPPORTED_VIEWS;
    }

    @Override
    public Set<ApprovalTaskCapability> getCapabilities() {
        return CAPABILITIES;
    }

    @Override
    public PageResult<ApprovalTaskSummary> page(ApprovalTaskQueryContext context) {
        List<ShowroomChangeRequest> rows = switch (context.getViewType()) {
            case TODO, SIGNATURE_PENDING -> workflowFacade.listPendingApprovalsForReviewer(context.getLoginUserId());
            case MY_INITIATED -> workflowFacade.listApprovals().stream()
                    .filter(request -> Objects.equals(request.submittedBy(), context.getLoginUserId()))
                    .toList();
            case DONE -> workflowFacade.listApprovals().stream()
                    .filter(request -> isHandledBy(request, context.getLoginUserId()))
                    .toList();
            default -> throw new IllegalArgumentException("APPROVAL_VIEW_TYPE_UNSUPPORTED: SHOWROOM does not support "
                    + context.getViewType());
        };
        List<ApprovalTaskSummary> summaries = rows.stream()
                .filter(request -> matchesKeyword(request, context.getKeyword()))
                .map(this::toSummary)
                .toList();
        return pageRows(summaries, context.getPageNo(), context.getPageSize());
    }

    @Override
    public List<ApprovalTaskTimelineEntry> listTimeline(ApprovalTaskTimelineQueryContext context) {
        throw new IllegalArgumentException("APPROVAL_TIMELINE_UNSUPPORTED: SHOWROOM does not support timeline in phase2");
    }

    private ApprovalTaskSummary toSummary(ShowroomChangeRequest request) {
        if (request.changeRequestId() == null) {
            throw new IllegalStateException("APPROVAL_BUSINESS_KEY_REQUIRED: Showroom change request id is required");
        }
        Map<String, String> detailQuery = new LinkedHashMap<>();
        detailQuery.put("changeRequestId", String.valueOf(request.changeRequestId()));
        return ApprovalTaskSummary.builder()
                .id("SHOWROOM:" + SOURCE_TASK_TYPE + ":" + request.changeRequestId())
                .moduleCode(ApprovalModuleCode.SHOWROOM)
                .sourceTaskType(SOURCE_TASK_TYPE)
                .sourceTaskId(String.valueOf(request.changeRequestId()))
                .businessKey(String.valueOf(request.changeRequestId()))
                .businessTitle("展厅内容变更 #" + request.changeRequestId())
                .businessCode(request.targetType() + "-" + request.targetId())
                .businessStatus(request.status())
                .currentNodeCode(request.status())
                .currentNodeName(resolveCurrentNodeName(request.status()))
                .initiatorUserId(request.submittedBy())
                .assigneeUserId(resolveAssigneeUserId(request))
                .processInstanceId(request.processInstanceId())
                .initiatedAt(toLocalDateTime(request.submittedAt()))
                .taskCreatedAt(toLocalDateTime(request.submittedAt()))
                .requiresSignature(Boolean.TRUE)
                .detailRoute("/showroom/approval")
                .detailQuery(detailQuery)
                .availableActions(Set.of("PROCESS_IN_MODULE"))
                .capabilities(CAPABILITIES)
                .build();
    }

    private static boolean isHandledBy(ShowroomChangeRequest request, Long loginUserId) {
        return Objects.equals(request.supervisorUserId(), loginUserId) && request.supervisorActionAt() != null
                || Objects.equals(request.gaoxinUserId(), loginUserId) && request.gaoxinActionAt() != null;
    }

    private static boolean matchesKeyword(ShowroomChangeRequest request, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String value = keyword.trim();
        return String.valueOf(request.changeRequestId()).contains(value)
                || String.valueOf(request.status()).contains(value)
                || String.valueOf(request.targetType()).contains(value);
    }

    private static Long resolveAssigneeUserId(ShowroomChangeRequest request) {
        if ("PENDING_SUPERVISOR_REVIEW".equals(request.status())) {
            return request.supervisorUserId();
        }
        if ("PENDING_GAOXIN_APPROVAL".equals(request.status())) {
            return request.gaoxinUserId();
        }
        return null;
    }

    private static String resolveCurrentNodeName(String status) {
        if ("PENDING_SUPERVISOR_REVIEW".equals(status)) {
            return "主管审核";
        }
        if ("PENDING_GAOXIN_APPROVAL".equals(status)) {
            return "企宣审批";
        }
        if ("PUBLISHED".equals(status)) {
            return "已发布";
        }
        if ("REJECTED".equals(status)) {
            return "已驳回";
        }
        return status;
    }

    private static LocalDateTime toLocalDateTime(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }

    private static PageResult<ApprovalTaskSummary> pageRows(List<ApprovalTaskSummary> rows,
                                                            Integer pageNo, Integer pageSize) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
        int fromIndex = Math.min((safePageNo - 1) * safePageSize, rows.size());
        int toIndex = Math.min(fromIndex + safePageSize, rows.size());
        return new PageResult<>(rows.subList(fromIndex, toIndex), (long) rows.size());
    }
}
