package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationMachineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationWorkerDO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateFromWorkOrderReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMachineMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationWorkerMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProTaskScheduleExtDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDailyCompareDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback.MesProFeedbackMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProTaskScheduleExtMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleDailyCompareStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleCapacityModeEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderDiffStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderRiskStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderRouteStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProWorkOrderStatusEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_NOT_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_PRIORITY_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_PROMISE_DATE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_WORK_ORDER_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_WORK_ORDER_FROZEN;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_WORK_ORDER_NOT_CONFIRMED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_WORK_ORDER_NOT_EXISTS;

/**
 * MES 排产工单 Service 实现类
 */
@Service
@Validated
public class MesProScheduleOrderServiceImpl implements MesProScheduleOrderService {

    private static final DateTimeFormatter CODE_DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;
    private static final BigDecimal DEFAULT_SHIFT_HOURS = new BigDecimal("10.5");
    private static final Integer DEFAULT_WORKER_QUANTITY = 5;
    private static final String CAPACITY_SOURCE_MACHINE = "MACHINE";
    private static final String CAPACITY_SOURCE_WORKER = "WORKER";
    private static final String CAPACITY_SOURCE_UNCONFIGURED = "UNCONFIGURED";

    @Resource
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Resource
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Resource
    private MesProFeedbackMapper feedbackMapper;
    @Resource
    private MesProTaskScheduleExtMapper taskScheduleExtMapper;
    @Resource
    private MesProTaskMapper taskMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;
    @Resource
    private MesProRouteProductMapper routeProductMapper;
    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProRouteVersionMapper routeVersionMapper;
    @Resource
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Resource
    private MesMdWorkstationMapper workstationMapper;
    @Resource
    private MesMdWorkstationMachineMapper workstationMachineMapper;
    @Resource
    private MesMdWorkstationWorkerMapper workstationWorkerMapper;
    @Resource
    private MesDvMachineryMapper machineryMapper;
    @Resource
    private MesDvMachineryProcessMapper machineryProcessMapper;
    @Resource
    private MesProProcessMapper processMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createFromWorkOrder(MesProScheduleOrderCreateFromWorkOrderReqVO reqVO) {
        if (reqVO.getPromiseDate() == null) {
            throw exception(PRO_SCHEDULE_ORDER_PROMISE_DATE_REQUIRED);
        }

        MesProWorkOrderDO workOrder = workOrderMapper.selectById(reqVO.getWorkOrderId());
        if (workOrder == null) {
            throw exception(PRO_WORK_ORDER_NOT_EXISTS);
        }
        validateWorkOrderSchedulable(workOrder);
        if (scheduleOrderMapper.selectEffectiveByWorkOrderId(workOrder.getId()) != null) {
            throw exception(PRO_SCHEDULE_ORDER_WORK_ORDER_DUPLICATE);
        }

        MesProRouteProductDO routeProduct = routeProductMapper.selectByItemId(workOrder.getProductId());
        if (routeProduct == null) {
            return createMissingRouteScheduleOrder(reqVO, workOrder);
        }
        MesProRouteDO route = routeMapper.selectById(routeProduct.getRouteId());
        if (route == null || ObjUtil.notEqual(route.getStatus(), CommonStatusEnum.ENABLE.getStatus())) {
            return createMissingRouteScheduleOrder(reqVO, workOrder);
        }
        List<MesProRouteProcessDO> routeProcesses = routeProcessMapper.selectListByRouteId(route.getId());
        if (CollUtil.isEmpty(routeProcesses)) {
            return createMissingRouteScheduleOrder(reqVO, workOrder);
        }

        Map<Long, MesProProcessDO> processMap = toProcessMap(routeProcesses);
        ResourceSnapshotContext resourceContext = buildResourceSnapshotContext(routeProcesses);
        MesProRouteVersionDO activeRouteVersion = routeVersionMapper.selectActiveByRouteId(route.getId());
        Map<Long, MesProRouteScheduleConfigDO> scheduleConfigMap = buildScheduleConfigMap(activeRouteVersion);
        String routeVersion = activeRouteVersion == null ? nextRouteVersion(route.getCode()) : activeRouteVersion.getVersionNo();
        MesProScheduleOrderDO scheduleOrder = buildScheduleOrder(reqVO, workOrder, route, routeProcesses,
                activeRouteVersion, routeVersion, resourceContext);
        scheduleOrderMapper.insert(scheduleOrder);
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            MesProRouteScheduleConfigDO scheduleConfig = scheduleConfigMap.get(routeProcess.getId());
            scheduleOrderProcessMapper.insert(buildProcessSnapshot(scheduleOrder.getId(), workOrder, routeProcess,
                    processMap.get(routeProcess.getProcessId()),
                    resourceContext.snapshotByRouteProcessId.getOrDefault(routeProcess.getId(),
                            ResourceSnapshot.unconfigured(routeProcess.getId())),
                    activeRouteVersion, scheduleConfig));
        }
        return scheduleOrder.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePriority(Long id, Integer priorityNo) {
        if (priorityNo == null || priorityNo < 1) {
            throw exception(PRO_SCHEDULE_ORDER_PRIORITY_INVALID);
        }
        validateScheduleOrderExists(id);
        MesProScheduleOrderDO updateObj = new MesProScheduleOrderDO();
        updateObj.setId(id);
        updateObj.setPriorityNo(priorityNo);
        scheduleOrderMapper.updateById(updateObj);
    }

