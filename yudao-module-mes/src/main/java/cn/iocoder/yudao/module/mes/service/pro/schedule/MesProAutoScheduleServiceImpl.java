package cn.iocoder.yudao.module.mes.service.pro.schedule;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.mybatis.core.query.QueryWrapperX;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.BusinessActionContextReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormInstanceCreateReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormInstanceRespVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormInstanceSubmitReqVO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.formcenter.FormActionInstanceDO;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormActionInstanceMapper;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormInstanceStatus;
import cn.iocoder.yudao.module.bpm.formcenter.runtime.FormCenterRuntimeService;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.*;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPreflightIssueRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPreflightReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPreflightRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.calendar.MesProScheduleCalendarWorkOrderAnalysisRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.calendar.MesProScheduleCalendarRulesRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.task.vo.GanttDataRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.task.vo.GanttLinkRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.cal.holiday.MesCalHolidayDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.cal.plan.MesCalPlanDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.cal.plan.MesCalPlanShiftDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdProductionLineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationMachineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessBatchRecordDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderOperationLogDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.*;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesKingdeeProductionMaterialListDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.wm.materialstock.MesWmMaterialStockDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessBatchRecordMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteFlowProcessConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.*;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderOperationLogMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesKingdeeProductionMaterialListMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.wm.materialstock.MesWmMaterialStockMapper;
import cn.iocoder.yudao.module.mes.enums.MesBizTypeConstants;
import cn.iocoder.yudao.module.mes.enums.cal.MesCalHolidayTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProFeedbackStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleCapacityModeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteFlowConfigTypeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProTaskStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesTimeUnitTypeEnum;
import cn.iocoder.yudao.module.mes.service.pro.schedule.component.ScheduleApplyGuard;
import cn.iocoder.yudao.module.mes.service.pro.schedule.component.ScheduleDefaultCompatibilityPolicy;
import cn.iocoder.yudao.module.mes.service.pro.schedule.component.ScheduleTopologyResolver;
import cn.iocoder.yudao.module.mes.service.pro.schedule.identity.LineProcessIdentity;
import cn.iocoder.yudao.module.mes.service.pro.schedule.identity.RouteProcessIdentity;
import cn.iocoder.yudao.module.mes.service.pro.schedule.identity.ScheduleOrderProcessIdentity;
import cn.iocoder.yudao.module.mes.service.cal.holiday.MesCalHolidayService;
import cn.iocoder.yudao.module.mes.service.cal.plan.MesCalPlanService;
import cn.iocoder.yudao.module.mes.service.cal.plan.MesCalPlanShiftService;
import cn.iocoder.yudao.module.mes.service.md.autocode.MesMdAutoCodeRecordService;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationCapacityMetrics;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationCapacityService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationMachineService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdProductionLineService;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.EdhrScheduleCompletionCreateCommand;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrBatchExecutionService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteFlowContextMatcher;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProductService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import cn.iocoder.yudao.module.mes.service.pro.scheduleorder.MesProScheduleOrderService;
import cn.iocoder.yudao.module.mes.service.pro.workorder.sync.MesKingdeeProductionMaterialListSyncService;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.*;

@Service
@Validated
public class MesProAutoScheduleServiceImpl implements MesProAutoScheduleService {

    private static final String CAPACITY_MODE_PLANNED = "PLANNED";
    private static final String CAPACITY_MODE_ACTUAL = "ACTUAL";
    private static final String ISSUE_TYPE_ROUTE = "ROUTE";
    private static final String ISSUE_TYPE_ROUTE_PROCESS = "ROUTE_PROCESS";
    private static final String ISSUE_TYPE_MATERIAL = "MATERIAL";
    private static final String ISSUE_TYPE_MATERIAL_DEMAND = "MATERIAL_DEMAND";
    private static final String ISSUE_TYPE_WORKSTATION = "WORKSTATION";
    private static final String ISSUE_TYPE_LINE = "LINE";
    private static final String ISSUE_TYPE_CALENDAR = "CALENDAR";
    private static final String ISSUE_TYPE_CAPACITY = "CAPACITY";
    private static final String ISSUE_TYPE_ACTIVE_TASK = "ACTIVE_TASK";
    private static final String ISSUE_STATUS_OPEN = "OPEN";
    private static final String ISSUE_STATUS_RESOLVED = "RESOLVED";
    private static final String ISSUE_TYPE_PROTECTED = "PROTECTED_TASK";
    private static final String ISSUE_TYPE_LATEST_START = "LATEST_START";
    private static final String ISSUE_TYPE_MANUAL_NIGHT_SHIFT_CANCEL = "MANUAL_NIGHT_SHIFT_CANCEL";
    private static final String ISSUE_TYPE_EDHR_BATCH_CREATION = "EDHR_BATCH_CREATION";
    private static final String ISSUE_SEVERITY_BLOCKING = "BLOCKING";
    private static final String ISSUE_SEVERITY_WARNING = "WARNING";
    private static final String ISSUE_MESSAGE_PROTECTED_BEFORE_PREDECESSOR_END =
            "受保护任务早于直接前置工序结束";
    private static final String ISSUE_MESSAGE_ROUTE_CALENDAR_CAPACITY_INSUFFICIENT =
            "路线工序可用日历产能不足";
    private static final int MAX_SHIFT_CAPACITY_ISSUES = 1;
    private static final String SCHEDULE_SOURCE_AUTO = "AUTO";
    private static final String SCHEDULE_SOURCE_MANUAL = "MANUAL";
    private static final String SOURCE_TYPE_NIGHT_SHIFT_CANCEL = "NIGHT_SHIFT_CANCEL";
    private static final String RISK_STATUS_NONE = "NONE";
    private static final String RISK_STATUS_BLOCKED = "BLOCKED";
    private static final String PREFLIGHT_RESULT_BLOCKED = "BLOCKED";
    private static final String DEPENDENCY_TYPE_FS = "0";
    private static final String CALENDAR_CONTEXT_TIME_ZONE = ZoneId.systemDefault().getId();
    private static final String CAPACITY_SOURCE_MACHINE = "MACHINE";
    private static final String CAPACITY_SOURCE_WORKER = "WORKER";
    private static final String CAPACITY_SOURCE_ROUTE_PROCESS = "ROUTE_PROCESS";
    private static final String OPERATION_AUTO_APPLY = "AUTO_APPLY";
    private static final String OPERATION_REPLAN_APPLY = "REPLAN_APPLY";
    private static final String REPLAN_TRIGGER_MANUAL = "MANUAL";
    private static final String REPLAN_TRIGGER_NIGHTLY = "NIGHTLY";
    private static final String REPLAN_CONTEXT_SYSTEM = "MES";
    private static final String REPLAN_OBJECT_TYPE = "SCHEDULE_REPLAN_SCOPE";
    private static final String REPLAN_ACTION_CODE = "REPLAN";
    private static final String REPLAN_OBJECT_STATE = "READY";
    private static final String REPLAN_OBJECT_VERSION = "scope-v1";

    @Resource
    private MesProWorkOrderService workOrderService;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;
    @Resource
    private MesKingdeeProductionMaterialListMapper productionMaterialListMapper;
    @Resource
    private MesProTaskMapper taskMapper;
    @Resource
    private MesMdWorkstationMapper workstationMapper;
    @Resource
    private MesWmMaterialStockMapper materialStockMapper;
    @Resource
    private MesProRouteProductService routeProductService;
    @Resource
    private MesProRouteProcessService routeProcessService;
    @Resource
    private MesProRouteService routeService;
    @Resource
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Resource
    private MesProRouteFlowConfigMapper routeFlowConfigMapper;
    @Resource
    private MesProRouteVersionMapper routeVersionMapper;
    @Resource
    private MesProRouteFlowProcessConfigMapper routeFlowProcessConfigMapper;
    @Resource
    private MesProRouteFlowProcessBatchRecordMapper routeFlowProcessBatchRecordMapper;
    @Resource
    private MesProScheduleOrderService scheduleOrderService;
    @Resource
    private MesMdProductionLineService productionLineService;
    @Resource
    private MesMdWorkstationCapacityService workstationCapacityService;
    @Resource
    private MesMdWorkstationMachineService workstationMachineService;
    @Resource
    private MesCalPlanService planService;
    @Resource
    private MesCalPlanShiftService planShiftService;
    @Resource
    private MesCalHolidayService holidayService;
    @Resource
    private MesProScheduleCalendarService scheduleCalendarService;
    @Resource
    private MesProScheduleCalendarRuleMapper scheduleCalendarRuleMapper;
    @Resource
    private MesMdItemService itemService;
    @Resource
    private MesProProcessService processService;
    @Resource
    private MesMdAutoCodeRecordService autoCodeRecordService;
    @Resource
    private MesProCapacityPlanMapper capacityPlanMapper;
    @Resource
    private MesProCapacityActualMapper capacityActualMapper;
    @Resource
    private MesProTaskScheduleExtMapper taskScheduleExtMapper;
    @Resource
    private MesProTaskDependencyMapper taskDependencyMapper;
    @Resource
    private MesProScheduleIssueMapper scheduleIssueMapper;
    @Resource
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Resource
    private MesProScheduleOrderOperationLogMapper scheduleOrderOperationLogMapper;
    @Resource
    private MesProReplanExplanationSnapshotMapper replanExplanationSnapshotMapper;
    @Resource
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Resource
    private MesProFeedbackMapper feedbackMapper;
    @Resource
    private MesProEdhrBatchExecutionService edhrBatchExecutionService;
    @Resource
    private MesKingdeeProductionMaterialListSyncService productionMaterialListSyncService;
    @Resource
    private ScheduleTopologyResolver scheduleTopologyResolver;
    @Resource
    private ScheduleApplyGuard scheduleApplyGuard;
    @Resource
    private ScheduleDefaultCompatibilityPolicy scheduleDefaultCompatibilityPolicy;
    @Resource
    private FormCenterRuntimeService formCenterRuntimeService;
    @Resource
    private FormActionInstanceMapper formActionInstanceMapper;

    @Override
    public MesProAutoSchedulePreviewRespVO preview(MesProAutoSchedulePreviewReqVO reqVO) {
        ScheduleComputation computation = computeSchedule(reqVO, false);
        return buildPreviewResp(computation);
    }

