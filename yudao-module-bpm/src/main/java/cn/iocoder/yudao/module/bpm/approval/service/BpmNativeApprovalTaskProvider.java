package cn.iocoder.yudao.module.bpm.approval.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalModuleCode;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskCapability;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskViewType;
import cn.iocoder.yudao.module.bpm.approval.service.provider.ApprovalTaskProvider;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.instance.BpmProcessInstanceCopyPageReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.instance.BpmProcessInstancePageReqVO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.task.BpmProcessInstanceCopyDO;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceCopyService;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class BpmNativeApprovalTaskProvider implements ApprovalTaskProvider {

    private static final String PROCESS_INSTANCE_SOURCE = "BPM_PROCESS_INSTANCE";
    private static final String COPY_SOURCE = "BPM_PROCESS_INSTANCE_COPY";
    private static final Set<ApprovalTaskViewType> SUPPORTED_VIEWS = Set.of(
            ApprovalTaskViewType.MY_INITIATED,
            ApprovalTaskViewType.CC
    );
    private static final Set<ApprovalTaskCapability> CAPABILITIES = Set.of(
            ApprovalTaskCapability.NOTIFICATION,
            ApprovalTaskCapability.AUDIT
    );

    private final BpmProcessInstanceService processInstanceService;
    private final BpmProcessInstanceCopyService copyService;

    public BpmNativeApprovalTaskProvider(BpmProcessInstanceService processInstanceService,
                                         BpmProcessInstanceCopyService copyService) {
        this.processInstanceService = processInstanceService;
        this.copyService = copyService;
    }

    @Override
    public ApprovalModuleCode getModuleCode() {
        return ApprovalModuleCode.BPM;
    }

    @Override
    public String getModuleName() {
        return "BPM 原生审批";
    }

    @Override
    public String getProviderCode() {
        return "bpm-native-approval";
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
        return switch (context.getViewType()) {
            case MY_INITIATED -> pageMyInitiated(context);
            case CC -> pageCopied(context);
            default -> throw new IllegalArgumentException("APPROVAL_VIEW_TYPE_UNSUPPORTED: BPM does not support "
                    + context.getViewType());
        };
    }

    @Override
    public List<ApprovalTaskTimelineEntry> listTimeline(ApprovalTaskTimelineQueryContext context) {
        throw new IllegalArgumentException("APPROVAL_TIMELINE_UNSUPPORTED: BPM does not support timeline in phase2");
    }

    private PageResult<ApprovalTaskSummary> pageMyInitiated(ApprovalTaskQueryContext context) {
        BpmProcessInstancePageReqVO reqVO = new BpmProcessInstancePageReqVO();
        reqVO.setPageNo(context.getPageNo() == null ? 1 : context.getPageNo());
        reqVO.setPageSize(context.getPageSize() == null ? 10 : context.getPageSize());
        reqVO.setName(context.getKeyword());
        PageResult<HistoricProcessInstance> page =
                processInstanceService.getProcessInstancePage(context.getLoginUserId(), reqVO);
        Objects.requireNonNull(page, "APPROVAL_ADAPTER_PAGE_REQUIRED: BPM");
        Objects.requireNonNull(page.getList(), "APPROVAL_ADAPTER_PAGE_LIST_REQUIRED: BPM");
        List<ApprovalTaskSummary> summaries = page.getList().stream()
                .map(this::toProcessInstanceSummary)
                .toList();
        return new PageResult<>(summaries, page.getTotal());
    }

    private PageResult<ApprovalTaskSummary> pageCopied(ApprovalTaskQueryContext context) {
        BpmProcessInstanceCopyPageReqVO reqVO = new BpmProcessInstanceCopyPageReqVO();
        reqVO.setPageNo(context.getPageNo() == null ? 1 : context.getPageNo());
        reqVO.setPageSize(context.getPageSize() == null ? 10 : context.getPageSize());
        reqVO.setProcessInstanceName(context.getKeyword());
        PageResult<BpmProcessInstanceCopyDO> page =
                copyService.getProcessInstanceCopyPage(context.getLoginUserId(), reqVO);
        Objects.requireNonNull(page, "APPROVAL_ADAPTER_PAGE_REQUIRED: BPM copy");
        Objects.requireNonNull(page.getList(), "APPROVAL_ADAPTER_PAGE_LIST_REQUIRED: BPM copy");
        List<ApprovalTaskSummary> summaries = page.getList().stream()
                .map(this::toCopySummary)
                .toList();
        return new PageResult<>(summaries, page.getTotal());
    }

    private ApprovalTaskSummary toProcessInstanceSummary(HistoricProcessInstance instance) {
        if (instance.getId() == null) {
            throw new IllegalStateException("APPROVAL_BUSINESS_KEY_REQUIRED: BPM process instance id is required");
        }
        Map<String, String> detailQuery = new LinkedHashMap<>();
        detailQuery.put("id", instance.getId());
        return ApprovalTaskSummary.builder()
                .id("BPM:" + PROCESS_INSTANCE_SOURCE + ":" + instance.getId())
                .moduleCode(ApprovalModuleCode.BPM)
                .sourceTaskType(PROCESS_INSTANCE_SOURCE)
                .sourceTaskId(instance.getId())
                .businessKey(instance.getBusinessKey())
                .businessTitle(instance.getName())
                .businessStatus("MY_INITIATED")
                .currentNodeName("我发起的")
                .initiatorUserId(parseLong(instance.getStartUserId()))
                .processInstanceId(instance.getId())
                .initiatedAt(toLocalDateTime(instance.getStartTime()))
                .taskCreatedAt(toLocalDateTime(instance.getStartTime()))
                .taskCompletedAt(toLocalDateTime(instance.getEndTime()))
                .requiresSignature(Boolean.FALSE)
                .detailRoute("/bpm/process-instance/detail")
                .detailQuery(detailQuery)
                .availableActions(Set.of("OPEN_DETAIL"))
                .capabilities(CAPABILITIES)
                .build();
    }

    private ApprovalTaskSummary toCopySummary(BpmProcessInstanceCopyDO copy) {
        if (copy.getId() == null) {
            throw new IllegalStateException("APPROVAL_BUSINESS_KEY_REQUIRED: BPM process copy id is required");
        }
        Map<String, String> detailQuery = new LinkedHashMap<>();
        detailQuery.put("id", copy.getProcessInstanceId());
        if (copy.getTaskId() != null) {
            detailQuery.put("taskId", copy.getTaskId());
        }
        if (copy.getActivityId() != null) {
            detailQuery.put("activityId", copy.getActivityId());
        }
        return ApprovalTaskSummary.builder()
                .id("BPM:" + COPY_SOURCE + ":" + copy.getId())
                .moduleCode(ApprovalModuleCode.BPM)
                .sourceTaskType(COPY_SOURCE)
                .sourceTaskId(String.valueOf(copy.getId()))
                .businessKey(copy.getProcessInstanceId())
                .businessTitle(copy.getProcessInstanceName())
                .businessStatus("CC")
                .currentNodeCode(copy.getActivityId())
                .currentNodeName(copy.getActivityName())
                .initiatorUserId(copy.getStartUserId())
                .processInstanceId(copy.getProcessInstanceId())
                .taskCreatedAt(copy.getCreateTime())
                .requiresSignature(Boolean.FALSE)
                .detailRoute("/bpm/process-instance/detail")
                .detailQuery(detailQuery)
                .availableActions(Set.of("OPEN_DETAIL"))
                .capabilities(CAPABILITIES)
                .build();
    }

    private static Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Long.valueOf(value);
    }

    private static LocalDateTime toLocalDateTime(Date date) {
        return date == null ? null : LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }
}