    private Long createMissingRouteScheduleOrder(MesProScheduleOrderCreateFromWorkOrderReqVO reqVO,
                                                 MesProWorkOrderDO workOrder) {
        MesProScheduleOrderDO scheduleOrder = buildMissingRouteScheduleOrder(reqVO, workOrder);
        scheduleOrderMapper.insert(scheduleOrder);
        return scheduleOrder.getId();
    }

    @Override
    public MesProScheduleOrderDO getScheduleOrder(Long id) {
        return scheduleOrderMapper.selectById(id);
    }

    @Override
    public PageResult<MesProScheduleOrderDO> getScheduleOrderPage(MesProScheduleOrderPageReqVO pageReqVO) {
        return scheduleOrderMapper.selectPage(pageReqVO);
    }

    @Override
    public List<MesProScheduleOrderProcessDO> getScheduleOrderProcessList(Long scheduleOrderId) {
        return scheduleOrderProcessMapper.selectListByScheduleOrderId(scheduleOrderId);
    }

    @Override
    public List<MesProScheduleOrderProcessDO> getScheduleOrderProcessListByScheduleOrderIds(Collection<Long> scheduleOrderIds) {
        return scheduleOrderProcessMapper.selectListByScheduleOrderIds(scheduleOrderIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncFeedbackProgress(Long scheduleOrderId) {
        MesProScheduleOrderDO scheduleOrder = validateScheduleOrderExists(scheduleOrderId);
        List<MesProScheduleOrderProcessDO> processes = scheduleOrderProcessMapper.selectListByScheduleOrderId(scheduleOrderId);
        List<MesProFeedbackDO> feedbackList = feedbackMapper.selectFinishedListByScheduleOrderId(scheduleOrderId);
        Map<Long, BigDecimal> reportedByProcessId = sumFeedbackByScheduleOrderProcessId(feedbackList);

        for (MesProScheduleOrderProcessDO process : processes) {
            BigDecimal plannedQuantity = normalizeQuantity(process.getPlannedQuantity());
            BigDecimal reportedQuantity = reportedByProcessId.getOrDefault(process.getId(), BigDecimal.ZERO).setScale(6);
            if (reportedQuantity.compareTo(plannedQuantity) > 0) {
                reportedQuantity = plannedQuantity;
            }
            BigDecimal remainingQuantity = plannedQuantity.subtract(reportedQuantity).max(BigDecimal.ZERO).setScale(6);
            process.setReportedQuantity(reportedQuantity);
            process.setRemainingQuantity(remainingQuantity);
            process.setProgressPercent(calculateProgressPercent(reportedQuantity, plannedQuantity));
            scheduleOrderProcessMapper.updateProgress(process.getId(), reportedQuantity, remainingQuantity,
                    process.getProgressPercent());
        }

        ProgressSummary summary = calculateSerialProgressSummary(scheduleOrder.getQuantity(), processes);
        scheduleOrderMapper.updateProgressSummary(scheduleOrderId, summary.totalQuantity(), summary.completedQuantity(),
                summary.uncompletedQuantity(), summary.progressPercent(),
                resolveProgressStatus(scheduleOrder, summary, feedbackList));
    }

    private Integer resolveProgressStatus(MesProScheduleOrderDO scheduleOrder,
                                          ProgressSummary summary,
                                          List<MesProFeedbackDO> feedbackList) {
        if (ObjUtil.equal(scheduleOrder.getStatus(), MesProScheduleOrderStatusEnum.CANCELED.getStatus())) {
            return MesProScheduleOrderStatusEnum.CANCELED.getStatus();
        }
        if (summary.totalQuantity().compareTo(BigDecimal.ZERO) > 0
                && summary.completedQuantity().compareTo(summary.totalQuantity()) >= 0) {
            return MesProScheduleOrderStatusEnum.FINISHED.getStatus();
        }
        if (CollUtil.isNotEmpty(feedbackList) || summary.completedQuantity().compareTo(BigDecimal.ZERO) > 0) {
            return MesProScheduleOrderStatusEnum.IN_PROGRESS.getStatus();
        }
        return scheduleOrder.getStatus();
    }

    @Override
    public List<MesProScheduleOrderDailyCompareDO> getDailyCompare(Long scheduleOrderId, LocalDate startDate, LocalDate endDate) {
        validateScheduleOrderExists(scheduleOrderId);
        List<MesProScheduleOrderProcessDO> processes = scheduleOrderProcessMapper.selectListByScheduleOrderId(scheduleOrderId);
        List<MesProFeedbackDO> feedbackList = feedbackMapper.selectFinishedListByScheduleOrderId(scheduleOrderId);
        Map<DailyCompareKey, BigDecimal> plannedByKey = buildPlannedQuantityByDate(processes, startDate, endDate);
        Map<DailyCompareKey, BigDecimal> actualByKey = new LinkedHashMap<>();
        for (MesProFeedbackDO feedback : feedbackList) {
            if (feedback.getFeedbackTime() == null) {
                continue;
            }
            LocalDate feedbackDate = feedback.getFeedbackTime().toLocalDate();
            if (outsideDateRange(feedbackDate, startDate, endDate)) {
                continue;
            }
            DailyCompareKey key = new DailyCompareKey(feedbackDate, feedback.getScheduleOrderProcessId(),
                    feedback.getProcessId());
            actualByKey.merge(key, normalizeQuantity(feedback.getFeedbackQuantity()), BigDecimal::add);
        }

        Set<DailyCompareKey> keys = new HashSet<>();
        keys.addAll(plannedByKey.keySet());
        keys.addAll(actualByKey.keySet());
        return keys.stream()
                .sorted(Comparator.comparing(DailyCompareKey::planDate)
                        .thenComparing(DailyCompareKey::scheduleOrderProcessId, Comparator.nullsLast(Long::compareTo)))
                .map(key -> buildDailyCompare(scheduleOrderId, key, plannedByKey.getOrDefault(key, BigDecimal.ZERO),
                        actualByKey.getOrDefault(key, BigDecimal.ZERO)))
                .toList();
    }

    private void validateWorkOrderSchedulable(MesProWorkOrderDO workOrder) {
        if (Boolean.TRUE.equals(workOrder.getTemporaryFrozen())) {
            throw exception(PRO_SCHEDULE_ORDER_WORK_ORDER_FROZEN);
        }
        Integer status = workOrder.getStatus();
        if (ObjUtil.equal(status, MesProWorkOrderStatusEnum.FINISHED.getStatus())
                || ObjUtil.equal(status, MesProWorkOrderStatusEnum.CANCELED.getStatus())) {
            throw exception(PRO_SCHEDULE_ORDER_WORK_ORDER_NOT_CONFIRMED);
        }
    }

    private MesProScheduleOrderDO validateScheduleOrderExists(Long scheduleOrderId) {
        MesProScheduleOrderDO scheduleOrder = scheduleOrderMapper.selectById(scheduleOrderId);
        if (scheduleOrder == null) {
            throw exception(PRO_SCHEDULE_ORDER_NOT_EXISTS);
        }
        return scheduleOrder;
    }

    @Override
    public ProgressSummary calculateSerialProgressSummary(BigDecimal scheduleOrderQuantity,
                                                          List<MesProScheduleOrderProcessDO> processes) {
        BigDecimal totalQuantity = normalizeQuantity(scheduleOrderQuantity);
        List<MesProScheduleOrderProcessDO> serialProcesses = selectSerialProgressBoundaryProcesses(processes);
        BigDecimal serialCompletedQuantity = null;
        for (MesProScheduleOrderProcessDO process : serialProcesses) {
            BigDecimal plannedQuantity = normalizeQuantity(process.getPlannedQuantity());
            BigDecimal reportedQuantity = normalizeQuantity(process.getReportedQuantity());
            if (reportedQuantity.compareTo(plannedQuantity) > 0) {
                reportedQuantity = plannedQuantity;
            }
            serialCompletedQuantity = serialCompletedQuantity == null ? reportedQuantity
                    : serialCompletedQuantity.min(reportedQuantity);
        }
        BigDecimal completedQuantity = serialCompletedQuantity == null ? BigDecimal.ZERO.setScale(6)
                : serialCompletedQuantity.min(totalQuantity).setScale(6);
        BigDecimal uncompletedQuantity = totalQuantity.subtract(completedQuantity).max(BigDecimal.ZERO).setScale(6);
        return new ProgressSummary(totalQuantity, completedQuantity, uncompletedQuantity,
                calculateProgressPercent(completedQuantity, totalQuantity));
    }

    private List<MesProScheduleOrderProcessDO> selectSerialProgressBoundaryProcesses(
            List<MesProScheduleOrderProcessDO> processes) {
        List<MesProScheduleOrderProcessDO> enabledProcesses = processes.stream()
                .filter(process -> Boolean.TRUE.equals(process.getEnabled()))
                .toList();
        Integer lastKeyOrInfiniteSort = enabledProcesses.stream()
                .filter(this::isKeyOrInfiniteProcess)
                .map(MesProScheduleOrderProcessDO::getSort)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(null);
        if (lastKeyOrInfiniteSort == null) {
            return enabledProcesses;
        }
        return enabledProcesses.stream()
                .filter(process -> process.getSort() == null || process.getSort() <= lastKeyOrInfiniteSort)
                .toList();
    }

    private boolean isKeyOrInfiniteProcess(MesProScheduleOrderProcessDO process) {
        return Boolean.TRUE.equals(process.getKeyProcessFlag())
                || MesProScheduleCapacityModeEnum.INFINITE_FORMULA.getMode().equals(process.getCapacityMode());
    }

    private Map<Long, BigDecimal> sumFeedbackByScheduleOrderProcessId(List<MesProFeedbackDO> feedbackList) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        for (MesProFeedbackDO feedback : feedbackList) {
            if (feedback.getScheduleOrderProcessId() == null) {
                continue;
            }
            result.merge(feedback.getScheduleOrderProcessId(), normalizeQuantity(feedback.getFeedbackQuantity()),
                    BigDecimal::add);
        }
        return result;
    }

    private Map<DailyCompareKey, BigDecimal> buildPlannedQuantityByDate(List<MesProScheduleOrderProcessDO> processes,
                                                                        LocalDate startDate, LocalDate endDate) {
        Map<Long, MesProScheduleOrderProcessDO> processMap = processes.stream()
                .filter(process -> Boolean.TRUE.equals(process.getEnabled()))
                .collect(Collectors.toMap(MesProScheduleOrderProcessDO::getId, process -> process, (left, right) -> left,
                        LinkedHashMap::new));
        Map<DailyCompareKey, BigDecimal> plannedByKey = new LinkedHashMap<>();
        if (processMap.isEmpty()) {
            return plannedByKey;
        }
        List<MesProTaskScheduleExtDO> extList = taskScheduleExtMapper.selectListByScheduleOrderProcessIds(processMap.keySet());
        List<Long> taskIds = extList.stream()
                .map(MesProTaskScheduleExtDO::getTaskId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, MesProTaskDO> taskMap = taskIds.isEmpty() ? Collections.emptyMap()
                : taskMapper.selectListByIds(taskIds).stream()
                .collect(Collectors.toMap(MesProTaskDO::getId, task -> task, (left, right) -> left, LinkedHashMap::new));
        for (MesProTaskScheduleExtDO ext : extList) {
            MesProScheduleOrderProcessDO process = processMap.get(ext.getScheduleOrderProcessId());
            MesProTaskDO task = taskMap.get(ext.getTaskId());
            if (process == null || task == null) {
                continue;
            }
            mergeTaskPlanByDate(plannedByKey, process, task, startDate, endDate);
        }
        return plannedByKey;
    }

    private void mergeTaskPlanByDate(Map<DailyCompareKey, BigDecimal> plannedByKey,
                                     MesProScheduleOrderProcessDO process, MesProTaskDO task,
                                     LocalDate startDate, LocalDate endDate) {
        BigDecimal quantity = normalizeQuantity(task.getQuantity());
        LocalDateTime taskStart = task.getStartTime();
        LocalDateTime taskEnd = task.getEndTime();
        if (quantity.compareTo(BigDecimal.ZERO) <= 0 || taskStart == null || taskEnd == null || !taskEnd.isAfter(taskStart)) {
            throw new IllegalStateException("排产任务缺少有效的计划数量或开始结束时间，无法生成日报表计划量，taskId=" + task.getId());
        }
        long totalMinutes = java.time.Duration.between(taskStart, taskEnd).toMinutes();
        LocalDate cursor = taskStart.toLocalDate();
        LocalDate lastDate = taskEnd.minusNanos(1).toLocalDate();
        while (!cursor.isAfter(lastDate)) {
            LocalDateTime dayStart = cursor.atStartOfDay();
            LocalDateTime dayEnd = cursor.plusDays(1).atStartOfDay();
            LocalDateTime segmentStart = taskStart.isAfter(dayStart) ? taskStart : dayStart;
            LocalDateTime segmentEnd = taskEnd.isBefore(dayEnd) ? taskEnd : dayEnd;
            long segmentMinutes = java.time.Duration.between(segmentStart, segmentEnd).toMinutes();
            if (segmentMinutes > 0 && !outsideDateRange(cursor, startDate, endDate)) {
                BigDecimal segmentQuantity = quantity.multiply(BigDecimal.valueOf(segmentMinutes))
                        .divide(BigDecimal.valueOf(totalMinutes), 6, RoundingMode.HALF_UP);
                plannedByKey.merge(new DailyCompareKey(cursor, process.getId(), process.getProcessId()),
                        segmentQuantity, BigDecimal::add);
            }
            cursor = cursor.plusDays(1);
        }
    }

    private MesProScheduleOrderDailyCompareDO buildDailyCompare(Long scheduleOrderId, DailyCompareKey key,
                                                               BigDecimal plannedQuantity, BigDecimal actualQuantity) {
        BigDecimal planned = plannedQuantity.setScale(6);
        BigDecimal actual = actualQuantity.setScale(6);
        BigDecimal diff = actual.subtract(planned).setScale(6);
        return MesProScheduleOrderDailyCompareDO.builder()
                .scheduleOrderId(scheduleOrderId)
                .scheduleOrderProcessId(key.scheduleOrderProcessId())
                .processId(key.processId())
                .planDate(key.planDate())
                .plannedQuantity(planned)
                .actualQuantity(actual)
                .diffQuantity(diff)
                .status(resolveDailyCompareStatus(planned, actual))
                .build();
    }

    private Integer resolveDailyCompareStatus(BigDecimal plannedQuantity, BigDecimal actualQuantity) {
        if (plannedQuantity.compareTo(BigDecimal.ZERO) <= 0 && actualQuantity.compareTo(BigDecimal.ZERO) > 0) {
            return MesProScheduleDailyCompareStatusEnum.NO_PLAN.getStatus();
        }
        int compareResult = actualQuantity.compareTo(plannedQuantity);
        if (compareResult == 0) {
            return MesProScheduleDailyCompareStatusEnum.NORMAL.getStatus();
        }
        return compareResult > 0 ? MesProScheduleDailyCompareStatusEnum.AHEAD.getStatus()
                : MesProScheduleDailyCompareStatusEnum.BEHIND.getStatus();
    }

    private boolean outsideDateRange(LocalDate date, LocalDate startDate, LocalDate endDate) {
        return startDate != null && date.isBefore(startDate) || endDate != null && date.isAfter(endDate);
    }

    private BigDecimal normalizeQuantity(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(6) : value.setScale(6, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateProgressPercent(BigDecimal completedQuantity, BigDecimal totalQuantity) {
        if (totalQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(6);
        }
        return completedQuantity.multiply(BigDecimal.valueOf(100))
                .divide(totalQuantity, 6, RoundingMode.HALF_UP);
    }

    private MesProScheduleOrderDO buildScheduleOrder(MesProScheduleOrderCreateFromWorkOrderReqVO reqVO,
                                                     MesProWorkOrderDO workOrder,
                                                     MesProRouteDO route,
                                                     List<MesProRouteProcessDO> routeProcesses,
                                                     MesProRouteVersionDO activeRouteVersion,
                                                     String routeVersion,
                                                     ResourceSnapshotContext resourceContext) {
        return MesProScheduleOrderDO.builder()
                .code(nextCode(workOrder.getCode()))
                .workOrderId(workOrder.getId())
                .erpWorkOrderCode(workOrder.getCode())
                .productId(workOrder.getProductId())
                .quantity(workOrder.getQuantity())
                .promiseDate(reqVO.getPromiseDate())
                .priorityNo(reqVO.getPriorityNo() == null ? 100 : reqVO.getPriorityNo())
                .status(MesProScheduleOrderStatusEnum.PREPARE.getStatus())
                .diffStatus(MesProScheduleOrderDiffStatusEnum.NONE.getStatus())
                .riskStatus(MesProScheduleOrderRiskStatusEnum.NONE.getStatus())
                .routeStatus(MesProScheduleOrderRouteStatusEnum.READY.getStatus())
                .autoSchedulable(Boolean.TRUE)
                .routeId(route.getId())
                .routeVersionId(activeRouteVersion == null ? null : activeRouteVersion.getId())
                .routeVersion(routeVersion)
                .scheduleConfigVersion(routeVersion)
                .sourceSnapshotJson(buildSourceSnapshot(workOrder))
                .routeSnapshotJson(buildRouteSnapshot(route, routeProcesses, activeRouteVersion, routeVersion))
                .capacitySnapshotJson(buildCapacitySnapshot(resourceContext))
                .remark(reqVO.getRemark())
                .build();
    }

    private MesProScheduleOrderDO buildMissingRouteScheduleOrder(MesProScheduleOrderCreateFromWorkOrderReqVO reqVO,
                                                                 MesProWorkOrderDO workOrder) {
        return MesProScheduleOrderDO.builder()
                .code(nextCode(workOrder.getCode()))
                .workOrderId(workOrder.getId())
                .erpWorkOrderCode(workOrder.getCode())
                .productId(workOrder.getProductId())
                .quantity(workOrder.getQuantity())
                .promiseDate(reqVO.getPromiseDate())
                .priorityNo(reqVO.getPriorityNo() == null ? 100 : reqVO.getPriorityNo())
                .status(MesProScheduleOrderStatusEnum.PREPARE.getStatus())
                .diffStatus(MesProScheduleOrderDiffStatusEnum.NONE.getStatus())
                .riskStatus(MesProScheduleOrderRiskStatusEnum.NONE.getStatus())
                .routeStatus(MesProScheduleOrderRouteStatusEnum.MISSING.getStatus())
                .autoSchedulable(Boolean.FALSE)
                .sourceSnapshotJson(buildSourceSnapshot(workOrder))
                .remark(reqVO.getRemark())
                .build();
    }

    private MesProScheduleOrderProcessDO buildProcessSnapshot(Long scheduleOrderId,
                                                              MesProWorkOrderDO workOrder,
                                                              MesProRouteProcessDO routeProcess,
                                                              MesProProcessDO process,
                                                              ResourceSnapshot resourceSnapshot,
                                                              MesProRouteVersionDO activeRouteVersion,
                                                              MesProRouteScheduleConfigDO scheduleConfig) {
        BigDecimal quantity = workOrder.getQuantity();
        ResourceSnapshot configuredSnapshot = applyScheduleConfig(resourceSnapshot, scheduleConfig);
        return MesProScheduleOrderProcessDO.builder()
                .scheduleOrderId(scheduleOrderId)
                .routeProcessId(routeProcess.getId())
                .routeVersionId(activeRouteVersion == null ? null : activeRouteVersion.getId())
                .routeScheduleConfigId(scheduleConfig == null ? null : scheduleConfig.getId())
                .processId(routeProcess.getProcessId())
                .processCode(process == null ? null : process.getCode())
                .processName(process == null ? null : process.getName())
                .sort(routeProcess.getSort())
                .enabled(Boolean.TRUE)
                .capacitySource(configuredSnapshot.capacitySource)
                .capacityMode(scheduleConfig == null ? MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode()
                        : scheduleConfig.getCapacityMode())
                .hourlyCapacityTotal(configuredSnapshot.hourlyCapacityTotal)
                .infiniteDurationQuantityFactor(scheduleConfig == null ? null : scheduleConfig.getInfiniteDurationQuantityFactor())
                .infiniteDurationBaseMinutes(scheduleConfig == null ? null : scheduleConfig.getInfiniteDurationBaseMinutes())
                .shiftHours(configuredSnapshot.shiftHours)
                .shiftCapacityTotal(configuredSnapshot.shiftCapacityTotal)
                .resourceSnapshotJson(JsonUtils.toJsonString(configuredSnapshot.payload))
                .plannedQuantity(quantity)
                .reportedQuantity(BigDecimal.ZERO)
                .remainingQuantity(quantity)
                .nightShiftEnabled(scheduleConfig == null ? Boolean.FALSE : Boolean.TRUE.equals(scheduleConfig.getNightShiftEnabled()))
                .calendarRuleId(scheduleConfig == null ? null : scheduleConfig.getCalendarRuleId())
                .keyProcessFlag(Boolean.TRUE.equals(routeProcess.getKeyFlag()))
                .bottleneckFlag(Boolean.FALSE)
                .remark(routeProcess.getRemark())
                .build();
    }

    private String nextCode(String workOrderCode) {
        String normalizedWorkOrderCode = workOrderCode.trim().replaceAll("\\s+", "");
        String prefix = "SCH-" + normalizedWorkOrderCode + "-" + LocalDate.now().format(CODE_DATE_FORMATTER) + "-";
        String maxCode = scheduleOrderMapper.selectMaxCodeByPrefix(prefix);
        int nextSerial = 1;
        if (maxCode != null) {
            nextSerial = Integer.parseInt(maxCode.substring(prefix.length())) + 1;
        }
        return prefix + String.format("%04d", nextSerial);
    }

    private String nextRouteVersion(String routeCode) {
        String normalizedRouteCode = routeCode == null ? "ROUTE" : routeCode.trim().replaceAll("\\s+", "");
        String prefix = "ROUTE-" + normalizedRouteCode + "-" + LocalDate.now().format(CODE_DATE_FORMATTER) + "-";
        String maxVersion = scheduleOrderMapper.selectMaxRouteVersionByPrefix(prefix);
        int nextSerial = 1;
        if (maxVersion != null) {
            nextSerial = Integer.parseInt(maxVersion.substring(prefix.length())) + 1;
        }
        return prefix + String.format("%04d", nextSerial);
    }

    private Map<Long, MesProProcessDO> toProcessMap(List<MesProRouteProcessDO> routeProcesses) {
        List<Long> processIds = routeProcesses.stream().map(MesProRouteProcessDO::getProcessId)
                .filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(processIds)) {
            return Collections.emptyMap();
        }
        return processMapper.selectBatchIds(processIds).stream()
                .collect(Collectors.toMap(MesProProcessDO::getId, item -> item, (a, b) -> a, LinkedHashMap::new));
    }

    private String buildSourceSnapshot(MesProWorkOrderDO workOrder) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("workOrderId", workOrder.getId());
        payload.put("workOrderCode", workOrder.getCode());
        payload.put("workOrderName", workOrder.getName());
        payload.put("productId", workOrder.getProductId());
        payload.put("quantity", workOrder.getQuantity());
        payload.put("requestDate", workOrder.getRequestDate());
        payload.put("status", workOrder.getStatus());
        payload.put("temporaryFrozen", workOrder.getTemporaryFrozen());
        return JsonUtils.toJsonString(payload);
    }

    private String buildRouteSnapshot(MesProRouteDO route, List<MesProRouteProcessDO> routeProcesses,
                                      MesProRouteVersionDO activeRouteVersion,
                                      String routeVersion) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("routeId", route.getId());
        payload.put("routeCode", route.getCode());
        payload.put("routeName", route.getName());
        payload.put("routeVersionId", activeRouteVersion == null ? null : activeRouteVersion.getId());
        payload.put("routeVersion", routeVersion);
        List<Map<String, Object>> processes = new ArrayList<>(routeProcesses.size());
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            Map<String, Object> process = new LinkedHashMap<>();
            process.put("routeProcessId", routeProcess.getId());
            process.put("processId", routeProcess.getProcessId());
            process.put("sort", routeProcess.getSort());
            processes.add(process);
        }
        payload.put("processes", processes);
        return JsonUtils.toJsonString(payload);
    }