    @Override
    public MesProAutoScheduleReplanPreviewRespVO replanPreview(MesProAutoScheduleReplanReqVO reqVO) {
        ScheduleComputation computation = computeSchedule(reqVO, false);
        return buildReplanPreviewResp(computation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormInstanceRespVO replanSubmitApproval(MesProAutoScheduleReplanReqVO reqVO) {
        List<Long> scheduleOrderIds = normalizedScheduleOrderIds(reqVO);
        reqVO.setScheduleOrderIds(scheduleOrderIds);
        if (StrUtil.isBlank(reqVO.getIdempotencyKey())) {
            throw new IllegalArgumentException("MES schedule replan idempotencyKey is required");
        }
        scheduleApplyGuard.validateCalendarContextTokenProvided(reqVO.getCalendarContextToken());
        assertNoPendingReplanOverlap(scheduleOrderIds);

        Map<String, Object> formData = buildReplanFormData(reqVO);
        FormInstanceCreateReqVO createReqVO = new FormInstanceCreateReqVO();
        createReqVO.setContext(buildReplanContext(reqVO));
        createReqVO.setIdempotencyKey(reqVO.getIdempotencyKey());
        createReqVO.setFormData(formData);
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        FormInstanceRespVO draft = formCenterRuntimeService.createInstance(createReqVO, userId);

        FormInstanceSubmitReqVO submitReqVO = new FormInstanceSubmitReqVO();
        submitReqVO.setFormData(formData);
        submitReqVO.setStartUserSelectAssignees(reqVO.getStartUserSelectAssignees());
        return formCenterRuntimeService.submitInstance(draft.getId(), submitReqVO, userId);
    }

    private List<Long> normalizedScheduleOrderIds(MesProAutoScheduleReplanReqVO reqVO) {
        if (reqVO == null || CollUtil.isEmpty(reqVO.getScheduleOrderIds())) {
            throw exception(PRO_AUTO_SCHEDULE_SCOPE_EMPTY);
        }
        return reqVO.getScheduleOrderIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
    }

    private BusinessActionContextReqVO buildReplanContext(MesProAutoScheduleReplanReqVO reqVO) {
        BusinessActionContextReqVO context = new BusinessActionContextReqVO();
        context.setDataDomain(REPLAN_CONTEXT_SYSTEM);
        context.setSystemCode(REPLAN_CONTEXT_SYSTEM);
        context.setObjectType(REPLAN_OBJECT_TYPE);
        context.setObjectId(replanScopeKey(reqVO.getScheduleOrderIds()));
        context.setObjectVersion(REPLAN_OBJECT_VERSION);
        context.setActionCode(REPLAN_ACTION_CODE);
        context.setObjectState(REPLAN_OBJECT_STATE);
        context.setReason(reqVO.getReason());
        return context;
    }

    private Map<String, Object> buildReplanFormData(MesProAutoScheduleReplanReqVO reqVO) {
        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("scheduleOrderIds", reqVO.getScheduleOrderIds());
        formData.put("startTime", reqVO.getStartTime() == null ? null : reqVO.getStartTime().toString());
        formData.put("runtimeCapacityBasis", reqVO.getRuntimeCapacityBasis());
        formData.put("preserveManualLockedTasks", reqVO.getPreserveManualLockedTasks());
        formData.put("calendarContextToken", reqVO.getCalendarContextToken());
        formData.put("reason", reqVO.getReason());
        return formData;
    }

    private void assertNoPendingReplanOverlap(List<Long> scheduleOrderIds) {
        Set<Long> requested = new LinkedHashSet<>(scheduleOrderIds);
        List<FormActionInstanceDO> activeInstances = formActionInstanceMapper.selectList(
                new QueryWrapperX<FormActionInstanceDO>()
                        .eqIfPresent("tenant_id", TenantContextHolder.getTenantId())
                        .eq("system_code", REPLAN_CONTEXT_SYSTEM)
                        .eq("object_type", REPLAN_OBJECT_TYPE)
                        .eq("action_code", REPLAN_ACTION_CODE)
                        .in("status", FormInstanceStatus.IN_APPROVAL.name(), FormInstanceStatus.REWORKING.name())
                        .last("FOR UPDATE"));
        if (CollUtil.isEmpty(activeInstances)) {
            return;
        }
        for (FormActionInstanceDO active : activeInstances) {
            Set<Long> overlap = parseReplanScope(active.getObjectId()).stream()
                    .filter(requested::contains)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (!overlap.isEmpty()) {
                throw exception(PRO_AUTO_SCHEDULE_REPLAN_SCOPE_LOCKED,
                        overlap.stream().map(String::valueOf).collect(Collectors.joining(","))
                                + " / " + active.getInstanceCode());
            }
        }
    }

    private Set<Long> parseReplanScope(String objectId) {
        if (StrUtil.isBlank(objectId)) {
            throw new IllegalStateException("Active schedule replan instance has empty scope");
        }
        Set<Long> result = new LinkedHashSet<>();
        for (String token : objectId.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                throw new IllegalStateException("Active schedule replan instance has invalid scope: " + objectId);
            }
            result.add(Long.valueOf(trimmed));
        }
        return result;
    }

    private String replanScopeKey(List<Long> scheduleOrderIds) {
        return scheduleOrderIds.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProAutoScheduleApplyRespVO apply(MesProAutoSchedulePreviewReqVO reqVO) {
        return applyInternal(reqVO, OPERATION_AUTO_APPLY, null);
    }

    private MesProAutoScheduleApplyRespVO applyInternal(MesProAutoSchedulePreviewReqVO reqVO, String operationType,
                                                        String replanTriggerSource) {
        prepareApplyReason(reqVO, operationType);
        scheduleApplyGuard.validateCalendarContextTokenProvided(reqVO.getCalendarContextToken());
        ScheduleComputation computation = computeSchedule(reqVO, true);
        validateNoFrozenWorkOrders(reqVO.getWorkOrderIds());
        scheduleApplyGuard.validateCalendarContextToken(reqVO.getCalendarContextToken(),
                computation.calendarContext == null ? null : computation.calendarContext.token);
        validateApplyPreflight(reqVO);
        if (hasBlockingIssues(computation.issues)) {
            throwBlockingIssue(computation, reqVO.getRuntimeCapacityBasis(), computation.issues);
        }
        validateLatestStartZeroTask(computation);
        workOrderMapper.selectListByIdsForUpdate(reqVO.getWorkOrderIds());

        List<Long> existingScopeTaskIds = computation.scopeTasks.stream()
                .filter(task -> !computation.nonBlockingSkippedWorkOrderIds.contains(task.getWorkOrderId()))
                .map(MesProTaskDO::getId)
                .toList();
        List<Long> deleteTaskIds = computation.replaceableScopeTasks.stream()
                .filter(task -> !computation.nonBlockingSkippedWorkOrderIds.contains(task.getWorkOrderId()))
                .map(MesProTaskDO::getId)
                .toList();
        if (CollUtil.isNotEmpty(deleteTaskIds)) {
            taskDependencyMapper.deleteByTaskIds(existingScopeTaskIds);
            scheduleIssueMapper.deleteByTaskIds(deleteTaskIds);
            taskScheduleExtMapper.deleteByTaskIds(deleteTaskIds);
            for (Long taskId : deleteTaskIds) {
                taskMapper.deleteById(taskId);
            }
        } else {
            taskDependencyMapper.deleteByTaskIds(existingScopeTaskIds);
        }
        scheduleIssueMapper.deleteByWorkOrderIds(reqVO.getWorkOrderIds());

        String requestId = UUID.randomUUID().toString();
        List<Long> createdTaskIds = new ArrayList<>();
        Map<String, Long> firstTaskIdsByWorkOrderProcess = new HashMap<>();
        Map<String, Long> lastTaskIdsByWorkOrderProcess = new HashMap<>();
        Map<String, MesProScheduleOrderDO> scheduleOrderByWorkOrderId = computation.scheduleOrders.stream()
                .collect(Collectors.toMap(order -> String.valueOf(order.getWorkOrderId()), order -> order, (left, right) -> left));
        Map<String, MesProScheduleOrderProcessDO> scheduleOrderProcessByWorkOrderProcess = new HashMap<>();
        computation.scheduleOrderProcessesByOrderId.forEach((scheduleOrderId, processes) -> {
            MesProScheduleOrderDO scheduleOrder = computation.scheduleOrderMap.get(scheduleOrderId);
            if (scheduleOrder == null) {
                return;
            }
            for (MesProScheduleOrderProcessDO process : processes) {
                scheduleOrderProcessByWorkOrderProcess.put(taskKey(scheduleOrder.getWorkOrderId(), process.getProcessId()), process);
            }
        });
        for (MesProTaskDO preservedTask : computation.preservedTasks) {
            String key = taskKey(preservedTask.getWorkOrderId(), preservedTask.getProcessId());
            firstTaskIdsByWorkOrderProcess.putIfAbsent(key, preservedTask.getId());
            lastTaskIdsByWorkOrderProcess.put(key, preservedTask.getId());
        }
        syncPreservedTaskScheduleRelations(computation, scheduleOrderByWorkOrderId, scheduleOrderProcessByWorkOrderProcess);

        for (PlannedTask plan : computation.generatedTasks) {
            MesProTaskDO task = MesProTaskDO.builder()
                    .code(autoCodeRecordService.generateAutoCode("PRO_TASK_CODE"))
                    .name(buildTaskName(computation.itemMap.get(plan.itemId), plan.quantity))
                    .workOrderId(plan.workOrderId)
                    .workstationId(plan.workstationId)
                    .routeId(plan.routeId)
                    .processId(plan.processId)
                    .itemId(plan.itemId)
                    .quantity(plan.quantity)
                    .producedQuantity(BigDecimal.ZERO)
                    .qualifyQuantity(BigDecimal.ZERO)
                    .unqualifyQuantity(BigDecimal.ZERO)
                    .changedQuantity(BigDecimal.ZERO)
                    .clientId(plan.clientId)
                    .startTime(plan.startTime)
                    .duration(plan.durationBlocks)
                    .endTime(plan.endTime)
                    .colorCode(plan.colorCode)
                    .status(MesProTaskStatusEnum.PREPARE.getStatus())
                    .remark("AUTO")
                    .build();
            taskMapper.insert(task);
            createdTaskIds.add(task.getId());
            String workOrderProcessKey = taskKey(plan.workOrderId, plan.processId);
            firstTaskIdsByWorkOrderProcess.putIfAbsent(workOrderProcessKey, task.getId());
            lastTaskIdsByWorkOrderProcess.put(workOrderProcessKey, task.getId());

            MesProTaskScheduleExtDO ext = MesProTaskScheduleExtDO.builder()
                    .taskId(task.getId())
                    .scheduleOrderId(resolveScheduleOrderId(scheduleOrderByWorkOrderId, plan.workOrderId))
                    .scheduleOrderProcessId(resolveScheduleOrderProcessId(scheduleOrderProcessByWorkOrderProcess,
                            plan.workOrderId, plan.processId, plan.scheduleOrderProcessId))
                    .scheduleSource(SCHEDULE_SOURCE_AUTO)
                    .locked(Boolean.FALSE)
                    .generatedRequestId(requestId)
                    .riskStatus(RISK_STATUS_NONE)
                    .remark("AUTO")
                    .build();
            taskScheduleExtMapper.insert(ext);
        }

        List<MesProTaskDependencyDO> dependencies = new ArrayList<>();
        for (LinkPlan linkPlan : computation.linkPlans) {
            Long sourceTaskId = lastTaskIdsByWorkOrderProcess.get(taskKey(linkPlan.workOrderId, linkPlan.sourceProcessId));
            Long targetTaskId = firstTaskIdsByWorkOrderProcess.get(taskKey(linkPlan.workOrderId, linkPlan.targetProcessId));
            if (sourceTaskId == null || targetTaskId == null) {
                continue;
            }
            dependencies.add(MesProTaskDependencyDO.builder()
                    .sourceTaskId(sourceTaskId)
                    .targetTaskId(targetTaskId)
                    .sourceProcessId(linkPlan.sourceProcessId)
                    .targetProcessId(linkPlan.targetProcessId)
                    .dependencyType(DEPENDENCY_TYPE_FS)
                    .enabled(Boolean.TRUE)
                    .build());
        }
        if (CollUtil.isNotEmpty(dependencies)) {
            taskDependencyMapper.insertBatch(dependencies);
        }

        if (CollUtil.isNotEmpty(computation.issues)) {
            scheduleIssueMapper.insertBatch(computation.issues.stream()
                    .map(issue -> issue.toDO(null))
                    .toList());
        }

        syncQuantityScheduled(reqVO.getWorkOrderIds());
        syncScheduleOrderPlanFields(computation);
        List<ScheduleIssueDraft> edhrBatchCreationIssues = createEdhrBatchExecutionsAfterScheduleCompletion(computation);
        if (CollUtil.isNotEmpty(edhrBatchCreationIssues)) {
            computation.issues.addAll(edhrBatchCreationIssues);
            scheduleIssueMapper.insertBatch(edhrBatchCreationIssues.stream()
                    .map(issue -> issue.toDO(null))
                    .toList());
        }

        MesProAutoScheduleApplyRespVO respVO = new MesProAutoScheduleApplyRespVO();
        respVO.setApplied(Boolean.TRUE);
        respVO.setSummary(buildSummary(computation, computation.issues));
        respVO.setCreatedTaskIds(createdTaskIds);
        respVO.setDeletedTaskIds(deleteTaskIds);
        respVO.setPreservedTaskIds(computation.preservedTasks.stream().map(MesProTaskDO::getId).toList());
        respVO.setIssues(Collections.emptyList());
        insertScheduleApplyEventLogs(operationType, reqVO, computation, respVO, requestId);
        if (OPERATION_REPLAN_APPLY.equals(operationType)) {
            insertReplanExplanationSnapshot(reqVO, computation, respVO, requestId, replanTriggerSource);
        }
        return respVO;
    }

    private void prepareApplyReason(MesProAutoSchedulePreviewReqVO reqVO, String operationType) {
        if (OPERATION_REPLAN_APPLY.equals(operationType)) {
            normalizeOptionalApplyReason(reqVO);
            return;
        }
        validateRequiredApplyReason(reqVO);
    }

    private void validateRequiredApplyReason(MesProAutoSchedulePreviewReqVO reqVO) {
        if (StrUtil.isBlank(reqVO.getReason())) {
            throw exception(PRO_SCHEDULE_ORDER_REASON_REQUIRED);
        }
        reqVO.setReason(StrUtil.trim(reqVO.getReason()));
    }

    private void normalizeOptionalApplyReason(MesProAutoSchedulePreviewReqVO reqVO) {
        reqVO.setReason(StrUtil.emptyToNull(StrUtil.trim(reqVO.getReason())));
    }

    private String resolveShiftCodeForTask(MesProTaskDO task) {
        if (task == null || task.getStartTime() == null || task.getEndTime() == null) {
            return null;
        }
        int startHour = task.getStartTime().getHour();
        int endHour = task.getEndTime().getHour();
        if (startHour >= 20 || endHour <= 8 || task.getEndTime().toLocalDate().isAfter(task.getStartTime().toLocalDate())) {
            return "NIGHT";
        }
        return "DAY";
    }

    private List<ScheduleIssueDraft> createEdhrBatchExecutionsAfterScheduleCompletion(ScheduleComputation computation) {
        List<ScheduleIssueDraft> issues = new ArrayList<>();
        Map<Long, MesProWorkOrderDO> workOrderMap = computation.scheduleOrders.stream()
                .map(MesProScheduleOrderDO::getWorkOrderId)
                .filter(Objects::nonNull)
                .collect(Collectors.collectingAndThen(Collectors.toSet(), ids -> {
                    if (ids.isEmpty()) {
                        return Collections.<Long, MesProWorkOrderDO>emptyMap();
                    }
                    return workOrderService.getWorkOrderMap(ids);
                }));
        Set<Long> edhrEnabledRouteIds = computation.scheduleOrders.stream()
                .map(MesProScheduleOrderDO::getRouteId)
                .filter(Objects::nonNull)
                .distinct()
                .filter(this::hasEnabledEdhrBatchConfig)
                .collect(Collectors.toSet());
        for (MesProScheduleOrderDO scheduleOrder : computation.scheduleOrders) {
            if (computation.latestStartRejectedPlans.containsKey(scheduleOrder.getWorkOrderId())
                    || CollUtil.isEmpty(computation.finalSteps.get(scheduleOrder.getWorkOrderId()))
                    || !edhrEnabledRouteIds.contains(scheduleOrder.getRouteId())) {
                continue;
            }
            MesProWorkOrderDO workOrder = workOrderMap.get(scheduleOrder.getWorkOrderId());
            EdhrScheduleCompletionCreateCommand command = new EdhrScheduleCompletionCreateCommand()
                    .setScheduleOrderId(scheduleOrder.getId())
                    .setScheduleOrderCode(scheduleOrder.getCode())
                    .setWorkOrderId(scheduleOrder.getWorkOrderId())
                    .setBatchCode(workOrder == null ? null : workOrder.getBatchCode())
                    .setProductId(scheduleOrder.getProductId())
                    .setRouteId(scheduleOrder.getRouteId())
                    .setRemark("排产完成自动创建");
            List<String> missingItems = edhrBatchExecutionService.getScheduleCompletionMissingItems(command);
            if (CollUtil.isNotEmpty(missingItems)) {
                issues.add(ScheduleIssueDraft.warning(ISSUE_TYPE_EDHR_BATCH_CREATION,
                        scheduleOrder.getWorkOrderId(), null, null, null,
                        "eDHR 执行批次创建未完成：排产完成创建 eDHR 批次缺少前置条件："
                                + String.join("、", missingItems)));
                continue;
            }
            edhrBatchExecutionService.openOrCreateFromScheduleCompletion(command);
        }
        return issues;
    }

    private boolean hasEnabledEdhrBatchConfig(Long routeId) {
        String useType = MesProRouteFlowConfigTypeEnum.BATCH.getType();
        MesProRouteFlowConfigDO flowConfig = routeFlowConfigMapper.selectByRouteIdAndUseType(routeId, useType);
        if (!MesProRouteFlowContextMatcher.isEnabledFlowContext(flowConfig, routeId, useType)) {
            return false;
        }
        List<MesProRouteFlowProcessConfigDO> processConfigs = Optional.ofNullable(
                        routeFlowProcessConfigMapper.selectListByRouteIdAndUseType(routeId, useType))
                .orElse(Collections.emptyList())
                .stream()
                .filter(config -> MesProRouteFlowContextMatcher.isProcessConfigOwnedBy(
                        flowConfig, config, routeId, useType))
                .filter(config -> config.getId() != null && config.getRouteProcessId() != null)
                .toList();
        if (CollUtil.isEmpty(processConfigs)) {
            return false;
        }
        Map<Long, MesProRouteFlowProcessConfigDO> processConfigById = processConfigs.stream()
                .collect(Collectors.toMap(MesProRouteFlowProcessConfigDO::getId, item -> item,
                        (left, right) -> left, LinkedHashMap::new));
        List<Long> routeProcessIds = processConfigs.stream()
                .map(MesProRouteFlowProcessConfigDO::getRouteProcessId)
                .distinct()
                .toList();
        return Optional.ofNullable(routeFlowProcessBatchRecordMapper.selectListByRouteProcessIdsAndUseType(
                        routeProcessIds, useType))
                .orElse(Collections.emptyList())
                .stream()
                .filter(record -> StrUtil.isNotBlank(record.getBatchRecordReportId()))
                .filter(record -> record.getReportSort() != null && record.getReportSort() > 0)
                .anyMatch(record -> isOwnedBatchRecordConfig(record, processConfigById.get(record.getRouteFlowProcessConfigId()), useType));
    }

    private boolean isOwnedBatchRecordConfig(MesProRouteFlowProcessBatchRecordDO record,
                                             MesProRouteFlowProcessConfigDO processConfig,
                                             String useType) {
        return record != null && processConfig != null
                && Objects.equals(useType, record.getUseType())
                && Objects.equals(useType, processConfig.getUseType())
                && Objects.equals(record.getRouteFlowProcessConfigId(), processConfig.getId())
                && Objects.equals(record.getRouteId(), processConfig.getRouteId())
                && Objects.equals(record.getRouteProcessId(), processConfig.getRouteProcessId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProAutoScheduleApplyRespVO replanApply(MesProAutoScheduleReplanReqVO reqVO) {
        return applyInternal(reqVO, OPERATION_REPLAN_APPLY, REPLAN_TRIGGER_MANUAL);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProAutoScheduleApplyRespVO replanApplyAfterApproval(MesProAutoScheduleReplanReqVO reqVO) {
        return applyInternal(reqVO, OPERATION_REPLAN_APPLY, REPLAN_TRIGGER_MANUAL);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProAutoScheduleApplyRespVO replanApplyForNightly(MesProAutoScheduleReplanReqVO reqVO) {
        return applyInternal(reqVO, OPERATION_REPLAN_APPLY, REPLAN_TRIGGER_NIGHTLY);
    }

    @Override
    public MesProReplanExplanationRespVO getLatestReplanExplanation() {
        MesProReplanExplanationSnapshotDO snapshot = replanExplanationSnapshotMapper.selectLatest();
        if (snapshot == null) {
            MesProReplanExplanationRespVO response = new MesProReplanExplanationRespVO();
            response.setHasData(Boolean.FALSE);
            return response;
        }
        MesProReplanExplanationRespVO response = JsonUtils.parseObject(
                snapshot.getSnapshotJson(), MesProReplanExplanationRespVO.class);
        if (response == null) {
            throw new IllegalStateException("最近一次重排说明快照无法解析，snapshotId=" + snapshot.getId());
        }
        return response;
    }

    private void insertReplanExplanationSnapshot(MesProAutoSchedulePreviewReqVO reqVO,
                                                 ScheduleComputation computation,
                                                 MesProAutoScheduleApplyRespVO applyRespVO,
                                                 String requestId,
                                                 String triggerSource) {
        if (!REPLAN_TRIGGER_MANUAL.equals(triggerSource) && !REPLAN_TRIGGER_NIGHTLY.equals(triggerSource)) {
            throw new IllegalStateException("重排说明缺少有效触发来源");
        }
        LocalDateTime appliedAt = LocalDateTime.now();
        Long operatorId = SecurityFrameworkUtils.getLoginUserId();
        String operatorName = REPLAN_TRIGGER_NIGHTLY.equals(triggerSource)
                ? "系统"
                : SecurityFrameworkUtils.getLoginUserNickname();
        MesProReplanExplanationRespVO response = buildReplanExplanationResponse(
                reqVO, computation, applyRespVO, requestId, triggerSource, operatorId, operatorName, appliedAt);
        replanExplanationSnapshotMapper.insert(MesProReplanExplanationSnapshotDO.builder()
                .requestId(requestId)
                .triggerSource(triggerSource)
                .capacityMode(reqVO.getRuntimeCapacityBasis())
                .reason(reqVO.getReason())
                .operatorId(operatorId)
                .operatorName(operatorName)
                .requestStartTime(computation.requestStartTime)
                .appliedAt(appliedAt)
                .snapshotJson(JsonUtils.toJsonString(response))
                .build());
    }

    private MesProReplanExplanationRespVO buildReplanExplanationResponse(
            MesProAutoSchedulePreviewReqVO reqVO,
            ScheduleComputation computation,
            MesProAutoScheduleApplyRespVO applyRespVO,
            String requestId,
            String triggerSource,
            Long operatorId,
            String operatorName,
            LocalDateTime appliedAt) {
        MesProReplanExplanationRespVO response = new MesProReplanExplanationRespVO();
        response.setHasData(Boolean.TRUE);
        response.setRequestId(requestId);
        response.setTriggerSource(triggerSource);
        response.setCapacityMode(reqVO.getRuntimeCapacityBasis());
        response.setReason(reqVO.getReason());
        response.setOperatorId(operatorId);
        response.setOperatorName(operatorName);
        response.setRequestStartTime(computation.requestStartTime);
        response.setAppliedAt(appliedAt);
        List<MesProReplanExplanationRespVO.MaterialItem> materials = buildExplanationMaterials(computation);
        response.setMaterials(materials);
        response.setOrders(buildExplanationOrders(computation));
        response.setWorkOrders(buildExplanationWorkOrders(computation));
        List<MesProAutoScheduleProtectedTaskRespVO> protectedTasks = buildProtectedTaskRespList(computation);
        response.setProtectedTasks(protectedTasks);
        response.setProtectionSummary(buildProtectionSummary(protectedTasks));
        response.setIssues(buildIssueRespList(computation.issues.stream()
                .map(issue -> issue.toDO(null))
                .toList()));
        response.setSummary(buildExplanationSummary(computation, applyRespVO, materials));
        return response;
    }

    private MesProReplanExplanationRespVO.Summary buildExplanationSummary(
            ScheduleComputation computation,
            MesProAutoScheduleApplyRespVO applyRespVO,
            List<MesProReplanExplanationRespVO.MaterialItem> materials) {
        MesProReplanExplanationRespVO.Summary summary = new MesProReplanExplanationRespVO.Summary();
        summary.setScheduleOrderCount(computation.scheduleOrders.size());
        summary.setWorkOrderCount(computation.workOrders.size());
        summary.setRouteCount((int) computation.scheduleOrders.stream()
                .map(MesProScheduleOrderDO::getRouteId)
                .filter(Objects::nonNull)
                .distinct()
                .count());
        summary.setProcessCount(computation.routeProcessesByWorkOrderId.values().stream()
                .mapToInt(List::size)
                .sum());
        summary.setGeneratedTaskCount(CollUtil.size(applyRespVO.getCreatedTaskIds()));
        summary.setDeletedTaskCount(CollUtil.size(applyRespVO.getDeletedTaskIds()));
        summary.setPreservedTaskCount(CollUtil.size(applyRespVO.getPreservedTaskIds()));
        summary.setBlockingIssueCount((int) computation.issues.stream()
                .filter(issue -> ISSUE_SEVERITY_BLOCKING.equals(issue.severity))
                .count());
        summary.setWarningIssueCount((int) computation.issues.stream()
                .filter(issue -> ISSUE_SEVERITY_WARNING.equals(issue.severity))
                .count());
        summary.setShortageCount((int) materials.stream()
                .filter(material -> material.getShortageQty() != null
                        && material.getShortageQty().compareTo(BigDecimal.ZERO) > 0)
                .count());
        MesProAutoScheduleSummaryRespVO applySummary = applyRespVO.getSummary();
        summary.setStartTime(applySummary == null ? null : applySummary.getStartTime());
        summary.setEndTime(applySummary == null ? null : applySummary.getEndTime());
        return summary;
    }

    private List<MesProReplanExplanationRespVO.OrderItem> buildExplanationOrders(ScheduleComputation computation) {
        List<MesProReplanExplanationRespVO.OrderItem> result = new ArrayList<>();
        int rank = 1;
        for (MesProScheduleOrderDO scheduleOrder : computation.scheduleOrders) {
            MesProWorkOrderDO workOrder = computation.workOrderMap.get(scheduleOrder.getWorkOrderId());
            MesMdItemDO product = computation.itemMap.get(scheduleOrder.getProductId());
            MesProRouteDO route = computation.routeMap.get(scheduleOrder.getRouteId());
            MesProReplanExplanationRespVO.OrderItem item = new MesProReplanExplanationRespVO.OrderItem();
            item.setRank(rank++);
            item.setScheduleOrderId(scheduleOrder.getId());
            item.setScheduleOrderCode(scheduleOrder.getCode());
            item.setWorkOrderId(scheduleOrder.getWorkOrderId());
            item.setWorkOrderCode(workOrder == null ? scheduleOrder.getErpWorkOrderCode() : workOrder.getCode());
            item.setProductId(scheduleOrder.getProductId());
            item.setProductCode(product == null ? null : product.getCode());
            item.setProductName(product == null ? null : product.getName());
            item.setQuantity(scheduleOrder.getQuantity());
            item.setPromiseDate(scheduleOrder.getPromiseDate());
            item.setPriorityNo(scheduleOrder.getPriorityNo());
            item.setRouteId(scheduleOrder.getRouteId());
            item.setRouteCode(route == null ? null : route.getCode());
            item.setRouteName(route == null ? null : route.getName());
            item.setProcessCount(computation.routeProcessesByWorkOrderId
                    .getOrDefault(scheduleOrder.getWorkOrderId(), Collections.emptyList()).size());
            result.add(item);
        }
        return result;
    }

    private List<MesProReplanExplanationRespVO.WorkOrderItem> buildExplanationWorkOrders(
            ScheduleComputation computation) {
        return computation.workOrderAnalyses.stream().map(analysis -> {
            MesProReplanExplanationRespVO.WorkOrderItem item = new MesProReplanExplanationRespVO.WorkOrderItem();
            item.setWorkOrderId(analysis.getWorkOrderId());
            item.setWorkOrderCode(analysis.getWorkOrderCode());
            item.setProductId(analysis.getProductId());
            item.setProductCode(analysis.getProductCode());
            item.setProductName(analysis.getProductName());
            item.setQuantity(analysis.getQuantity());
            item.setRouteId(analysis.getLineId());
            item.setRouteCode(analysis.getLineCode());
            item.setRouteName(analysis.getLineName());
            item.setStartTime(analysis.getStartTime());
            item.setEndTime(analysis.getEndTime());
            item.setBottleneckProcessId(analysis.getBottleneckProcessId());
            item.setBottleneckProcessName(analysis.getBottleneckProcessName());
            item.setBottleneckHourlyCapacity(analysis.getBottleneckHourlyCapacity());
            item.setProcesses(analysis.getProcesses().stream().map(process -> {
                MesProReplanExplanationRespVO.ProcessItem processItem =
                        new MesProReplanExplanationRespVO.ProcessItem();
                processItem.setProcessId(process.getProcessId());
                processItem.setProcessName(process.getProcessName());
                processItem.setProcessSort(process.getProcessSort());
                processItem.setScheduledQuantity(process.getScheduledQuantity());
                processItem.setCapacitySource(process.getCapacitySource());
                processItem.setShiftNames(resolveProcessShiftNames(
                        computation, analysis.getWorkOrderId(), process.getProcessId()));
                processItem.setWorkstationCount(process.getWorkstationCount());
                processItem.setWorkstationNames(process.getWorkstationNames());
                processItem.setMachineCount(process.getMachineCount());
                processItem.setConfiguredWorkerCount(process.getConfiguredWorkerCount());
                processItem.setCurrentWorkerCount(process.getCurrentWorkerCount());
                processItem.setEffectiveHourlyCapacity(process.getEffectiveHourlyCapacity());
                processItem.setPlannedDurationMinutes(process.getPlannedDurationMinutes());
                processItem.setStartTime(process.getStartTime());
                processItem.setEndTime(process.getEndTime());
                processItem.setBottleneck(process.getBottleneck());
                return processItem;
            }).toList());
            return item;
        }).toList();
    }

    private List<String> resolveProcessShiftNames(ScheduleComputation computation, Long workOrderId, Long processId) {
        return computation.finalSteps.getOrDefault(workOrderId, Collections.emptyList()).stream()
                .filter(step -> ObjUtil.equal(step.processId, processId))
                .map(step -> resolveShiftDisplayName(step.startTime, step.endTime))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private String resolveShiftDisplayName(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null) {
            return null;
        }
        if (startTime.getHour() >= 20 || endTime.getHour() <= 8
                || endTime.toLocalDate().isAfter(startTime.toLocalDate())) {
            return "夜班";
        }
        return "白班";
    }

    private List<MesProReplanExplanationRespVO.MaterialItem> buildExplanationMaterials(
            ScheduleComputation computation) {
        Map<Long, BigDecimal> requiredByItemId = new LinkedHashMap<>();
        computation.materialDemandByWorkOrderId.values().forEach(demandByItemId ->
                demandByItemId.forEach((itemId, requiredQty) ->
                        requiredByItemId.merge(itemId, requiredQty, BigDecimal::add)));
        return requiredByItemId.entrySet().stream().map(entry -> {
            MesMdItemDO material = computation.itemMap.get(entry.getKey());
            if (material == null) {
                throw new IllegalStateException("重排说明物料主数据不存在，materialId=" + entry.getKey());
            }
            BigDecimal availableQty = computation.availableStockByItemId
                    .getOrDefault(entry.getKey(), BigDecimal.ZERO);
            BigDecimal shortageQty = entry.getValue().subtract(availableQty).max(BigDecimal.ZERO);
            MesProReplanExplanationRespVO.MaterialItem item =
                    new MesProReplanExplanationRespVO.MaterialItem();
            item.setMaterialId(entry.getKey());
            item.setMaterialCode(material.getCode());
            item.setMaterialName(material.getName());
            item.setRequiredQty(entry.getValue());
            item.setAvailableQty(availableQty);
            item.setShortageQty(shortageQty);
            item.setOrderContributions(buildMaterialContributions(computation, entry.getKey()));
            return item;
        }).toList();
    }

    private List<MesProReplanExplanationRespVO.MaterialContribution> buildMaterialContributions(
            ScheduleComputation computation, Long materialId) {
        List<MesProReplanExplanationRespVO.MaterialContribution> result = new ArrayList<>();
        for (MesProWorkOrderDO workOrder : computation.workOrders) {
            BigDecimal requiredQty = computation.materialDemandByWorkOrderId
                    .getOrDefault(workOrder.getId(), Collections.emptyMap())
                    .get(materialId);
            if (requiredQty == null) {
                continue;
            }
            MesProScheduleOrderDO scheduleOrder = findScheduleOrderByWorkOrderId(computation, workOrder.getId());
            MesProReplanExplanationRespVO.MaterialContribution contribution =
                    new MesProReplanExplanationRespVO.MaterialContribution();
            contribution.setScheduleOrderId(scheduleOrder == null ? null : scheduleOrder.getId());
            contribution.setScheduleOrderCode(scheduleOrder == null ? null : scheduleOrder.getCode());
            contribution.setWorkOrderId(workOrder.getId());
            contribution.setWorkOrderCode(workOrder.getCode());
            contribution.setRequiredQty(requiredQty);
            result.add(contribution);
        }
        return result;
    }

    private MesProReplanExplanationRespVO.ProtectionSummary buildProtectionSummary(
            List<MesProAutoScheduleProtectedTaskRespVO> protectedTasks) {
        MesProReplanExplanationRespVO.ProtectionSummary summary =
                new MesProReplanExplanationRespVO.ProtectionSummary();
        summary.setTotalCount(protectedTasks.size());
        summary.setFeedbackCount(countProtectionReason(protectedTasks, "FEEDBACK"));
        summary.setInProgressCount(countProtectionReason(protectedTasks, "IN_PROGRESS"));
        summary.setFinishedCount(countProtectionReason(protectedTasks, "FINISHED"));
        summary.setLockedCount(countProtectionReason(protectedTasks, "LOCKED"));
        summary.setManualCount(countProtectionReason(protectedTasks, "MANUAL"));
        summary.setOtherCount(protectedTasks.size() - summary.getFeedbackCount() - summary.getInProgressCount()
                - summary.getFinishedCount() - summary.getLockedCount() - summary.getManualCount());
        return summary;
    }

    private int countProtectionReason(List<MesProAutoScheduleProtectedTaskRespVO> protectedTasks, String reason) {
        return (int) protectedTasks.stream()
                .filter(task -> reason.equals(task.getProtectionReason()))
                .count();
    }

    private void insertScheduleApplyEventLogs(String operationType, MesProAutoSchedulePreviewReqVO reqVO,
                                              ScheduleComputation computation,
                                              MesProAutoScheduleApplyRespVO respVO,
                                              String requestId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("operationType", operationType);
        payload.put("requestId", requestId);
        payload.put("scheduleOrderIds", reqVO.getScheduleOrderIds());
        payload.put("workOrderIds", reqVO.getWorkOrderIds());
        payload.put("capacityMode", reqVO.getRuntimeCapacityBasis());
        payload.put("reason", reqVO.getReason());
        payload.put("createdTaskIds", respVO.getCreatedTaskIds());
        payload.put("deletedTaskIds", respVO.getDeletedTaskIds());
        payload.put("preservedTaskIds", respVO.getPreservedTaskIds());
        payload.put("issueCount", computation.issues == null ? 0 : computation.issues.size());
        payload.put("summary", respVO.getSummary());
        String afterSnapshotJson = JsonUtils.toJsonString(payload);
        for (MesProScheduleOrderDO scheduleOrder : computation.scheduleOrders) {
            scheduleOrderOperationLogMapper.insert(MesProScheduleOrderOperationLogDO.builder()
                    .scheduleOrderId(scheduleOrder.getId())
                    .scheduleOrderCode(scheduleOrder.getCode())
                    .operationType(operationType)
                    .beforeSnapshotJson(JsonUtils.toJsonString(scheduleOrder))
                    .afterSnapshotJson(afterSnapshotJson)
                    .reason(reqVO.getReason())
                    .operatorId(SecurityFrameworkUtils.getLoginUserId())
                    .operatorName(SecurityFrameworkUtils.getLoginUserNickname())
                    .build());
        }
    }

    @Override
    public List<MesProAutoScheduleIssueRespVO> getIssues(MesProAutoScheduleIssueQueryReqVO reqVO) {
        List<MesProScheduleIssueDO> issues = scheduleIssueMapper.selectList(
                reqVO.getWorkOrderId(), reqVO.getTaskId(), reqVO.getIssueType(), reqVO.getSeverity());
        return buildIssueRespList(issues);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createIssue(MesProAutoScheduleIssueCreateReqVO reqVO) {
        MesProScheduleIssueDO issue = MesProScheduleIssueDO.builder()
                .issueType(reqVO.getIssueType())
                .severity(reqVO.getSeverity())
                .workOrderId(reqVO.getWorkOrderId())
                .taskId(reqVO.getTaskId())
                .processId(reqVO.getProcessId())
                .workstationId(reqVO.getWorkstationId())
                .calendarDate(reqVO.getOccurredAt())
                .message(reqVO.getMessage())
                .resolved(Boolean.FALSE)
                .status(ISSUE_STATUS_OPEN)
                .sourceType(reqVO.getSourceType())
                .sourceId(reqVO.getSourceId())
                .build();
        scheduleIssueMapper.insert(issue);
        return issue.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long cancelNightShift(@Valid MesProAutoScheduleCancelNightShiftReqVO reqVO) {
        MesProTaskDO task = taskMapper.selectById(reqVO.getTaskId());
        if (task == null) {
            throw new IllegalStateException("night shift task not found, id=" + reqVO.getTaskId());
        }
        if (!"NIGHT".equals(resolveShiftCodeForTask(task))) {
            throw new IllegalStateException("task is not a night shift task");
        }

        taskDependencyMapper.deleteByTaskIds(List.of(task.getId()));
        scheduleIssueMapper.deleteByTaskIds(List.of(task.getId()));
        taskScheduleExtMapper.deleteByTaskIds(List.of(task.getId()));
        taskMapper.deleteById(task.getId());

        MesProScheduleIssueDO issue = MesProScheduleIssueDO.builder()
                .issueType(ISSUE_TYPE_MANUAL_NIGHT_SHIFT_CANCEL)
                .severity(ISSUE_SEVERITY_WARNING)
                .workOrderId(task.getWorkOrderId())
                .taskId(task.getId())
                .processId(task.getProcessId())
                .workstationId(task.getWorkstationId())
                .calendarDate(task.getStartTime())
                .message(reqVO.getReason())
                .resolved(Boolean.TRUE)
                .status(ISSUE_STATUS_RESOLVED)
                .sourceType(SOURCE_TYPE_NIGHT_SHIFT_CANCEL)
                .sourceId(task.getId())
                .resolutionReason(reqVO.getReason())
                .resolvedBy(SecurityFrameworkUtils.getLoginUserId())
                .resolvedAt(LocalDateTime.now())
                .build();
        scheduleIssueMapper.insert(issue);
        return issue.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolveIssue(MesProAutoScheduleIssueResolveReqVO reqVO) {
        MesProScheduleIssueDO existing = scheduleIssueMapper.selectById(reqVO.getId());
        if (existing == null) {
            throw new IllegalStateException("????????id=" + reqVO.getId());
        }
        MesProScheduleIssueDO updateObj = new MesProScheduleIssueDO();
        updateObj.setId(reqVO.getId());
        updateObj.setResolved(Boolean.TRUE);
        updateObj.setStatus(ISSUE_STATUS_RESOLVED);
        updateObj.setResolutionReason(reqVO.getResolutionReason());
        updateObj.setResolvedBy(SecurityFrameworkUtils.getLoginUserId());
        updateObj.setResolvedAt(LocalDateTime.now());
        scheduleIssueMapper.updateById(updateObj);
    }

    @Override
    public List<GanttLinkRespVO> getDependencies(List<Long> workOrderIds, List<Long> taskIds) {
        Set<Long> resolvedTaskIds = new LinkedHashSet<>();
        if (CollUtil.isNotEmpty(taskIds)) {
            resolvedTaskIds.addAll(taskIds);
        }
        if (CollUtil.isNotEmpty(workOrderIds)) {
            resolvedTaskIds.addAll(taskMapper.selectListByWorkOrderIds(workOrderIds).stream()
                    .map(MesProTaskDO::getId)
                    .toList());
        }
        if (resolvedTaskIds.isEmpty()) {
            return Collections.emptyList();
        }
        return taskDependencyMapper.selectListByTaskIds(resolvedTaskIds).stream()
                .map(this::toGanttLink)
                .toList();
    }

    private void validateNoFrozenWorkOrders(Collection<Long> workOrderIds) {
        if (CollUtil.isEmpty(workOrderIds)) {
            return;
        }
        List<MesProWorkOrderDO> workOrders = workOrderService.getWorkOrderList(workOrderIds);
        if (workOrders.stream().anyMatch(workOrder -> Boolean.TRUE.equals(workOrder.getTemporaryFrozen()))) {
            throw exception(PRO_AUTO_SCHEDULE_FROZEN_WORK_ORDER);
        }
    }

    private void resolveScheduleOrderScope(ScheduleComputation computation, MesProAutoSchedulePreviewReqVO reqVO,
                                           boolean persistRouteConfigSnapshot) {
        List<MesProScheduleOrderDO> scheduleOrders;
        if (CollUtil.isNotEmpty(reqVO.getScheduleOrderIds())) {
            List<Long> requestedIds = reqVO.getScheduleOrderIds().stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
            List<MesProScheduleOrderDO> requestedOrders = scheduleOrderMapper.selectByIds(requestedIds);
            scheduleOrders = scheduleOrderMapper.selectAutoSchedulableByIds(requestedIds);
            validateRequestedScheduleOrderScope(requestedIds, requestedOrders, scheduleOrders);
        } else {
            scheduleOrders = Collections.emptyList();
        }
        if (CollUtil.isEmpty(scheduleOrders)) {
            computation.scheduleOrders = Collections.emptyList();
            computation.scheduleOrderMap = Collections.emptyMap();
            computation.scheduleOrderProcessesByOrderId = Collections.emptyMap();
            return;
        }
        Map<Long, MesProScheduleOrderDO> scheduleOrderMap = new LinkedHashMap<>();
        for (MesProScheduleOrderDO scheduleOrder : scheduleOrders) {
            if (scheduleOrder.getWorkOrderId() == null) {
                continue;
            }
            scheduleOrderMap.putIfAbsent(scheduleOrder.getId(), scheduleOrder);
        }
        Map<Long, List<MesProScheduleOrderProcessDO>> processMap = new LinkedHashMap<>();
        for (MesProScheduleOrderDO scheduleOrder : scheduleOrderMap.values()) {
            processMap.put(scheduleOrder.getId(), refreshScheduleOrderProcessesFromRouteConfig(scheduleOrder,
                    scheduleOrderProcessMapper.selectListByScheduleOrderId(scheduleOrder.getId()),
                    persistRouteConfigSnapshot));
        }
        computation.scheduleOrders = scheduleOrderMap.values().stream()
                .sorted(scheduleOrderComparator(processMap))
                .toList();
        computation.scheduleOrderMap = computation.scheduleOrders.stream()
                .collect(Collectors.toMap(MesProScheduleOrderDO::getId, order -> order));
        Set<Long> workOrderIds = computation.scheduleOrders.stream()
                .map(MesProScheduleOrderDO::getWorkOrderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        reqVO.setWorkOrderIds(new ArrayList<>(workOrderIds));
        computation.scheduleOrderProcessesByOrderId = processMap;
    }

    private List<MesProScheduleOrderProcessDO> refreshScheduleOrderProcessesFromRouteConfig(
            MesProScheduleOrderDO scheduleOrder, List<MesProScheduleOrderProcessDO> processes,
            boolean persistRouteConfigSnapshot) {
        if (scheduleOrder == null || CollUtil.isEmpty(processes)) {
            return processes;
        }
        Long routeVersionId = resolveScheduleOrderRouteVersionId(scheduleOrder);
        if (routeVersionId == null) {
            return processes;
        }
        normalizeScheduleOrderProcessIdentities(scheduleOrder, processes, persistRouteConfigSnapshot);
        List<MesProRouteScheduleConfigDO> configs = routeScheduleConfigMapper.selectListByRouteVersionId(routeVersionId);
        if (CollUtil.isEmpty(configs)) {
            return processes;
        }
        Map<Long, MesProRouteScheduleConfigDO> configByRouteProcessId = configs.stream()
                .filter(config -> config.getRouteProcessId() != null)
                .collect(Collectors.toMap(config -> routeProcessService.resolveFrozenRouteProcess(
                                config.getRouteProcessId(), scheduleOrder.getRouteId(), null).getId(),
                        config -> config, (left, right) -> left));
        if (configByRouteProcessId.isEmpty()) {
            return processes;
        }
        for (MesProScheduleOrderProcessDO process : processes) {
            if (process == null || process.getRouteProcessId() == null) {
                continue;
            }
            MesProRouteScheduleConfigDO config = configByRouteProcessId.get(process.getRouteProcessId());
            if (config == null) {
                continue;
            }
            boolean changed = isRouteScheduleSnapshotChanged(process, config);
            process.setRouteScheduleConfigId(config.getId());
            process.setCapacityMode(config.getCapacityMode());
            process.setHourlyCapacityTotal(config.getHourlyCapacity());
            process.setInfiniteDurationQuantityFactor(config.getInfiniteDurationQuantityFactor());
            process.setInfiniteDurationBaseMinutes(config.getInfiniteDurationBaseMinutes());
            process.setNightShiftEnabled(Boolean.TRUE.equals(config.getNightShiftEnabled()));
            process.setCalendarRuleId(config.getCalendarRuleId());
            if (persistRouteConfigSnapshot && changed) {
                persistRouteScheduleConfigSnapshot(process);
            }
        }
        return processes;
    }

    private void normalizeScheduleOrderProcessIdentities(MesProScheduleOrderDO scheduleOrder,
                                                         List<MesProScheduleOrderProcessDO> processes,
                                                         boolean persistIdentitySnapshot) {
        if (scheduleOrder.getRouteId() == null) {
            return;
        }
        Map<Long, Long> currentRouteProcessIdBySnapshotId = new LinkedHashMap<>();
        Set<Long> changedProcessIds = new LinkedHashSet<>();
        for (MesProScheduleOrderProcessDO process : processes) {
            if (process == null || process.getRouteProcessId() == null || Boolean.FALSE.equals(process.getEnabled())) {
                continue;
            }
            Long snapshotRouteProcessId = process.getRouteProcessId();
            MesProRouteProcessDO frozenRouteProcess = routeProcessService.resolveFrozenRouteProcess(
                    snapshotRouteProcessId, scheduleOrder.getRouteId(), null);
            currentRouteProcessIdBySnapshotId.put(snapshotRouteProcessId, frozenRouteProcess.getId());
            boolean routeProcessChanged = !Objects.equals(snapshotRouteProcessId, frozenRouteProcess.getId());
            boolean processChanged = !Objects.equals(process.getProcessId(), frozenRouteProcess.getProcessId());
            if (routeProcessChanged || (processChanged && !hasRemainingQuantity(process))) {
                process.setRouteProcessId(frozenRouteProcess.getId());
                process.setProcessId(frozenRouteProcess.getProcessId());
                changedProcessIds.add(process.getId());
            }
        }
        for (MesProScheduleOrderProcessDO process : processes) {
            if (process == null || process.getPredecessorRouteProcessId() == null || Boolean.FALSE.equals(process.getEnabled())) {
                continue;
            }
            Long snapshotPredecessorId = process.getPredecessorRouteProcessId();
            Long currentPredecessorId = currentRouteProcessIdBySnapshotId.computeIfAbsent(
                    snapshotPredecessorId,
                    id -> routeProcessService.resolveFrozenRouteProcess(
                            id, scheduleOrder.getRouteId(), null).getId());
            if (!Objects.equals(snapshotPredecessorId, currentPredecessorId)) {
                process.setPredecessorRouteProcessId(currentPredecessorId);
                changedProcessIds.add(process.getId());
            }
        }
        if (persistIdentitySnapshot) {
            processes.stream()
                    .filter(process -> process != null && changedProcessIds.contains(process.getId()))
                    .forEach(this::persistRouteProcessIdentitySnapshot);
        }
    }

    private void persistRouteProcessIdentitySnapshot(MesProScheduleOrderProcessDO process) {
        MesProScheduleOrderProcessDO updateObj = new MesProScheduleOrderProcessDO();
        updateObj.setId(process.getId());
        updateObj.setRouteProcessId(process.getRouteProcessId());
        updateObj.setPredecessorRouteProcessId(process.getPredecessorRouteProcessId());
        updateObj.setProcessId(process.getProcessId());
        scheduleOrderProcessMapper.updateById(updateObj);
    }

    private boolean isRouteScheduleSnapshotChanged(MesProScheduleOrderProcessDO process,
                                                   MesProRouteScheduleConfigDO config) {
        return !Objects.equals(process.getRouteScheduleConfigId(), config.getId())
                || !Objects.equals(process.getCapacityMode(), config.getCapacityMode())
                || !Objects.equals(process.getHourlyCapacityTotal(), config.getHourlyCapacity())
                || !Objects.equals(process.getInfiniteDurationQuantityFactor(), config.getInfiniteDurationQuantityFactor())
                || !Objects.equals(process.getInfiniteDurationBaseMinutes(), config.getInfiniteDurationBaseMinutes())
                || !Objects.equals(process.getNightShiftEnabled(), Boolean.TRUE.equals(config.getNightShiftEnabled()))
                || !Objects.equals(process.getCalendarRuleId(), config.getCalendarRuleId());
    }

    private void persistRouteScheduleConfigSnapshot(MesProScheduleOrderProcessDO process) {
        MesProScheduleOrderProcessDO updateObj = new MesProScheduleOrderProcessDO();
        updateObj.setId(process.getId());
        updateObj.setRouteScheduleConfigId(process.getRouteScheduleConfigId());
        updateObj.setCapacityMode(process.getCapacityMode());
        updateObj.setHourlyCapacityTotal(process.getHourlyCapacityTotal());
        updateObj.setInfiniteDurationQuantityFactor(process.getInfiniteDurationQuantityFactor());
        updateObj.setInfiniteDurationBaseMinutes(process.getInfiniteDurationBaseMinutes());
        updateObj.setNightShiftEnabled(process.getNightShiftEnabled());
        updateObj.setCalendarRuleId(process.getCalendarRuleId());
        scheduleOrderProcessMapper.updateById(updateObj);
    }

    private Long resolveScheduleOrderRouteVersionId(MesProScheduleOrderDO scheduleOrder) {
        if (scheduleOrder.getRouteVersionId() != null) {
            return scheduleOrder.getRouteVersionId();
        }
        throw exception(PRO_AUTO_SCHEDULE_ROUTE_VERSION_REQUIRED, scheduleOrder.getId());
    }

    private void validateRequestedScheduleOrderScope(List<Long> requestedIds,
                                                     List<MesProScheduleOrderDO> requestedOrders,
                                                     List<MesProScheduleOrderDO> schedulableOrders) {
        if (CollUtil.isEmpty(requestedIds)) {
            return;
        }
        Map<Long, MesProScheduleOrderDO> requestedMap = Optional.ofNullable(requestedOrders)
                .orElse(Collections.emptyList())
                .stream()
                .filter(order -> order.getId() != null)
                .collect(Collectors.toMap(MesProScheduleOrderDO::getId, order -> order, (left, right) -> left));
        Set<Long> schedulableIds = Optional.ofNullable(schedulableOrders)
                .orElse(Collections.emptyList())
                .stream()
                .filter(order -> !isTerminalScheduleOrder(order))
                .map(MesProScheduleOrderDO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<String> blockedOrders = requestedIds.stream()
                .filter(id -> !schedulableIds.contains(id))
                .map(id -> describeBlockedScheduleOrder(id, requestedMap.get(id)))
                .toList();
        if (CollUtil.isNotEmpty(blockedOrders)) {
            throw exception(PRO_AUTO_SCHEDULE_ORDER_NOT_SCHEDULABLE, String.join("；", blockedOrders));
        }
    }

    private String describeBlockedScheduleOrder(Long id, MesProScheduleOrderDO order) {
        if (order == null) {
            return "ID=" + id + "（不存在或已删除）";
        }
        List<String> reasons = new ArrayList<>();
        if (Boolean.TRUE.equals(order.getFrozen())) {
            reasons.add("已冻结");
        }
        if (Boolean.FALSE.equals(order.getAutoSchedulable())) {
            reasons.add("不可自动排产");
        }
        String statusName = resolveScheduleOrderStatusName(order.getStatus());
        if (StrUtil.isNotBlank(statusName)) {
            reasons.add(statusName);
        }
        if (CollUtil.isEmpty(reasons)) {
            reasons.add("不满足自动排产筛选条件");
        }
        String code = StrUtil.blankToDefault(order.getCode(), "ID=" + id);
        return code + "（" + String.join("、", reasons) + "）";
    }

    private boolean isTerminalScheduleOrder(MesProScheduleOrderDO order) {
        if (order == null) {
            return false;
        }
        return ObjUtil.equal(order.getStatus(), MesProScheduleOrderStatusEnum.FINISHED.getStatus())
                || ObjUtil.equal(order.getStatus(), MesProScheduleOrderStatusEnum.CANCELED.getStatus());
    }

    private String resolveScheduleOrderStatusName(Integer status) {
        if (ObjUtil.equal(status, MesProScheduleOrderStatusEnum.FINISHED.getStatus())) {
            return "已完成";
        }
        if (ObjUtil.equal(status, MesProScheduleOrderStatusEnum.CANCELED.getStatus())) {
            return "已取消";
        }
        return null;
    }

    private ScheduleComputation computeSchedule(MesProAutoSchedulePreviewReqVO reqVO,
                                                boolean persistRouteConfigSnapshot) {
        if (CollUtil.isEmpty(reqVO.getScheduleOrderIds())) {
            throw exception(PRO_AUTO_SCHEDULE_SCOPE_EMPTY);
        }

        ScheduleComputation computation = new ScheduleComputation();
        computation.replanMode = reqVO instanceof MesProAutoScheduleReplanReqVO;
        computation.capacityMode = normalizeCapacityMode(reqVO.getRuntimeCapacityBasis());
        computation.requestStartTime = normalizeRequestStartTime(reqVO.getStartTime(), computation.replanMode);
        computation.preserveManualLockedTasks = scheduleDefaultCompatibilityPolicy
                .businessDefaultPreserveManualLockedTasks(reqVO.getPreserveManualLockedTasks());
        resolveScheduleOrderScope(computation, reqVO, persistRouteConfigSnapshot);
        if (CollUtil.isEmpty(computation.scheduleOrders)) {
            throw exception(PRO_AUTO_SCHEDULE_SCOPE_EMPTY);
        }
        computation.workOrders = orderWorkOrdersByScheduleOrder(
                workOrderService.getWorkOrderList(reqVO.getWorkOrderIds()), computation.scheduleOrders);
        if (CollUtil.isEmpty(computation.workOrders)) {
            throw exception(PRO_AUTO_SCHEDULE_SCOPE_EMPTY);
        }
        if (computation.workOrders.stream().anyMatch(workOrder -> Boolean.TRUE.equals(workOrder.getTemporaryFrozen()))) {
            throw exception(PRO_AUTO_SCHEDULE_FROZEN_WORK_ORDER);
        }
        computation.workOrderMap = computation.workOrders.stream()
                .collect(Collectors.toMap(MesProWorkOrderDO::getId, workOrder -> workOrder));

        collectRouteContexts(computation);
        collectMasterData(computation);
        collectExistingTasks(computation);
        validateMaterialAvailability(computation);

        if (!hasBlockingIssues(computation.issues)) {
            scheduleTasks(computation);
        }
        validateAttributableProcessActiveTaskCoverage(computation);

        computation.previewTasks = buildPreviewTasks(computation);
        computation.previewLinks = buildPreviewLinks(computation);
        return computation;
    }

    private void collectRouteContexts(ScheduleComputation computation) {
        Set<Long> routeIds = new LinkedHashSet<>();
        for (MesProWorkOrderDO workOrder : computation.workOrders) {
            MesProRouteProductDO routeProduct = routeProductService.getRouteProductByItemId(workOrder.getProductId());
            if (routeProduct == null) {
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_ROUTE, workOrder.getId(), null, null, null,
                        "工单未配置工艺路线"));
                continue;
            }
            MesProScheduleOrderDO scheduleOrder = findScheduleOrderByWorkOrderId(computation, workOrder.getId());
            List<MesProScheduleOrderProcessDO> scheduleOrderProcesses = scheduleOrder == null
                    ? null
                    : computation.scheduleOrderProcessesByOrderId.get(scheduleOrder.getId());
            if (!isScheduleRouteFlowConfigEnabled(routeProduct.getRouteId())
                    && !hasEnabledRemainingScheduleOrderProcesses(scheduleOrderProcesses)) {
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_ROUTE, workOrder.getId(), null, null, null,
                        "工艺路线已被禁用"));
                continue;
            }
            List<MesProRouteProcessDO> routeProcesses = routeProcessService.getRouteProcessListByRouteId(routeProduct.getRouteId())
                    .stream()
                    .sorted(Comparator.comparing(MesProRouteProcessDO::getSort))
                    .toList();
            if (CollUtil.isEmpty(routeProcesses)) {
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_ROUTE_PROCESS, workOrder.getId(), null, null, null,
                        "工艺路线未配置工序"));
                continue;
            }
            routeProcesses = mergeSnapshotRemainingRouteProcesses(computation, routeProduct.getRouteId(), routeProcesses,
                    scheduleOrderProcesses);
            routeProcesses = alignRouteProcessesWithTopologySnapshot(computation, routeProduct.getRouteId(), routeProcesses,
                    scheduleOrderProcesses);
            routeProcesses = restrictToActiveSnapshotRouteProcesses(routeProcesses, scheduleOrderProcesses);
            String topologyValidationError =
                    validateRouteProcessTopologySnapshot(computation, workOrder.getId(), routeProcesses);
            if (topologyValidationError != null) {
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_ROUTE, workOrder.getId(), null, null, null,
                        topologyValidationError));
                continue;
            }
            computation.routeProductByWorkOrderId.put(workOrder.getId(), routeProduct);
            computation.routeProcessesByWorkOrderId.put(workOrder.getId(), routeProcesses);
            routeIds.add(routeProduct.getRouteId());
        }
        if (CollUtil.isNotEmpty(routeIds)) {
            computation.routeMap = Objects.requireNonNull(
                    routeService.getRouteMapIgnoreDeleted(routeIds), "route map must not be null");
        }
    }

    private boolean isScheduleRouteFlowConfigEnabled(Long routeId) {
        if (routeId == null) {
            return false;
        }
        MesProRouteFlowConfigDO flowConfig = routeFlowConfigMapper.selectByRouteIdAndUseType(
                routeId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
        return MesProRouteFlowContextMatcher.isEnabledFlowContext(
                flowConfig, routeId, MesProRouteFlowConfigTypeEnum.SCHEDULE.getType());
    }

    private boolean hasEnabledRemainingScheduleOrderProcesses(List<MesProScheduleOrderProcessDO> processes) {
        return Optional.ofNullable(processes).orElse(Collections.emptyList()).stream()
                .anyMatch(process -> Boolean.TRUE.equals(process.getEnabled()) && hasRemainingQuantity(process));
    }

    private List<MesProRouteProcessDO> mergeSnapshotRemainingRouteProcesses(Long routeId,
                                                                            List<MesProRouteProcessDO> routeProcesses,
                                                                            List<MesProScheduleOrderProcessDO> snapshotProcesses) {
        return mergeSnapshotRemainingRouteProcesses(null, routeId, routeProcesses, snapshotProcesses);
    }

    private List<MesProRouteProcessDO> mergeSnapshotRemainingRouteProcesses(ScheduleComputation computation,
                                                                            Long routeId,
                                                                            List<MesProRouteProcessDO> routeProcesses,
                                                                            List<MesProScheduleOrderProcessDO> snapshotProcesses) {
        if (CollUtil.isEmpty(snapshotProcesses)) {
            return routeProcesses;
        }
        Map<Long, MesProRouteProcessDO> routeProcessByProcessId = routeProcesses.stream()
                .filter(process -> process.getProcessId() != null)
                .collect(Collectors.toMap(MesProRouteProcessDO::getProcessId, process -> process, (left, right) -> left,
                        LinkedHashMap::new));
        Set<Long> routeProcessIds = routeProcesses.stream()
                .map(MesProRouteProcessDO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Integer> routeSorts = routeProcesses.stream()
                .map(MesProRouteProcessDO::getSort)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<MesProRouteProcessDO> merged = new ArrayList<>(routeProcesses);
        for (MesProScheduleOrderProcessDO snapshotProcess : snapshotProcesses) {
            if (replaceRouteProcessWithSnapshotIfChanged(computation, routeId, merged, snapshotProcess,
                    routeProcessByProcessId, routeProcessIds, routeSorts)) {
                continue;
            }
            if (!shouldMergeSnapshotProcess(snapshotProcess, routeProcessByProcessId, routeProcessIds, routeSorts)) {
                continue;
            }
            MesProRouteProcessDO snapshotRouteProcess = buildRouteProcessFromSnapshot(routeId, snapshotProcess, null);
            merged.add(snapshotRouteProcess);
            if (snapshotProcess.getProcessId() != null) {
                routeProcessByProcessId.put(snapshotProcess.getProcessId(), snapshotRouteProcess);
            }
            if (snapshotProcess.getRouteProcessId() != null) {
                routeProcessIds.add(snapshotProcess.getRouteProcessId());
            }
            if (snapshotProcess.getSort() != null) {
                routeSorts.add(snapshotProcess.getSort());
            }
        }
        return merged.stream()
                .sorted(Comparator.comparing(MesProRouteProcessDO::getSort, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(MesProRouteProcessDO::getId, Comparator.nullsLast(Long::compareTo)))
                .toList();
    }

    private List<MesProRouteProcessDO> alignRouteProcessesWithTopologySnapshot(
            ScheduleComputation computation,
            Long routeId,
            List<MesProRouteProcessDO> routeProcesses,
            List<MesProScheduleOrderProcessDO> snapshotProcesses) {
        List<MesProScheduleOrderProcessDO> activeSnapshotProcesses =
                activeTopologyScheduleOrderProcesses(snapshotProcesses);
        if (!hasRouteProcessTopologySnapshot(activeSnapshotProcesses)
                || hasInactiveTopologyPredecessor(activeSnapshotProcesses)) {
            return routeProcesses;
        }
        Set<Long> routeProcessIds = routeProcesses.stream()
                .map(MesProRouteProcessDO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        boolean alreadyAligned = activeSnapshotProcesses.stream()
                .map(MesProScheduleOrderProcessDO::getRouteProcessId)
                .filter(Objects::nonNull)
                .allMatch(routeProcessIds::contains);
        if (alreadyAligned) {
            return routeProcesses;
        }

        Map<Long, MesProRouteProcessDO> routeProcessById = routeProcesses.stream()
                .filter(routeProcess -> routeProcess.getId() != null)
                .collect(Collectors.toMap(MesProRouteProcessDO::getId, routeProcess -> routeProcess,
                        (left, right) -> left, LinkedHashMap::new));
        Map<Long, MesProRouteProcessDO> alignedBySnapshotRouteProcessId = new LinkedHashMap<>();
        for (MesProScheduleOrderProcessDO snapshotProcess : activeSnapshotProcesses) {
            Long snapshotRouteProcessId = snapshotProcess.getRouteProcessId();
            if (snapshotRouteProcessId == null) {
                continue;
            }
            MesProRouteProcessDO currentRouteProcess = routeProcessService.resolveCurrentRouteProcess(
                    snapshotRouteProcessId, routeId, positiveIdOrNull(snapshotProcess.getProcessId()));
            MesProRouteProcessDO liveRouteProcess = routeProcessById.getOrDefault(
                    currentRouteProcess.getId(), currentRouteProcess);
            MesProRouteProcessDO alignedRouteProcess =
                    buildRouteProcessFromCurrentSnapshot(routeId, snapshotProcess, liveRouteProcess);
            alignedBySnapshotRouteProcessId.put(snapshotRouteProcessId, alignedRouteProcess);
            recordSnapshotRouteProcessLiveWorkstationProcess(computation, alignedRouteProcess, liveRouteProcess);
        }
        if (alignedBySnapshotRouteProcessId.size() != activeSnapshotProcesses.size()) {
            return routeProcesses;
        }
        return alignedBySnapshotRouteProcessId.values().stream()
                .sorted(Comparator.comparing(MesProRouteProcessDO::getSort, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(MesProRouteProcessDO::getId, Comparator.nullsLast(Long::compareTo)))
                .toList();
    }

    private boolean replaceRouteProcessWithSnapshotIfChanged(Long routeId,
                                                             List<MesProRouteProcessDO> merged,
                                                             MesProScheduleOrderProcessDO snapshotProcess,
                                                             Map<Long, MesProRouteProcessDO> routeProcessByProcessId,
                                                             Set<Long> routeProcessIds,
                                                             Set<Integer> routeSorts) {
        return replaceRouteProcessWithSnapshotIfChanged(null, routeId, merged, snapshotProcess,
                routeProcessByProcessId, routeProcessIds, routeSorts);
    }

    private boolean replaceRouteProcessWithSnapshotIfChanged(ScheduleComputation computation,
                                                             Long routeId,
                                                             List<MesProRouteProcessDO> merged,
                                                             MesProScheduleOrderProcessDO snapshotProcess,
                                                             Map<Long, MesProRouteProcessDO> routeProcessByProcessId,
                                                             Set<Long> routeProcessIds,
                                                             Set<Integer> routeSorts) {
        if (snapshotProcess == null
                || !Boolean.TRUE.equals(snapshotProcess.getEnabled())
                || !hasRemainingQuantity(snapshotProcess)
                || snapshotProcess.getProcessId() == null) {
            return false;
        }
        for (int i = 0; i < merged.size(); i++) {
            MesProRouteProcessDO routeProcess = merged.get(i);
            boolean sameRouteProcessId = snapshotProcess.getRouteProcessId() != null
                    && ObjUtil.equal(routeProcess.getId(), snapshotProcess.getRouteProcessId());
            if (!sameRouteProcessId) {
                continue;
            }
            if (ObjUtil.equal(routeProcess.getProcessId(), snapshotProcess.getProcessId())) {
                return true;
            }
            MesProRouteProcessDO snapshotRouteProcess = buildRouteProcessFromSnapshot(routeId, snapshotProcess, routeProcess);
            merged.set(i, snapshotRouteProcess);
            recordSnapshotRouteProcessLiveWorkstationProcess(computation, snapshotRouteProcess, routeProcess);
            if (routeProcess.getProcessId() != null) {
                routeProcessByProcessId.remove(routeProcess.getProcessId());
            }
            routeProcessByProcessId.put(snapshotProcess.getProcessId(), snapshotRouteProcess);
            if (snapshotProcess.getRouteProcessId() != null) {
                routeProcessIds.add(snapshotProcess.getRouteProcessId());
            }
            if (snapshotProcess.getSort() != null) {
                routeSorts.add(snapshotProcess.getSort());
            }
            return true;
        }
        return false;
    }

    private void recordSnapshotRouteProcessLiveWorkstationProcess(ScheduleComputation computation,
                                                                  MesProRouteProcessDO snapshotRouteProcess,
                                                                  MesProRouteProcessDO liveRouteProcess) {
        if (computation == null
                || snapshotRouteProcess == null
                || liveRouteProcess == null
                || snapshotRouteProcess.getId() == null
                || snapshotRouteProcess.getWorkstationId() == null
                || snapshotRouteProcess.getProcessId() == null
                || liveRouteProcess.getProcessId() == null
                || ObjUtil.equal(snapshotRouteProcess.getProcessId(), liveRouteProcess.getProcessId())) {
            return;
        }
        computation.workstationProcessAliasesByRouteProcessId
                .computeIfAbsent(snapshotRouteProcess.getId(), key -> new LinkedHashSet<>())
                .add(snapshotRouteProcess.getProcessId());
        computation.workstationProcessAliasesByRouteProcessId
                .get(snapshotRouteProcess.getId())
                .add(liveRouteProcess.getProcessId());
    }

    private MesProRouteProcessDO buildRouteProcessFromSnapshot(Long routeId,
                                                               MesProScheduleOrderProcessDO snapshotProcess,
                                                               MesProRouteProcessDO liveRouteProcess) {
        return MesProRouteProcessDO.builder()
                .id(snapshotProcess.getRouteProcessId())
                .routeId(routeId)
                .processId(snapshotProcess.getProcessId())
                .workstationId(liveRouteProcess == null ? null : liveRouteProcess.getWorkstationId())
                .sort(snapshotProcess.getSort())
                .prepareTime(ObjUtil.defaultIfNull(liveRouteProcess == null ? null : liveRouteProcess.getPrepareTime(), 0))
                .waitTime(ObjUtil.defaultIfNull(liveRouteProcess == null ? null : liveRouteProcess.getWaitTime(), 0))
                .colorCode(liveRouteProcess == null ? null : liveRouteProcess.getColorCode())
                .keyFlag(Boolean.TRUE.equals(snapshotProcess.getKeyProcessFlag())
                        || (liveRouteProcess != null && Boolean.TRUE.equals(liveRouteProcess.getKeyFlag())))
                .checkFlag(liveRouteProcess == null ? null : liveRouteProcess.getCheckFlag())
                .batchRecordReportId(liveRouteProcess == null ? null : liveRouteProcess.getBatchRecordReportId())
                .build();
    }

    private MesProRouteProcessDO buildRouteProcessFromCurrentSnapshot(Long routeId,
                                                                      MesProScheduleOrderProcessDO snapshotProcess,
                                                                      MesProRouteProcessDO liveRouteProcess) {
        Long resolvedProcessId = positiveIdOrNull(snapshotProcess.getProcessId());
        if (resolvedProcessId == null && liveRouteProcess != null) {
            resolvedProcessId = liveRouteProcess.getProcessId();
        }
        return MesProRouteProcessDO.builder()
                .id(snapshotProcess.getRouteProcessId())
                .routeId(routeId)
                .processId(resolvedProcessId)
                .workstationId(liveRouteProcess == null ? null : liveRouteProcess.getWorkstationId())
                .sort(ObjUtil.defaultIfNull(snapshotProcess.getSort(),
                        liveRouteProcess == null ? null : liveRouteProcess.getSort()))
                .prepareTime(ObjUtil.defaultIfNull(liveRouteProcess == null ? null : liveRouteProcess.getPrepareTime(), 0))
                .waitTime(ObjUtil.defaultIfNull(liveRouteProcess == null ? null : liveRouteProcess.getWaitTime(), 0))
                .colorCode(liveRouteProcess == null ? null : liveRouteProcess.getColorCode())
                .keyFlag(Boolean.TRUE.equals(snapshotProcess.getKeyProcessFlag())
                        || (liveRouteProcess != null && Boolean.TRUE.equals(liveRouteProcess.getKeyFlag())))
                .checkFlag(liveRouteProcess == null ? null : liveRouteProcess.getCheckFlag())
                .batchRecordReportId(liveRouteProcess == null ? null : liveRouteProcess.getBatchRecordReportId())
                .build();
    }

    private boolean shouldMergeSnapshotProcess(MesProScheduleOrderProcessDO snapshotProcess,
                                               Map<Long, MesProRouteProcessDO> routeProcessByProcessId,
                                               Set<Long> routeProcessIds,
                                               Set<Integer> routeSorts) {
        if (snapshotProcess == null
                || !Boolean.TRUE.equals(snapshotProcess.getEnabled())
                || !hasRemainingQuantity(snapshotProcess)
                || snapshotProcess.getProcessId() == null) {
            return false;
        }
        if (routeProcessByProcessId.containsKey(snapshotProcess.getProcessId())) {
            return false;
        }
        if (snapshotProcess.getRouteProcessId() != null && routeProcessIds.contains(snapshotProcess.getRouteProcessId())) {
            return false;
        }
        return snapshotProcess.getSort() == null || !routeSorts.contains(snapshotProcess.getSort());
    }

    private void collectMasterData(ScheduleComputation computation) {
        Set<Long> processIds = computation.routeProcessesByWorkOrderId.values().stream()
                .flatMap(Collection::stream)
                .map(MesProRouteProcessDO::getProcessId)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Set<Long> boundWorkstationIds = computation.routeProcessesByWorkOrderId.values().stream()
                .flatMap(Collection::stream)
                .map(MesProRouteProcessDO::getWorkstationId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, Long> processIdentityMap = routeProcessService.getProcessIdentityMap(processIds);
        List<MesMdWorkstationDO> processWorkstations = processIdentityMap.isEmpty()
                ? Collections.emptyList()
                : workstationMapper.selectListByProcessIds(new ArrayList<>(processIdentityMap.keySet()),
                        CommonStatusEnum.ENABLE.getStatus());
        normalizeWorkstationProcessIds(processIdentityMap, processWorkstations);
        List<MesMdWorkstationDO> boundWorkstations = boundWorkstationIds.isEmpty()
                ? Collections.emptyList()
                : workstationMapper.selectByIds(boundWorkstationIds).stream()
                .filter(workstation -> ObjUtil.equal(workstation.getStatus(), CommonStatusEnum.ENABLE.getStatus()))
                .toList();
        normalizeWorkstationProcessIds(computation, boundWorkstations);
        computation.workstationMap = new LinkedHashMap<>();
        processWorkstations.forEach(workstation -> computation.workstationMap.put(workstation.getId(), workstation));
        boundWorkstations.forEach(workstation -> computation.workstationMap.put(workstation.getId(), workstation));
        rebuildWorkstationsByRouteProcess(computation);
        computation.itemMap = itemService.getItemMap(computation.workOrders.stream()
                .map(MesProWorkOrderDO::getProductId)
                .collect(Collectors.toCollection(LinkedHashSet::new)));

        Set<Long> itemIds = new LinkedHashSet<>();
        computation.materialDemandByWorkOrderId = buildProductionMaterialDemandMap(computation, false);
        computation.materialDemandByWorkOrderId.values().forEach(demandByItemId -> itemIds.addAll(demandByItemId.keySet()));
        if (!itemIds.isEmpty()) {
            computation.itemMap.putAll(itemService.getItemMap(itemIds));
        }
        computation.processMap = processService.getProcessMap(processIds);

        List<MesWmMaterialStockDO> stockList = materialStockMapper.selectListByItemIds(itemIds);
        computation.availableStockByItemId = stockList.stream()
                .collect(Collectors.groupingBy(MesWmMaterialStockDO::getItemId,
                        LinkedHashMap::new,
                        Collectors.reducing(BigDecimal.ZERO, MesWmMaterialStockDO::getQuantity, BigDecimal::add)));

        refreshLineResourceData(computation);
    }

    private void normalizeWorkstationProcessIds(ScheduleComputation computation,
                                                Collection<MesMdWorkstationDO> workstations) {
        if (CollUtil.isEmpty(workstations)) {
            return;
        }
        Set<Long> processIds = computation.routeProcessesByWorkOrderId.values().stream()
                .flatMap(Collection::stream)
                .map(MesProRouteProcessDO::getProcessId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, Long> processIdentityMap = routeProcessService.getProcessIdentityMap(processIds);
        normalizeWorkstationProcessIds(processIdentityMap, workstations);
    }

    private void normalizeWorkstationProcessIds(Map<Long, Long> processIdentityMap,
                                                Collection<MesMdWorkstationDO> workstations) {
        if (CollUtil.isEmpty(processIdentityMap) || CollUtil.isEmpty(workstations)) {
            return;
        }
        workstations.forEach(workstation -> {
            Long currentProcessId = processIdentityMap.get(workstation.getProcessId());
            if (currentProcessId != null) {
                workstation.setProcessId(currentProcessId);
            }
        });
    }

    private void rebuildWorkstationsByRouteProcess(ScheduleComputation computation) {
        computation.workstationsByRouteProcessId = new LinkedHashMap<>();
        List<MesProRouteProcessDO> allRouteProcesses = computation.routeProcessesByWorkOrderId.values().stream()
                .flatMap(Collection::stream)
                .toList();
        for (MesProRouteProcessDO routeProcess : allRouteProcesses) {
            if (routeProcess.getWorkstationId() == null) {
                continue;
            }
            MesMdWorkstationDO workstation = computation.workstationMap.get(routeProcess.getWorkstationId());
            if (workstation == null) {
                continue;
            }
            if (!isBoundWorkstationProcessMatched(computation, routeProcess, workstation)) {
                throw exception(PRO_WORKSTATION_PROCESS_MISMATCH);
            }
            if (!ObjUtil.equal(workstation.getProcessId(), routeProcess.getProcessId())) {
                workstation.setProcessId(routeProcess.getProcessId());
            }
        }
        Map<Long, List<MesMdWorkstationDO>> workstationsByProcessId = computation.workstationMap.values().stream()
                .collect(Collectors.groupingBy(MesMdWorkstationDO::getProcessId, LinkedHashMap::new, Collectors.toList()));
        for (MesProRouteProcessDO routeProcess : allRouteProcesses) {
            if (routeProcess.getWorkstationId() == null) {
                computation.workstationsByRouteProcessId.put(routeProcess.getId(),
                        workstationsByProcessId.getOrDefault(routeProcess.getProcessId(), Collections.emptyList()));
                continue;
            }
            MesMdWorkstationDO workstation = computation.workstationMap.get(routeProcess.getWorkstationId());
            computation.workstationsByRouteProcessId.put(routeProcess.getId(),
                    workstation == null ? Collections.emptyList() : List.of(workstation));
        }
    }

    private boolean isBoundWorkstationProcessMatched(ScheduleComputation computation,
                                                     MesProRouteProcessDO routeProcess,
                                                     MesMdWorkstationDO workstation) {
        if (routeProcess == null || workstation == null) {
            return false;
        }
        Long routeProcessId = routeProcess.getId();
        Long routeProcessProcessId = routeProcess.getProcessId();
        Long workstationProcessId = workstation.getProcessId();
        if (ObjUtil.equal(workstationProcessId, routeProcessProcessId)) {
            return true;
        }
        if (computation == null || routeProcessId == null) {
            return false;
        }
        Set<Long> aliases = computation.workstationProcessAliasesByRouteProcessId.get(routeProcessId);
        return aliases != null
                && aliases.contains(routeProcessProcessId)
                && aliases.contains(workstationProcessId);
    }

    private void refreshLineResourceData(ScheduleComputation computation) {
        List<MesMdWorkstationDO> workstations = new ArrayList<>(computation.workstationMap.values());
        Set<Long> lineIds = workstations.stream()
                .map(MesMdWorkstationDO::getProductionLineId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        computation.lineMap = productionLineService.getProductionLineMap(lineIds);

        Set<Long> planIds = computation.lineMap.values().stream()
                .map(MesMdProductionLineDO::getCalendarPlanId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        computation.planMap = planService.getPlanMap(planIds);
        computation.shiftListByPlanId = new HashMap<>();
        for (Long planId : planIds) {
            computation.shiftListByPlanId.put(planId, planShiftService.getPlanShiftListByPlanId(planId));
        }

        computation.calendarSummary = Objects.requireNonNull(
                scheduleCalendarService.getRules(),
                "Schedule calendar rules are required for auto schedule");
        computation.processCalendarSummariesByRuleId = loadProcessCalendarSummaries(computation);
        computation.requestStartTime = resolveEffectiveRequestStartTime(computation.requestStartTime,
                computation.calendarSummary, computation.replanMode);
        LocalDateTime capacityStart = reqDateStart(computation.requestStartTime);
        if (CAPACITY_MODE_PLANNED.equals(computation.capacityMode)) {
            ensurePlannedCapacityCoverage(computation, lineIds, capacityStart.toLocalDate());
        }
        List<MesProCapacityPlanDO> capacityPlanList = capacityPlanMapper.selectListByLineIdsAndDate(lineIds, capacityStart);
        List<MesProCapacityActualDO> capacityActualList = capacityActualMapper.selectListByLineIdsAndDate(lineIds, capacityStart);
        computation.shiftMap = new HashMap<>();
        for (List<MesCalPlanShiftDO> shiftList : computation.shiftListByPlanId.values()) {
            for (MesCalPlanShiftDO shift : shiftList) {
                computation.shiftMap.put(shift.getId(), shift);
            }
        }
        computation.processResourcePoolByLineProcessKey = buildProcessResourcePools(computation, workstations);
        computation.calendarContext = buildCalendarContext(computation, capacityPlanList, capacityActualList,
                computation.calendarSummary, true);
        computation.processCalendarContextByRuleId = buildProcessCalendarContexts(computation, capacityPlanList,
                capacityActualList);
        computation.shiftWindowsByLineId = buildShiftWindows(computation, capacityPlanList, capacityActualList);
    }

    private void ensurePlannedCapacityCoverage(ScheduleComputation computation,
                                               Set<Long> lineIds,
                                               LocalDate capacityStartDate) {
        if (CollUtil.isEmpty(lineIds) || capacityStartDate == null) {
            return;
        }
        LocalDate requiredEndDate = resolvePlannedCapacityCoverageEndDate(computation, capacityStartDate);
        scheduleCalendarService.ensureCapacityPlanCoverage(lineIds, capacityStartDate, requiredEndDate);
    }

    private LocalDate resolvePlannedCapacityCoverageEndDate(ScheduleComputation computation, LocalDate defaultDate) {
        if (CollUtil.isEmpty(computation.lineMap)) {
            return defaultDate;
        }
        LocalDate requiredEndDate = computation.lineMap.values().stream()
                .map(MesMdProductionLineDO::getCalendarPlanId)
                .filter(Objects::nonNull)
                .map(computation.planMap::get)
                .filter(Objects::nonNull)
                .map(MesCalPlanDO::getEndDate)
                .filter(Objects::nonNull)
                .map(LocalDateTime::toLocalDate)
                .max(LocalDate::compareTo)
                .orElse(defaultDate);
        return requiredEndDate.isBefore(defaultDate) ? defaultDate : requiredEndDate;
    }

    private Map<Long, MesProScheduleCalendarRulesRespVO> loadProcessCalendarSummaries(ScheduleComputation computation) {
        Set<Long> calendarRuleIds = computation.scheduleOrderProcessesByOrderId.values().stream()
                .flatMap(Collection::stream)
                .map(MesProScheduleOrderProcessDO::getCalendarRuleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (CollUtil.isEmpty(calendarRuleIds)) {
            return Collections.emptyMap();
        }
        Map<Long, MesProScheduleCalendarRulesRespVO> result = new LinkedHashMap<>();
        for (Long calendarRuleId : calendarRuleIds) {
            MesProScheduleCalendarRuleDO rule = scheduleCalendarRuleMapper.selectById(calendarRuleId);
            if (rule == null) {
                throw new IllegalStateException("工序绑定的日历规则不存在，calendarRuleId=" + calendarRuleId);
            }
            result.put(calendarRuleId, toCalendarRulesResp(rule, computation.calendarSummary.getSimulationCurrentDate()));
        }
        return result;
    }

    private void collectExistingTasks(ScheduleComputation computation) {
        computation.scopeTasks = taskMapper.selectListByWorkOrderIds(computation.workOrderMap.keySet());
        Set<Long> scopeTaskIds = computation.scopeTasks.stream()
                .map(MesProTaskDO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, MesProTaskScheduleExtDO> extMap = taskScheduleExtMapper.selectListByTaskIds(
                new ArrayList<>(scopeTaskIds)).stream()
                .collect(Collectors.toMap(MesProTaskScheduleExtDO::getTaskId, ext -> ext));
        computation.taskExtMap = extMap;
        computation.feedbackByTaskId = feedbackMapper.selectListByTaskIds(scopeTaskIds).stream()
                .filter(feedback -> feedback.getTaskId() != null)
                .filter(feedback -> ObjUtil.notEqual(feedback.getStatus(), MesProFeedbackStatusEnum.PREPARE.getStatus()))
                .collect(Collectors.groupingBy(MesProFeedbackDO::getTaskId, LinkedHashMap::new, Collectors.toList()));
        Map<String, List<MesProTaskDO>> tasksByWorkOrderProcess = computation.scopeTasks.stream()
                .collect(Collectors.groupingBy(task -> taskKey(task.getWorkOrderId(), task.getProcessId()),
                        LinkedHashMap::new, Collectors.toList()));

        for (Map.Entry<String, List<MesProTaskDO>> entry : tasksByWorkOrderProcess.entrySet()) {
            List<MesProTaskDO> tasks = entry.getValue().stream()
                    .sorted(Comparator.comparing(MesProTaskDO::getUpdateTime, Comparator.nullsLast(LocalDateTime::compareTo))
                            .thenComparing(MesProTaskDO::getId, Comparator.nullsLast(Long::compareTo))
                            .reversed())
                    .toList();
            List<MesProTaskDO> protectedTasks = new ArrayList<>();
            for (MesProTaskDO task : tasks) {
                MesProTaskScheduleExtDO ext = extMap.get(task.getId());
                String protectionReason = resolveProtectionReason(computation, task, ext);
                if (protectionReason != null) {
                    protectedTasks.add(task);
                    computation.protectionReasonByTaskId.put(task.getId(), protectionReason);
                } else {
                    computation.replaceableScopeTasks.add(task);
                }
            }

            if (protectedTasks.size() <= 1) {
                for (MesProTaskDO protectedTask : protectedTasks) {
                    preserveTask(computation, entry.getKey(), protectedTask);
                }
                continue;
            }

            List<MesProTaskDO> stronglyProtectedTasks = protectedTasks.stream()
                    .filter(task -> {
                        MesProTaskScheduleExtDO ext = extMap.get(task.getId());
                        return MesProTaskStatusEnum.isEndStatus(task.getStatus())
                                || (ext != null && Boolean.TRUE.equals(ext.getLocked()));
                    })
                    .toList();
            if (stronglyProtectedTasks.size() > 1) {
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_PROTECTED,
                        stronglyProtectedTasks.get(0).getWorkOrderId(),
                        stronglyProtectedTasks.get(0).getProcessId(),
                        null, null, "同一工单工序存在多个受保护任务"));
                stronglyProtectedTasks.forEach(task -> preserveTask(computation, entry.getKey(), task));
                continue;
            }

            MesProTaskDO winner = protectedTasks.get(0);
            preserveTask(computation, entry.getKey(), winner);
            protectedTasks.stream()
                    .skip(1)
                    .filter(task -> !MesProTaskStatusEnum.isEndStatus(task.getStatus()))
                    .forEach(computation.replaceableScopeTasks::add);
        }

        hydrateProtectedTaskWorkstations(computation);
        collectLineAvailabilityFromExistingTasks(computation);
    }

    private void hydrateProtectedTaskWorkstations(ScheduleComputation computation) {
        if (CollUtil.isEmpty(computation.preservedTasks)) {
            return;
        }
        Set<Long> missingWorkstationIds = computation.preservedTasks.stream()
                .map(MesProTaskDO::getWorkstationId)
                .filter(Objects::nonNull)
                .filter(workstationId -> !computation.workstationMap.containsKey(workstationId))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, MesMdWorkstationDO> loadedWorkstationMap = missingWorkstationIds.isEmpty()
                ? Collections.emptyMap()
                : ObjUtil.defaultIfNull(workstationMapper.selectByIds(missingWorkstationIds),
                        Collections.<MesMdWorkstationDO>emptyList()).stream()
                .collect(Collectors.toMap(MesMdWorkstationDO::getId, workstation -> workstation,
                        (left, right) -> left, LinkedHashMap::new));
        Map<Long, MesMdWorkstationDO> workstationsToAdd = new LinkedHashMap<>();
        for (MesProTaskDO protectedTask : computation.preservedTasks) {
            Long workstationId = protectedTask.getWorkstationId();
            if (workstationId == null) {
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_WORKSTATION,
                        protectedTask.getWorkOrderId(), protectedTask.getProcessId(), null, null,
                        "受保护任务未绑定工作站"));
                continue;
            }
            if (computation.workstationMap.containsKey(workstationId)) {
                continue;
            }
            MesMdWorkstationDO workstation = loadedWorkstationMap.get(workstationId);
            if (workstation == null) {
                MesMdWorkstationDO replacementWorkstation = resolveProtectedTaskReplacementWorkstation(computation, protectedTask);
                if (replacementWorkstation != null) {
                    protectedTask.setWorkstationId(replacementWorkstation.getId());
                    workstationsToAdd.putIfAbsent(replacementWorkstation.getId(), replacementWorkstation);
                    continue;
                }
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_WORKSTATION,
                        protectedTask.getWorkOrderId(), protectedTask.getProcessId(), workstationId, null,
                        "受保护任务工作站不存在或已删除"));
                continue;
            }
            if (!ObjUtil.equal(workstation.getStatus(), CommonStatusEnum.ENABLE.getStatus())) {
                MesMdWorkstationDO replacementWorkstation = resolveProtectedTaskReplacementWorkstation(computation, protectedTask);
                if (replacementWorkstation != null && !ObjUtil.equal(replacementWorkstation.getId(), workstation.getId())) {
                    protectedTask.setWorkstationId(replacementWorkstation.getId());
                    workstationsToAdd.putIfAbsent(replacementWorkstation.getId(), replacementWorkstation);
                    continue;
                }
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_WORKSTATION,
                        protectedTask.getWorkOrderId(), protectedTask.getProcessId(), workstationId, null,
                        "受保护任务工作站已禁用"));
                continue;
            }
            workstationsToAdd.putIfAbsent(workstation.getId(), workstation);
        }
        if (workstationsToAdd.isEmpty()) {
            return;
        }
        normalizeWorkstationProcessIds(computation, workstationsToAdd.values());
        workstationsToAdd.values().forEach(workstation -> computation.workstationMap.put(workstation.getId(), workstation));
        rebuildWorkstationsByRouteProcess(computation);
        refreshLineResourceData(computation);
    }

    private MesMdWorkstationDO resolveProtectedTaskReplacementWorkstation(ScheduleComputation computation,
                                                                          MesProTaskDO protectedTask) {
        MesProRouteProcessDO routeProcess = resolveProtectedTaskRouteProcess(computation, protectedTask);
        if (routeProcess == null) {
            return null;
        }
        if (routeProcess.getWorkstationId() != null) {
            MesMdWorkstationDO boundWorkstation = computation.workstationMap.get(routeProcess.getWorkstationId());
            if (isUsableProtectedTaskReplacementWorkstation(computation, routeProcess, boundWorkstation)) {
                return boundWorkstation;
            }
        }
        List<MesMdWorkstationDO> candidates = computation.workstationsByRouteProcessId
                .getOrDefault(routeProcess.getId(), Collections.emptyList())
                .stream()
                .filter(workstation -> isUsableProtectedTaskReplacementWorkstation(computation, routeProcess, workstation))
                .collect(Collectors.toMap(MesMdWorkstationDO::getId, workstation -> workstation,
                        (left, right) -> left, LinkedHashMap::new))
                .values()
                .stream()
                .toList();
        return candidates.size() == 1 ? candidates.get(0) : null;
    }

    private MesProRouteProcessDO resolveProtectedTaskRouteProcess(ScheduleComputation computation,
                                                                  MesProTaskDO protectedTask) {
        if (computation == null || protectedTask == null) {
            return null;
        }
        List<MesProRouteProcessDO> routeProcesses = computation.routeProcessesByWorkOrderId
                .getOrDefault(protectedTask.getWorkOrderId(), Collections.emptyList());
        if (CollUtil.isEmpty(routeProcesses)) {
            return null;
        }
        Long processId = protectedTask.getProcessId();
        if (processId != null) {
            Optional<MesProRouteProcessDO> sameProcessRouteProcess = routeProcesses.stream()
                    .filter(routeProcess -> ObjUtil.equal(routeProcess.getProcessId(), processId))
                    .findFirst();
            if (sameProcessRouteProcess.isPresent()) {
                return sameProcessRouteProcess.get();
            }
            Optional<MesProRouteProcessDO> aliasedRouteProcess = routeProcesses.stream()
                    .filter(routeProcess -> {
                        Set<Long> aliases = computation.workstationProcessAliasesByRouteProcessId.get(routeProcess.getId());
                        return aliases != null && aliases.contains(processId);
                    })
                    .findFirst();
            if (aliasedRouteProcess.isPresent()) {
                return aliasedRouteProcess.get();
            }
        }
        MesProScheduleOrderDO scheduleOrder = computation.scheduleOrders.stream()
                .filter(order -> ObjUtil.equal(order.getWorkOrderId(), protectedTask.getWorkOrderId()))
                .findFirst()
                .orElse(null);
        if (scheduleOrder == null) {
            return null;
        }
        List<MesProScheduleOrderProcessDO> scheduleOrderProcesses = computation.scheduleOrderProcessesByOrderId
                .getOrDefault(scheduleOrder.getId(), Collections.emptyList());
        Optional<Long> routeProcessId = scheduleOrderProcesses.stream()
                .filter(process -> ObjUtil.equal(process.getProcessId(), processId))
                .map(MesProScheduleOrderProcessDO::getRouteProcessId)
                .filter(Objects::nonNull)
                .findFirst();
        return routeProcessId
                .flatMap(id -> routeProcesses.stream()
                        .filter(routeProcess -> ObjUtil.equal(routeProcess.getId(), id))
                        .findFirst())
                .orElse(null);
    }

    private boolean isUsableProtectedTaskReplacementWorkstation(ScheduleComputation computation,
                                                                MesProRouteProcessDO routeProcess,
                                                                MesMdWorkstationDO workstation) {
        return workstation != null
                && ObjUtil.equal(workstation.getStatus(), CommonStatusEnum.ENABLE.getStatus())
                && isBoundWorkstationProcessMatched(computation, routeProcess, workstation);
    }

    private void collectLineAvailabilityFromExistingTasks(ScheduleComputation computation) {
        Set<Long> processWorkstationIds = computation.workstationMap.keySet();
        if (CollUtil.isEmpty(processWorkstationIds)) {
            return;
        }
        List<MesProTaskDO> candidateLineTasks = taskMapper.selectListByWorkstationIds(processWorkstationIds);
        Set<Long> activeLineWorkOrderIds = resolveActiveLineWorkOrderIds(candidateLineTasks);
        for (MesProTaskDO task : candidateLineTasks) {
            if (!activeLineWorkOrderIds.contains(task.getWorkOrderId())) {
                continue;
            }
            if (task.getEndTime() == null || !task.getEndTime().isAfter(computation.requestStartTime)) {
                continue;
            }
            if (computation.replaceableScopeTasks.stream().anyMatch(replaceable -> ObjUtil.equal(replaceable.getId(), task.getId()))) {
                continue;
            }
            MesMdWorkstationDO workstation = computation.workstationMap.get(task.getWorkstationId());
            if (workstation == null || workstation.getProductionLineId() == null) {
                continue;
            }
            computation.lineProcessAvailableFrom.merge(lineProcessKey(workstation.getProductionLineId(), task.getProcessId()), task.getEndTime(),
                    (oldVal, newVal) -> oldVal.isAfter(newVal) ? oldVal : newVal);
        }
    }

    private Set<Long> resolveActiveLineWorkOrderIds(List<MesProTaskDO> candidateLineTasks) {
        if (CollUtil.isEmpty(candidateLineTasks)) {
            return Collections.emptySet();
        }
        Set<Long> workOrderIds = candidateLineTasks.stream()
                .map(MesProTaskDO::getWorkOrderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (CollUtil.isEmpty(workOrderIds)) {
            return Collections.emptySet();
        }
        return scheduleOrderMapper.selectEffectiveListByWorkOrderIds(workOrderIds).stream()
                .map(MesProScheduleOrderDO::getWorkOrderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private void preserveTask(ScheduleComputation computation, String workOrderProcessKey, MesProTaskDO task) {
        computation.preservedTasks.add(task);
        computation.preservedTaskIds.add(task.getId());
        computation.preservedTaskByWorkOrderProcess
                .computeIfAbsent(workOrderProcessKey, key -> new ArrayList<>())
                .add(task);
    }

    private String resolveProtectionReason(ScheduleComputation computation,
                                           MesProTaskDO task,
                                           MesProTaskScheduleExtDO ext) {
        if (MesProTaskStatusEnum.isEndStatus(task.getStatus())) {
            return "FINISHED";
        }
        if (ObjUtil.equal(task.getStatus(), MesProTaskStatusEnum.IN_PROGRESS.getStatus())) {
            return "IN_PROGRESS";
        }
        if (CollUtil.isNotEmpty(computation.feedbackByTaskId.get(task.getId()))) {
            return "FEEDBACK";
        }
        if (ext != null && Boolean.TRUE.equals(ext.getLocked())) {
            return "LOCKED";
        }
        if (Boolean.TRUE.equals(computation.preserveManualLockedTasks)
                && (ext == null || ObjUtil.notEqual(SCHEDULE_SOURCE_AUTO, ext.getScheduleSource()))) {
            return "MANUAL";
        }
        return null;
    }

    private void validateMaterialAvailability(ScheduleComputation computation) {
        hydrateMissingProductionMaterialLists(computation);
        for (MesProWorkOrderDO workOrder : computation.workOrders) {
            if (!computation.routeProcessesByWorkOrderId.containsKey(workOrder.getId())) {
                continue;
            }
            if (!computation.workOrderIdsWithProductionMaterialList.contains(workOrder.getId())) {
                computation.issues.add(ScheduleIssueDraft.warning(ISSUE_TYPE_MATERIAL_DEMAND, workOrder.getId(), null, null, null,
                        "工单缺少生产用料清单"));
                continue;
            }
            Map<Long, BigDecimal> materialDemandByItemId = computation.materialDemandByWorkOrderId.get(workOrder.getId());
            if (materialDemandByItemId == null || materialDemandByItemId.isEmpty()) {
                continue;
            }
        }

        Map<Long, BigDecimal> requiredByItem = new LinkedHashMap<>();
        computation.materialDemandByWorkOrderId.values().forEach(demandByItemId ->
                demandByItemId.forEach((itemId, quantity) -> requiredByItem.merge(itemId, quantity, BigDecimal::add)));
        for (Map.Entry<Long, BigDecimal> entry : requiredByItem.entrySet()) {
            BigDecimal available = computation.availableStockByItemId.getOrDefault(entry.getKey(), BigDecimal.ZERO);
            if (available.compareTo(entry.getValue()) < 0) {
                BigDecimal shortage = entry.getValue().subtract(available);
                for (MesProWorkOrderDO workOrder : computation.workOrders) {
                    Map<Long, BigDecimal> materialDemandByItemId = computation.materialDemandByWorkOrderId.get(workOrder.getId());
                    if (materialDemandByItemId == null || materialDemandByItemId.isEmpty()) {
                        continue;
                    }
                    boolean currentWorkOrderUsesItem = materialDemandByItemId.containsKey(entry.getKey());
                    if (!currentWorkOrderUsesItem) {
                        continue;
                    }
                    String message = buildMaterialShortageMessage(computation, entry.getKey(), shortage);
                    computation.issues.add(ScheduleIssueDraft.warning(ISSUE_TYPE_MATERIAL, workOrder.getId(), null, null, entry.getKey(),
                            message)
                            .withQty(entry.getValue(), available, shortage));
                }
            }
        }
    }

    private String buildMaterialShortageMessage(ScheduleComputation computation, Long materialId, BigDecimal shortage) {
        MesMdItemDO item = computation.itemMap.get(materialId);
        if (item == null) {
            throw new IllegalStateException("缺料物料主数据不存在，materialId=" + materialId);
        }
        return "物料缺料：" + buildMaterialLabel(item) + "，缺少 " + formatQuantity(shortage);
    }

    private String buildMaterialLabel(MesMdItemDO item) {
        boolean hasCode = StrUtil.isNotBlank(item.getCode());
        boolean hasName = StrUtil.isNotBlank(item.getName());
        if (!hasCode && !hasName) {
            throw new IllegalStateException("缺料物料缺少编码和名称，materialId=" + item.getId());
        }
        if (hasCode && hasName) {
            return item.getName() + "（" + item.getCode() + "）";
        }
        return hasName ? item.getName() : item.getCode();
    }

    private String formatQuantity(BigDecimal quantity) {
        if (quantity == null) {
            throw new IllegalStateException("缺料数量不能为空");
        }
        return quantity.stripTrailingZeros().toPlainString();
    }

    private void scheduleTasks(ScheduleComputation computation) {
        for (MesProWorkOrderDO workOrder : computation.workOrders) {
            MesProRouteProductDO routeProduct = computation.routeProductByWorkOrderId.get(workOrder.getId());
            List<MesProRouteProcessDO> routeProcesses = computation.routeProcessesByWorkOrderId.get(workOrder.getId());
            if (routeProduct == null || CollUtil.isEmpty(routeProcesses)) {
                continue;
            }
            int issueStartIndex = computation.issues.size();
            CandidateLinePlan selectedPlan = selectBestLinePlan(computation, workOrder, routeProduct, routeProcesses);
            if (selectedPlan == null) {
                List<ScheduleIssueDraft> newIssues = computation.issues.subList(
                        issueStartIndex, computation.issues.size());
                if (CollUtil.isNotEmpty(newIssues)
                        && newIssues.stream().allMatch(this::isNonBlockingSchedulingWarning)) {
                    computation.nonBlockingSkippedWorkOrderIds.add(workOrder.getId());
                }
                continue;
            }
            MesProScheduleOrderDO scheduleOrder = findScheduleOrderByWorkOrderId(computation, workOrder.getId());
            if (violatesLatestStartConstraint(computation, scheduleOrder, selectedPlan.steps)) {
                computation.issues.add(ScheduleIssueDraft.warning(ISSUE_TYPE_LATEST_START, workOrder.getId(), null, null, null,
                        "计划开工时间晚于最晚开工时间"));
                if (!computation.replanMode) {
                    LocalDateTime latestStartTime = calculateLatestStartTime(computation, scheduleOrder, selectedPlan.steps);
                    computation.latestStartRejectedPlans.put(workOrder.getId(),
                            RejectedLatestStartPlan.from(selectedPlan, latestStartTime));
                    List<PreviewStep> preservedSteps = selectedPlan.steps.stream()
                            .filter(step -> !step.generated)
                            .toList();
                    if (CollUtil.isNotEmpty(preservedSteps)) {
                        computation.finalSteps.put(workOrder.getId(), preservedSteps);
                    }
                    computation.workOrderAnalyses.add(selectedPlan.analysis);
                    continue;
                }
            }
            computation.generatedTasks.addAll(selectedPlan.plans);
            computation.finalSteps.put(workOrder.getId(), selectedPlan.steps);
            selectedPlan.processAvailableUntilByKey.forEach((key, endTime) ->
                    computation.lineProcessAvailableFrom.merge(key, endTime,
                            (oldVal, newVal) -> oldVal.isAfter(newVal) ? oldVal : newVal));
            computation.workOrderAnalyses.add(selectedPlan.analysis);
        }

        buildLinkPlans(computation);
    }

    private boolean violatesLatestStartConstraint(ScheduleComputation computation,
                                                  MesProScheduleOrderDO scheduleOrder,
                                                  List<PreviewStep> steps) {
        if (scheduleOrder == null || CollUtil.isEmpty(steps)) {
            return false;
        }
        LocalDateTime latestStartTime = calculateLatestStartTime(computation, scheduleOrder, steps);
        if (latestStartTime == null) {
            return false;
        }
        LocalDateTime plannedStartTime = steps.stream()
                .map(step -> step.startTime)
                .filter(Objects::nonNull)
                .min(LocalDateTime::compareTo)
                .orElse(null);
        return plannedStartTime != null && plannedStartTime.isAfter(latestStartTime);
    }

    private Comparator<MesProScheduleOrderDO> scheduleOrderComparator(
            Map<Long, List<MesProScheduleOrderProcessDO>> processMap) {
        return Comparator
                .comparing((MesProScheduleOrderDO order) -> !hasNightShiftScheduleProcess(order, processMap))
                .thenComparing(MesProScheduleOrderDO::getPromiseDate, Comparator.nullsLast(LocalDate::compareTo))
                .thenComparing(MesProScheduleOrderDO::getPriorityNo, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(MesProScheduleOrderDO::getId, Comparator.nullsLast(Long::compareTo));
    }

    private boolean hasNightShiftScheduleProcess(MesProScheduleOrderDO scheduleOrder,
                                                 Map<Long, List<MesProScheduleOrderProcessDO>> processMap) {
        if (scheduleOrder == null || processMap == null) {
            return false;
        }
        return processMap.getOrDefault(scheduleOrder.getId(), Collections.emptyList()).stream()
                .anyMatch(process -> process != null && Boolean.TRUE.equals(process.getNightShiftEnabled()));
    }

    private List<MesProWorkOrderDO> orderWorkOrdersByScheduleOrder(List<MesProWorkOrderDO> workOrders,
                                                                   List<MesProScheduleOrderDO> scheduleOrders) {
        if (CollUtil.isEmpty(workOrders) || CollUtil.isEmpty(scheduleOrders)) {
            return workOrders;
        }
        Map<Long, MesProWorkOrderDO> workOrderMap = workOrders.stream()
                .filter(workOrder -> workOrder.getId() != null)
                .collect(Collectors.toMap(MesProWorkOrderDO::getId, workOrder -> workOrder, (left, right) -> left));
        List<MesProWorkOrderDO> ordered = new ArrayList<>();
        for (MesProScheduleOrderDO scheduleOrder : scheduleOrders) {
            MesProWorkOrderDO workOrder = workOrderMap.remove(scheduleOrder.getWorkOrderId());
            if (workOrder != null) {
                ordered.add(workOrder);
            }
        }
        ordered.addAll(workOrderMap.values());
        return ordered;
    }

    private CandidateLinePlan selectBestLinePlan(ScheduleComputation computation,
                                                 MesProWorkOrderDO workOrder,
                                                 MesProRouteProductDO routeProduct,
                                                 List<MesProRouteProcessDO> routeProcesses) {
        return simulateProcessLinePlan(computation, workOrder, routeProduct, routeProcesses);
    }

    private ScheduleIssueDraft firstMissingLineIssue(ScheduleComputation computation,
                                                     MesProWorkOrderDO workOrder,
                                                     List<MesProRouteProcessDO> routeProcesses,
                                                     Long fixedLineId) {
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            List<MesMdWorkstationDO> processStations = computation.workstationsByRouteProcessId.getOrDefault(routeProcess.getId(), Collections.emptyList());
            if (CollUtil.isEmpty(processStations)) {
                return ScheduleIssueDraft.blocking(ISSUE_TYPE_WORKSTATION, workOrder.getId(), routeProcess.getProcessId(), null, null,
                        "工序缺少可用工作站或产线绑定");
            }
            List<MesMdWorkstationDO> enabledStations = processStations.stream()
                    .filter(workstation -> workstation.getProductionLineId() != null)
                    .filter(workstation -> {
                        MesMdProductionLineDO line = computation.lineMap.get(workstation.getProductionLineId());
                        return line != null && ObjUtil.equal(line.getStatus(), CommonStatusEnum.ENABLE.getStatus());
                    })
                    .toList();
            if (CollUtil.isEmpty(enabledStations)) {
                return ScheduleIssueDraft.blocking(
                        hasAnyWorkstationWithoutLine(processStations) ? ISSUE_TYPE_LINE : ISSUE_TYPE_WORKSTATION,
                        workOrder.getId(), routeProcess.getProcessId(), null, null, "工序缺少可用工作站或产线绑定");
            }
            if (fixedLineId != null && enabledStations.stream().noneMatch(workstation -> ObjUtil.equal(workstation.getProductionLineId(), fixedLineId))) {
                return ScheduleIssueDraft.blocking(ISSUE_TYPE_LINE, workOrder.getId(), routeProcess.getProcessId(), null, null,
                        "锁定产线缺少该工序可用工作站");
            }
        }
        return ScheduleIssueDraft.blocking(ISSUE_TYPE_LINE, workOrder.getId(), null, null, null,
                fixedLineId != null ? "锁定产线缺少对应工序可用工作站" : "工序缺少可用工作站或产线绑定");
    }

    private CandidateLinePlan simulateProcessLinePlan(ScheduleComputation computation,
                                                      MesProWorkOrderDO workOrder,
                                                      MesProRouteProductDO routeProduct,
                                                      List<MesProRouteProcessDO> routeProcesses) {
        CandidateLinePlan candidate = CandidateLinePlan.success();
        candidate.analysis = MesProScheduleCalendarWorkOrderAnalysisRespVO.builder()
                .workOrderId(workOrder.getId())
                .workOrderCode(workOrder.getCode())
                .productId(workOrder.getProductId())
                .productCode(resolveItemCode(computation.itemMap.get(workOrder.getProductId())))
                .productName(resolveItemName(computation.itemMap.get(workOrder.getProductId())))
                .quantity(workOrder.getQuantity())
                .conflict(Boolean.FALSE)
                .processes(new ArrayList<>())
                .build();

        List<MesProRouteProcessDO> orderedRouteProcesses =
                orderRouteProcessesByDependency(computation, workOrder.getId(), routeProcesses);
        Map<Long, LocalDateTime> routeProcessEndTimeMap = new LinkedHashMap<>();
        boolean historicalSortDependencyMode = shouldUseHistoricalSortDependency(computation, workOrder.getId());
        LocalDateTime previousHistoricalProcessEndTime = null;
        for (MesProRouteProcessDO routeProcess : orderedRouteProcesses) {
            MesProScheduleOrderProcessDO scheduleOrderProcess = findScheduleOrderProcess(
                    computation, workOrder.getId(), routeProcess);
            if (scheduleOrderProcess == null) {
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_ROUTE, workOrder.getId(),
                        routeProcess.getProcessId(), null, null, "排产工序缺少路线快照"));
                return null;
            }
            LocalDateTime dependencyAvailableFrom;
            if (historicalSortDependencyMode) {
                dependencyAvailableFrom = previousHistoricalProcessEndTime;
            } else {
                dependencyAvailableFrom = null;
                if (scheduleOrderProcess.getPredecessorRouteProcessId() == null) {
                    if (Boolean.FALSE.equals(scheduleOrderProcess.getRootProcessFlag())) {
                        computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_ROUTE, workOrder.getId(),
                                routeProcess.getProcessId(), null, null, "排产工序缺少直接前置关系快照"));
                        return null;
                    }
                } else {
                    dependencyAvailableFrom =
                            routeProcessEndTimeMap.get(scheduleOrderProcess.getPredecessorRouteProcessId());
                    if (dependencyAvailableFrom == null) {
                        computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_ROUTE, workOrder.getId(),
                                routeProcess.getProcessId(), null, null, "直接前置工序尚未完成排产"));
                        return null;
                    }
                }
            }
            String workOrderProcessKey = taskKey(workOrder.getId(), routeProcess.getProcessId());
            List<MesProTaskDO> protectedTasks = computation.preservedTaskByWorkOrderProcess.getOrDefault(
                    workOrderProcessKey, Collections.emptyList());
            if (protectedTasks.size() > 1) {
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_PROTECTED, workOrder.getId(),
                        routeProcess.getProcessId(), null, null, "同一工单工序存在多个受保护任务"));
                return null;
            }

            MesProTaskDO protectedTask = CollUtil.isEmpty(protectedTasks) ? null : protectedTasks.get(0);
            MesMdWorkstationDO protectedWorkstation = protectedTask == null ? null
                    : computation.workstationMap.get(protectedTask.getWorkstationId());
            Long requiredLineId = protectedWorkstation != null ? protectedWorkstation.getProductionLineId() : null;
            if (protectedTask != null && (protectedTask.getStartTime() == null || protectedTask.getEndTime() == null)) {
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_PROTECTED, workOrder.getId(),
                        routeProcess.getProcessId(), protectedTask.getWorkstationId(), null, "受保护任务缺少开始或结束时间"));
                return null;
            }
            if (protectedTask != null && dependencyAvailableFrom != null
                    && protectedTask.getStartTime().isBefore(dependencyAvailableFrom)) {
                computation.issues.add(ScheduleIssueDraft.warning(ISSUE_TYPE_PROTECTED, workOrder.getId(),
                        routeProcess.getProcessId(), protectedTask.getWorkstationId(), null,
                        ISSUE_MESSAGE_PROTECTED_BEFORE_PREDECESSOR_END));
            }
            if (protectedTask != null && requiredLineId == null) {
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_LINE, workOrder.getId(),
                        routeProcess.getProcessId(), protectedTask.getWorkstationId(), null, "受保护任务未绑定产线"));
                return null;
            }
            BigDecimal processScheduleQuantity = resolveProcessScheduleQuantity(workOrder.getQuantity(), scheduleOrderProcess,
                    protectedTask);

            if (protectedTask == null && hasKnownNoRemainingQuantity(scheduleOrderProcess)) {
                LocalDateTime completedAvailableFrom = dependencyAvailableFrom != null
                        ? dependencyAvailableFrom : computation.requestStartTime;
                routeProcessEndTimeMap.put(routeProcess.getId(), completedAvailableFrom);
                previousHistoricalProcessEndTime = completedAvailableFrom;
                continue;
            }

            ProcessLineCandidate processCandidate = selectBestProcessLineCandidate(computation, workOrder, routeProduct,
                    routeProcess, scheduleOrderProcess, processScheduleQuantity, requiredLineId,
                    dependencyAvailableFrom);
            if (processCandidate == null) {
                return null;
            }

            if (protectedTask != null) {
                candidate.steps.add(PreviewStep.fromExisting(protectedTask));
                if (hasRemainingQuantity(scheduleOrderProcess)) {
                    candidate.analysis.getProcesses().add(buildProcessAnalysis(routeProcess, processCandidate.pool,
                            processScheduleQuantity, null, protectedTask.getStartTime(), protectedTask.getEndTime()));
                } else {
                    candidate.analysis.getProcesses().add(buildProcessAnalysis(routeProcess, processCandidate.pool,
                            protectedTask.getQuantity(), null, protectedTask.getStartTime(), protectedTask.getEndTime()));
                    routeProcessEndTimeMap.put(routeProcess.getId(), protectedTask.getEndTime());
                    previousHistoricalProcessEndTime = protectedTask.getEndTime();
                    continue;
                }
            }

            candidate.plans.addAll(processCandidate.plans);
            processCandidate.plans.forEach(plan -> candidate.steps.add(PreviewStep.fromPlan(plan)));
            PlannedTask lastPlan = processCandidate.plans.get(processCandidate.plans.size() - 1);
            routeProcessEndTimeMap.put(routeProcess.getId(), lastPlan.endTime);
            previousHistoricalProcessEndTime = lastPlan.endTime;
            candidate.processAvailableUntilByKey.put(
                    resolveAvailabilityKey(processCandidate, routeProcess, scheduleOrderProcess), lastPlan.endTime);
            if (protectedTask == null) {
                candidate.analysis.getProcesses().add(buildProcessAnalysis(routeProcess, processCandidate.pool,
                        processScheduleQuantity, processCandidate.requiredMinutes,
                        processCandidate.plans.get(0).startTime, lastPlan.endTime));
            }
        }

        candidate.startTime = candidate.steps.stream()
                .map(step -> step.startTime)
                .filter(Objects::nonNull)
                .min(LocalDateTime::compareTo)
                .orElse(null);
        candidate.endTime = candidate.steps.stream()
                .map(step -> step.endTime)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);
        candidate.analysis.setStartTime(candidate.startTime);
        candidate.analysis.setEndTime(candidate.endTime);
        applyAnalysisLineSummary(candidate.analysis, routeProduct, computation.routeMap);
        markBottleneck(candidate.analysis);
        return candidate;
    }

    private boolean shouldUseHistoricalSortDependency(ScheduleComputation computation, Long workOrderId) {
        MesProScheduleOrderDO scheduleOrder = findScheduleOrderByWorkOrderId(computation, workOrderId);
        List<MesProScheduleOrderProcessDO> processes = scheduleOrder == null
                ? Collections.emptyList()
                : computation.scheduleOrderProcessesByOrderId
                .getOrDefault(scheduleOrder.getId(), Collections.emptyList());
        processes = activeTopologyScheduleOrderProcesses(processes);
        if (hasInactiveTopologyPredecessor(processes)) {
            return true;
        }
        return processes.size() > 1 && !hasRouteProcessTopologySnapshot(processes);
    }

    private ProcessLineCandidate selectBestProcessLineCandidate(ScheduleComputation computation,
                                                                MesProWorkOrderDO workOrder,
                                                                MesProRouteProductDO routeProduct,
                                                                MesProRouteProcessDO routeProcess,
                                                                MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                                BigDecimal processScheduleQuantity,
                                                                Long requiredLineId,
                                                                LocalDateTime dependencyAvailableFrom) {
        List<Long> candidateLineIds = requiredLineId != null
                ? List.of(requiredLineId)
                : computation.workstationsByRouteProcessId.getOrDefault(routeProcess.getId(), Collections.emptyList()).stream()
                .map(MesMdWorkstationDO::getProductionLineId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
        if (candidateLineIds.isEmpty()) {
            ProcessLineCandidate routeProcessCandidate = simulateRouteProcessCandidate(computation, workOrder, routeProduct,
                    routeProcess, scheduleOrderProcess, processScheduleQuantity, dependencyAvailableFrom);
            if (CollUtil.isNotEmpty(routeProcessCandidate.failureIssues)) {
                computation.issues.addAll(routeProcessCandidate.failureIssues);
                return null;
            }
            return routeProcessCandidate;
        }

        ProcessLineCandidate selected = null;
        List<ScheduleIssueDraft> firstFailure = null;
        for (Long lineId : candidateLineIds) {
            ProcessLineCandidate candidate = simulateProcessLineCandidate(computation, workOrder, routeProduct,
                    routeProcess, scheduleOrderProcess, processScheduleQuantity, lineId, dependencyAvailableFrom);
            if (CollUtil.isNotEmpty(candidate.failureIssues)) {
                if (firstFailure == null) {
                    firstFailure = candidate.failureIssues;
                }
                continue;
            }
            if (selected == null
                    || selected.endTime.isAfter(candidate.endTime)
                    || (selected.endTime.isEqual(candidate.endTime) && selected.lineId > candidate.lineId)) {
                selected = candidate;
            }
        }
        if (selected == null && firstFailure != null) {
            ProcessLineCandidate routeProcessCandidate = simulateRouteProcessCandidate(computation, workOrder, routeProduct,
                    routeProcess, scheduleOrderProcess, processScheduleQuantity, dependencyAvailableFrom);
            if (CollUtil.isEmpty(routeProcessCandidate.failureIssues)) {
                return routeProcessCandidate;
            }
            computation.issues.addAll(firstFailure);
        }
        return selected;
    }

    private ProcessLineCandidate simulateRouteProcessCandidate(ScheduleComputation computation,
                                                               MesProWorkOrderDO workOrder,
                                                               MesProRouteProductDO routeProduct,
                                                               MesProRouteProcessDO routeProcess,
                                                               MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                               BigDecimal processScheduleQuantity,
                                                               LocalDateTime dependencyAvailableFrom) {
        ProcessResourcePool pool = buildRouteProcessResourcePool(computation, routeProcess, scheduleOrderProcess);
        boolean infiniteCapacity = scheduleOrderProcess != null
                && MesProScheduleCapacityModeEnum.INFINITE_FORMULA.getMode().equals(scheduleOrderProcess.getCapacityMode());
        if (!infiniteCapacity && (pool.effectiveHourlyCapacity == null
                || pool.effectiveHourlyCapacity.compareTo(BigDecimal.ZERO) <= 0)) {
            return ProcessLineCandidate.failed(ScheduleIssueDraft.blocking(ISSUE_TYPE_CAPACITY, workOrder.getId(),
                    routeProcess.getProcessId(), null, null, "路线工序缺少标准小时产能"));
        }
        int requiredMinutes = calculateRequiredProcessMinutes(processScheduleQuantity, routeProcess,
                pool.effectiveHourlyCapacity, scheduleOrderProcess);
        LocalDateTime availableFrom = computation.requestStartTime;
        availableFrom = maxTime(availableFrom, dependencyAvailableFrom);
        availableFrom = maxTime(availableFrom, scheduleOrderProcess == null ? null : scheduleOrderProcess.getPlannedStartTime());
        String routeProcessAvailabilityKey = routeProcessAvailabilityKey(routeProcess, scheduleOrderProcess);
        availableFrom = maxTime(availableFrom,
                computation.lineProcessAvailableFrom.get(routeProcessAvailabilityKey));
        List<ShiftWindow> processWindows = buildRouteProcessShiftWindows(computation, scheduleOrderProcess,
                availableFrom, requiredMinutes);
        if (CollUtil.isEmpty(processWindows)) {
            return ProcessLineCandidate.failed(ScheduleIssueDraft.blocking(ISSUE_TYPE_CALENDAR, workOrder.getId(),
                    routeProcess.getProcessId(), null, null, "路线工序缺少可用工作日历"));
        }
        String businessLineName = buildScheduleRouteLineLabel(computation, routeProduct.getRouteId());
        String businessLineCode = buildScheduleRouteLineCode(computation, routeProduct.getRouteId());
        List<PlannedTask> processPlans = infiniteCapacity
                ? allocateInfiniteProcessPlans(availableFrom, requiredMinutes, processWindows, workOrder, routeProduct,
                routeProcess, pool, null, businessLineName, scheduleOrderProcess, processScheduleQuantity)
                : allocateFiniteProcessPlans(availableFrom, requiredMinutes, processWindows, workOrder, routeProduct,
                routeProcess, pool, null, businessLineName, scheduleOrderProcess, processScheduleQuantity);
        if (CollUtil.isEmpty(processPlans)) {
            boolean nightShiftEnabled = scheduleOrderProcess != null
                    && Boolean.TRUE.equals(scheduleOrderProcess.getNightShiftEnabled());
            ScheduleIssueDraft issue = nightShiftEnabled
                    ? ScheduleIssueDraft.blocking(ISSUE_TYPE_CAPACITY, workOrder.getId(),
                    routeProcess.getProcessId(), null, null, "夜班路线工序缺少可用夜班日历")
                    : ScheduleIssueDraft.warning(ISSUE_TYPE_CAPACITY, workOrder.getId(),
                    routeProcess.getProcessId(), null, null,
                    ISSUE_MESSAGE_ROUTE_CALENDAR_CAPACITY_INSUFFICIENT);
            return ProcessLineCandidate.failed(issue);
        }
        return ProcessLineCandidate.success(null, businessLineCode, businessLineName,
                routeProcessAvailabilityKey, pool, processPlans, requiredMinutes);
    }

    private ProcessLineCandidate simulateProcessLineCandidate(ScheduleComputation computation,
                                                              MesProWorkOrderDO workOrder,
                                                              MesProRouteProductDO routeProduct,
                                                              MesProRouteProcessDO routeProcess,
                                                              MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                              BigDecimal processScheduleQuantity,
                                                              Long lineId,
                                                              LocalDateTime dependencyAvailableFrom) {
        MesMdProductionLineDO line = computation.lineMap.get(lineId);
        if (line == null) {
            return ProcessLineCandidate.failed(ScheduleIssueDraft.blocking(ISSUE_TYPE_LINE, workOrder.getId(),
                    routeProcess.getProcessId(), null, null, "工作站绑定的产线不存在"));
        }
        if (line.getCalendarPlanId() == null || computation.planMap.get(line.getCalendarPlanId()) == null) {
            return ProcessLineCandidate.failed(ScheduleIssueDraft.blocking(ISSUE_TYPE_CALENDAR, workOrder.getId(),
                    routeProcess.getProcessId(), null, null, "产线未配置排班计划"));
        }
        List<ShiftWindow> windows = computation.shiftWindowsByLineId.getOrDefault(lineId, Collections.emptyList());
        if (windows.isEmpty()) {
            return ProcessLineCandidate.failed(ScheduleIssueDraft.blocking(ISSUE_TYPE_CAPACITY, workOrder.getId(),
                    routeProcess.getProcessId(), null, null,
                    CAPACITY_MODE_ACTUAL.equals(computation.capacityMode) ? "产线缺少实际产能" : "产线缺少计划产能"));
        }

        ProcessResourcePool pool = computation.processResourcePoolByLineProcessKey.get(lineProcessKey(lineId, routeProcess.getProcessId()));
        if (pool == null) {
            return ProcessLineCandidate.failed(ScheduleIssueDraft.blocking(ISSUE_TYPE_LINE, workOrder.getId(),
                    routeProcess.getProcessId(), null, null, "工序缺少可用工作站或产线绑定"));
        }

        boolean infiniteCapacity = scheduleOrderProcess != null
                && MesProScheduleCapacityModeEnum.INFINITE_FORMULA.getMode().equals(scheduleOrderProcess.getCapacityMode());
        BigDecimal effectiveHourlyCapacity = resolveEffectiveHourlyCapacity(scheduleOrderProcess, pool);
        if (!infiniteCapacity && (effectiveHourlyCapacity == null || effectiveHourlyCapacity.compareTo(BigDecimal.ZERO) <= 0)) {
            return ProcessLineCandidate.failed(ScheduleIssueDraft.blocking(ISSUE_TYPE_CAPACITY, workOrder.getId(),
                    routeProcess.getProcessId(), null, null, resolveZeroCapacityMessage(pool)));
        }

        int requiredMinutes = calculateRequiredProcessMinutes(processScheduleQuantity, routeProcess,
                effectiveHourlyCapacity, scheduleOrderProcess);
        String businessLineName = buildScheduleRouteLineLabel(computation, routeProduct.getRouteId());
        String businessLineCode = buildScheduleRouteLineCode(computation, routeProduct.getRouteId());
        LocalDateTime availableFrom = computation.requestStartTime;
        availableFrom = maxTime(availableFrom, dependencyAvailableFrom);
        availableFrom = maxTime(availableFrom, scheduleOrderProcess == null ? null : scheduleOrderProcess.getPlannedStartTime());
        availableFrom = maxTime(availableFrom, computation.lineProcessAvailableFrom.get(lineProcessKey(lineId, routeProcess.getProcessId())));
        List<ShiftWindow> effectiveWindows = routeProcess.getWorkstationId() == null
                ? appendUnboundNightWindowsFromLineCapacity(computation, lineId, windows, scheduleOrderProcess)
                : windows;
        List<ShiftWindow> processWindows = filterWindowsForScheduleProcess(computation, effectiveWindows, scheduleOrderProcess);
        List<ScheduleIssueDraft> missingShiftIssues = buildMissingShiftCapacityIssues(
                computation, workOrder, routeProcess, scheduleOrderProcess, lineId, effectiveWindows,
                availableFrom, requiredMinutes);
        if (CollUtil.isNotEmpty(missingShiftIssues)) {
            return ProcessLineCandidate.failed(missingShiftIssues);
        }
        List<PlannedTask> processPlans = infiniteCapacity
                ? allocateInfiniteProcessPlans(availableFrom, requiredMinutes, processWindows, workOrder, routeProduct,
                routeProcess, pool, lineId, businessLineName, scheduleOrderProcess, processScheduleQuantity)
                : allocateFiniteProcessPlans(availableFrom, requiredMinutes, processWindows, workOrder, routeProduct,
                routeProcess, pool, lineId, businessLineName, scheduleOrderProcess, processScheduleQuantity);
        if (CollUtil.isEmpty(processPlans)) {
            return ProcessLineCandidate.failed(ScheduleIssueDraft.blocking(ISSUE_TYPE_CAPACITY, workOrder.getId(),
                    routeProcess.getProcessId(), null, null,
                    scheduleOrderProcess != null && Boolean.TRUE.equals(scheduleOrderProcess.getNightShiftEnabled())
                            ? "夜班工序缺少可用夜班班次或夜班产能"
                            : "产线可用班次产能不足"));
        }
        return ProcessLineCandidate.success(lineId, businessLineCode, businessLineName, pool, processPlans, requiredMinutes);
    }

    private void applyAnalysisLineSummary(MesProScheduleCalendarWorkOrderAnalysisRespVO analysis,
                                          MesProRouteProductDO routeProduct,
                                          Map<Long, MesProRouteDO> routeMap) {
        if (analysis == null || routeProduct == null || routeProduct.getRouteId() == null) {
            return;
        }
        MesProRouteDO route = routeMap.get(routeProduct.getRouteId());
        analysis.setLineId(routeProduct.getRouteId());
        analysis.setLineCode(buildScheduleRouteLineCode(routeProduct.getRouteId(), route));
        analysis.setLineName(buildScheduleRouteLineLabel(routeProduct.getRouteId(), route));
        analysis.setConflict(Boolean.FALSE);
        analysis.setConflictMessage(null);
    }

    private String buildScheduleRouteLineLabel(ScheduleComputation computation, Long routeId) {
        return buildScheduleRouteLineLabel(routeId, routeId == null ? null : computation.routeMap.get(routeId));
    }

    private String buildScheduleRouteLineLabel(Long routeId, MesProRouteDO route) {
        if (routeId == null) {
            return "未绑定工艺路线";
        }
        if (route == null) {
            return "工艺路线不存在";
        }
        return StrUtil.blankToDefault(route.getName(), StrUtil.blankToDefault(route.getCode(), "工艺路线#" + routeId));
    }

    private String buildScheduleRouteLineCode(ScheduleComputation computation, Long routeId) {
        return buildScheduleRouteLineCode(routeId, routeId == null ? null : computation.routeMap.get(routeId));
    }

    private String buildScheduleRouteLineCode(Long routeId, MesProRouteDO route) {
        if (routeId == null || route == null) {
            return "";
        }
        return StrUtil.blankToDefault(route.getCode(), String.valueOf(routeId));
    }

    private MesProScheduleOrderProcessDO findScheduleOrderProcess(ScheduleComputation computation, Long workOrderId,
                                                                   MesProRouteProcessDO routeProcess) {
        MesProScheduleOrderDO scheduleOrder = findScheduleOrderByWorkOrderId(computation, workOrderId);
        if (scheduleOrder == null || routeProcess == null) {
            return null;
        }
        List<MesProScheduleOrderProcessDO> processes = computation.scheduleOrderProcessesByOrderId
                .getOrDefault(scheduleOrder.getId(), Collections.emptyList());
        MesProScheduleOrderProcessDO matchedByProcessId = processes.stream()
                .filter(process -> ObjUtil.equal(process.getProcessId(), routeProcess.getProcessId()))
                .findFirst()
                .orElse(null);
        if (matchedByProcessId != null) {
            return matchedByProcessId;
        }
        MesProScheduleOrderProcessDO matchedByRouteProcessId = processes.stream()
                .filter(process -> ObjUtil.equal(process.getRouteProcessId(), routeProcess.getId()))
                .findFirst()
                .orElse(null);
        if (matchedByRouteProcessId != null) {
            return matchedByRouteProcessId;
        }
        if (routeProcess.getSort() == null) {
            return null;
        }
        return processes.stream()
                .filter(process -> ObjUtil.equal(process.getSort(), routeProcess.getSort()))
                .findFirst()
                .orElse(null);
    }

    private MesProScheduleOrderProcessDO findScheduleOrderProcessByProcessId(ScheduleComputation computation,
                                                                              Long workOrderId, Long processId) {
        MesProScheduleOrderDO scheduleOrder = findScheduleOrderByWorkOrderId(computation, workOrderId);
        if (scheduleOrder == null) {
            return null;
        }
        return computation.scheduleOrderProcessesByOrderId.getOrDefault(scheduleOrder.getId(), Collections.emptyList()).stream()
                .filter(process -> ObjUtil.equal(process.getProcessId(), processId))
                .findFirst()
                .orElse(null);
    }

    private MesProScheduleOrderDO findScheduleOrderByWorkOrderId(ScheduleComputation computation, Long workOrderId) {
        return computation.scheduleOrders.stream()
                .filter(order -> ObjUtil.equal(order.getWorkOrderId(), workOrderId))
                .findFirst()
                .orElse(null);
    }

    private BigDecimal resolveEffectiveHourlyCapacity(MesProScheduleOrderProcessDO scheduleOrderProcess, ProcessResourcePool pool) {
        if (scheduleOrderProcess != null
                && MesProScheduleCapacityModeEnum.isManualOverrideLike(scheduleOrderProcess.getCapacityMode())
                && scheduleOrderProcess.getHourlyCapacityTotal() != null) {
            return scheduleOrderProcess.getHourlyCapacityTotal();
        }
        return pool.effectiveHourlyCapacity;
    }

    private ProcessResourcePool buildRouteProcessResourcePool(ScheduleComputation computation,
                                                              MesProRouteProcessDO routeProcess,
                                                              MesProScheduleOrderProcessDO scheduleOrderProcess) {
        String processName = scheduleOrderProcess != null && StrUtil.isNotBlank(scheduleOrderProcess.getProcessName())
                ? scheduleOrderProcess.getProcessName()
                : Optional.ofNullable(computation.processMap.get(routeProcess.getProcessId()))
                .map(MesProProcessDO::getName)
                .orElse(null);
        ProcessResourcePool pool = new ProcessResourcePool(null, routeProcess.getProcessId(), processName);
        pool.capacitySource = CAPACITY_SOURCE_ROUTE_PROCESS;
        pool.effectiveHourlyCapacity = scheduleOrderProcess != null
                && scheduleOrderProcess.getHourlyCapacityTotal() != null
                ? scheduleOrderProcess.getHourlyCapacityTotal()
                : BigDecimal.ZERO;
        return pool;
    }

    private List<ShiftWindow> buildRouteProcessShiftWindows(ScheduleComputation computation,
                                                            MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                            LocalDateTime availableFrom,
                                                            int requiredMinutes) {
        if (availableFrom == null || requiredMinutes <= 0) {
            return Collections.emptyList();
        }
        int windowMinutes = resolveRouteProcessDailyWindowMinutes(scheduleOrderProcess);
        if (windowMinutes <= 0) {
            return Collections.emptyList();
        }
        MesCalPlanShiftDO routeProcessShift = buildRouteProcessShift(scheduleOrderProcess, windowMinutes);
        List<ShiftWindow> windows = new ArrayList<>();
        LocalDate startDate = availableFrom.toLocalDate();
        int remainingMinutes = requiredMinutes;
        for (int dayOffset = 0; remainingMinutes > 0 || windows.isEmpty(); dayOffset++) {
            LocalDate date = startDate.plusDays(dayOffset);
            LocalDateTime windowStart = buildShiftDateTime(date, routeProcessShift.getStartTime());
            LocalDateTime windowEnd = windowStart.plusMinutes(windowMinutes);
            if (!windowEnd.isAfter(windowStart)) {
                continue;
            }
            if (!windowEnd.isAfter(availableFrom)) {
                continue;
            }
            windows.add(new ShiftWindow(null, null, routeProcessShift, date, windowStart, windowEnd));
            LocalDateTime segmentStart = windowStart.isAfter(availableFrom) ? windowStart : availableFrom;
            remainingMinutes -= Math.max(0, (int) Duration.between(segmentStart, windowEnd).toMinutes());
        }
        windows.sort(shiftWindowComparator());
        return windows;
    }

    private int resolveRouteProcessDailyWindowMinutes(MesProScheduleOrderProcessDO scheduleOrderProcess) {
        if (scheduleOrderProcess != null && scheduleOrderProcess.getShiftHours() != null) {
            return Math.max(scheduleOrderProcess.getShiftHours()
                    .multiply(BigDecimal.valueOf(60))
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValue(), 0);
        }
        return 0;
    }

    private MesCalPlanShiftDO buildRouteProcessShift(MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                     int windowMinutes) {
        boolean nightShiftEnabled = scheduleOrderProcess != null && Boolean.TRUE.equals(scheduleOrderProcess.getNightShiftEnabled());
        LocalTime startTime = nightShiftEnabled ? LocalTime.of(20, 0) : LocalTime.of(8, 0);
        LocalTime endTime = startTime.plusMinutes(windowMinutes);
        return MesCalPlanShiftDO.builder()
                .id(null)
                .name(nightShiftEnabled ? "NIGHT" : "DAY")
                .startTime(startTime.toString())
                .endTime(endTime.toString())
                .build();
    }

    private List<ShiftWindow> filterWindowsForScheduleProcess(ScheduleComputation computation, List<ShiftWindow> windows,
                                                              MesProScheduleOrderProcessDO scheduleOrderProcess) {
        boolean nightShiftEnabled = scheduleOrderProcess != null && Boolean.TRUE.equals(scheduleOrderProcess.getNightShiftEnabled());
        return windows.stream()
                .filter(window -> isWindowAllowedByCalendarMode(
                        resolveCalendarShiftMode(computation, window.calendarDate, scheduleOrderProcess),
                        window.shift, nightShiftEnabled))
                .sorted(shiftWindowComparator())
                .toList();
    }

    private List<ShiftWindow> appendUnboundNightWindowsFromLineCapacity(ScheduleComputation computation,
                                                                        Long lineId,
                                                                        List<ShiftWindow> windows,
                                                                        MesProScheduleOrderProcessDO scheduleOrderProcess) {
        if (lineId == null
                || CollUtil.isEmpty(windows)
                || scheduleOrderProcess == null
                || !Boolean.TRUE.equals(scheduleOrderProcess.getNightShiftEnabled())) {
            return windows;
        }
        MesMdProductionLineDO line = computation.lineMap.get(lineId);
        Long planId = line == null ? null : line.getCalendarPlanId();
        List<MesCalPlanShiftDO> nightShifts = planId == null
                ? Collections.emptyList()
                : computation.shiftListByPlanId.getOrDefault(planId, Collections.emptyList()).stream()
                .filter(this::isNightShift)
                .toList();
        if (CollUtil.isEmpty(nightShifts)) {
            return windows;
        }
        Set<String> existingKeys = windows.stream()
                .map(window -> buildShiftCapacityKey(window.calendarDate, window.shiftId))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<LocalDate, Integer> availableMinutesByDate = new LinkedHashMap<>();
        for (ShiftWindow window : windows) {
            if (window.calendarDate == null || isNightShift(window.shift)) {
                continue;
            }
            int minutes = Math.toIntExact(Math.max(0, Duration.between(window.startTime, window.usableEnd).toMinutes()));
            availableMinutesByDate.merge(window.calendarDate, minutes, Math::max);
        }
        if (availableMinutesByDate.isEmpty()) {
            return windows;
        }
        List<ShiftWindow> result = new ArrayList<>(windows);
        for (Map.Entry<LocalDate, Integer> entry : availableMinutesByDate.entrySet()) {
            for (MesCalPlanShiftDO nightShift : nightShifts) {
                String key = buildShiftCapacityKey(entry.getKey(), nightShift.getId());
                if (existingKeys.contains(key)) {
                    continue;
                }
                LocalDateTime shiftStart = buildShiftDateTime(entry.getKey(), nightShift.getStartTime());
                LocalDateTime shiftEnd = buildShiftDateTime(entry.getKey(), nightShift.getEndTime());
                if (!shiftEnd.isAfter(shiftStart)) {
                    shiftEnd = shiftEnd.plusDays(1);
                }
                LocalDateTime usableEnd = shiftStart.plusMinutes(entry.getValue());
                if (usableEnd.isAfter(shiftEnd)) {
                    usableEnd = shiftEnd;
                }
                if (!usableEnd.isAfter(shiftStart)) {
                    continue;
                }
                result.add(new ShiftWindow(lineId, nightShift.getId(), nightShift, entry.getKey(), shiftStart, usableEnd));
                existingKeys.add(key);
            }
        }
        result.sort(shiftWindowComparator());
        return result;
    }

    private Comparator<ShiftWindow> shiftWindowComparator() {
        return Comparator
                .comparing((ShiftWindow window) -> window.startTime, Comparator.nullsLast(LocalDateTime::compareTo))
                .thenComparing(window -> window.usableEnd, Comparator.nullsLast(LocalDateTime::compareTo));
    }

    private List<ScheduleIssueDraft> buildMissingShiftCapacityIssues(ScheduleComputation computation,
                                                                     MesProWorkOrderDO workOrder,
                                                                     MesProRouteProcessDO routeProcess,
                                                                     MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                                     Long lineId,
                                                                     List<ShiftWindow> windows,
                                                                     LocalDateTime availableFrom,
                                                                     int requiredMinutes) {
        MesMdProductionLineDO line = computation.lineMap.get(lineId);
        if (line == null || line.getCalendarPlanId() == null) {
            return Collections.emptyList();
        }
        MesCalPlanDO plan = computation.planMap.get(line.getCalendarPlanId());
        List<MesCalPlanShiftDO> shifts = computation.shiftListByPlanId
                .getOrDefault(line.getCalendarPlanId(), Collections.emptyList()).stream()
                .sorted(Comparator
                        .comparing((MesCalPlanShiftDO shift) -> ObjUtil.defaultIfNull(shift.getSort(), Integer.MAX_VALUE))
                        .thenComparing(shift -> StrUtil.blankToDefault(shift.getStartTime(), "00:00")))
                .toList();
        if (CollUtil.isEmpty(shifts)) {
            return Collections.emptyList();
        }
        Map<String, ShiftWindow> windowMap = windows.stream()
                .collect(Collectors.toMap(window -> buildShiftCapacityKey(window.calendarDate, window.shiftId),
                        window -> window, (left, right) -> left, LinkedHashMap::new));
        LocalDate endDate = resolveMissingShiftIssueEndDate(plan, windowMap.values(), availableFrom.toLocalDate());
        boolean nightShiftEnabled = scheduleOrderProcess != null && Boolean.TRUE.equals(scheduleOrderProcess.getNightShiftEnabled());
        LocalDateTime cursor = availableFrom;
        int remainingMinutes = requiredMinutes;
        boolean requiredWindowCovered = false;
        Set<String> seenKeys = new LinkedHashSet<>();
        List<ScheduleIssueDraft> issues = new ArrayList<>();
        for (LocalDate date = availableFrom.toLocalDate();
             !date.isAfter(endDate)
                    && (remainingMinutes > 0 || !requiredWindowCovered);
             date = date.plusDays(1)) {
            int issueCountBeforeDate = issues.size();
            String dateShiftMode = resolveCalendarShiftMode(computation, date, scheduleOrderProcess);
            for (MesCalPlanShiftDO shift : shifts) {
                if (!isWindowAllowedByCalendarMode(dateShiftMode, shift, nightShiftEnabled)) {
                    continue;
                }
                boolean nightWindow = isNightShift(shift);
                if (!nightShiftEnabled && nightWindow) {
                    continue;
                }
                LocalDateTime shiftStart = buildShiftDateTime(date, shift.getStartTime());
                LocalDateTime shiftEnd = buildShiftDateTime(date, shift.getEndTime());
                if (!shiftEnd.isAfter(shiftStart)) {
                    shiftEnd = shiftEnd.plusDays(1);
                }
                if (!shiftEnd.isAfter(cursor)) {
                    continue;
                }
                LocalDateTime segmentStart = shiftStart.isAfter(cursor) ? shiftStart : cursor;
                ShiftWindow window = windowMap.get(buildShiftCapacityKey(date, shift.getId()));
                if (window == null || !window.usableEnd.isAfter(segmentStart)) {
                    if (seenKeys.add(buildShiftCapacityKey(date, shift.getId()))
                            && shouldReportMissingShiftCapacity(nightShiftEnabled, nightWindow)
                            && issues.size() < MAX_SHIFT_CAPACITY_ISSUES) {
                        issues.add(buildMissingShiftCapacityIssue(workOrder, routeProcess, shift, date));
                    }
                    continue;
                }
                long usableMinutes = Duration.between(segmentStart, window.usableEnd).toMinutes();
                if (usableMinutes <= 0) {
                    if (seenKeys.add(buildShiftCapacityKey(date, shift.getId()))
                            && shouldReportMissingShiftCapacity(nightShiftEnabled, nightWindow)
                            && issues.size() < MAX_SHIFT_CAPACITY_ISSUES) {
                        issues.add(buildMissingShiftCapacityIssue(workOrder, routeProcess, shift, date));
                    }
                    continue;
                }
                if (!nightWindow || nightShiftEnabled) {
                    requiredWindowCovered = true;
                }
                remainingMinutes -= (int) Math.min(usableMinutes, remainingMinutes);
                cursor = window.usableEnd;
                if (remainingMinutes <= 0 && requiredWindowCovered) {
                    break;
                }
            }
        }
        return remainingMinutes > 0 || !requiredWindowCovered ? issues : Collections.emptyList();
    }

    private boolean shouldReportMissingShiftCapacity(boolean nightShiftEnabled, boolean nightWindow) {
        return nightShiftEnabled ? nightWindow : !nightWindow;
    }

    private ScheduleIssueDraft buildMissingShiftCapacityIssue(MesProWorkOrderDO workOrder,
                                                              MesProRouteProcessDO routeProcess,
                                                              MesCalPlanShiftDO shift,
                                                              LocalDate date) {
        String shiftName = StrUtil.blankToDefault(shift.getName(), "未命名");
        String message = isNightShift(shift)
                ? String.format("夜班工序缺少可用夜班班次或夜班产能：%s %s", date, shiftName)
                : String.format("%s %s班次产能缺失", date, shiftName);
        return ScheduleIssueDraft.blocking(ISSUE_TYPE_CAPACITY, workOrder.getId(), routeProcess.getProcessId(), null, null,
                        message)
                .withCalendarShift(date, shift.getId());
    }

    private LocalDate resolveMissingShiftIssueEndDate(MesCalPlanDO plan,
                                                      Collection<ShiftWindow> windows,
                                                      LocalDate fallbackDate) {
        LocalDate maxWindowDate = windows.stream()
                .map(window -> window.calendarDate)
                .filter(Objects::nonNull)
                .max(LocalDate::compareTo)
                .orElse(fallbackDate);
        LocalDate planEndDate = plan != null && plan.getEndDate() != null
                ? plan.getEndDate().toLocalDate()
                : maxWindowDate;
        return maxWindowDate.isAfter(planEndDate) ? maxWindowDate : planEndDate;
    }

    private String buildShiftCapacityKey(LocalDate date, Long shiftId) {
        return (date == null ? "" : date.toString()) + "|" + (shiftId == null ? "" : shiftId);
    }

    private ScheduleWindowResult allocateInfiniteWindow(LocalDateTime availableFrom, int requiredMinutes, List<ShiftWindow> windows) {
        for (ShiftWindow window : windows) {
            if (!window.usableEnd.isAfter(availableFrom)) {
                continue;
            }
            LocalDateTime startTime = window.startTime.isAfter(availableFrom) ? window.startTime : availableFrom;
            return new ScheduleWindowResult(startTime, startTime.plusMinutes(requiredMinutes), requiredMinutes);
        }
        return null;
    }

    private boolean isWindowAllowedByCalendarMode(String dateShiftMode, MesCalPlanShiftDO shift,
                                                  boolean nightShiftEnabled) {
        if (MesProScheduleCalendarRuleSupport.DATE_SHIFT_REST.equals(dateShiftMode)) {
            return false;
        }
        return nightShiftEnabled == isNightShift(shift);
    }

    private boolean isNightShift(MesCalPlanShiftDO shift) {
        return MesProScheduleCalendarRuleSupport.DATE_SHIFT_NIGHT.equals(
                MesProScheduleCalendarRuleSupport.resolveShiftCode(shift));
    }

    private void buildLinkPlans(ScheduleComputation computation) {
        for (MesProScheduleOrderDO scheduleOrder : computation.scheduleOrders) {
            List<MesProScheduleOrderProcessDO> processes = computation.scheduleOrderProcessesByOrderId
                    .getOrDefault(scheduleOrder.getId(), Collections.emptyList());
            processes = activeTopologyScheduleOrderProcesses(processes);
            Map<Long, MesProRouteProcessDO> routeProcessById = computation.routeProcessesByWorkOrderId
                    .getOrDefault(scheduleOrder.getWorkOrderId(), Collections.emptyList())
                    .stream()
                    .filter(routeProcess -> routeProcess != null && routeProcess.getId() != null)
                    .collect(Collectors.toMap(MesProRouteProcessDO::getId, routeProcess -> routeProcess,
                            (left, right) -> left, LinkedHashMap::new));
            if (!hasRouteProcessTopologySnapshot(processes) || hasInactiveTopologyPredecessor(processes)) {
                buildHistoricalSortLinkPlans(computation, scheduleOrder, processes);
                continue;
            }
            Map<Long, MesProScheduleOrderProcessDO> processByRouteProcessId = processes.stream()
                            .collect(Collectors.toMap(MesProScheduleOrderProcessDO::getRouteProcessId,
                                    item -> item, (left, right) -> left, LinkedHashMap::new));
            for (MesProScheduleOrderProcessDO process : processByRouteProcessId.values()) {
                if (process.getPredecessorRouteProcessId() == null) {
                    continue;
                }
                MesProScheduleOrderProcessDO predecessor =
                        processByRouteProcessId.get(process.getPredecessorRouteProcessId());
                if (predecessor == null) {
                    throw new IllegalStateException("排产工序直接前置快照不存在，scheduleOrderId="
                            + scheduleOrder.getId() + ", routeProcessId=" + process.getRouteProcessId());
                }
                Long predecessorProcessId = resolveRuntimeProcessId(routeProcessById, predecessor);
                Long processId = resolveRuntimeProcessId(routeProcessById, process);
                if (predecessorProcessId == null || processId == null) {
                    continue;
                }
                computation.linkPlans.add(new LinkPlan(
                        scheduleOrder.getWorkOrderId(), predecessorProcessId, processId));
            }
        }
    }

    private void buildHistoricalSortLinkPlans(ScheduleComputation computation,
                                              MesProScheduleOrderDO scheduleOrder,
                                              List<MesProScheduleOrderProcessDO> processes) {
        if (CollUtil.isEmpty(processes)) {
            return;
        }
        List<MesProScheduleOrderProcessDO> ordered = processes.stream()
                .filter(process -> process != null && process.getProcessId() != null)
                .sorted(Comparator.comparing(MesProScheduleOrderProcessDO::getSort,
                                Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(MesProScheduleOrderProcessDO::getRouteProcessId,
                                Comparator.nullsLast(Long::compareTo))
                        .thenComparing(MesProScheduleOrderProcessDO::getId,
                                Comparator.nullsLast(Long::compareTo)))
                .toList();
        for (int i = 1; i < ordered.size(); i++) {
            Long predecessorProcessId = positiveIdOrNull(ordered.get(i - 1).getProcessId());
            Long processId = positiveIdOrNull(ordered.get(i).getProcessId());
            if (predecessorProcessId == null || processId == null) {
                continue;
            }
            computation.linkPlans.add(new LinkPlan(scheduleOrder.getWorkOrderId(), predecessorProcessId, processId));
        }
    }

    private Long resolveRuntimeProcessId(Map<Long, MesProRouteProcessDO> routeProcessById,
                                         MesProScheduleOrderProcessDO scheduleOrderProcess) {
        if (scheduleOrderProcess == null) {
            return null;
        }
        MesProRouteProcessDO runtimeRouteProcess = routeProcessById.get(scheduleOrderProcess.getRouteProcessId());
        Long runtimeProcessId = runtimeRouteProcess == null ? null : positiveIdOrNull(runtimeRouteProcess.getProcessId());
        return runtimeProcessId != null ? runtimeProcessId : positiveIdOrNull(scheduleOrderProcess.getProcessId());
    }

    private Long positiveIdOrNull(Long id) {
        return id == null || id <= 0 ? null : id;
    }

    private List<MesProRouteProcessDO> orderRouteProcessesByDependency(
            ScheduleComputation computation,
            Long workOrderId,
            List<MesProRouteProcessDO> routeProcesses) {
        MesProScheduleOrderDO scheduleOrder = findScheduleOrderByWorkOrderId(computation, workOrderId);
        List<MesProScheduleOrderProcessDO> snapshotProcesses = scheduleOrder == null
                ? Collections.emptyList()
                : computation.scheduleOrderProcessesByOrderId
                .getOrDefault(scheduleOrder.getId(), Collections.emptyList());
        snapshotProcesses = activeTopologyScheduleOrderProcesses(snapshotProcesses);
        if (!hasRouteProcessTopologySnapshot(snapshotProcesses) || hasInactiveTopologyPredecessor(snapshotProcesses)) {
            return routeProcesses.stream()
                    .sorted(Comparator.comparing(MesProRouteProcessDO::getSort,
                                    Comparator.nullsLast(Integer::compareTo))
                            .thenComparing(MesProRouteProcessDO::getId, Comparator.nullsLast(Long::compareTo)))
                    .toList();
        }
        return scheduleTopologyResolver.orderRouteProcessesByDependency(
                scheduleOrder, workOrderId, snapshotProcesses, routeProcesses);
    }

    private String validateRouteProcessTopologySnapshot(
            ScheduleComputation computation,
            Long workOrderId,
            List<MesProRouteProcessDO> routeProcesses) {
        MesProScheduleOrderDO scheduleOrder = findScheduleOrderByWorkOrderId(computation, workOrderId);
        List<MesProScheduleOrderProcessDO> snapshotProcesses =
                scheduleOrder == null ? Collections.emptyList()
                        : computation.scheduleOrderProcessesByOrderId
                        .getOrDefault(scheduleOrder.getId(), Collections.emptyList());
        snapshotProcesses = activeTopologyScheduleOrderProcesses(snapshotProcesses);
        if (hasInactiveTopologyPredecessor(snapshotProcesses)) {
            return null;
        }
        if (!hasRouteProcessTopologySnapshot(snapshotProcesses)) {
            return null;
        }
        return scheduleTopologyResolver.validateRouteProcessTopologySnapshot(
                scheduleOrder, workOrderId, snapshotProcesses, routeProcesses);
    }

    private boolean hasRouteProcessTopologySnapshot(Collection<MesProScheduleOrderProcessDO> snapshotProcesses) {
        return CollUtil.isNotEmpty(snapshotProcesses)
                && snapshotProcesses.stream().anyMatch(item -> item != null
                && (item.getPredecessorRouteProcessId() != null || item.getRootProcessFlag() != null));
    }

    private List<MesProRouteProcessDO> restrictToActiveSnapshotRouteProcesses(
            List<MesProRouteProcessDO> routeProcesses,
            Collection<MesProScheduleOrderProcessDO> snapshotProcesses) {
        Set<Long> activeRouteProcessIds = activeTopologyScheduleOrderProcesses(snapshotProcesses).stream()
                .map(MesProScheduleOrderProcessDO::getRouteProcessId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (activeRouteProcessIds.isEmpty()) {
            return routeProcesses;
        }
        List<MesProRouteProcessDO> activeRouteProcesses = routeProcesses.stream()
                .filter(process -> activeRouteProcessIds.contains(process.getId()))
                .toList();
        return activeRouteProcesses.isEmpty() ? routeProcesses : activeRouteProcesses;
    }

    private boolean hasInactiveTopologyPredecessor(Collection<MesProScheduleOrderProcessDO> snapshotProcesses) {
        if (CollUtil.isEmpty(snapshotProcesses)) {
            return false;
        }
        Set<Long> activeRouteProcessIds = snapshotProcesses.stream()
                .map(MesProScheduleOrderProcessDO::getRouteProcessId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return snapshotProcesses.stream()
                .map(MesProScheduleOrderProcessDO::getPredecessorRouteProcessId)
                .filter(Objects::nonNull)
                .anyMatch(predecessorRouteProcessId -> !activeRouteProcessIds.contains(predecessorRouteProcessId));
    }

    private List<MesProScheduleOrderProcessDO> activeTopologyScheduleOrderProcesses(
            Collection<MesProScheduleOrderProcessDO> processes) {
        if (CollUtil.isEmpty(processes)) {
            return Collections.emptyList();
        }
        return processes.stream()
                .filter(this::isActiveTopologyScheduleOrderProcess)
                .toList();
    }

    private boolean isActiveTopologyScheduleOrderProcess(MesProScheduleOrderProcessDO process) {
        return process != null
                && !Boolean.FALSE.equals(process.getEnabled())
                && process.getRouteProcessId() != null;
    }

    private void hydrateMissingProductionMaterialLists(ScheduleComputation computation) {
        List<String> missingOrderNos = computation.workOrders.stream()
                .filter(workOrder -> computation.routeProcessesByWorkOrderId.containsKey(workOrder.getId()))
                .filter(workOrder -> !computation.workOrderIdsWithProductionMaterialList.contains(workOrder.getId())
                        || computation.workOrderIdsWithUnmappedProductionMaterialList.contains(workOrder.getId()))
                .map(MesProWorkOrderDO::getCode)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(missingOrderNos)) {
            return;
        }
        productionMaterialListSyncService.syncByProductionOrderNos(missingOrderNos);
        computation.workOrderIdsWithProductionMaterialList.clear();
        computation.workOrderIdsWithUnmappedProductionMaterialList.clear();
        computation.materialDemandByWorkOrderId = buildProductionMaterialDemandMap(computation, true);
        refreshMaterialDemandMasterData(computation);
    }

    private void refreshMaterialDemandMasterData(ScheduleComputation computation) {
        Set<Long> itemIds = computation.materialDemandByWorkOrderId.values().stream()
                .flatMap(demandByItemId -> demandByItemId.keySet().stream())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (itemIds.isEmpty()) {
            computation.availableStockByItemId = Collections.emptyMap();
            return;
        }
        computation.itemMap.putAll(itemService.getItemMap(itemIds));
        List<MesWmMaterialStockDO> stockList = materialStockMapper.selectListByItemIds(itemIds);
        computation.availableStockByItemId = stockList.stream()
                .collect(Collectors.groupingBy(MesWmMaterialStockDO::getItemId,
                        LinkedHashMap::new,
                        Collectors.reducing(BigDecimal.ZERO, MesWmMaterialStockDO::getQuantity, BigDecimal::add)));
    }

    private Map<Long, Map<Long, BigDecimal>> buildProductionMaterialDemandMap(ScheduleComputation computation,
                                                                               boolean recordBlockingIssues) {
        List<MesKingdeeProductionMaterialListDO> rows = productionMaterialListMapper.selectListByWorkOrderIds(computation.workOrderMap.keySet());
        Map<Long, List<MesKingdeeProductionMaterialListDO>> rowsByWorkOrderId = rows.stream()
                .filter(row -> row.getWorkOrderId() != null)
                .collect(Collectors.groupingBy(MesKingdeeProductionMaterialListDO::getWorkOrderId,
                        LinkedHashMap::new,
                        Collectors.toList()));
        Map<Long, Map<Long, BigDecimal>> demandByWorkOrderId = new LinkedHashMap<>();
        for (MesProWorkOrderDO workOrder : computation.workOrders) {
            if (!computation.routeProcessesByWorkOrderId.containsKey(workOrder.getId())) {
                continue;
            }
            List<MesKingdeeProductionMaterialListDO> workOrderRows = rowsByWorkOrderId.getOrDefault(workOrder.getId(), Collections.emptyList());
            if (CollUtil.isEmpty(workOrderRows)) {
                demandByWorkOrderId.put(workOrder.getId(), Collections.emptyMap());
                continue;
            }
            computation.workOrderIdsWithProductionMaterialList.add(workOrder.getId());
            Map<Long, BigDecimal> demandByItemId = new LinkedHashMap<>();
            for (MesKingdeeProductionMaterialListDO row : workOrderRows) {
                if (row.getChildMaterialId() == null) {
                    computation.workOrderIdsWithUnmappedProductionMaterialList.add(workOrder.getId());
                    if (recordBlockingIssues) {
                        computation.issues.add(ScheduleIssueDraft.warning(ISSUE_TYPE_MATERIAL_DEMAND, workOrder.getId(), null, null, null,
                                buildProductionMaterialChildMappingMessage(row)));
                    }
                    continue;
                }
                if (row.getRequiredQuantity() == null) {
                    computation.issues.add(ScheduleIssueDraft.warning(ISSUE_TYPE_MATERIAL_DEMAND, workOrder.getId(), null, null, row.getChildMaterialId(),
                            "生产用料清单缺少应发数量"));
                    continue;
                }
                demandByItemId.merge(row.getChildMaterialId(), row.getRequiredQuantity(), BigDecimal::add);
            }
            demandByWorkOrderId.put(workOrder.getId(), demandByItemId);
        }
        return demandByWorkOrderId;
    }

    private String buildProductionMaterialChildMappingMessage(MesKingdeeProductionMaterialListDO row) {
        String code = StrUtil.blankToDefault(row.getChildMaterialCode(), "未填写编码");
        String name = StrUtil.blankToDefault(row.getChildMaterialName(), "未填写名称");
        return "生产用料清单子项未映射本地物料：" + code + " / " + name;
    }

    private MesProScheduleCalendarWorkOrderAnalysisRespVO.ProcessAnalysisItem buildProcessAnalysis(MesProRouteProcessDO routeProcess,
                                                                                                    ProcessResourcePool pool,
                                                                                                    BigDecimal scheduledQuantity,
                                                                                                    Integer plannedDurationMinutes,
                                                                                                    LocalDateTime startTime,
                                                                                                    LocalDateTime endTime) {
        return MesProScheduleCalendarWorkOrderAnalysisRespVO.ProcessAnalysisItem.builder()
                .processId(routeProcess.getProcessId())
                .processName(resolveProcessName(pool.processName, routeProcess.getProcessId()))
                .processSort(routeProcess.getSort())
                .scheduledQuantity(scheduledQuantity)
                .capacitySource(pool.capacitySource)
                .workstationCount(pool.workstationCount)
                .workstationNames(pool.workstationNames)
                .machineCount(pool.machineCount)
                .configuredWorkerCount(pool.configuredWorkerCount)
                .currentWorkerCount(pool.currentWorkerCount)
                .effectiveHourlyCapacity(pool.effectiveHourlyCapacity)
                .plannedDurationMinutes(plannedDurationMinutes)
                .startTime(startTime)
                .endTime(endTime)
                .bottleneck(Boolean.FALSE)
                .build();
    }

    private void markBottleneck(MesProScheduleCalendarWorkOrderAnalysisRespVO analysis) {
        if (analysis == null || CollUtil.isEmpty(analysis.getProcesses())) {
            return;
        }
        MesProScheduleCalendarWorkOrderAnalysisRespVO.ProcessAnalysisItem bottleneck = analysis.getProcesses().stream()
                .filter(item -> item.getEffectiveHourlyCapacity() != null)
                .min(Comparator.comparing(MesProScheduleCalendarWorkOrderAnalysisRespVO.ProcessAnalysisItem::getEffectiveHourlyCapacity)
                        .thenComparing(item -> ObjUtil.defaultIfNull(item.getProcessSort(), Integer.MAX_VALUE)))
                .orElse(null);
        if (bottleneck == null) {
            return;
        }
        bottleneck.setBottleneck(Boolean.TRUE);
        analysis.setBottleneckProcessId(bottleneck.getProcessId());
        analysis.setBottleneckProcessName(bottleneck.getProcessName());
        analysis.setBottleneckHourlyCapacity(bottleneck.getEffectiveHourlyCapacity());
    }

    private String resolveZeroCapacityMessage(ProcessResourcePool pool) {
        if (pool.machineCount > 0) {
            return "设备工序未配置标准小时产能";
        }
        if (pool.currentWorkerCount <= 0 && pool.configuredWorkerCount <= 0) {
            return "无设备且配置人数为0";
        }
        if (!pool.workerHourlyCapacityConfigured) {
            return "无设备且单人标准小时产能为空";
        }
        return "工序有效产能为0";
    }

    private List<GanttDataRespVO> buildPreviewTasks(ScheduleComputation computation) {
        List<GanttDataRespVO> ganttTasks = new ArrayList<>();
        AtomicLong previewTaskId = new AtomicLong(-1L);
        for (MesProWorkOrderDO workOrder : computation.workOrders) {
            MesMdItemDO item = computation.itemMap.get(workOrder.getProductId());
            ganttTasks.add(new GanttDataRespVO()
                    .setId(MesBizTypeConstants.PRO_WORKORDER + "_" + workOrder.getId())
                    .setOriginalId(workOrder.getId())
                    .setType(MesBizTypeConstants.PRO_WORKORDER)
                    .setText(buildGanttText(item, workOrder.getQuantity()))
                    .setProduct(item != null ? item.getName() : null)
                    .setQuantity(workOrder.getQuantity())
                    .setProgress(BigDecimal.ZERO.floatValue()));

            for (PreviewStep step : computation.finalSteps.getOrDefault(workOrder.getId(), Collections.emptyList())) {
                ganttTasks.add(step.toGanttDataRespVO(
                        previewTaskId.getAndDecrement(),
                        computation.workstationMap.get(step.workstationId),
                        computation.processMap.get(step.processId),
                        computation.itemMap.get(step.itemId)));
            }
        }
        return ganttTasks;
    }

    private List<GanttLinkRespVO> buildPreviewLinks(ScheduleComputation computation) {
        AtomicLong linkId = new AtomicLong(1L);
        return computation.linkPlans.stream()
                .map(linkPlan -> {
                    PreviewStep source = findLastStep(computation.finalSteps.get(linkPlan.workOrderId), linkPlan.sourceProcessId);
                    PreviewStep target = findFirstStep(computation.finalSteps.get(linkPlan.workOrderId), linkPlan.targetProcessId);
                    if (source == null || target == null) {
                        return null;
                    }
                    return new GanttLinkRespVO()
                            .setId(String.valueOf(linkId.getAndIncrement()))
                            .setSource(source.ganttNodeId())
                            .setTarget(target.ganttNodeId())
                            .setType(DEPENDENCY_TYPE_FS);
                })
                .filter(Objects::nonNull)
                .toList();
    }

    private MesProAutoSchedulePreviewRespVO buildPreviewResp(ScheduleComputation computation) {
        List<ScheduleIssueDraft> previewIssues = buildPreviewIssues(computation.issues);
        MesProAutoSchedulePreviewRespVO respVO = new MesProAutoSchedulePreviewRespVO();
        respVO.setPreviewOnly(Boolean.TRUE);
        respVO.setCalendarContextToken(computation.calendarContext == null ? null : computation.calendarContext.token);
        respVO.setCalendarSummary(computation.calendarSummary);
        respVO.setSummary(buildSummary(computation, previewIssues));
        respVO.setTasks(computation.previewTasks);
        respVO.setLinks(computation.previewLinks);
        respVO.setIssues(buildIssueRespList(previewIssues.stream().map(issue -> issue.toDO(issue.id)).toList()));
        respVO.setWorkOrderAnalyses(computation.workOrderAnalyses);
        return respVO;
    }

    private MesProAutoScheduleReplanPreviewRespVO buildReplanPreviewResp(ScheduleComputation computation) {
        List<ScheduleIssueDraft> previewIssues = buildPreviewIssues(computation.issues);
        MesProAutoScheduleReplanPreviewRespVO respVO = new MesProAutoScheduleReplanPreviewRespVO();
        respVO.setPreviewOnly(Boolean.TRUE);
        respVO.setCalendarContextToken(computation.calendarContext == null ? null : computation.calendarContext.token);
        respVO.setCalendarSummary(computation.calendarSummary);
        respVO.setSummary(buildSummary(computation, previewIssues));
        respVO.setTasks(computation.previewTasks);
        respVO.setLinks(computation.previewLinks);
        respVO.setIssues(buildIssueRespList(previewIssues.stream().map(issue -> issue.toDO(issue.id)).toList()));
        respVO.setWorkOrderAnalyses(computation.workOrderAnalyses);
        respVO.setProtectedTasks(buildProtectedTaskRespList(computation));
        return respVO;
    }

    private List<ScheduleIssueDraft> buildPreviewIssues(List<ScheduleIssueDraft> issues) {
        return issues;
    }

    private List<MesProAutoScheduleProtectedTaskRespVO> buildProtectedTaskRespList(ScheduleComputation computation) {
        if (CollUtil.isEmpty(computation.preservedTasks)) {
            return Collections.emptyList();
        }
        return computation.preservedTasks.stream()
                .map(task -> {
                    MesProAutoScheduleProtectedTaskRespVO respVO = new MesProAutoScheduleProtectedTaskRespVO();
                    respVO.setTaskId(task.getId());
                    respVO.setTaskCode(task.getCode());
                    respVO.setWorkOrderId(task.getWorkOrderId());
                    respVO.setProcessId(task.getProcessId());
                    respVO.setWorkstationId(task.getWorkstationId());
                    respVO.setStatus(task.getStatus());
                    respVO.setStartTime(task.getStartTime());
                    respVO.setEndTime(task.getEndTime());
                    respVO.setProtectionReason(computation.protectionReasonByTaskId.get(task.getId()));
                    MesProWorkOrderDO workOrder = computation.workOrderMap.get(task.getWorkOrderId());
                    if (workOrder != null) {
                        respVO.setWorkOrderCode(workOrder.getCode());
                    }
                    cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO process =
                            computation.processMap.get(task.getProcessId());
                    if (process != null) {
                        respVO.setProcessName(process.getName());
                    }
                    MesMdWorkstationDO workstation = computation.workstationMap.get(task.getWorkstationId());
                    if (workstation != null) {
                        respVO.setWorkstationName(workstation.getName());
                    }
                    MesProTaskScheduleExtDO ext = computation.taskExtMap.get(task.getId());
                    respVO.setScheduleSource(ext != null ? ext.getScheduleSource() : SCHEDULE_SOURCE_MANUAL);
                    respVO.setLocked(ext != null && Boolean.TRUE.equals(ext.getLocked()));
                    return respVO;
                })
                .toList();
    }

    private MesProAutoScheduleSummaryRespVO buildSummary(ScheduleComputation computation, List<ScheduleIssueDraft> issues) {
        MesProAutoScheduleSummaryRespVO summary = new MesProAutoScheduleSummaryRespVO();
        summary.setWorkOrderCount(computation.workOrders.size());
        summary.setGeneratedTaskCount(computation.generatedTasks.size());
        summary.setPreservedTaskCount(computation.preservedTasks.size());
        summary.setBlockingIssueCount((int) issues.stream().filter(issue -> ISSUE_SEVERITY_BLOCKING.equals(issue.severity)).count());
        summary.setShortageCount((int) issues.stream().filter(issue -> ISSUE_TYPE_MATERIAL.equals(issue.issueType)).count());

        List<LocalDateTime> startTimes = computation.finalSteps.values().stream()
                .flatMap(Collection::stream)
                .map(step -> step.startTime)
                .filter(Objects::nonNull)
                .toList();
        List<LocalDateTime> endTimes = computation.finalSteps.values().stream()
                .flatMap(Collection::stream)
                .map(step -> step.endTime)
                .filter(Objects::nonNull)
                .toList();
        summary.setStartTime(startTimes.stream().min(LocalDateTime::compareTo).orElse(null));
        summary.setEndTime(endTimes.stream().max(LocalDateTime::compareTo).orElse(null));
        return summary;
    }

    private List<MesProAutoScheduleIssueRespVO> buildIssueRespList(List<MesProScheduleIssueDO> issues) {
        if (CollUtil.isEmpty(issues)) {
            return Collections.emptyList();
        }
        Set<Long> workOrderIds = issues.stream().map(MesProScheduleIssueDO::getWorkOrderId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> processIds = issues.stream().map(MesProScheduleIssueDO::getProcessId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> workstationIds = issues.stream().map(MesProScheduleIssueDO::getWorkstationId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> itemIds = issues.stream().map(MesProScheduleIssueDO::getMaterialId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> shiftIds = issues.stream().map(MesProScheduleIssueDO::getShiftId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, MesProWorkOrderDO> workOrderMap = workOrderService.getWorkOrderMap(workOrderIds);
        Map<Long, MesMdWorkstationDO> workstationMap = workstationIds.isEmpty()
                ? Collections.emptyMap()
                : workstationMapper.selectByIds(workstationIds).stream().collect(Collectors.toMap(MesMdWorkstationDO::getId, workstation -> workstation));
        Map<Long, MesMdItemDO> itemMap = itemIds.isEmpty() ? Collections.emptyMap() : itemService.getItemMap(itemIds);
        Map<Long, cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO> processMap = processIds.isEmpty()
                ? Collections.emptyMap()
                : processService.getProcessMap(processIds);

        Map<Long, MesCalPlanShiftDO> shiftMap = new HashMap<>();
        if (CollUtil.isNotEmpty(shiftIds)) {
            for (Long shiftId : shiftIds) {
                MesCalPlanShiftDO shift = this.shiftMapFromLoaded(shiftId);
                if (shift != null) {
                    shiftMap.put(shiftId, shift);
                }
            }
        }

        return issues.stream().map(issue -> {
            MesProAutoScheduleIssueRespVO respVO = new MesProAutoScheduleIssueRespVO();
            respVO.setId(issue.getId());
            respVO.setIssueType(issue.getIssueType());
            respVO.setSeverity(issue.getSeverity());
            respVO.setWorkOrderId(issue.getWorkOrderId());
            respVO.setTaskId(issue.getTaskId());
            respVO.setProcessId(issue.getProcessId());
            respVO.setWorkstationId(issue.getWorkstationId());
            respVO.setMaterialId(issue.getMaterialId());
            respVO.setCalendarDate(issue.getCalendarDate());
            respVO.setShiftId(issue.getShiftId());
            respVO.setRequiredQty(issue.getRequiredQty());
            respVO.setAvailableQty(issue.getAvailableQty());
            respVO.setShortageQty(issue.getShortageQty());
            respVO.setMessage(issue.getMessage());
            respVO.setResolved(issue.getResolved());
            respVO.setStatus(issue.getStatus());
            respVO.setSourceType(issue.getSourceType());
            respVO.setSourceId(issue.getSourceId());
            respVO.setResolutionReason(issue.getResolutionReason());
            respVO.setResolvedBy(issue.getResolvedBy());
            respVO.setResolvedAt(issue.getResolvedAt());

            MesProWorkOrderDO workOrder = issue.getWorkOrderId() == null ? null : workOrderMap.get(issue.getWorkOrderId());
            if (workOrder != null) {
                respVO.setWorkOrderCode(workOrder.getCode());
            }
            MesMdWorkstationDO workstation = issue.getWorkstationId() == null ? null : workstationMap.get(issue.getWorkstationId());
            if (workstation != null) {
                respVO.setWorkstationName(workstation.getName());
            }
            MesMdItemDO item = issue.getMaterialId() == null ? null : itemMap.get(issue.getMaterialId());
            if (item != null) {
                respVO.setMaterialCode(item.getCode());
                respVO.setMaterialName(item.getName());
            }
            cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO process =
                    issue.getProcessId() == null ? null : processMap.get(issue.getProcessId());
            if (process != null) {
                respVO.setProcessName(process.getName());
            }
            MesCalPlanShiftDO shift = issue.getShiftId() == null ? null : shiftMap.get(issue.getShiftId());
            if (shift != null) {
                respVO.setShiftName(shift.getName());
            }
            return respVO;
        }).toList();
    }

    private Map<String, ProcessResourcePool> buildProcessResourcePools(ScheduleComputation computation,
                                                                       List<MesMdWorkstationDO> workstations) {
        if (CollUtil.isEmpty(workstations)) {
            return Collections.emptyMap();
        }
        List<MesMdWorkstationDO> eligibleWorkstations = workstations.stream()
                .filter(workstation -> workstation.getProductionLineId() != null)
                .filter(workstation -> {
                    MesMdProductionLineDO line = computation.lineMap.get(workstation.getProductionLineId());
                    return line != null && ObjUtil.equal(line.getStatus(), CommonStatusEnum.ENABLE.getStatus());
                })
                .toList();
        if (eligibleWorkstations.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> workstationIds = eligibleWorkstations.stream().map(MesMdWorkstationDO::getId).toList();
        Map<Long, MesMdWorkstationCapacityMetrics> capacityMetrics = workstationCapacityService.getCapacityMetrics(eligibleWorkstations, BigDecimal.ONE);
        Map<Long, List<MesMdWorkstationMachineDO>> machinesByWorkstationId = ObjUtil.defaultIfNull(
                        workstationMachineService.getWorkstationMachineListByWorkstationIds(workstationIds),
                        Collections.<MesMdWorkstationMachineDO>emptyList())
                .stream()
                .collect(Collectors.groupingBy(MesMdWorkstationMachineDO::getWorkstationId, LinkedHashMap::new, Collectors.toList()));
        Map<String, ProcessResourcePool> poolMap = new LinkedHashMap<>();
        for (MesMdWorkstationDO workstation : eligibleWorkstations) {
            String key = lineProcessKey(workstation.getProductionLineId(), workstation.getProcessId());
            ProcessResourcePool pool = poolMap.computeIfAbsent(key, ignored ->
                    new ProcessResourcePool(workstation.getProductionLineId(),
                            workstation.getProcessId(),
                            resolveProcessName(computation.processMap.get(workstation.getProcessId()) != null
                                    ? computation.processMap.get(workstation.getProcessId()).getName() : null, workstation.getProcessId())));
            MesMdWorkstationCapacityMetrics metrics = capacityMetrics.getOrDefault(workstation.getId(),
                    MesMdWorkstationCapacityMetrics.builder()
                            .configuredWorkerCount(0)
                            .currentWorkerCount(0)
                            .machineryStandardHourlyCapacity(BigDecimal.ZERO)
                            .todayCapacity(BigDecimal.ZERO)
                            .build());
            List<MesMdWorkstationMachineDO> machines = machinesByWorkstationId.getOrDefault(workstation.getId(), Collections.emptyList());
            pool.addWorkstation(workstation, metrics, machines);
        }
        return poolMap;
    }

    private int calculateRequiredProcessMinutes(BigDecimal workOrderQuantity,
                                                MesProRouteProcessDO routeProcess,
                                                BigDecimal effectiveHourlyCapacity,
                                                MesProScheduleOrderProcessDO scheduleOrderProcess) {
        if (scheduleOrderProcess != null
                && MesProScheduleCapacityModeEnum.INFINITE_FORMULA.getMode().equals(scheduleOrderProcess.getCapacityMode())) {
            BigDecimal quantityFactor = scheduleOrderProcess.getInfiniteDurationQuantityFactor();
            BigDecimal baseMinutes = scheduleOrderProcess.getInfiniteDurationBaseMinutes();
            if (quantityFactor == null || baseMinutes == null || workOrderQuantity == null) {
                throw exception(PRO_AUTO_SCHEDULE_INFINITE_DURATION_FORMULA_REQUIRED);
            }
            return quantityFactor.multiply(workOrderQuantity)
                    .add(baseMinutes)
                    .setScale(0, RoundingMode.UP)
                    .intValue();
        }
        BigDecimal capacity = effectiveHourlyCapacity == null ? BigDecimal.ZERO : effectiveHourlyCapacity;
        if (capacity.compareTo(BigDecimal.ZERO) <= 0 || workOrderQuantity == null) {
            return Integer.MAX_VALUE;
        }
        int totalMinutes = workOrderQuantity
                .divide(capacity, 8, RoundingMode.UP)
                .multiply(BigDecimal.valueOf(60))
                .setScale(0, RoundingMode.UP)
                .intValue();
        totalMinutes += ObjUtil.defaultIfNull(routeProcess.getPrepareTime(), 0);
        totalMinutes += ObjUtil.defaultIfNull(routeProcess.getWaitTime(), 0);
        return Math.max(totalMinutes, 1);
    }

    private void syncScheduleOrderPlanFields(ScheduleComputation computation) {
        for (MesProScheduleOrderDO scheduleOrder : computation.scheduleOrders) {
            List<PreviewStep> steps = computation.finalSteps.getOrDefault(scheduleOrder.getWorkOrderId(), Collections.emptyList());
            if (CollUtil.isEmpty(steps)) {
                syncLatestStartRejectedPlan(computation, scheduleOrder);
                continue;
            }
            LocalDateTime plannedStartTime = steps.stream()
                    .map(step -> step.startTime)
                    .filter(Objects::nonNull)
                    .min(LocalDateTime::compareTo)
                    .orElse(null);
            LocalDateTime plannedEndTime = steps.stream()
                    .map(step -> step.endTime)
                    .filter(Objects::nonNull)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);
            LocalDateTime latestStartTime = calculateLatestStartTime(computation, scheduleOrder, steps);
            MesProScheduleOrderDO updateObj = new MesProScheduleOrderDO();
            updateObj.setId(scheduleOrder.getId());
            updateObj.setStatus(resolveAppliedScheduleOrderStatus(scheduleOrder));
            updateObj.setPlannedStartTime(plannedStartTime);
            updateObj.setPlannedEndTime(plannedEndTime);
            updateObj.setLatestStartTime(latestStartTime);
            updateObj.setDelayRiskFlag(plannedEndTime != null && scheduleOrder.getPromiseDate() != null
                    && plannedEndTime.toLocalDate().isAfter(scheduleOrder.getPromiseDate()));
            updateObj.setStartRiskFlag(plannedStartTime != null && latestStartTime != null
                    && plannedStartTime.isAfter(latestStartTime));
            scheduleOrderMapper.updateById(updateObj);
        }
    }

    private Integer resolveAppliedScheduleOrderStatus(MesProScheduleOrderDO scheduleOrder) {
        Integer status = scheduleOrder.getStatus();
        if (ObjUtil.equal(status, MesProScheduleOrderStatusEnum.CANCELED.getStatus())
                || ObjUtil.equal(status, MesProScheduleOrderStatusEnum.FINISHED.getStatus())
                || ObjUtil.equal(status, MesProScheduleOrderStatusEnum.IN_PROGRESS.getStatus())) {
            return status;
        }
        return MesProScheduleOrderStatusEnum.SCHEDULED.getStatus();
    }

    private void syncLatestStartRejectedPlan(ScheduleComputation computation, MesProScheduleOrderDO scheduleOrder) {
        RejectedLatestStartPlan rejectedPlan = computation.latestStartRejectedPlans.get(scheduleOrder.getWorkOrderId());
        if (rejectedPlan == null) {
            return;
        }
        MesProScheduleOrderDO updateObj = new MesProScheduleOrderDO();
        updateObj.setId(scheduleOrder.getId());
        updateObj.setPlannedStartTime(rejectedPlan.plannedStartTime);
        updateObj.setPlannedEndTime(rejectedPlan.plannedEndTime);
        updateObj.setLatestStartTime(rejectedPlan.latestStartTime);
        updateObj.setDelayRiskFlag(rejectedPlan.plannedEndTime != null && scheduleOrder.getPromiseDate() != null
                && rejectedPlan.plannedEndTime.toLocalDate().isAfter(scheduleOrder.getPromiseDate()));
        updateObj.setStartRiskFlag(rejectedPlan.plannedStartTime != null && rejectedPlan.latestStartTime != null
                && rejectedPlan.plannedStartTime.isAfter(rejectedPlan.latestStartTime));
        scheduleOrderMapper.updateById(updateObj);
    }

    private LocalDateTime calculateLatestStartTime(ScheduleComputation computation, MesProScheduleOrderDO scheduleOrder, List<PreviewStep> steps) {
        if (scheduleOrder.getPromiseDate() == null || CollUtil.isEmpty(steps)) {
            return null;
        }
        LocalDateTime cursor = scheduleOrder.getPromiseDate().plusDays(1).atStartOfDay();
        List<PreviewStep> orderedSteps = steps.stream()
                .filter(step -> step.startTime != null && step.endTime != null)
                .sorted(Comparator.comparing((PreviewStep step) -> step.startTime)
                        .thenComparing(step -> step.endTime))
                .toList();
        for (int i = orderedSteps.size() - 1; i >= 0; i--) {
            PreviewStep step = orderedSteps.get(i);
            int plannedMinutes = (int) Duration.between(step.startTime, step.endTime).toMinutes();
            if (plannedMinutes <= 0) {
                continue;
            }
            MesMdWorkstationDO workstation = computation.workstationMap.get(step.workstationId);
            if (workstation == null || workstation.getProductionLineId() == null) {
                MesProScheduleOrderProcessDO scheduleOrderProcess = findScheduleOrderProcessByProcessId(
                        computation, scheduleOrder.getWorkOrderId(), step.processId);
                int routeWindowMinutes = resolveRouteProcessDailyWindowMinutes(scheduleOrderProcess);
                if (routeWindowMinutes <= 0) {
                    return cursor.minusMinutes(plannedMinutes);
                }
                LocalDateTime routeWindowStart = computation.requestStartTime == null ? step.startTime : computation.requestStartTime;
                List<ShiftWindow> routeWindows = buildRouteProcessShiftWindows(computation, scheduleOrderProcess,
                        routeWindowStart, plannedMinutes);
                cursor = consumeBackwardWindows(cursor, plannedMinutes, routeWindows);
                continue;
            }
            MesProScheduleOrderProcessDO scheduleOrderProcess = findScheduleOrderProcessByProcessId(
                    computation, scheduleOrder.getWorkOrderId(), step.processId);
            List<ShiftWindow> windows = filterWindowsForScheduleProcess(computation,
                    computation.shiftWindowsByLineId.getOrDefault(workstation.getProductionLineId(), Collections.emptyList()),
                    scheduleOrderProcess);
            cursor = consumeBackwardWindows(cursor, plannedMinutes, windows);
        }
        return cursor;
    }

    private LocalDateTime consumeBackwardWindows(LocalDateTime latestEndTime, int requiredMinutes, List<ShiftWindow> windows) {
        int remainingMinutes = requiredMinutes;
        LocalDateTime cursor = latestEndTime;
        List<ShiftWindow> orderedWindows = windows.stream()
                .filter(window -> window.startTime.isBefore(latestEndTime))
                .sorted(Comparator.comparing((ShiftWindow window) -> window.startTime).reversed())
                .toList();
        for (ShiftWindow window : orderedWindows) {
            LocalDateTime segmentEnd = window.usableEnd.isBefore(cursor) ? window.usableEnd : cursor;
            if (!segmentEnd.isAfter(window.startTime)) {
                continue;
            }
            long usableMinutes = Duration.between(window.startTime, segmentEnd).toMinutes();
            if (usableMinutes >= remainingMinutes) {
                return segmentEnd.minusMinutes(remainingMinutes);
            }
            remainingMinutes -= (int) usableMinutes;
            cursor = window.startTime;
        }
        return cursor.minusMinutes(remainingMinutes);
    }

    private String lineProcessKey(Long lineId, Long processId) {
        return LineProcessIdentity.availabilityKey(lineId, processId);
    }

    private String resolveAvailabilityKey(ProcessLineCandidate processCandidate,
                                          MesProRouteProcessDO routeProcess,
                                          MesProScheduleOrderProcessDO scheduleOrderProcess) {
        if (StrUtil.isNotBlank(processCandidate.availabilityKey)) {
            return processCandidate.availabilityKey;
        }
        return lineProcessKey(processCandidate.lineId, routeProcess.getProcessId());
    }

    private String routeProcessAvailabilityKey(MesProRouteProcessDO routeProcess,
                                               MesProScheduleOrderProcessDO scheduleOrderProcess) {
        Long routeProcessId = routeProcess == null ? null : routeProcess.getId();
        if (routeProcessId == null && scheduleOrderProcess != null) {
            routeProcessId = scheduleOrderProcess.getRouteProcessId();
        }
        if (routeProcessId != null) {
            return RouteProcessIdentity.availabilityKey(routeProcessId);
        }
        Long routeId = routeProcess == null ? null : routeProcess.getRouteId();
        Long processId = routeProcess == null ? null : routeProcess.getProcessId();
        return RouteProcessIdentity.legacyAvailabilityKey(routeId, processId);
    }

    private String resolveItemCode(MesMdItemDO item) {
        return item != null ? item.getCode() : null;
    }

    private String resolveItemName(MesMdItemDO item) {
        return item != null ? item.getName() : null;
    }

    private String resolveProcessName(String processName, Long processId) {
        if (processName != null && !processName.isBlank()) {
            return processName;
        }
        return processId != null ? "工序#" + processId : "";
    }

    private Map<Long, List<ShiftWindow>> buildShiftWindows(ScheduleComputation computation,
                                                           List<MesProCapacityPlanDO> capacityPlanList,
                                                           List<MesProCapacityActualDO> capacityActualList) {
        Map<Long, List<ShiftWindow>> windowsByLineId = new LinkedHashMap<>();
        if (CAPACITY_MODE_ACTUAL.equals(computation.capacityMode)) {
            for (MesProCapacityActualDO capacity : capacityActualList) {
                addShiftWindow(computation, windowsByLineId, capacity.getLineId(), capacity.getCalendarDate(),
                        capacity.getShiftId(), capacity.getCapacityMinutes());
            }
        } else {
            for (MesProCapacityPlanDO capacity : capacityPlanList) {
                addShiftWindow(computation, windowsByLineId, capacity.getLineId(), capacity.getCalendarDate(),
                        capacity.getShiftId(), capacity.getCapacityMinutes());
            }
        }
        windowsByLineId.values().forEach(list -> list.sort(Comparator.comparing(window -> window.startTime)));
        return windowsByLineId;
    }

    private void addShiftWindow(ScheduleComputation computation, Map<Long, List<ShiftWindow>> windowsByLineId,
                                Long lineId, LocalDateTime calendarDate, Long shiftId, Integer capacityMinutes) {
        if (lineId == null || calendarDate == null || shiftId == null || capacityMinutes == null || capacityMinutes <= 0) {
            return;
        }
        MesMdProductionLineDO line = computation.lineMap.get(lineId);
        MesCalPlanShiftDO shift = computation.shiftMap.get(shiftId);
        MesCalPlanDO plan = line == null ? null : computation.planMap.get(line.getCalendarPlanId());
        if (line == null || shift == null || plan == null) {
            return;
        }
        LocalDate date = calendarDate.toLocalDate();
        if (plan.getStartDate() != null && date.isBefore(plan.getStartDate().toLocalDate())) {
            return;
        }
        if (plan.getEndDate() != null && date.isAfter(plan.getEndDate().toLocalDate())) {
            return;
        }
        LocalDateTime shiftStart = buildShiftDateTime(date, shift.getStartTime());
        LocalDateTime shiftEnd = buildShiftDateTime(date, shift.getEndTime());
        if (!shiftEnd.isAfter(shiftStart)) {
            shiftEnd = shiftEnd.plusDays(1);
        }
        LocalDateTime usableEnd = shiftStart.plusMinutes(capacityMinutes);
        if (usableEnd.isAfter(shiftEnd)) {
            usableEnd = shiftEnd;
        }
        if (!usableEnd.isAfter(shiftStart)) {
            return;
        }
        windowsByLineId.computeIfAbsent(lineId, key -> new ArrayList<>())
                .add(new ShiftWindow(lineId, shiftId, shift, date, shiftStart, usableEnd));
    }

    private ScheduleWindowResult allocateWindow(LocalDateTime availableFrom, int requiredMinutes, List<ShiftWindow> windows) {
        LocalDateTime startTime = null;
        int remainingMinutes = requiredMinutes;
        for (ShiftWindow window : windows) {
            if (!window.usableEnd.isAfter(availableFrom)) {
                continue;
            }
            LocalDateTime segmentStart = window.startTime.isAfter(availableFrom) ? window.startTime : availableFrom;
            if (!window.usableEnd.isAfter(segmentStart)) {
                continue;
            }
            if (startTime == null) {
                startTime = segmentStart;
            }
            long usableMinutes = Duration.between(segmentStart, window.usableEnd).toMinutes();
            if (usableMinutes >= remainingMinutes) {
                return new ScheduleWindowResult(startTime, segmentStart.plusMinutes(remainingMinutes), requiredMinutes);
            }
            remainingMinutes -= (int) usableMinutes;
            availableFrom = window.usableEnd;
        }
        return null;
    }

    private List<PlannedTask> allocateFiniteProcessPlans(LocalDateTime availableFrom, int requiredMinutes, List<ShiftWindow> windows,
                                                         MesProWorkOrderDO workOrder, MesProRouteProductDO routeProduct,
                                                         MesProRouteProcessDO routeProcess, ProcessResourcePool pool,
                                                         Long lineId, String lineName, MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                         BigDecimal scheduledQuantity) {
        List<ShiftWindow> filteredWindows = windows.stream()
                .filter(window -> window.usableEnd.isAfter(availableFrom))
                .toList();
        if (CollUtil.isEmpty(filteredWindows)) {
            return Collections.emptyList();
        }
        return allocateSegmentedProcessPlans(availableFrom, requiredMinutes, filteredWindows, workOrder,
                routeProduct, routeProcess, scheduleOrderProcess, pool, lineId, lineName, scheduledQuantity);
    }

    private List<PlannedTask> allocateSegmentedProcessPlans(LocalDateTime availableFrom, int requiredMinutes,
                                                            List<ShiftWindow> filteredWindows,
                                                            MesProWorkOrderDO workOrder,
                                                            MesProRouteProductDO routeProduct,
                                                             MesProRouteProcessDO routeProcess,
                                                             MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                             ProcessResourcePool pool,
                                                            Long lineId,
                                                            String lineName,
                                                            BigDecimal scheduledQuantity) {
        List<PlannedTask> plans = new ArrayList<>();
        LocalDateTime cursor = availableFrom;
        int remainingMinutes = requiredMinutes;
        BigDecimal targetQuantity = normalizeScheduledQuantity(scheduledQuantity, workOrder.getQuantity());
        for (ShiftWindow window : filteredWindows) {
            if (!window.usableEnd.isAfter(cursor)) {
                continue;
            }
            LocalDateTime segmentStart = window.startTime.isAfter(cursor) ? window.startTime : cursor;
            if (!window.usableEnd.isAfter(segmentStart)) {
                continue;
            }
            long usableMinutes = Duration.between(segmentStart, window.usableEnd).toMinutes();
            int segmentMinutes = (int) Math.min(usableMinutes, remainingMinutes);
            if (segmentMinutes <= 0) {
                continue;
            }
            LocalDateTime segmentEnd = segmentStart.plusMinutes(segmentMinutes);
            BigDecimal segmentQuantity = allocateSegmentQuantity(targetQuantity, segmentMinutes, requiredMinutes);
            plans.add(buildPlannedTask(workOrder, routeProduct, routeProcess, scheduleOrderProcess, pool, lineId, lineName,
                    segmentStart, segmentEnd, segmentMinutes, segmentQuantity));
            remainingMinutes -= segmentMinutes;
            cursor = segmentEnd;
            if (remainingMinutes <= 0) {
                break;
            }
        }
        if (remainingMinutes > 0) {
            return Collections.emptyList();
        }
        BigDecimal quantityDiff = targetQuantity.subtract(plans.stream()
                .map(plan -> plan.quantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        if (quantityDiff.compareTo(BigDecimal.ZERO) != 0 && !plans.isEmpty()) {
            PlannedTask lastPlan = plans.get(plans.size() - 1);
            lastPlan.quantity = lastPlan.quantity.add(quantityDiff);
        }
        for (int i = 0; i < plans.size(); i++) {
            plans.get(i).segmentIndex = i + 1;
        }
        return plans;
    }

    private BigDecimal allocateSegmentQuantity(BigDecimal targetQuantity, int segmentMinutes, int requiredMinutes) {
        if (targetQuantity == null) {
            return null;
        }
        return targetQuantity
                .multiply(BigDecimal.valueOf(segmentMinutes))
                .divide(BigDecimal.valueOf(requiredMinutes), 0, RoundingMode.HALF_UP);
    }

    private List<PlannedTask> allocateInfiniteProcessPlans(LocalDateTime availableFrom, int requiredMinutes, List<ShiftWindow> windows,
                                                           MesProWorkOrderDO workOrder, MesProRouteProductDO routeProduct,
                                                           MesProRouteProcessDO routeProcess, ProcessResourcePool pool,
                                                           Long lineId, String lineName, MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                           BigDecimal scheduledQuantity) {
        if (scheduleOrderProcess != null && Boolean.TRUE.equals(scheduleOrderProcess.getNightShiftEnabled())) {
            return allocateFiniteProcessPlans(availableFrom, requiredMinutes, windows, workOrder, routeProduct,
                    routeProcess, pool, lineId, lineName, scheduleOrderProcess, scheduledQuantity);
        }
        ScheduleWindowResult windowResult = allocateInfiniteWindow(availableFrom, requiredMinutes, windows);
        if (windowResult == null) {
            return Collections.emptyList();
        }
        PlannedTask plan = buildPlannedTask(workOrder, routeProduct, routeProcess, scheduleOrderProcess, pool,
                lineId, lineName, windowResult.startTime, windowResult.endTime, windowResult.minutes,
                normalizeScheduledQuantity(scheduledQuantity, workOrder.getQuantity()));
        plan.segmentIndex = 1;
        return List.of(plan);
    }

    private PlannedTask buildPlannedTask(MesProWorkOrderDO workOrder, MesProRouteProductDO routeProduct,
                                          MesProRouteProcessDO routeProcess,
                                          MesProScheduleOrderProcessDO scheduleOrderProcess, ProcessResourcePool pool,
                                          Long lineId, String lineName, LocalDateTime startTime, LocalDateTime endTime,
                                          int plannedDurationMinutes, BigDecimal quantity) {
        PlannedTask plan = new PlannedTask();
        plan.workOrderId = workOrder.getId();
        plan.routeId = routeProduct.getRouteId();
        plan.processId = routeProcess.getProcessId();
        plan.scheduleOrderProcessId = scheduleOrderProcess == null ? null : scheduleOrderProcess.getId();
        plan.itemId = workOrder.getProductId();
        plan.clientId = workOrder.getClientId();
        plan.workstationId = pool.primaryWorkstationId;
        plan.lineId = lineId;
        plan.lineName = lineName;
        plan.quantity = normalizeTaskQuantity(quantity == null ? workOrder.getQuantity() : quantity);
        plan.startTime = startTime;
        plan.endTime = endTime;
        plan.durationBlocks = Math.max(1, (int) Math.ceil(plannedDurationMinutes / 480D));
        plan.colorCode = routeProcess.getColorCode();
        plan.plannedDurationMinutes = plannedDurationMinutes;
        plan.segmentIndex = 1;
        return plan;
    }

    private LocalDateTime normalizeRequestStartTime(LocalDateTime requestStartTime, boolean replanMode) {
        if (requestStartTime == null || !replanMode) {
            return requestStartTime;
        }
        return requestStartTime.toLocalDate().atStartOfDay();
    }

    private LocalDateTime resolveEffectiveRequestStartTime(LocalDateTime requestStartTime,
                                                           MesProScheduleCalendarRulesRespVO calendarSummary,
                                                           boolean replanMode) {
        if (requestStartTime == null || calendarSummary == null || calendarSummary.getSimulationCurrentDate() == null) {
            return requestStartTime;
        }
        if (replanMode) {
            return requestStartTime;
        }
        LocalDate simulationCurrentDate = parseCalendarDate(calendarSummary.getSimulationCurrentDate());
        return maxTime(requestStartTime, LocalDateTime.of(simulationCurrentDate, requestStartTime.toLocalTime()));
    }

    private AutoScheduleCalendarContext buildCalendarContext(ScheduleComputation computation,
                                                             List<MesProCapacityPlanDO> capacityPlanList,
                                                             List<MesProCapacityActualDO> capacityActualList,
                                                             MesProScheduleCalendarRulesRespVO calendarSummary,
                                                             boolean includeProcessCalendarRules) {
        LocalDate horizonStartDate = computation.requestStartTime.toLocalDate();
        LocalDate horizonEndDate = resolveCalendarHorizonEnd(computation, capacityPlanList, capacityActualList, horizonStartDate);
        Set<String> holidayDateSet = loadHolidayDateSet(horizonStartDate, horizonEndDate);
        Map<String, String> effectiveShiftModeByDate = new LinkedHashMap<>();
        for (LocalDate cursor = horizonStartDate; !cursor.isAfter(horizonEndDate); cursor = cursor.plusDays(1)) {
            effectiveShiftModeByDate.put(cursor.toString(), resolveDateShiftMode(calendarSummary, cursor, holidayDateSet));
        }

        Map<String, Object> tokenPayload = new LinkedHashMap<>();
        tokenPayload.put("timeZone", CALENDAR_CONTEXT_TIME_ZONE);
        tokenPayload.put("capacityMode", computation.capacityMode);
        tokenPayload.put("requestStartTime", computation.requestStartTime.toString());
        tokenPayload.put("horizonStartDate", horizonStartDate.toString());
        tokenPayload.put("horizonEndDate", horizonEndDate.toString());
        tokenPayload.put("simulationCurrentDate", calendarSummary.getSimulationCurrentDate());
        tokenPayload.put("weekendRestMode",
                normalizeWeekendRestMode(calendarSummary.getWeekendRestMode()));
        tokenPayload.put("skipStatutoryHolidays",
                Boolean.TRUE.equals(calendarSummary.getSkipStatutoryHolidays()));
        tokenPayload.put("dateShiftModeByDate",
                filterDateShiftModeByDate(
                        normalizeDateShiftModeByDate(calendarSummary.getDateShiftModeByDate()),
                        horizonStartDate,
                        horizonEndDate));
        tokenPayload.put("holidayDateSet", new ArrayList<>(holidayDateSet));
        tokenPayload.put("effectiveShiftModeByDate", effectiveShiftModeByDate);
        tokenPayload.put("lineIds", computation.lineMap.keySet().stream().sorted().toList());
        if (includeProcessCalendarRules) {
            tokenPayload.put("processCalendarRules", buildProcessCalendarRuleTokenPayload(computation,
                    horizonStartDate, horizonEndDate));
        }
        String token = DigestUtil.sha256Hex(JsonUtils.toJsonString(tokenPayload));

        return new AutoScheduleCalendarContext(horizonStartDate, horizonEndDate, holidayDateSet, effectiveShiftModeByDate, token);
    }

    private Map<Long, AutoScheduleCalendarContext> buildProcessCalendarContexts(ScheduleComputation computation,
                                                                                List<MesProCapacityPlanDO> capacityPlanList,
                                                                                List<MesProCapacityActualDO> capacityActualList) {
        if (CollUtil.isEmpty(computation.processCalendarSummariesByRuleId)) {
            return Collections.emptyMap();
        }
        Map<Long, AutoScheduleCalendarContext> result = new LinkedHashMap<>();
        for (Map.Entry<Long, MesProScheduleCalendarRulesRespVO> entry : computation.processCalendarSummariesByRuleId.entrySet()) {
            result.put(entry.getKey(), buildCalendarContext(computation, capacityPlanList, capacityActualList,
                    entry.getValue(), false));
        }
        return result;
    }

    private Map<String, Object> buildProcessCalendarRuleTokenPayload(ScheduleComputation computation,
                                                                     LocalDate horizonStartDate,
                                                                     LocalDate horizonEndDate) {
        if (CollUtil.isEmpty(computation.processCalendarSummariesByRuleId)) {
            return Collections.emptyMap();
        }
        Map<String, Object> payload = new TreeMap<>();
        for (Map.Entry<Long, MesProScheduleCalendarRulesRespVO> entry : computation.processCalendarSummariesByRuleId.entrySet()) {
            MesProScheduleCalendarRulesRespVO rule = entry.getValue();
            Map<String, Object> rulePayload = new LinkedHashMap<>();
            rulePayload.put("id", entry.getKey());
            rulePayload.put("weekendRestMode", normalizeWeekendRestMode(rule.getWeekendRestMode()));
            rulePayload.put("skipStatutoryHolidays", Boolean.TRUE.equals(rule.getSkipStatutoryHolidays()));
            rulePayload.put("dateShiftModeByDate", filterDateShiftModeByDate(
                    normalizeDateShiftModeByDate(rule.getDateShiftModeByDate()), horizonStartDate, horizonEndDate));
            payload.put(String.valueOf(entry.getKey()), rulePayload);
        }
        return payload;
    }

    private LocalDate resolveCalendarHorizonEnd(ScheduleComputation computation,
                                                List<MesProCapacityPlanDO> capacityPlanList,
                                                List<MesProCapacityActualDO> capacityActualList,
                                                LocalDate defaultDate) {
        if (CAPACITY_MODE_ACTUAL.equals(computation.capacityMode)) {
            return capacityActualList.stream()
                    .map(MesProCapacityActualDO::getCalendarDate)
                    .filter(Objects::nonNull)
                    .map(LocalDateTime::toLocalDate)
                    .max(LocalDate::compareTo)
                    .orElse(defaultDate);
        }
        return capacityPlanList.stream()
                .map(MesProCapacityPlanDO::getCalendarDate)
                .filter(Objects::nonNull)
                .map(LocalDateTime::toLocalDate)
                .max(LocalDate::compareTo)
                .orElse(defaultDate);
    }

    private Set<String> loadHolidayDateSet(LocalDate startDate, LocalDate endDate) {
        List<MesCalHolidayDO> holidays = holidayService.getHolidayList(startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay());
        if (holidays == null || holidays.isEmpty()) {
            return Collections.emptySet();
        }
        return holidays.stream()
                .filter(holiday -> holiday.getDay() != null)
                .filter(holiday -> ObjUtil.equal(holiday.getType(), MesCalHolidayTypeEnum.HOLIDAY.getType()))
                .map(holiday -> holiday.getDay().toLocalDate().toString())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String resolveCalendarShiftMode(ScheduleComputation computation, LocalDate date) {
        String mode = computation.calendarContext.effectiveShiftModeByDate.get(date.toString());
        if (mode != null) {
            return mode;
        }
        return resolveDateShiftMode(computation.calendarSummary, date, computation.calendarContext.holidayDateSet);
    }

    private String resolveCalendarShiftMode(ScheduleComputation computation, LocalDate date,
                                            MesProScheduleOrderProcessDO scheduleOrderProcess) {
        AutoScheduleCalendarContext calendarContext = resolveCalendarContext(computation, scheduleOrderProcess);
        MesProScheduleCalendarRulesRespVO calendarSummary = resolveCalendarSummary(computation, scheduleOrderProcess);
        String mode = calendarContext.effectiveShiftModeByDate.get(date.toString());
        if (mode != null) {
            return mode;
        }
        return resolveDateShiftMode(calendarSummary, date, calendarContext.holidayDateSet);
    }

    private AutoScheduleCalendarContext resolveCalendarContext(ScheduleComputation computation,
                                                               MesProScheduleOrderProcessDO scheduleOrderProcess) {
        Long calendarRuleId = scheduleOrderProcess == null ? null : scheduleOrderProcess.getCalendarRuleId();
        if (calendarRuleId == null) {
            return computation.calendarContext;
        }
        AutoScheduleCalendarContext context = computation.processCalendarContextByRuleId.get(calendarRuleId);
        if (context == null) {
            throw new IllegalStateException("工序绑定的日历规则未加载，calendarRuleId=" + calendarRuleId);
        }
        return context;
    }

    private MesProScheduleCalendarRulesRespVO resolveCalendarSummary(ScheduleComputation computation,
                                                                     MesProScheduleOrderProcessDO scheduleOrderProcess) {
        Long calendarRuleId = scheduleOrderProcess == null ? null : scheduleOrderProcess.getCalendarRuleId();
        if (calendarRuleId == null) {
            return computation.calendarSummary;
        }
        MesProScheduleCalendarRulesRespVO calendarSummary = computation.processCalendarSummariesByRuleId.get(calendarRuleId);
        if (calendarSummary == null) {
            throw new IllegalStateException("工序绑定的日历规则未加载，calendarRuleId=" + calendarRuleId);
        }
        return calendarSummary;
    }

    private MesProScheduleCalendarRulesRespVO toCalendarRulesResp(MesProScheduleCalendarRuleDO rule,
                                                                  String simulationCurrentDate) {
        MesProScheduleCalendarRulesRespVO response = new MesProScheduleCalendarRulesRespVO();
        response.setId(rule.getId());
        response.setSkipStatutoryHolidays(Boolean.TRUE.equals(rule.getSkipStatutoryHolidays()));
        response.setWeekendRestMode(normalizeWeekendRestMode(rule.getWeekendRestMode()));
        response.setDateShiftModeByDate(MesProScheduleCalendarRuleSupport.parseDateShiftModeByDate(
                rule.getDateShiftModeByDateJson()));
        response.setSimulationCurrentDate(simulationCurrentDate);
        response.setTemporaryFreezeEnabled(Boolean.TRUE.equals(rule.getTemporaryFreezeEnabled()));
        response.setCalendarContextToken(MesProScheduleCalendarRuleSupport.buildCalendarContextToken(response));
        return response;
    }

    private String resolveDateShiftMode(MesProScheduleCalendarRulesRespVO calendarSummary,
                                        LocalDate date,
                                        Set<String> holidayDateSet) {
        return MesProScheduleCalendarRuleSupport.resolveDateShiftMode(date, calendarSummary, holidayDateSet);
    }

    private Map<String, String> normalizeDateShiftModeByDate(Map<String, String> input) {
        return MesProScheduleCalendarRuleSupport.normalizeDateShiftModeByDate(input);
    }

    private Map<String, String> filterDateShiftModeByDate(Map<String, String> input,
                                                          LocalDate startDate,
                                                          LocalDate endDate) {
        if (input.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, String> filtered = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : input.entrySet()) {
            LocalDate date = parseCalendarDate(entry.getKey());
            if (date.isBefore(startDate) || date.isAfter(endDate)) {
                continue;
            }
            filtered.put(entry.getKey(), entry.getValue());
        }
        return filtered;
    }

    private String normalizeWeekendRestMode(String weekendRestMode) {
        return MesProScheduleCalendarRuleSupport.normalizeWeekendRestMode(weekendRestMode);
    }

    private LocalDate parseCalendarDate(String dateText) {
        try {
            return LocalDate.parse(dateText);
        } catch (Exception ex) {
            throw exception(PRO_SCHEDULE_CALENDAR_INVALID_DATE);
        }
    }

    private String resolveShiftCode(MesCalPlanShiftDO shift) {
        return MesProScheduleCalendarRuleSupport.resolveShiftCode(shift);
    }

    private void syncQuantityScheduled(Collection<Long> workOrderIds) {
        List<MesProTaskDO> finalTasks = taskMapper.selectListByWorkOrderIds(workOrderIds);
        Map<Long, BigDecimal> quantityScheduledByWorkOrder = new LinkedHashMap<>();
        for (MesProTaskDO task : finalTasks) {
            if (ObjUtil.equal(task.getStatus(), MesProTaskStatusEnum.CANCELED.getStatus())) {
                continue;
            }
            if (task.getWorkOrderId() == null || task.getQuantity() == null) {
                continue;
            }
            quantityScheduledByWorkOrder.merge(task.getWorkOrderId(), task.getQuantity(), BigDecimal::add);
        }
        for (Long workOrderId : workOrderIds) {
            workOrderMapper.updateQuantityScheduled(workOrderId,
                    quantityScheduledByWorkOrder.getOrDefault(workOrderId, BigDecimal.ZERO));
        }
    }

    private void validateApplyPreflight(MesProAutoSchedulePreviewReqVO reqVO) {
        MesProScheduleOrderPreflightReqVO preflightReqVO = new MesProScheduleOrderPreflightReqVO();
        preflightReqVO.setScopeType("SELECTED");
        preflightReqVO.setScheduleOrderIds(new ArrayList<>(reqVO.getScheduleOrderIds()));
        preflightReqVO.setIncludeAdmissionDiff(Boolean.FALSE);
        preflightReqVO.setStartTime(reqVO.getStartTime());
        preflightReqVO.setCapacityMode(reqVO.getRuntimeCapacityBasis());
        MesProScheduleOrderPreflightRespVO preflightResp = Objects.requireNonNull(
                scheduleOrderService.preflight(preflightReqVO), "schedule preflight returned null");
        if (PREFLIGHT_RESULT_BLOCKED.equals(preflightResp.getResult())
                || (preflightResp.getSummary() != null
                && ObjUtil.defaultIfNull(preflightResp.getSummary().getBlockedCount(), 0) > 0)) {
            throw exception(PRO_AUTO_SCHEDULE_PREFLIGHT_BLOCKED, resolvePreflightBlockedMessage(preflightResp));
        }
    }

    private String resolvePreflightBlockedMessage(MesProScheduleOrderPreflightRespVO preflightResp) {
        return Optional.ofNullable(preflightResp.getIssues()).orElse(Collections.emptyList()).stream()
                .filter(issue -> PREFLIGHT_RESULT_BLOCKED.equals(issue.getSeverity()))
                .map(MesProScheduleOrderPreflightIssueRespVO::getMessage)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.collectingAndThen(Collectors.joining("；"),
                        message -> StrUtil.blankToDefault(message, "存在阻断项")));
    }

    private void validateLatestStartZeroTask(ScheduleComputation computation) {
        if (computation.latestStartRejectedPlans.isEmpty()) {
            return;
        }
        boolean hasEffectiveTasks = computation.finalSteps.values().stream()
                .flatMap(Collection::stream)
                .findAny()
                .isPresent();
        if (computation.generatedTasks.isEmpty() && !hasEffectiveTasks) {
            String scheduleOrderCodes = computation.scheduleOrders.stream()
                    .filter(order -> computation.latestStartRejectedPlans.containsKey(order.getWorkOrderId()))
                    .map(MesProScheduleOrderDO::getCode)
                    .filter(StrUtil::isNotBlank)
                    .distinct()
                    .collect(Collectors.joining("、"));
            throw exception(PRO_AUTO_SCHEDULE_LATEST_START_ZERO_TASK_BLOCKED,
                    StrUtil.blankToDefault(scheduleOrderCodes, "当前排产范围"));
        }
    }

    private void validateAttributableProcessActiveTaskCoverage(ScheduleComputation computation) {
        if (hasBlockingIssues(computation.issues)) {
            return;
        }
        Set<String> generatedTaskKeys = computation.generatedTasks.stream()
                .map(plan -> taskKey(plan.workOrderId, plan.processId))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        computation.generatedTasks.stream()
                .filter(plan -> plan.scheduleOrderProcessId != null)
                .map(plan -> scheduleOrderProcessTaskKey(plan.workOrderId, plan.scheduleOrderProcessId))
                .forEach(generatedTaskKeys::add);
        for (MesProScheduleOrderDO scheduleOrder : computation.scheduleOrders) {
            if (!isAttributable(scheduleOrder)) {
                continue;
            }
            if (computation.nonBlockingSkippedWorkOrderIds.contains(scheduleOrder.getWorkOrderId())) {
                continue;
            }
            if (computation.latestStartRejectedPlans.containsKey(scheduleOrder.getWorkOrderId())) {
                continue;
            }
            for (MesProScheduleOrderProcessDO process : computation.scheduleOrderProcessesByOrderId
                    .getOrDefault(scheduleOrder.getId(), Collections.emptyList())) {
                if (process == null || Boolean.FALSE.equals(process.getEnabled()) || !hasRemainingQuantity(process)) {
                    continue;
                }
                String workOrderProcessKey = taskKey(scheduleOrder.getWorkOrderId(), process.getProcessId());
                String scheduleOrderProcessKey = scheduleOrderProcessTaskKey(scheduleOrder.getWorkOrderId(), process.getId());
                if (generatedTaskKeys.contains(workOrderProcessKey) || generatedTaskKeys.contains(scheduleOrderProcessKey)) {
                    continue;
                }
                boolean hasPreservedActiveTask = computation.preservedTaskByWorkOrderProcess
                        .getOrDefault(workOrderProcessKey, Collections.emptyList()).stream()
                        .anyMatch(task -> !MesProTaskStatusEnum.isEndStatus(task.getStatus()));
                if (hasPreservedActiveTask) {
                    continue;
                }
                computation.issues.add(ScheduleIssueDraft.blocking(ISSUE_TYPE_ACTIVE_TASK,
                        scheduleOrder.getWorkOrderId(),
                        process.getProcessId(),
                        null,
                        null,
                        buildMissingActiveTaskMessage(process)));
            }
        }
    }

    private String buildMissingActiveTaskMessage(MesProScheduleOrderProcessDO process) {
        String processName = StrUtil.blankToDefault(process.getProcessName(), process.getProcessCode());
        if (StrUtil.isBlank(processName)) {
            processName = process.getProcessId() == null ? "当前工序" : "工序#" + process.getProcessId();
        }
        return processName + "仍有剩余报工量，但结果中没有活动任务承接，不能发布重排";
    }

    private boolean hasBlockingIssues(List<ScheduleIssueDraft> issues) {
        return issues.stream().anyMatch(issue -> ISSUE_SEVERITY_BLOCKING.equals(issue.severity));
    }

    private boolean isNonBlockingSchedulingWarning(ScheduleIssueDraft issue) {
        return issue != null
                && ISSUE_SEVERITY_WARNING.equals(issue.severity)
                && ISSUE_TYPE_CAPACITY.equals(issue.issueType)
                && ISSUE_MESSAGE_ROUTE_CALENDAR_CAPACITY_INSUFFICIENT.equals(issue.message);
    }

    private void throwBlockingIssue(ScheduleComputation computation, String capacityMode, List<ScheduleIssueDraft> issues) {
        ScheduleIssueDraft first = issues.stream()
                .filter(issue -> ISSUE_SEVERITY_BLOCKING.equals(issue.severity))
                .findFirst()
                .orElseThrow(() -> exception(PRO_AUTO_SCHEDULE_PROTECTED_TASK_CONFLICT));
        String scheduleOrderLabel = resolveIssueScheduleOrderLabel(computation, first);
        String reason = resolveBlockingIssueReason(capacityMode, first);
        if (StrUtil.isNotBlank(scheduleOrderLabel) && StrUtil.isNotBlank(reason)) {
            throw exception(PRO_AUTO_SCHEDULE_ORDER_BLOCKED, scheduleOrderLabel, reason);
        }
        throw switch (first.issueType) {
            case ISSUE_TYPE_ROUTE -> exception(PRO_AUTO_SCHEDULE_ROUTE_REQUIRED);
            case ISSUE_TYPE_ROUTE_PROCESS -> exception(PRO_AUTO_SCHEDULE_ROUTE_PROCESS_REQUIRED);
            case ISSUE_TYPE_WORKSTATION -> exception(PRO_AUTO_SCHEDULE_WORKSTATION_REQUIRED);
            case ISSUE_TYPE_LINE -> exception(PRO_AUTO_SCHEDULE_PRODUCTION_LINE_REQUIRED);
            case ISSUE_TYPE_CALENDAR -> exception(PRO_AUTO_SCHEDULE_CALENDAR_REQUIRED);
            case ISSUE_TYPE_MATERIAL_DEMAND -> exception(PRO_AUTO_SCHEDULE_PRODUCTION_MATERIAL_REQUIRED);
            case ISSUE_TYPE_MATERIAL -> exception(PRO_AUTO_SCHEDULE_MATERIAL_SHORTAGE_BLOCKED);
            case ISSUE_TYPE_ACTIVE_TASK -> exception(PRO_AUTO_SCHEDULE_ACTIVE_TASK_REQUIRED);
            case ISSUE_TYPE_CAPACITY -> CAPACITY_MODE_ACTUAL.equals(normalizeCapacityMode(capacityMode))
                    ? exception(PRO_AUTO_SCHEDULE_ACTUAL_CAPACITY_REQUIRED)
                    : exception(PRO_AUTO_SCHEDULE_CAPACITY_REQUIRED);
            default -> exception(PRO_AUTO_SCHEDULE_PROTECTED_TASK_CONFLICT);
        };
    }

    private String resolveIssueScheduleOrderLabel(ScheduleComputation computation, ScheduleIssueDraft issue) {
        if (computation == null || issue == null || issue.workOrderId == null) {
            return null;
        }
        MesProScheduleOrderDO scheduleOrder = findScheduleOrderByWorkOrderId(computation, issue.workOrderId);
        if (scheduleOrder == null) {
            return null;
        }
        return StrUtil.blankToDefault(scheduleOrder.getCode(), "ID=" + scheduleOrder.getId());
    }

    private String resolveBlockingIssueReason(String capacityMode, ScheduleIssueDraft issue) {
        if (issue == null) {
            return null;
        }
        if (StrUtil.isNotBlank(issue.message)) {
            return issue.message;
        }
        return switch (issue.issueType) {
            case ISSUE_TYPE_ROUTE -> PRO_AUTO_SCHEDULE_ROUTE_REQUIRED.getMsg();
            case ISSUE_TYPE_ROUTE_PROCESS -> PRO_AUTO_SCHEDULE_ROUTE_PROCESS_REQUIRED.getMsg();
            case ISSUE_TYPE_WORKSTATION -> PRO_AUTO_SCHEDULE_WORKSTATION_REQUIRED.getMsg();
            case ISSUE_TYPE_LINE -> PRO_AUTO_SCHEDULE_PRODUCTION_LINE_REQUIRED.getMsg();
            case ISSUE_TYPE_CALENDAR -> PRO_AUTO_SCHEDULE_CALENDAR_REQUIRED.getMsg();
            case ISSUE_TYPE_MATERIAL_DEMAND -> PRO_AUTO_SCHEDULE_PRODUCTION_MATERIAL_REQUIRED.getMsg();
            case ISSUE_TYPE_MATERIAL -> PRO_AUTO_SCHEDULE_MATERIAL_SHORTAGE_BLOCKED.getMsg();
            case ISSUE_TYPE_ACTIVE_TASK -> PRO_AUTO_SCHEDULE_ACTIVE_TASK_REQUIRED.getMsg();
            case ISSUE_TYPE_CAPACITY -> CAPACITY_MODE_ACTUAL.equals(normalizeCapacityMode(capacityMode))
                    ? PRO_AUTO_SCHEDULE_ACTUAL_CAPACITY_REQUIRED.getMsg()
                    : PRO_AUTO_SCHEDULE_CAPACITY_REQUIRED.getMsg();
            default -> PRO_AUTO_SCHEDULE_PROTECTED_TASK_CONFLICT.getMsg();
        };
    }

    private String normalizeCapacityMode(String capacityMode) {
        return scheduleDefaultCompatibilityPolicy.businessDefaultCapacityMode(
                capacityMode, CAPACITY_MODE_ACTUAL, CAPACITY_MODE_PLANNED);
    }

    private boolean hasAnyWorkstationWithoutLine(List<MesMdWorkstationDO> workstations) {
        return workstations != null && workstations.stream().anyMatch(item -> item.getProductionLineId() == null);
    }

    private int calculateDurationMinutes(MesProRouteProductDO routeProduct, BigDecimal workOrderQuantity,
                                         int routeProcessCount, MesProRouteProcessDO routeProcess) {
        BigDecimal baseMinutes = convertToMinutes(routeProduct.getProductionTime(), routeProduct.getTimeUnitType());
        BigDecimal quantityFactor = BigDecimal.ONE;
        if (routeProduct.getQuantity() != null && routeProduct.getQuantity() > 0 && workOrderQuantity != null) {
            quantityFactor = workOrderQuantity.divide(new BigDecimal(routeProduct.getQuantity()), 4, RoundingMode.UP);
        }
        BigDecimal perProcessMinutes = baseMinutes.multiply(quantityFactor)
                .divide(new BigDecimal(Math.max(routeProcessCount, 1)), 0, RoundingMode.UP);
        int totalMinutes = perProcessMinutes.intValue();
        totalMinutes += ObjUtil.defaultIfNull(routeProcess.getPrepareTime(), 0);
        totalMinutes += ObjUtil.defaultIfNull(routeProcess.getWaitTime(), 0);
        return Math.max(totalMinutes, 1);
    }

    private BigDecimal convertToMinutes(BigDecimal productionTime, String timeUnitType) {
        if (productionTime == null) {
            return BigDecimal.valueOf(480);
        }
        if (MesTimeUnitTypeEnum.HOUR.getType().equalsIgnoreCase(timeUnitType)) {
            return productionTime.multiply(BigDecimal.valueOf(60));
        }
        if (MesTimeUnitTypeEnum.DAY.getType().equalsIgnoreCase(timeUnitType)) {
            return productionTime.multiply(BigDecimal.valueOf(480));
        }
        return productionTime;
    }

    private LocalDateTime buildShiftDateTime(LocalDate date, String hhmm) {
        LocalTime time = parseShiftTime(hhmm);
        return LocalDateTime.of(date, time);
    }

    private LocalTime parseShiftTime(String hhmm) {
        return LocalTime.parse(hhmm != null && hhmm.length() == 5 ? hhmm : "00:00");
    }

    private LocalDateTime reqDateStart(LocalDateTime dateTime) {
        return dateTime.toLocalDate().atStartOfDay();
    }

    private MesCalPlanShiftDO shiftMapFromLoaded(Long shiftId) {
        return shiftId == null ? null : planShiftService.getPlanShift(shiftId);
    }

    private GanttLinkRespVO toGanttLink(MesProTaskDependencyDO dependency) {
        return new GanttLinkRespVO()
                .setId(String.valueOf(dependency.getId()))
                .setSource(MesBizTypeConstants.PRO_TASK + "_" + dependency.getSourceTaskId())
                .setTarget(MesBizTypeConstants.PRO_TASK + "_" + dependency.getTargetTaskId())
                .setType(ObjUtil.defaultIfNull(dependency.getDependencyType(), DEPENDENCY_TYPE_FS));
    }

    private String buildGanttText(MesMdItemDO item, BigDecimal quantity) {
        String itemName = item != null ? item.getName() : "";
        String quantityStr = quantity != null ? quantity.stripTrailingZeros().toPlainString() : "";
        return itemName + quantityStr;
    }

    private String buildTaskName(MesMdItemDO item, BigDecimal quantity) {
        String itemName = item != null ? item.getName() : "AUTO";
        return itemName + "【" + quantity.stripTrailingZeros().toPlainString() + "】";
    }

    private BigDecimal resolveProcessScheduleQuantity(BigDecimal workOrderQuantity,
                                                      MesProScheduleOrderProcessDO scheduleOrderProcess,
                                                      MesProTaskDO protectedTask) {
        if (protectedTask != null && hasRemainingQuantity(scheduleOrderProcess)) {
            return scheduleOrderProcess.getRemainingQuantity();
        }
        if (protectedTask == null && scheduleOrderProcess != null
                && scheduleOrderProcess.getPlannedQuantity() != null
                && scheduleOrderProcess.getPlannedQuantity().compareTo(BigDecimal.ZERO) > 0) {
            return scheduleOrderProcess.getPlannedQuantity();
        }
        return workOrderQuantity;
    }

    private BigDecimal normalizeScheduledQuantity(BigDecimal scheduledQuantity, BigDecimal fallbackQuantity) {
        return normalizeTaskQuantity(scheduleDefaultCompatibilityPolicy.historicalSnapshotScheduleQuantity(
                scheduledQuantity, fallbackQuantity));
    }

    private BigDecimal normalizeTaskQuantity(BigDecimal quantity) {
        if (quantity == null) {
            return null;
        }
        if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return quantity.setScale(0, RoundingMode.UP);
    }

    private PreviewStep findFirstStep(List<PreviewStep> steps, Long processId) {
        if (CollUtil.isEmpty(steps)) {
            return null;
        }
        return steps.stream().filter(step -> ObjUtil.equal(step.processId, processId)).findFirst().orElse(null);
    }

    private PreviewStep findLastStep(List<PreviewStep> steps, Long processId) {
        if (CollUtil.isEmpty(steps)) {
            return null;
        }
        List<PreviewStep> matchedSteps = steps.stream()
                .filter(step -> ObjUtil.equal(step.processId, processId))
                .toList();
        return matchedSteps.isEmpty() ? null : matchedSteps.get(matchedSteps.size() - 1);
    }

    private String taskKey(Long workOrderId, Long processId) {
        return ScheduleOrderProcessIdentity.workOrderProcessKey(workOrderId, processId);
    }

    private String scheduleOrderProcessTaskKey(Long workOrderId, Long scheduleOrderProcessId) {
        return ScheduleOrderProcessIdentity.scheduleOrderProcessTaskKey(workOrderId, scheduleOrderProcessId);
    }

    private Long resolveScheduleOrderId(Map<String, MesProScheduleOrderDO> scheduleOrderByWorkOrderId, Long workOrderId) {
        MesProScheduleOrderDO scheduleOrder = scheduleOrderByWorkOrderId.get(String.valueOf(workOrderId));
        return scheduleOrder == null ? null : scheduleOrder.getId();
    }

    private Long resolveScheduleOrderProcessId(Map<String, MesProScheduleOrderProcessDO> processMap,
                                                Long workOrderId, Long processId, Long matchedScheduleOrderProcessId) {
        if (matchedScheduleOrderProcessId != null) {
            return matchedScheduleOrderProcessId;
        }
        MesProScheduleOrderProcessDO process = processMap.get(taskKey(workOrderId, processId));
        return process == null ? null : process.getId();
    }

    private void syncPreservedTaskScheduleRelations(ScheduleComputation computation,
                                                    Map<String, MesProScheduleOrderDO> scheduleOrderByWorkOrderId,
                                                    Map<String, MesProScheduleOrderProcessDO> scheduleOrderProcessByWorkOrderProcess) {
        for (MesProTaskDO preservedTask : computation.preservedTasks) {
            if (MesProTaskStatusEnum.isEndStatus(preservedTask.getStatus())) {
                continue;
            }
            Long scheduleOrderId = resolveScheduleOrderId(scheduleOrderByWorkOrderId, preservedTask.getWorkOrderId());
            Long scheduleOrderProcessId = resolveScheduleOrderProcessId(
                    scheduleOrderProcessByWorkOrderProcess, preservedTask.getWorkOrderId(), preservedTask.getProcessId(), null);
            if (scheduleOrderId == null || scheduleOrderProcessId == null) {
                continue;
            }
            MesProTaskScheduleExtDO ext = computation.taskExtMap.get(preservedTask.getId());
            if (ext == null) {
                taskScheduleExtMapper.insert(MesProTaskScheduleExtDO.builder()
                        .taskId(preservedTask.getId())
                        .scheduleOrderId(scheduleOrderId)
                        .scheduleOrderProcessId(scheduleOrderProcessId)
                        .scheduleSource(SCHEDULE_SOURCE_MANUAL)
                        .locked(Boolean.FALSE)
                        .riskStatus(RISK_STATUS_NONE)
                        .remark("REPLAN_RELINK")
                        .build());
                continue;
            }
            if (ObjUtil.equal(ext.getScheduleOrderId(), scheduleOrderId)
                    && ObjUtil.equal(ext.getScheduleOrderProcessId(), scheduleOrderProcessId)) {
                continue;
            }
            MesProTaskScheduleExtDO updateObj = new MesProTaskScheduleExtDO();
            updateObj.setId(ext.getId());
            updateObj.setScheduleOrderId(scheduleOrderId);
            updateObj.setScheduleOrderProcessId(scheduleOrderProcessId);
            taskScheduleExtMapper.updateById(updateObj);
        }
    }

    private boolean hasRemainingQuantity(MesProScheduleOrderProcessDO process) {
        return process != null
                && process.getRemainingQuantity() != null
                && process.getRemainingQuantity().compareTo(BigDecimal.ZERO) > 0;
    }

    private boolean hasKnownNoRemainingQuantity(MesProScheduleOrderProcessDO process) {
        return process != null
                && process.getRemainingQuantity() != null
                && process.getRemainingQuantity().compareTo(BigDecimal.ZERO) <= 0;
    }

    private boolean isAttributable(MesProScheduleOrderDO scheduleOrder) {
        if (scheduleOrder == null) {
            return false;
        }
        Integer status = scheduleOrder.getStatus();
        return !ObjUtil.equal(status, MesProScheduleOrderStatusEnum.CANCELED.getStatus())
                && !ObjUtil.equal(status, MesProScheduleOrderStatusEnum.FINISHED.getStatus());
    }

    private LocalDateTime maxTime(LocalDateTime first, LocalDateTime second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return first.isAfter(second) ? first : second;
    }

    private static final class ScheduleComputation {
        private boolean replanMode;
        private String capacityMode;
        private LocalDateTime requestStartTime;
        private Boolean preserveManualLockedTasks;
        private MesProScheduleCalendarRulesRespVO calendarSummary;
        private AutoScheduleCalendarContext calendarContext;
        private Map<Long, MesProScheduleCalendarRulesRespVO> processCalendarSummariesByRuleId = new LinkedHashMap<>();
        private Map<Long, AutoScheduleCalendarContext> processCalendarContextByRuleId = new LinkedHashMap<>();
        private List<MesProWorkOrderDO> workOrders = new ArrayList<>();
        private Map<Long, MesProWorkOrderDO> workOrderMap = new LinkedHashMap<>();
        private List<MesProScheduleOrderDO> scheduleOrders = new ArrayList<>();
        private Map<Long, MesProScheduleOrderDO> scheduleOrderMap = new LinkedHashMap<>();
        private Map<Long, List<MesProScheduleOrderProcessDO>> scheduleOrderProcessesByOrderId = new LinkedHashMap<>();
        private Map<Long, MesProRouteProductDO> routeProductByWorkOrderId = new LinkedHashMap<>();
        private Map<Long, MesProRouteDO> routeMap = new LinkedHashMap<>();
        private Map<Long, List<MesProRouteProcessDO>> routeProcessesByWorkOrderId = new LinkedHashMap<>();
        private Map<Long, Map<Long, BigDecimal>> materialDemandByWorkOrderId = new LinkedHashMap<>();
        private Set<Long> workOrderIdsWithProductionMaterialList = new LinkedHashSet<>();
        private Set<Long> workOrderIdsWithUnmappedProductionMaterialList = new LinkedHashSet<>();
        private Map<Long, MesMdItemDO> itemMap = new LinkedHashMap<>();
        private Map<Long, cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO> processMap = new LinkedHashMap<>();
        private Map<Long, List<MesMdWorkstationDO>> workstationsByRouteProcessId = new LinkedHashMap<>();
        private Map<Long, Set<Long>> workstationProcessAliasesByRouteProcessId = new LinkedHashMap<>();
        private Map<Long, MesMdWorkstationDO> workstationMap = new LinkedHashMap<>();
        private Map<Long, MesMdProductionLineDO> lineMap = new LinkedHashMap<>();
        private Map<String, ProcessResourcePool> processResourcePoolByLineProcessKey = new LinkedHashMap<>();
        private Map<Long, MesCalPlanDO> planMap = new LinkedHashMap<>();
        private Map<Long, List<MesCalPlanShiftDO>> shiftListByPlanId = new LinkedHashMap<>();
        private Map<Long, MesCalPlanShiftDO> shiftMap = new LinkedHashMap<>();
        private Map<Long, BigDecimal> availableStockByItemId = new LinkedHashMap<>();
        private Map<Long, List<ShiftWindow>> shiftWindowsByLineId = new LinkedHashMap<>();
        private List<MesProTaskDO> scopeTasks = new ArrayList<>();
        private Map<Long, MesProTaskScheduleExtDO> taskExtMap = new LinkedHashMap<>();
        private Map<Long, List<MesProFeedbackDO>> feedbackByTaskId = new LinkedHashMap<>();
        private List<MesProTaskDO> preservedTasks = new ArrayList<>();
        private List<MesProTaskDO> replaceableScopeTasks = new ArrayList<>();
        private Set<Long> preservedTaskIds = new LinkedHashSet<>();
        private Set<Long> nonBlockingSkippedWorkOrderIds = new LinkedHashSet<>();
        private Map<String, List<MesProTaskDO>> preservedTaskByWorkOrderProcess = new LinkedHashMap<>();
        private Map<Long, String> protectionReasonByTaskId = new LinkedHashMap<>();
        private Map<Long, LocalDateTime> lineAvailableFrom = new LinkedHashMap<>();
        private Map<String, LocalDateTime> lineProcessAvailableFrom = new LinkedHashMap<>();
        private List<PlannedTask> generatedTasks = new ArrayList<>();
        private List<ScheduleIssueDraft> issues = new ArrayList<>();
        private Map<Long, List<PreviewStep>> finalSteps = new LinkedHashMap<>();
        private Map<Long, RejectedLatestStartPlan> latestStartRejectedPlans = new LinkedHashMap<>();
        private List<LinkPlan> linkPlans = new ArrayList<>();
        private List<GanttDataRespVO> previewTasks = new ArrayList<>();
        private List<GanttLinkRespVO> previewLinks = new ArrayList<>();
        private List<MesProScheduleCalendarWorkOrderAnalysisRespVO> workOrderAnalyses = new ArrayList<>();
    }

    private static final class AutoScheduleCalendarContext {
        private final LocalDate horizonStartDate;
        private final LocalDate horizonEndDate;
        private final Set<String> holidayDateSet;
        private final Map<String, String> effectiveShiftModeByDate;
        private final String token;

        private AutoScheduleCalendarContext(LocalDate horizonStartDate,
                                            LocalDate horizonEndDate,
                                            Set<String> holidayDateSet,
                                            Map<String, String> effectiveShiftModeByDate,
                                            String token) {
            this.horizonStartDate = horizonStartDate;
            this.horizonEndDate = horizonEndDate;
            this.holidayDateSet = holidayDateSet;
            this.effectiveShiftModeByDate = effectiveShiftModeByDate;
            this.token = token;
        }
    }

    private static final class PlannedTask {
        private Long workOrderId;
        private Long routeId;
        private Long processId;
        private Long scheduleOrderProcessId;
        private Long itemId;
        private Long clientId;
        private Long workstationId;
        private Long lineId;
        private String lineName;
        private BigDecimal quantity;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer durationBlocks;
        private String colorCode;
        private Integer plannedDurationMinutes;
        private Integer segmentIndex;
    }

    private static final class LinkPlan {
        private final Long workOrderId;
        private final Long sourceProcessId;
        private final Long targetProcessId;

        private LinkPlan(Long workOrderId, Long sourceProcessId, Long targetProcessId) {
            this.workOrderId = workOrderId;
            this.sourceProcessId = sourceProcessId;
            this.targetProcessId = targetProcessId;
        }
    }

    private static final class RejectedLatestStartPlan {
        private LocalDateTime plannedStartTime;
        private LocalDateTime plannedEndTime;
        private LocalDateTime latestStartTime;

        private static RejectedLatestStartPlan from(CandidateLinePlan selectedPlan, LocalDateTime latestStartTime) {
            RejectedLatestStartPlan plan = new RejectedLatestStartPlan();
            plan.plannedStartTime = selectedPlan.startTime;
            plan.plannedEndTime = selectedPlan.endTime;
            plan.latestStartTime = latestStartTime;
            return plan;
        }
    }

    private static final class ShiftWindow {
        private final Long lineId;
        private final Long shiftId;
        private final MesCalPlanShiftDO shift;
        private final LocalDate calendarDate;
        private final LocalDateTime startTime;
        private final LocalDateTime usableEnd;

        private ShiftWindow(Long lineId, Long shiftId, MesCalPlanShiftDO shift, LocalDate calendarDate,
                            LocalDateTime startTime, LocalDateTime usableEnd) {
            this.lineId = lineId;
            this.shiftId = shiftId;
            this.shift = shift;
            this.calendarDate = calendarDate;
            this.startTime = startTime;
            this.usableEnd = usableEnd;
        }
    }

    private static final class ScheduleWindowResult {
        private final LocalDateTime startTime;
        private final LocalDateTime endTime;
        private final int minutes;

        private ScheduleWindowResult(LocalDateTime startTime, LocalDateTime endTime, int minutes) {
            this.startTime = startTime;
            this.endTime = endTime;
            this.minutes = minutes;
        }
    }

    private static final class ScheduleIssueDraft {
        private static long sequence = -1L;

        private Long id;
        private String issueType;
        private String severity;
        private Long workOrderId;
        private Long processId;
        private Long workstationId;
        private Long materialId;
        private LocalDateTime calendarDate;
        private Long shiftId;
        private BigDecimal requiredQty;
        private BigDecimal availableQty;
        private BigDecimal shortageQty;
        private String message;

        private static ScheduleIssueDraft blocking(String issueType, Long workOrderId, Long processId,
                                                   Long workstationId, Long materialId, String message) {
            ScheduleIssueDraft draft = new ScheduleIssueDraft();
            draft.id = sequence--;
            draft.issueType = issueType;
            draft.severity = ISSUE_SEVERITY_BLOCKING;
            draft.workOrderId = workOrderId;
            draft.processId = processId;
            draft.workstationId = workstationId;
            draft.materialId = materialId;
            draft.message = message;
            return draft;
        }

        private static ScheduleIssueDraft warning(String issueType, Long workOrderId, Long processId,
                                                  Long workstationId, Long materialId, String message) {
            ScheduleIssueDraft draft = new ScheduleIssueDraft();
            draft.id = sequence--;
            draft.issueType = issueType;
            draft.severity = ISSUE_SEVERITY_WARNING;
            draft.workOrderId = workOrderId;
            draft.processId = processId;
            draft.workstationId = workstationId;
            draft.materialId = materialId;
            draft.message = message;
            return draft;
        }

        private ScheduleIssueDraft withQty(BigDecimal requiredQty, BigDecimal availableQty, BigDecimal shortageQty) {
            this.requiredQty = requiredQty;
            this.availableQty = availableQty;
            this.shortageQty = shortageQty;
            return this;
        }

        private ScheduleIssueDraft withCalendarShift(LocalDate date, Long shiftId) {
            this.calendarDate = date == null ? null : date.atStartOfDay();
            this.shiftId = shiftId;
            return this;
        }

        private ScheduleIssueDraft copyWithSeverity(String severity) {
            ScheduleIssueDraft draft = new ScheduleIssueDraft();
            draft.id = this.id;
            draft.issueType = this.issueType;
            draft.severity = severity;
            draft.workOrderId = this.workOrderId;
            draft.processId = this.processId;
            draft.workstationId = this.workstationId;
            draft.materialId = this.materialId;
            draft.calendarDate = this.calendarDate;
            draft.shiftId = this.shiftId;
            draft.requiredQty = this.requiredQty;
            draft.availableQty = this.availableQty;
            draft.shortageQty = this.shortageQty;
            draft.message = this.message;
            return draft;
        }

        private MesProScheduleIssueDO toDO(Long taskId) {
            return MesProScheduleIssueDO.builder()
                    .id(id != null && id > 0 ? id : null)
                    .issueType(issueType)
                    .severity(severity)
                    .workOrderId(workOrderId)
                    .taskId(taskId)
                    .processId(processId)
                    .workstationId(workstationId)
                    .materialId(materialId)
                    .calendarDate(calendarDate)
                    .shiftId(shiftId)
                    .requiredQty(requiredQty)
                    .availableQty(availableQty)
                    .shortageQty(shortageQty)
                    .message(message)
                    .resolved(Boolean.FALSE)
                    .build();
        }
    }

    private static final class CandidateLinePlan {
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private List<ScheduleIssueDraft> failureIssues;
        private MesProScheduleCalendarWorkOrderAnalysisRespVO analysis;
        private final List<PlannedTask> plans = new ArrayList<>();
        private final List<PreviewStep> steps = new ArrayList<>();
        private final Map<String, LocalDateTime> processAvailableUntilByKey = new LinkedHashMap<>();

        private CandidateLinePlan() {
        }

        private static CandidateLinePlan success() {
            return new CandidateLinePlan();
        }

        private static CandidateLinePlan failed(ScheduleIssueDraft issue) {
            return failed(List.of(issue));
        }

        private static CandidateLinePlan failed(List<ScheduleIssueDraft> issues) {
            CandidateLinePlan plan = new CandidateLinePlan();
            plan.failureIssues = issues;
            return plan;
        }
    }

    private static final class ProcessLineCandidate {
        private final Long lineId;
        private final String lineCode;
        private final String lineName;
        private final String availabilityKey;
        private final ProcessResourcePool pool;
        private final List<PlannedTask> plans;
        private final int requiredMinutes;
        private final LocalDateTime endTime;
        private final List<ScheduleIssueDraft> failureIssues;

        private ProcessLineCandidate(Long lineId, String lineCode, String lineName, String availabilityKey, ProcessResourcePool pool,
                                     List<PlannedTask> plans, int requiredMinutes, LocalDateTime endTime,
                                     List<ScheduleIssueDraft> failureIssues) {
            this.lineId = lineId;
            this.lineCode = lineCode;
            this.lineName = lineName;
            this.availabilityKey = availabilityKey;
            this.pool = pool;
            this.plans = plans;
            this.requiredMinutes = requiredMinutes;
            this.endTime = endTime;
            this.failureIssues = failureIssues;
        }

        private static ProcessLineCandidate success(Long lineId, String lineCode, String lineName,
                                                    ProcessResourcePool pool, List<PlannedTask> plans,
                                                    int requiredMinutes) {
            return success(lineId, lineCode, lineName, null, pool, plans, requiredMinutes);
        }

        private static ProcessLineCandidate success(Long lineId, String lineCode, String lineName,
                                                    String availabilityKey, ProcessResourcePool pool, List<PlannedTask> plans,
                                                    int requiredMinutes) {
            LocalDateTime endTime = plans.stream()
                    .map(plan -> plan.endTime)
                    .filter(Objects::nonNull)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);
            return new ProcessLineCandidate(lineId, lineCode, lineName, availabilityKey, pool, plans, requiredMinutes, endTime, null);
        }

        private static ProcessLineCandidate failed(ScheduleIssueDraft issue) {
            return failed(List.of(issue));
        }

        private static ProcessLineCandidate failed(List<ScheduleIssueDraft> issues) {
            return new ProcessLineCandidate(null, null, null, null, null, Collections.emptyList(), 0, null, issues);
        }

        private String lineLabel() {
            return StrUtil.blankToDefault(lineName, "--");
        }
    }

    private static final class ProcessResourcePool {
        private final Long lineId;
        private final Long processId;
        private final String processName;
        private final List<Long> workstationIds = new ArrayList<>();
        private final List<String> workstationNames = new ArrayList<>();
        private int workstationCount;
        private int machineCount;
        private int configuredWorkerCount;
        private int currentWorkerCount;
        private boolean workerHourlyCapacityConfigured;
        private BigDecimal effectiveHourlyCapacity = BigDecimal.ZERO;
        private String capacitySource = CAPACITY_SOURCE_WORKER;
        private Long primaryWorkstationId;

        private ProcessResourcePool(Long lineId, Long processId, String processName) {
            this.lineId = lineId;
            this.processId = processId;
            this.processName = processName;
        }

        private void addWorkstation(MesMdWorkstationDO workstation,
                                    MesMdWorkstationCapacityMetrics metrics,
                                    List<MesMdWorkstationMachineDO> machines) {
            this.workstationCount += 1;
            this.workstationIds.add(workstation.getId());
            this.workstationNames.add(workstation.getName());
            this.machineCount += machines.stream()
                    .map(MesMdWorkstationMachineDO::getQuantity)
                    .filter(Objects::nonNull)
                    .reduce(0, Integer::sum);
            this.configuredWorkerCount += ObjUtil.defaultIfNull(metrics.getConfiguredWorkerCount(), 0);
            this.currentWorkerCount += ObjUtil.defaultIfNull(metrics.getCurrentWorkerCount(), 0);
            this.workerHourlyCapacityConfigured = this.workerHourlyCapacityConfigured
                    || workstation.getSingleStandardHourlyCapacity() != null;
            this.effectiveHourlyCapacity = this.effectiveHourlyCapacity.add(ObjUtil.defaultIfNull(metrics.getTodayCapacity(), BigDecimal.ZERO));
            if (this.machineCount > 0) {
                this.capacitySource = CAPACITY_SOURCE_MACHINE;
            }
            if (this.primaryWorkstationId == null || this.primaryWorkstationId > workstation.getId()) {
                this.primaryWorkstationId = workstation.getId();
            }
        }
    }

    private static final class PreviewStep {
        private Long taskId;
        private Long workOrderId;
        private Long processId;
        private Long workstationId;
        private Long itemId;
        private Long originalId;
        private BigDecimal quantity;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Long duration;
        private String colorCode;
        private String lineName;
        private String scheduleSource;
        private Boolean locked;
        private String riskStatus;
        private Integer segmentIndex;
        private boolean generated;

        private static PreviewStep fromExisting(MesProTaskDO task) {
            PreviewStep step = new PreviewStep();
            step.taskId = task.getId();
            step.workOrderId = task.getWorkOrderId();
            step.processId = task.getProcessId();
            step.workstationId = task.getWorkstationId();
            step.itemId = task.getItemId();
            step.originalId = task.getId();
            step.quantity = task.getQuantity();
            step.startTime = task.getStartTime();
            step.endTime = task.getEndTime();
            step.duration = task.getDuration() == null ? null : task.getDuration().longValue();
            step.colorCode = task.getColorCode();
            step.scheduleSource = SCHEDULE_SOURCE_MANUAL;
            step.locked = Boolean.TRUE;
            step.riskStatus = RISK_STATUS_NONE;
            step.segmentIndex = 1;
            step.generated = false;
            return step;
        }

        private static PreviewStep fromPlan(PlannedTask plan) {
            PreviewStep step = new PreviewStep();
            step.taskId = null;
            step.workOrderId = plan.workOrderId;
            step.processId = plan.processId;
            step.workstationId = plan.workstationId;
            step.itemId = plan.itemId;
            step.originalId = null;
            step.quantity = plan.quantity;
            step.startTime = plan.startTime;
            step.endTime = plan.endTime;
            step.duration = plan.durationBlocks.longValue();
            step.colorCode = plan.colorCode;
            step.lineName = plan.lineName;
            step.scheduleSource = SCHEDULE_SOURCE_AUTO;
            step.locked = Boolean.FALSE;
            step.riskStatus = RISK_STATUS_NONE;
            step.segmentIndex = plan.segmentIndex;
            step.generated = true;
            return step;
        }

        private String ganttNodeId() {
            String prefix = String.valueOf(MesBizTypeConstants.PRO_TASK);
            if (originalId != null) {
                return prefix + "_" + originalId;
            }
            return prefix + "_preview_" + workOrderId + "_" + processId + "_" + ObjUtil.defaultIfNull(segmentIndex, 1);
        }

        private GanttDataRespVO toGanttDataRespVO(Long previewOriginalId, MesMdWorkstationDO workstation,
                                                  cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO process,
                                                  MesMdItemDO item) {
            Long resolvedOriginalId = originalId != null ? originalId : previewOriginalId;
            String resolvedLineName = lineName;
            if (resolvedLineName == null && workstation != null) {
                resolvedLineName = null;
            }
            return new GanttDataRespVO()
                    .setId(originalId != null
                            ? MesBizTypeConstants.PRO_TASK + "_" + originalId
                            : MesBizTypeConstants.PRO_TASK + "_preview_" + workOrderId + "_" + processId + "_" + ObjUtil.defaultIfNull(segmentIndex, 1))
                    .setOriginalId(resolvedOriginalId)
                    .setType(MesBizTypeConstants.PRO_TASK)
                    .setParent(MesBizTypeConstants.PRO_WORKORDER + "_" + workOrderId)
                    .setText((item != null ? item.getName() : "") + (quantity != null ? quantity.stripTrailingZeros().toPlainString() : ""))
                    .setWorkstation(workstation != null ? workstation.getName() : null)
                    .setProcess(process != null ? process.getName() : null)
                    .setLine(resolvedLineName)
                    .setColor(colorCode)
                    .setQuantity(quantity)
                    .setScheduleSource(scheduleSource)
                    .setLocked(locked)
                    .setRiskStatus(riskStatus)
                    .setStartDate(startTime)
                    .setEndDate(endTime)
                    .setDuration(duration)
                    .setProgress(0F);
        }
    }

}
