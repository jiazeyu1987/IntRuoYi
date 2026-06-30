package cn.iocoder.yudao.module.mes.approval;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalModuleCode;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskCapability;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskViewType;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskQueryContext;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskSummary;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskTimelineEntry;
import cn.iocoder.yudao.module.bpm.approval.service.ApprovalTaskTimelineQueryContext;
import cn.iocoder.yudao.module.bpm.approval.service.provider.ApprovalTaskProvider;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrWorkTaskRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrWorkTaskDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord.MesProEdhrWorkTaskStatus;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrWorkTaskService;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class MesProEdhrApprovalTaskAdapter implements ApprovalTaskProvider {

    private static final String SOURCE_TASK_TYPE = "EDHR_WORK_TASK";
    private static final Set<ApprovalTaskViewType> SUPPORTED_VIEWS = Set.of(
            ApprovalTaskViewType.TODO,
            ApprovalTaskViewType.DONE,
            ApprovalTaskViewType.SIGNATURE_PENDING
    );
    private static final Set<ApprovalTaskCapability> CAPABILITIES = Set.of(
            ApprovalTaskCapability.TIMELINE,
            ApprovalTaskCapability.AUDIT,
            ApprovalTaskCapability.SIGNATURE_AUTHORIZATION,
            ApprovalTaskCapability.EVIDENCE_LEDGER
    );

    private final MesProEdhrWorkTaskService workTaskService;

    public MesProEdhrApprovalTaskAdapter(MesProEdhrWorkTaskService workTaskService) {
        this.workTaskService = workTaskService;
    }

    @Override
    public ApprovalModuleCode getModuleCode() {
        return ApprovalModuleCode.EDHR;
    }

    @Override
    public String getModuleName() {
        return "eDHR 审批";
    }

    @Override
    public String getProviderCode() {
        return "edhr-work-task-approval";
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
        MesProEdhrWorkTaskPageReqVO reqVO = toReqVO(context);
        PageResult<MesProEdhrWorkTaskRespVO> page = switch (context.getViewType()) {
            case TODO -> workTaskService.getApprovalCenterTodoPage(reqVO, context.isGlobalView());
            case DONE -> workTaskService.getApprovalCenterDonePage(reqVO, context.isGlobalView());
            case SIGNATURE_PENDING -> workTaskService.getApprovalCenterCandidateSignatureTodoPage(reqVO,
                    context.isGlobalView());
            default -> throw new IllegalArgumentException("APPROVAL_VIEW_TYPE_UNSUPPORTED: EDHR does not support "
                    + context.getViewType());
        };
        Objects.requireNonNull(page, "APPROVAL_ADAPTER_PAGE_REQUIRED: EDHR");
        Objects.requireNonNull(page.getList(), "APPROVAL_ADAPTER_PAGE_LIST_REQUIRED: EDHR");
        List<ApprovalTaskSummary> summaries = page.getList().stream()
                .map(this::toSummary)
                .toList();
        return new PageResult<>(summaries, page.getTotal());
    }

    @Override
    public List<ApprovalTaskTimelineEntry> listTimeline(ApprovalTaskTimelineQueryContext context) {
        requireSourceTaskType(context.getSourceTaskType());
        Long workTaskId = parseRequiredLong(context.getSourceTaskId(),
                "APPROVAL_BUSINESS_KEY_REQUIRED: eDHR work task id is required");
        Long executionId = parseOptionalLong(context.getProcessInstanceId(),
                "APPROVAL_PROCESS_INSTANCE_INVALID: eDHR execution id must be numeric ");
        List<MesProEdhrWorkTaskDO> tasks = workTaskService.getApprovalCenterTimelineTasks(workTaskId, executionId,
                context.isGlobalView());
        Objects.requireNonNull(tasks, "APPROVAL_TIMELINE_SOURCE_REQUIRED: EDHR work task timeline list is required");
        if (tasks.isEmpty()) {
            throw new IllegalStateException("APPROVAL_TIMELINE_SOURCE_REQUIRED: EDHR work task timeline is empty");
        }
        return tasks.stream()
                .map(this::toTimelineEntry)
                .toList();
    }

    private static MesProEdhrWorkTaskPageReqVO toReqVO(ApprovalTaskQueryContext context) {
        MesProEdhrWorkTaskPageReqVO reqVO = new MesProEdhrWorkTaskPageReqVO();
        reqVO.setPageNo(context.getPageNo() == null ? 1 : context.getPageNo());
        reqVO.setPageSize(context.getPageSize() == null ? 10 : context.getPageSize());
        reqVO.setBatchCode(context.getKeyword());
        return reqVO;
    }

    private ApprovalTaskSummary toSummary(MesProEdhrWorkTaskRespVO task) {
        if (task.getId() == null) {
            throw new IllegalStateException("APPROVAL_BUSINESS_KEY_REQUIRED: eDHR work task id is required");
        }
        Map<String, String> detailQuery = new LinkedHashMap<>();
        detailQuery.put("workTaskId", String.valueOf(task.getId()));
        if (task.getExecutionId() != null) {
            detailQuery.put("executionId", String.valueOf(task.getExecutionId()));
        }
        return ApprovalTaskSummary.builder()
                .id("EDHR:" + SOURCE_TASK_TYPE + ":" + task.getId())
                .moduleCode(ApprovalModuleCode.EDHR)
                .sourceTaskType(SOURCE_TASK_TYPE)
                .sourceTaskId(String.valueOf(task.getId()))
                .businessKey(String.valueOf(task.getId()))
                .businessTitle(resolveTitle(task))
                .businessCode(task.getTaskCode())
                .businessStatus(task.getStatus())
                .currentNodeCode(task.getSignatureCellKey())
                .currentNodeName(task.getProcessName())
                .assigneeUserId(task.getAssigneeUserId())
                .processInstanceId(task.getExecutionId() == null ? null : String.valueOf(task.getExecutionId()))
                .taskCreatedAt(task.getCreateTime())
                .taskCompletedAt(task.getCompletedAt())
                .requiresSignature(task.getSignatureCellKey() != null)
                .detailRoute("/mes/pro/edhr-work-task")
                .detailQuery(detailQuery)
                .availableActions(Set.of("PROCESS_IN_MODULE"))
                .capabilities(CAPABILITIES)
                .build();
    }

    private ApprovalTaskTimelineEntry toTimelineEntry(MesProEdhrWorkTaskDO task) {
        if (task.getId() == null) {
            throw new IllegalStateException("APPROVAL_BUSINESS_KEY_REQUIRED: eDHR work task id is required");
        }
        return ApprovalTaskTimelineEntry.builder()
                .id("EDHR:" + SOURCE_TASK_TYPE + ":" + task.getId())
                .moduleCode(ApprovalModuleCode.EDHR)
                .sourceTaskType(SOURCE_TASK_TYPE)
                .sourceTaskId(String.valueOf(task.getId()))
                .businessKey(String.valueOf(task.getId()))
                .nodeCode(hasText(task.getSignatureCellKey()) ? task.getSignatureCellKey() : task.getTaskType())
                .nodeName(hasText(task.getProcessName()) ? task.getProcessName() : task.getTaskType())
                .action(resolveAction(task.getStatus()))
                .actionLabel(resolveActionLabel(task.getStatus()))
                .actorUserId(task.getAssigneeUserId())
                .actedAt(resolveActedAt(task))
                .comment(resolveComment(task))
                .status(task.getStatus())
                .evidenceType("REAL_WORK_TASK")
                .domainReferenceId(String.valueOf(task.getId()))
                .build();
    }

    private static String resolveTitle(MesProEdhrWorkTaskRespVO task) {
        if (hasText(task.getBatchCode()) && hasText(task.getProcessName())) {
            return task.getBatchCode() + " / " + task.getProcessName();
        }
        if (hasText(task.getTaskCode())) {
            return task.getTaskCode();
        }
        return "eDHR 工作任务 #" + task.getId();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static void requireSourceTaskType(String sourceTaskType) {
        if (!SOURCE_TASK_TYPE.equals(sourceTaskType)) {
            throw new IllegalArgumentException("APPROVAL_SOURCE_TASK_TYPE_UNSUPPORTED: EDHR does not support "
                    + sourceTaskType);
        }
    }

    private static Long parseRequiredLong(String value, String message) {
        if (!hasText(value)) {
            throw new IllegalStateException(message);
        }
        return parseOptionalLong(value, message);
    }

    private static Long parseOptionalLong(String value, String message) {
        if (!hasText(value)) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            throw new IllegalStateException(message + value, ex);
        }
    }

    private static String resolveAction(String status) {
        if (MesProEdhrWorkTaskStatus.DONE.equals(status)) {
            return "APPROVED";
        }
        if (MesProEdhrWorkTaskStatus.OVERDUE.equals(status)) {
            return "OVERDUE";
        }
        if (MesProEdhrWorkTaskStatus.CANCELED.equals(status)) {
            return "CANCELLED";
        }
        if (MesProEdhrWorkTaskStatus.DOING.equals(status)) {
            return "STARTED";
        }
        if (MesProEdhrWorkTaskStatus.TODO.equals(status)) {
            return "CURRENT";
        }
        return status;
    }

    private static String resolveActionLabel(String status) {
        if (MesProEdhrWorkTaskStatus.DONE.equals(status)) {
            return "审批通过";
        }
        if (MesProEdhrWorkTaskStatus.OVERDUE.equals(status)) {
            return "已逾期";
        }
        if (MesProEdhrWorkTaskStatus.CANCELED.equals(status)) {
            return "已取消";
        }
        if (MesProEdhrWorkTaskStatus.DOING.equals(status)) {
            return "处理中";
        }
        if (MesProEdhrWorkTaskStatus.TODO.equals(status)) {
            return "待处理";
        }
        return status;
    }

    private static LocalDateTime resolveActedAt(MesProEdhrWorkTaskDO task) {
        if (task.getCompletedAt() != null) {
            return task.getCompletedAt();
        }
        if (task.getOverdueAt() != null) {
            return task.getOverdueAt();
        }
        if (task.getStartedAt() != null) {
            return task.getStartedAt();
        }
        return task.getCreateTime();
    }

    private static String resolveComment(MesProEdhrWorkTaskDO task) {
        if (hasText(task.getReason())) {
            return task.getReason();
        }
        if (hasText(task.getRemark())) {
            return task.getRemark();
        }
        return task.getOverdueReason();
    }
}