    private Map<Long, MesProRouteScheduleConfigDO> buildScheduleConfigMap(MesProRouteVersionDO activeRouteVersion) {
        if (activeRouteVersion == null) {
            return Collections.emptyMap();
        }
        return routeScheduleConfigMapper.selectListByRouteVersionId(activeRouteVersion.getId()).stream()
                .collect(Collectors.toMap(MesProRouteScheduleConfigDO::getRouteProcessId, item -> item,
                        (left, right) -> left, LinkedHashMap::new));
    }

    private ResourceSnapshot applyScheduleConfig(ResourceSnapshot resourceSnapshot,
                                                 MesProRouteScheduleConfigDO scheduleConfig) {
        if (scheduleConfig == null) {
            Map<String, Object> payload = new LinkedHashMap<>(resourceSnapshot.payload);
            payload.put("capacityMode", MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode());
            return new ResourceSnapshot(resourceSnapshot.capacitySource, resourceSnapshot.hourlyCapacityTotal,
                    resourceSnapshot.shiftHours, resourceSnapshot.shiftCapacityTotal, payload);
        }
        Map<String, Object> payload = new LinkedHashMap<>(resourceSnapshot.payload);
        payload.put("routeScheduleConfigId", scheduleConfig.getId());
        payload.put("capacityMode", scheduleConfig.getCapacityMode());
        payload.put("configVersion", scheduleConfig.getConfigVersion());
        payload.put("nightShiftEnabled", Boolean.TRUE.equals(scheduleConfig.getNightShiftEnabled()));
        payload.put("calendarRuleId", scheduleConfig.getCalendarRuleId());
        if (MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode().equals(scheduleConfig.getCapacityMode())) {
            BigDecimal hourlyCapacity = nullToZero(scheduleConfig.getHourlyCapacity());
            BigDecimal shiftCapacity = hourlyCapacity.multiply(resourceSnapshot.shiftHours);
            payload.put("hourlyCapacityTotal", hourlyCapacity);
            payload.put("shiftCapacityTotal", shiftCapacity);
            return new ResourceSnapshot(resourceSnapshot.capacitySource, hourlyCapacity, resourceSnapshot.shiftHours,
                    shiftCapacity, payload);
        }
        if (MesProScheduleCapacityModeEnum.INFINITE_FORMULA.getMode().equals(scheduleConfig.getCapacityMode())) {
            payload.put("infiniteDurationQuantityFactor", scheduleConfig.getInfiniteDurationQuantityFactor());
            payload.put("infiniteDurationBaseMinutes", scheduleConfig.getInfiniteDurationBaseMinutes());
            return new ResourceSnapshot(resourceSnapshot.capacitySource, resourceSnapshot.hourlyCapacityTotal,
                    resourceSnapshot.shiftHours, resourceSnapshot.shiftCapacityTotal, payload);
        }
        throw new IllegalStateException("未知排产产能模式，routeScheduleConfigId=" + scheduleConfig.getId());
    }

    private ResourceSnapshotContext buildResourceSnapshotContext(List<MesProRouteProcessDO> routeProcesses) {
        List<Long> processIds = routeProcesses.stream().map(MesProRouteProcessDO::getProcessId)
                .filter(Objects::nonNull).distinct().toList();
        if (processIds.isEmpty()) {
            return ResourceSnapshotContext.empty();
        }
        List<MesMdWorkstationDO> workstations = workstationMapper.selectListByProcessIds(processIds);
        Map<Long, List<MesMdWorkstationDO>> workstationsByProcessId = workstations.stream()
                .sorted(Comparator.comparing(MesMdWorkstationDO::getId, Comparator.nullsLast(Long::compareTo)))
                .collect(Collectors.groupingBy(MesMdWorkstationDO::getProcessId, LinkedHashMap::new, Collectors.toList()));
        List<Long> workstationIds = workstations.stream().map(MesMdWorkstationDO::getId).filter(Objects::nonNull).toList();
        List<MesMdWorkstationMachineDO> machineBindings = CollUtil.isEmpty(workstationIds)
                ? Collections.emptyList()
                : workstationMachineMapper.selectListByWorkstationIds(workstationIds);
        List<MesMdWorkstationWorkerDO> workerBindings = CollUtil.isEmpty(workstationIds)
                ? Collections.emptyList()
                : workstationWorkerMapper.selectListByWorkstationIds(workstationIds);
        Map<Long, List<MesMdWorkstationMachineDO>> machinesByWorkstationId = machineBindings.stream()
                .collect(Collectors.groupingBy(MesMdWorkstationMachineDO::getWorkstationId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, List<MesMdWorkstationWorkerDO>> workersByWorkstationId = workerBindings.stream()
                .collect(Collectors.groupingBy(MesMdWorkstationWorkerDO::getWorkstationId, LinkedHashMap::new, Collectors.toList()));
        Set<Long> machineryIds = machineBindings.stream().map(MesMdWorkstationMachineDO::getMachineryId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(HashSet::new));
        Map<Long, MesDvMachineryDO> machineryMap = machineryIds.isEmpty() ? Collections.emptyMap()
                : machineryMapper.selectBatchIds(machineryIds).stream()
                .collect(Collectors.toMap(MesDvMachineryDO::getId, item -> item, (a, b) -> a, LinkedHashMap::new));
        Map<String, MesDvMachineryProcessDO> machineryProcessMap =
                buildMachineryProcessMap(machineryProcessMapper.selectListByMachineryIds(machineryIds));

        Map<Long, ResourceSnapshot> snapshotMap = new LinkedHashMap<>();
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            snapshotMap.put(routeProcess.getId(), buildResourceSnapshot(routeProcess,
                    workstationsByProcessId.getOrDefault(routeProcess.getProcessId(), Collections.emptyList()),
                    machinesByWorkstationId, workersByWorkstationId, machineryMap, machineryProcessMap));
        }
        return new ResourceSnapshotContext(snapshotMap);
    }

    private ResourceSnapshot buildResourceSnapshot(MesProRouteProcessDO routeProcess,
                                                   List<MesMdWorkstationDO> workstations,
                                                   Map<Long, List<MesMdWorkstationMachineDO>> machinesByWorkstationId,
                                                   Map<Long, List<MesMdWorkstationWorkerDO>> workersByWorkstationId,
                                                   Map<Long, MesDvMachineryDO> machineryMap,
                                                   Map<String, MesDvMachineryProcessDO> machineryProcessMap) {
        if (workstations.isEmpty()) {
            return ResourceSnapshot.unconfigured(routeProcess.getId());
        }
        List<Map<String, Object>> resources = new ArrayList<>();
        BigDecimal hourlyTotal = BigDecimal.ZERO;
        BigDecimal shiftHours = DEFAULT_SHIFT_HOURS;
        boolean hasMachine = false;
        boolean hasWorker = false;
        for (MesMdWorkstationDO workstation : workstations) {
            List<MesMdWorkstationMachineDO> machines =
                    machinesByWorkstationId.getOrDefault(workstation.getId(), Collections.emptyList());
            if (!machines.isEmpty()) {
                hasMachine = true;
                for (MesMdWorkstationMachineDO machine : machines) {
                    MesDvMachineryDO machinery = machineryMap.get(machine.getMachineryId());
                    MesDvMachineryProcessDO machineryProcess = machineryProcessMap.get(
                            buildMachineryProcessKey(machine.getMachineryId(), routeProcess.getProcessId()));
                    BigDecimal standardHourly = machineryProcess == null ? BigDecimal.ZERO
                            : nullToZero(machineryProcess.getStandardHourlyCapacity());
                    BigDecimal quantity = BigDecimal.valueOf(machine.getQuantity() == null ? 0 : machine.getQuantity());
                    BigDecimal hourly = standardHourly.multiply(quantity);
                    hourlyTotal = hourlyTotal.add(hourly);
                    Map<String, Object> resource = baseResourcePayload("MACHINE", workstation);
                    resource.put("workstationMachineId", machine.getId());
                    resource.put("machineryId", machine.getMachineryId());
                    resource.put("machineryCode", machinery == null ? null : machinery.getCode());
                    resource.put("machineryName", machinery == null ? null : machinery.getName());
                    resource.put("quantity", machine.getQuantity());
                    resource.put("standardHourlyCapacity", standardHourly);
                    resource.put("hourlyCapacity", hourly);
                    resources.add(resource);
                }
                continue;
            }
            hasWorker = true;
            BigDecimal workstationShiftHours = workstation.getShiftHours() == null
                    ? DEFAULT_SHIFT_HOURS : workstation.getShiftHours();
            shiftHours = workstationShiftHours;
            MesMdWorkstationWorkerDO worker = workersByWorkstationId.getOrDefault(workstation.getId(), Collections.emptyList())
                    .stream()
                    .min(Comparator.comparing(MesMdWorkstationWorkerDO::getId, Comparator.nullsLast(Long::compareTo)))
                    .orElse(null);
            Integer workerQuantity = worker == null || worker.getQuantity() == null
                    ? DEFAULT_WORKER_QUANTITY : worker.getQuantity();
            BigDecimal singleHourly = nullToZero(workstation.getSingleStandardHourlyCapacity());
            BigDecimal hourly = singleHourly.multiply(BigDecimal.valueOf(workerQuantity));
            hourlyTotal = hourlyTotal.add(hourly);
            Map<String, Object> resource = baseResourcePayload("WORKER", workstation);
            resource.put("workstationWorkerId", worker == null ? null : worker.getId());
            resource.put("workerQuantity", workerQuantity);
            resource.put("singleStandardHourlyCapacity", singleHourly);
            resource.put("shiftHours", workstationShiftHours);
            resource.put("hourlyCapacity", hourly);
            resources.add(resource);
        }
        String capacitySource = hasMachine ? CAPACITY_SOURCE_MACHINE : hasWorker ? CAPACITY_SOURCE_WORKER : CAPACITY_SOURCE_UNCONFIGURED;
        BigDecimal shiftCapacity = hourlyTotal.multiply(shiftHours);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("routeProcessId", routeProcess.getId());
        payload.put("processId", routeProcess.getProcessId());
        payload.put("capacitySource", capacitySource);
        payload.put("hourlyCapacityTotal", hourlyTotal);
        payload.put("shiftHours", shiftHours);
        payload.put("shiftCapacityTotal", shiftCapacity);
        payload.put("resources", resources);
        return new ResourceSnapshot(capacitySource, hourlyTotal, shiftHours, shiftCapacity, payload);
    }

    private Map<String, Object> baseResourcePayload(String resourceType, MesMdWorkstationDO workstation) {
        Map<String, Object> resource = new LinkedHashMap<>();
        resource.put("resourceType", resourceType);
        resource.put("workstationId", workstation.getId());
        resource.put("workstationCode", workstation.getCode());
        resource.put("workstationName", workstation.getName());
        return resource;
    }

    private Map<String, MesDvMachineryProcessDO> buildMachineryProcessMap(List<MesDvMachineryProcessDO> rows) {
        Map<String, MesDvMachineryProcessDO> result = new LinkedHashMap<>();
        for (MesDvMachineryProcessDO row : rows) {
            result.putIfAbsent(buildMachineryProcessKey(row.getMachineryId(), row.getProcessId()), row);
        }
        return result;
    }

    private String buildMachineryProcessKey(Long machineryId, Long processId) {
        return machineryId + ":" + processId;
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String buildCapacitySnapshot(ResourceSnapshotContext context) {
        Map<String, Object> payload = new LinkedHashMap<>();
        BigDecimal hourlyTotal = BigDecimal.ZERO;
        BigDecimal shiftCapacityTotal = BigDecimal.ZERO;
        List<Map<String, Object>> processes = new ArrayList<>();
        for (ResourceSnapshot snapshot : context.snapshotByRouteProcessId.values()) {
            hourlyTotal = hourlyTotal.add(snapshot.hourlyCapacityTotal);
            shiftCapacityTotal = shiftCapacityTotal.add(snapshot.shiftCapacityTotal);
            processes.add(snapshot.payload);
        }
        payload.put("hourlyCapacityTotal", hourlyTotal);
        payload.put("shiftCapacityTotal", shiftCapacityTotal);
        payload.put("processes", processes);
        return JsonUtils.toJsonString(payload);
    }

    private record ResourceSnapshotContext(Map<Long, ResourceSnapshot> snapshotByRouteProcessId) {
        private static ResourceSnapshotContext empty() {
            return new ResourceSnapshotContext(new HashMap<>());
        }
    }

    private record DailyCompareKey(LocalDate planDate, Long scheduleOrderProcessId, Long processId) {
    }

    private record ResourceSnapshot(String capacitySource, BigDecimal hourlyCapacityTotal, BigDecimal shiftHours,
                                    BigDecimal shiftCapacityTotal, Map<String, Object> payload) {
        private static ResourceSnapshot unconfigured(Long routeProcessId) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("routeProcessId", routeProcessId);
            payload.put("capacitySource", CAPACITY_SOURCE_UNCONFIGURED);
            payload.put("hourlyCapacityTotal", BigDecimal.ZERO);
            payload.put("shiftHours", DEFAULT_SHIFT_HOURS);
            payload.put("shiftCapacityTotal", BigDecimal.ZERO);
            payload.put("resources", List.of());
            return new ResourceSnapshot(CAPACITY_SOURCE_UNCONFIGURED, BigDecimal.ZERO, DEFAULT_SHIFT_HOURS,
                    BigDecimal.ZERO, payload);
        }
    }

}
