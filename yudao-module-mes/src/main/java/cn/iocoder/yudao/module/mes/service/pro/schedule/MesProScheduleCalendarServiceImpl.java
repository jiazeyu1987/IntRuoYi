package cn.iocoder.yudao.module.mes.service.pro.schedule;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.calendar.*;
import cn.iocoder.yudao.module.mes.dal.dataobject.cal.holiday.MesCalHolidayDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.cal.plan.MesCalPlanDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.cal.plan.MesCalPlanShiftDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdProductionLineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkshopDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProScheduleCalendarRuleDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProScheduleCalendarSimulationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProCapacityPlanDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProScheduleIssueDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProTaskScheduleExtDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderBomDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.wm.materialstock.MesWmMaterialStockDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProCapacityPlanMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProScheduleCalendarRuleMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProScheduleCalendarSimulationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProScheduleIssueMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProTaskScheduleExtMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderBomMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.wm.materialstock.MesWmMaterialStockMapper;
import cn.iocoder.yudao.module.mes.enums.cal.MesCalHolidayTypeEnum;
import cn.iocoder.yudao.module.mes.service.cal.holiday.MesCalHolidayService;
import cn.iocoder.yudao.module.mes.service.cal.plan.MesCalPlanService;
import cn.iocoder.yudao.module.mes.service.cal.plan.MesCalPlanShiftService;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdProductionLineService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkshopService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import jakarta.annotation.Resource;
import lombok.Builder;
import lombok.Getter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.*;

@Service
@Validated
public class MesProScheduleCalendarServiceImpl implements MesProScheduleCalendarService {

    private static final String DATE_SHIFT_DAY = "DAY";
    private static final String DATE_SHIFT_NIGHT = "NIGHT";

    @Resource
    private MesProScheduleCalendarRuleMapper scheduleCalendarRuleMapper;
    @Resource
    private MesProScheduleCalendarSimulationMapper scheduleCalendarSimulationMapper;
    @Resource
    private MesProCapacityPlanMapper capacityPlanMapper;
    @Resource
    private MesCalHolidayService holidayService;
    @Resource
    private MesProTaskMapper taskMapper;
    @Resource
    private MesProTaskScheduleExtMapper taskScheduleExtMapper;
    @Resource
    private MesProScheduleIssueMapper scheduleIssueMapper;
    @Resource
    private MesProWorkOrderService workOrderService;
    @Resource
    private MesProWorkOrderBomMapper workOrderBomMapper;
    @Resource
    private MesMdWorkstationMapper workstationMapper;
    @Resource
    private MesWmMaterialStockMapper materialStockMapper;
    @Resource
    private MesMdProductionLineService productionLineService;
    @Resource
    private MesMdWorkshopService workshopService;
    @Resource
    private MesProProcessService processService;
    @Resource
    private MesProRouteService routeService;
    @Resource
    private MesMdItemService itemService;
    @Resource
    private MesCalPlanService planService;
    @Resource
    private MesCalPlanShiftService planShiftService;

    @Override
    public MesProScheduleCalendarRulesRespVO getRules() {
        MesProScheduleCalendarRuleDO rule = getOrCreateRule();
        MesProScheduleCalendarSimulationDO simulation = getOrCreateSimulation();
        return toRulesResp(rule, simulation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProScheduleCalendarRulesRespVO saveRules(MesProScheduleCalendarRulesSaveReqVO reqVO) {
        MesProScheduleCalendarRuleDO rule = getOrCreateRule();
        rule.setSkipStatutoryHolidays(reqVO.getSkipStatutoryHolidays());
        rule.setWeekendRestMode(normalizeWeekendRestMode(reqVO.getWeekendRestMode()));
        rule.setDateShiftModeByDateJson(JsonUtils.toJsonString(normalizeDateShiftModeByDate(reqVO.getDateShiftModeByDate())));
        scheduleCalendarRuleMapper.updateById(rule);
        return getRules();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProScheduleCalendarRulesRespVO advanceSimulationDay() {
        MesProScheduleCalendarSimulationDO simulation = getOrCreateSimulation();
        simulation.setCurrentDate(simulation.getCurrentDate().plusDays(1));
        scheduleCalendarSimulationMapper.updateById(simulation);
        return getRules();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProScheduleCalendarRulesRespVO advanceSimulationDays(MesProScheduleCalendarSimulationAdvanceReqVO reqVO) {
        MesProScheduleCalendarSimulationDO simulation = getOrCreateSimulation();
        simulation.setCurrentDate(simulation.getCurrentDate().plusDays(reqVO.getDays()));
        scheduleCalendarSimulationMapper.updateById(simulation);
        return getRules();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProScheduleCalendarRulesRespVO resetSimulation() {
        MesProScheduleCalendarSimulationDO simulation = getOrCreateSimulation();
        simulation.setCurrentDate(LocalDate.now().atStartOfDay());
        scheduleCalendarSimulationMapper.updateById(simulation);
        return getRules();
    }

    @Override
    public MesProScheduleCalendarMonthRespVO getMonth(String monthText) {
        YearMonth month = parseMonth(monthText);
        CalendarContext context = buildContext(month.atDay(1), month.atEndOfMonth());

        List<MesProScheduleCalendarMonthRespVO.DaySummaryItem> days = new ArrayList<>();
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate currentDate = month.atDay(day);
            String dateText = currentDate.toString();
            List<TaskCalendarRow> taskRows = context.tasksByDate.getOrDefault(dateText, Collections.emptyList());
            List<DailyMaterialSummaryRow> materialRows = context.materialRowsByDate.getOrDefault(dateText, Collections.emptyList());
            days.add(MesProScheduleCalendarMonthRespVO.DaySummaryItem.builder()
                    .date(dateText)
                    .holiday(context.holidayDateSet.contains(dateText))
                    .dateShiftMode(resolveDateShiftMode(currentDate, context.rule, context.ruleMap, context.holidayDateSet))
                    .totalTaskCount(taskRows.size())
                    .totalOrderCount((int) taskRows.stream().map(TaskCalendarRow::getWorkOrderId).distinct().count())
                    .dayShiftTaskCount((int) taskRows.stream().filter(row -> MesProScheduleCalendarRuleSupport.DATE_SHIFT_DAY.equals(row.shiftCode)).count())
                    .nightShiftTaskCount((int) taskRows.stream().filter(row -> MesProScheduleCalendarRuleSupport.DATE_SHIFT_NIGHT.equals(row.shiftCode)).count())
                    .shortageCount((int) materialRows.stream().filter(row -> hasPositive(row.shortageQty)).count())
                    .build());
        }

        MesProScheduleCalendarMonthRespVO response = new MesProScheduleCalendarMonthRespVO();
        response.setMonth(month.toString());
        response.setSimulationCurrentDate(context.simulation.getCurrentDate().toLocalDate().toString());
        response.setCurrentScheduleStatus(MesProScheduleCalendarMonthRespVO.CurrentScheduleStatus.builder()
                .hasCurrentSchedule(context.hasCurrentSchedule)
                .updatedAt(formatDateTime(context.latestUpdatedAt))
                .totalTaskCount(context.totalCurrentTaskCount)
                .build());
        response.setDays(days);
        return response;
    }

    @Override
    public MesProScheduleCalendarDayDetailRespVO getDayDetail(String dateText) {
        LocalDate selectedDate = parseDate(dateText);
        CalendarContext context = buildContext(selectedDate, selectedDate);
        List<TaskCalendarRow> rows = context.tasksByDate.getOrDefault(dateText, Collections.emptyList());
        List<DailyMaterialSummaryRow> dailyMaterialRows = context.materialRowsByDate.getOrDefault(dateText, Collections.emptyList());

        Map<Long, List<TaskCalendarRow>> rowsByWorkshop = rows.stream()
                .collect(Collectors.groupingBy(TaskCalendarRow::getWorkshopId, LinkedHashMap::new, Collectors.toList()));

        List<MesProScheduleCalendarDayDetailRespVO.WorkshopDetailItem> workshops = new ArrayList<>();
        for (Map.Entry<Long, List<TaskCalendarRow>> workshopEntry : rowsByWorkshop.entrySet()) {
            MesMdWorkshopDO workshop = context.workshopMap.get(workshopEntry.getKey());
            Map<Long, List<TaskCalendarRow>> rowsByLine = workshopEntry.getValue().stream()
                    .collect(Collectors.groupingBy(TaskCalendarRow::getLineId, LinkedHashMap::new, Collectors.toList()));

            List<MesProScheduleCalendarDayDetailRespVO.LineDetailItem> lines = new ArrayList<>();
            for (Map.Entry<Long, List<TaskCalendarRow>> lineEntry : rowsByLine.entrySet()) {
                MesMdProductionLineDO line = context.lineMap.get(lineEntry.getKey());
                List<MesProScheduleCalendarDayDetailRespVO.TaskDetailItem> tasks = lineEntry.getValue().stream()
                        .map(row -> MesProScheduleCalendarDayDetailRespVO.TaskDetailItem.builder()
                                .taskId(row.taskId)
                                .taskCode(row.taskCode)
                                .workOrderId(row.workOrderId)
                                .workOrderCode(row.workOrderCode)
                                .routeId(row.routeId)
                                .routeName(row.routeName)
                                .processName(row.processName)
                                .itemCode(row.itemCode)
                                .itemName(row.itemName)
                                .shiftCode(row.shiftCode)
                                .quantity(row.quantity)
                                .startTime(formatDateTime(row.startTime))
                                .endTime(formatDateTime(row.endTime))
                                .scheduleSource(row.scheduleSource)
                                .locked(row.locked)
                                .riskStatus(row.riskStatus)
                                .build())
                        .toList();
                lines.add(MesProScheduleCalendarDayDetailRespVO.LineDetailItem.builder()
                        .lineId(lineEntry.getKey())
                        .lineCode(line != null ? line.getCode() : "")
                        .lineName(line != null ? line.getName() : "")
                        .taskCount(tasks.size())
                        .orderCount((int) lineEntry.getValue().stream().map(TaskCalendarRow::getWorkOrderId).distinct().count())
                        .tasks(tasks)
                        .build());
            }

            workshops.add(MesProScheduleCalendarDayDetailRespVO.WorkshopDetailItem.builder()
                    .workshopId(workshopEntry.getKey())
                    .workshopCode(workshop != null ? workshop.getCode() : "")
                    .workshopName(workshop != null ? workshop.getName() : "")
                    .taskCount(workshopEntry.getValue().size())
                    .orderCount((int) workshopEntry.getValue().stream().map(TaskCalendarRow::getWorkOrderId).distinct().count())
                    .busyLineCount((int) lines.stream().filter(line -> line.getTaskCount() > 0).count())
                    .lines(lines)
                    .build());
        }

        List<MesProScheduleCalendarDayDetailRespVO.MaterialShortageItem> materialIssues = dailyMaterialRows.stream()
                .map(row -> {
                    MesMdItemDO material = context.itemMap.get(row.materialId);
                    MesProWorkOrderDO workOrder = row.singleWorkOrderId != null ? context.workOrderMap.get(row.singleWorkOrderId) : null;
                    return MesProScheduleCalendarDayDetailRespVO.MaterialShortageItem.builder()
                            .issueId(null)
                            .severity(hasPositive(row.shortageQty) ? "WARNING" : "INFO")
                            .workOrderId(row.singleWorkOrderId)
                            .workOrderCode(workOrder != null ? workOrder.getCode() : "")
                            .materialId(row.materialId)
                            .materialCode(material != null ? material.getCode() : "")
                            .materialName(material != null ? material.getName() : "")
                            .scheduledUsageQty(row.scheduledUsageQty)
                            .remainingAvailableQty(row.remainingAvailableQty)
                            .affectedWorkOrderCount(row.affectedWorkOrderCount)
                            .requiredQty(row.scheduledUsageQty)
                            .availableQty(row.remainingAvailableQty)
                            .shortageQty(row.shortageQty)
                            .message(buildMaterialSummaryMessage(row))
                            .build();
                })
                .toList();

        MesProScheduleCalendarDayDetailRespVO response = new MesProScheduleCalendarDayDetailRespVO();
        response.setDate(dateText);
        response.setSimulationCurrentDate(context.simulation.getCurrentDate().toLocalDate().toString());
        response.setHoliday(context.holidayDateSet.contains(dateText));
        response.setDateShiftMode(resolveDateShiftMode(selectedDate, context.rule, context.ruleMap, context.holidayDateSet));
        response.setDayShiftTaskCount((int) rows.stream().filter(row -> MesProScheduleCalendarRuleSupport.DATE_SHIFT_DAY.equals(row.shiftCode)).count());
        response.setNightShiftTaskCount((int) rows.stream().filter(row -> MesProScheduleCalendarRuleSupport.DATE_SHIFT_NIGHT.equals(row.shiftCode)).count());
        response.setWorkshops(workshops);
        response.setMaterialShortageSummary(MesProScheduleCalendarDayDetailRespVO.MaterialShortageSummary.builder()
                .shortageCount((int) materialIssues.stream().filter(item -> hasPositive(item.getShortageQty())).count())
                .totalShortageQty(materialIssues.stream()
                        .map(MesProScheduleCalendarDayDetailRespVO.MaterialShortageItem::getShortageQty)
                        .filter(this::hasPositive)
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
                .items(materialIssues)
                .build());
        return response;
    }

    private CalendarContext buildContext(LocalDate startDate, LocalDate endDate) {
        MesProScheduleCalendarRuleDO rule = getOrCreateRule();
        MesProScheduleCalendarSimulationDO simulation = getOrCreateSimulation();
        Map<String, String> ruleMap = parseDateShiftModeByDate(rule.getDateShiftModeByDateJson());

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.plusDays(1).atStartOfDay();
        Set<String> holidayDateSet = holidayService.getHolidayList(startDateTime, endDateTime).stream()
                .filter(holiday -> ObjUtil.equal(holiday.getType(), MesCalHolidayTypeEnum.HOLIDAY.getType()))
                .map(holiday -> holiday.getDay().toLocalDate().toString())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<MesProTaskDO> tasksBeforeEnd = taskMapper.selectListByStartTimeRange(null, endDateTime);
        Long currentTaskCount = ObjUtil.defaultIfNull(taskMapper.selectCurrentScheduleCount(), 0L);
        MesProTaskDO latestUpdatedTask = taskMapper.selectLatestUpdatedTask();
        if (tasksBeforeEnd.isEmpty() && currentTaskCount <= 0) {
            throw exception(PRO_SCHEDULE_CALENDAR_CURRENT_SCHEDULE_REQUIRED);
        }
        if (tasksBeforeEnd.isEmpty()) {
            return new CalendarContext(rule, simulation, ruleMap, holidayDateSet, Collections.emptyList(),
                    Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap(),
                    Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap(),
                    currentTaskCount.intValue(), latestUpdatedTask != null ? latestUpdatedTask.getUpdateTime() : null, true);
        }
        List<MesProTaskDO> visibleTasks = tasksBeforeEnd.stream()
                .filter(task -> overlapsRange(task, startDateTime, endDateTime))
                .toList();
        Set<Long> workOrderIds = tasksBeforeEnd.stream().map(MesProTaskDO::getWorkOrderId).filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, MesProWorkOrderDO> workOrderMap = workOrderService.getWorkOrderMap(
                workOrderIds);
        validateIdsFound(workOrderIds, workOrderMap, PRO_WORK_ORDER_NOT_EXISTS);

        List<MesProWorkOrderBomDO> bomList = ObjUtil.defaultIfNull(
                workOrderBomMapper.selectListByWorkOrderIds(workOrderMap.keySet()),
                Collections.emptyList());
        Map<Long, List<MesProWorkOrderBomDO>> bomByWorkOrderId = bomList.stream()
                .collect(Collectors.groupingBy(MesProWorkOrderBomDO::getWorkOrderId, LinkedHashMap::new, Collectors.toList()));
        Set<Long> materialIds = bomList.stream()
                .map(MesProWorkOrderBomDO::getItemId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, BigDecimal> availableStockByItemId = ObjUtil.defaultIfNull(
                        materialStockMapper.selectListByItemIds(materialIds),
                        Collections.<MesWmMaterialStockDO>emptyList())
                .stream()
                .collect(Collectors.groupingBy(MesWmMaterialStockDO::getItemId,
                        LinkedHashMap::new,
                        Collectors.reducing(BigDecimal.ZERO, MesWmMaterialStockDO::getQuantity, BigDecimal::add)));
        Map<String, List<DailyMaterialSummaryRow>> materialRowsByDate = buildMaterialRowsByDate(
                startDate, endDate, tasksBeforeEnd, workOrderMap, bomByWorkOrderId, availableStockByItemId);

        if (visibleTasks.isEmpty()) {
            Map<Long, MesMdItemDO> itemMap = materialIds.isEmpty()
                    ? Collections.emptyMap()
                    : itemService.getItemMap(materialIds);
            validateIdsFound(materialIds, itemMap, MD_ITEM_NOT_EXISTS);
            return new CalendarContext(rule, simulation, ruleMap, holidayDateSet, Collections.emptyList(),
                    Collections.emptyMap(), Collections.emptyMap(), workOrderMap,
                    Collections.emptyMap(), Collections.emptyMap(), itemMap, materialRowsByDate,
                    currentTaskCount.intValue(), latestUpdatedTask != null ? latestUpdatedTask.getUpdateTime() : null, currentTaskCount > 0);
        }

        Set<Long> workstationIds = visibleTasks.stream().map(MesProTaskDO::getWorkstationId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, MesMdWorkstationDO> workstationMap = workstationMapper.selectByIds(workstationIds).stream()
                .collect(Collectors.toMap(MesMdWorkstationDO::getId, Function.identity()));
        validateIdsFound(workstationIds, workstationMap, MD_WORKSTATION_NOT_EXISTS);

        for (MesMdWorkstationDO workstation : workstationMap.values()) {
            if (workstation.getProductionLineId() == null) {
                throw exception(PRO_AUTO_SCHEDULE_PRODUCTION_LINE_REQUIRED);
            }
            if (workstation.getWorkshopId() == null) {
                throw exception(MD_WORKSHOP_NOT_EXISTS);
            }
        }

        Set<Long> lineIds = workstationMap.values().stream().map(MesMdWorkstationDO::getProductionLineId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, MesMdProductionLineDO> lineMap = productionLineService.getProductionLineMap(lineIds);
        validateIdsFound(lineIds, lineMap, MD_PRODUCTION_LINE_NOT_EXISTS);
        for (MesMdProductionLineDO line : lineMap.values()) {
            if (line.getCalendarPlanId() == null) {
                throw exception(PRO_AUTO_SCHEDULE_CALENDAR_REQUIRED);
            }
        }

        Set<Long> workshopIds = workstationMap.values().stream().map(MesMdWorkstationDO::getWorkshopId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, MesMdWorkshopDO> workshopMap = workshopService.getWorkshopMap(workshopIds);
        validateIdsFound(workshopIds, workshopMap, MD_WORKSHOP_NOT_EXISTS);

        Set<Long> processIds = visibleTasks.stream().map(MesProTaskDO::getProcessId).filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, MesProProcessDO> processMap = processService.getProcessMap(processIds);
        validateIdsFound(processIds, processMap, PRO_PROCESS_NOT_EXISTS);

        Set<Long> routeIds = visibleTasks.stream().map(MesProTaskDO::getRouteId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, MesProRouteDO> routeMap = routeIds.isEmpty()
                ? Collections.emptyMap()
                : ObjUtil.defaultIfNull(TenantUtils.executeIgnore(() -> routeService.getRouteMapIgnoreDeleted(routeIds)), Collections.emptyMap());

        Map<Long, MesProTaskScheduleExtDO> extMap = taskScheduleExtMapper.selectListByTaskIds(
                visibleTasks.stream().map(MesProTaskDO::getId).toList()).stream()
                .collect(Collectors.toMap(MesProTaskScheduleExtDO::getTaskId, item -> item));

        Set<Long> planIds = lineMap.values().stream().map(MesMdProductionLineDO::getCalendarPlanId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, List<MesCalPlanShiftDO>> shiftsByPlanId = new LinkedHashMap<>();
        for (Long planId : planIds) {
            shiftsByPlanId.put(planId, planShiftService.getPlanShiftListByPlanId(planId).stream()
                    .sorted(Comparator.comparing(MesCalPlanShiftDO::getSort, Comparator.nullsLast(Integer::compareTo)))
                    .toList());
        }

        List<MesProScheduleIssueDO> issues = ObjUtil.defaultIfNull(
                scheduleIssueMapper.selectListByWorkOrderIds(workOrderMap.keySet()),
                Collections.emptyList());
        Set<Long> itemIds = new LinkedHashSet<>();
        visibleTasks.stream().map(MesProTaskDO::getItemId).filter(Objects::nonNull).forEach(itemIds::add);
        materialIds.forEach(itemIds::add);
        Set<Long> issueMaterialIds = issues.stream().map(MesProScheduleIssueDO::getMaterialId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        issueMaterialIds.forEach(itemIds::add);
        Map<Long, MesMdItemDO> itemMap = itemService.getItemMap(itemIds);
        validateIdsFound(visibleTasks.stream().map(MesProTaskDO::getItemId).filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new)),
                itemMap, MD_ITEM_NOT_EXISTS);
        validateIdsFound(materialIds, itemMap, MD_ITEM_NOT_EXISTS);
        validateIdsFound(issueMaterialIds, itemMap, MD_ITEM_NOT_EXISTS);
        Map<String, List<MesProScheduleIssueDO>> issuesByDate = new LinkedHashMap<>();
        for (MesProScheduleIssueDO issue : issues) {
            String issueDate = resolveIssueDate(issue, workOrderMap, tasksBeforeEnd);
            if (issueDate == null) {
                continue;
            }
            issuesByDate.computeIfAbsent(issueDate, key -> new ArrayList<>()).add(issue);
        }

        List<TaskCalendarRow> taskRows = visibleTasks.stream()
                .map(task -> toTaskRow(task, workOrderMap, workstationMap, lineMap, workshopMap, processMap,
                        routeMap, itemMap, extMap, shiftsByPlanId))
                .toList();
        validateCapacityPlanCoverage(startDateTime, endDateTime, taskRows);
        Map<String, List<TaskCalendarRow>> tasksByDate = buildTasksByDate(startDate, endDate, taskRows);

        return new CalendarContext(rule, simulation, ruleMap, holidayDateSet, taskRows, tasksByDate, issuesByDate,
                workOrderMap, lineMap, workshopMap, itemMap, materialRowsByDate, currentTaskCount.intValue(),
                latestUpdatedTask != null ? latestUpdatedTask.getUpdateTime() : null, currentTaskCount > 0);
    }

    private TaskCalendarRow toTaskRow(MesProTaskDO task,
                                      Map<Long, MesProWorkOrderDO> workOrderMap,
                                      Map<Long, MesMdWorkstationDO> workstationMap,
                                      Map<Long, MesMdProductionLineDO> lineMap,
                                      Map<Long, MesMdWorkshopDO> workshopMap,
                                      Map<Long, MesProProcessDO> processMap,
                                      Map<Long, MesProRouteDO> routeMap,
                                      Map<Long, MesMdItemDO> itemMap,
                                      Map<Long, MesProTaskScheduleExtDO> extMap,
                                      Map<Long, List<MesCalPlanShiftDO>> shiftsByPlanId) {
        MesProWorkOrderDO workOrder = workOrderMap.get(task.getWorkOrderId());
        MesMdWorkstationDO workstation = workstationMap.get(task.getWorkstationId());
        MesMdProductionLineDO line = workstation != null ? lineMap.get(workstation.getProductionLineId()) : null;
        MesMdWorkshopDO workshop = workstation != null ? workshopMap.get(workstation.getWorkshopId()) : null;
        MesProProcessDO process = processMap.get(task.getProcessId());
        MesProRouteDO route = routeMap.get(task.getRouteId());
        MesMdItemDO item = itemMap.get(task.getItemId());
        MesProTaskScheduleExtDO ext = extMap.get(task.getId());
        String shiftCode = resolveShiftCode(task, line, shiftsByPlanId);

        return TaskCalendarRow.builder()
                .taskId(task.getId())
                .taskCode(task.getCode())
                .workOrderId(task.getWorkOrderId())
                .workOrderCode(workOrder != null ? workOrder.getCode() : "")
                .routeId(task.getRouteId())
                .routeName(route != null ? route.getName() : "")
                .workshopId(workshop != null ? workshop.getId() : null)
                .workshopCode(workshop != null ? workshop.getCode() : "")
                .workshopName(workshop != null ? workshop.getName() : "")
                .lineId(line != null ? line.getId() : null)
                .lineCode(line != null ? line.getCode() : "")
                .lineName(line != null ? line.getName() : "")
                .processName(process != null ? process.getName() : "")
                .itemCode(item != null ? item.getCode() : "")
                .itemName(item != null ? item.getName() : "")
                .quantity(task.getQuantity())
                .startTime(task.getStartTime())
                .endTime(task.getEndTime())
                .updateTime(task.getUpdateTime())
                .dateText(task.getStartTime() != null ? task.getStartTime().toLocalDate().toString() : "")
                .shiftCode(shiftCode)
                .scheduleSource(ext != null ? ObjUtil.defaultIfNull(ext.getScheduleSource(), "MANUAL") : "MANUAL")
                .locked(ext != null ? ObjUtil.defaultIfNull(ext.getLocked(), Boolean.FALSE) : Boolean.FALSE)
                .riskStatus(ext != null ? ObjUtil.defaultIfNull(ext.getRiskStatus(), "") : "")
                .build();
    }

    private String resolveShiftCode(MesProTaskDO task,
                                    MesMdProductionLineDO line,
                                    Map<Long, List<MesCalPlanShiftDO>> shiftsByPlanId) {
        if (task.getStartTime() == null) {
            return MesProScheduleCalendarRuleSupport.DATE_SHIFT_DAY;
        }
        if (line != null && line.getCalendarPlanId() != null) {
            List<MesCalPlanShiftDO> shifts = shiftsByPlanId.getOrDefault(line.getCalendarPlanId(), Collections.emptyList());
            LocalDate taskDate = task.getStartTime().toLocalDate();
            for (MesCalPlanShiftDO shift : shifts) {
                LocalDateTime shiftStart = buildShiftDateTime(taskDate, shift.getStartTime());
                LocalDateTime shiftEnd = buildShiftDateTime(taskDate, shift.getEndTime());
                if (!shiftEnd.isAfter(shiftStart)) {
                    shiftEnd = shiftEnd.plusDays(1);
                }
                if ((task.getStartTime().isEqual(shiftStart) || task.getStartTime().isAfter(shiftStart))
                        && task.getStartTime().isBefore(shiftEnd)) {
                    return normalizeShiftCode(shift);
                }
            }
            if (shifts.size() == 1) {
                return MesProScheduleCalendarRuleSupport.DATE_SHIFT_DAY;
            }
        }
        int hour = task.getStartTime().getHour();
        return hour >= 18 || hour < 6
                ? MesProScheduleCalendarRuleSupport.DATE_SHIFT_NIGHT
                : MesProScheduleCalendarRuleSupport.DATE_SHIFT_DAY;
    }

    private String normalizeShiftCode(MesCalPlanShiftDO shift) {
        return MesProScheduleCalendarRuleSupport.resolveShiftCode(shift);
    }

    private String resolveIssueDate(MesProScheduleIssueDO issue,
                                    Map<Long, MesProWorkOrderDO> workOrderMap,
                                    List<MesProTaskDO> tasks) {
        if (issue.getCalendarDate() != null) {
            return issue.getCalendarDate().toLocalDate().toString();
        }
        if (issue.getTaskId() != null) {
            return tasks.stream()
                    .filter(task -> ObjUtil.equal(task.getId(), issue.getTaskId()))
                    .map(task -> task.getStartTime() != null ? task.getStartTime().toLocalDate().toString() : null)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);
        }
        MesProWorkOrderDO workOrder = workOrderMap.get(issue.getWorkOrderId());
        if (workOrder != null && workOrder.getRequestDate() != null) {
            return workOrder.getRequestDate().toLocalDate().toString();
        }
        return null;
    }

    private MesProScheduleCalendarRulesRespVO toRulesResp(MesProScheduleCalendarRuleDO rule,
                                                          MesProScheduleCalendarSimulationDO simulation) {
        MesProScheduleCalendarRulesRespVO response = new MesProScheduleCalendarRulesRespVO();
        response.setSkipStatutoryHolidays(rule.getSkipStatutoryHolidays());
        response.setWeekendRestMode(rule.getWeekendRestMode());
        response.setDateShiftModeByDate(parseDateShiftModeByDate(rule.getDateShiftModeByDateJson()));
        response.setSimulationCurrentDate(simulation.getCurrentDate().toLocalDate().toString());
        response.setTemporaryFreezeEnabled(rule.getTemporaryFreezeEnabled());
        response.setCalendarContextToken(MesProScheduleCalendarRuleSupport.buildCalendarContextToken(response));
        return response;
    }

    private MesProScheduleCalendarRuleDO getOrCreateRule() {
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        MesProScheduleCalendarRuleDO rule = scheduleCalendarRuleMapper.selectByTenantId(tenantId);
        if (rule != null) {
            return rule;
        }
        MesProScheduleCalendarRuleDO create = MesProScheduleCalendarRuleDO.builder()
                .skipStatutoryHolidays(Boolean.FALSE)
                .weekendRestMode(MesProScheduleCalendarRuleSupport.WEEKEND_MODE_DOUBLE)
                .dateShiftModeByDateJson("{}")
                .temporaryFreezeEnabled(Boolean.FALSE)
                .remark("INIT")
                .build();
        create.setTenantId(tenantId);
        scheduleCalendarRuleMapper.insert(create);
        return create;
    }

    private MesProScheduleCalendarSimulationDO getOrCreateSimulation() {
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        MesProScheduleCalendarSimulationDO simulation = scheduleCalendarSimulationMapper.selectByTenantId(tenantId);
        if (simulation != null) {
            return simulation;
        }
        MesProScheduleCalendarSimulationDO create = MesProScheduleCalendarSimulationDO.builder()
                .currentDate(LocalDate.now().atStartOfDay())
                .remark("INIT")
                .build();
        create.setTenantId(tenantId);
        scheduleCalendarSimulationMapper.insert(create);
        return create;
    }

    private YearMonth parseMonth(String monthText) {
        try {
            return YearMonth.parse(monthText);
        } catch (Exception e) {
            throw exception(PRO_SCHEDULE_CALENDAR_INVALID_MONTH);
        }
    }

    private LocalDate parseDate(String dateText) {
        try {
            return LocalDate.parse(dateText);
        } catch (Exception e) {
            throw exception(PRO_SCHEDULE_CALENDAR_INVALID_DATE);
        }
    }

    private String normalizeWeekendRestMode(String mode) {
        return MesProScheduleCalendarRuleSupport.normalizeWeekendRestMode(mode);
    }

    private Map<String, String> normalizeDateShiftModeByDate(Map<String, String> input) {
        return MesProScheduleCalendarRuleSupport.normalizeDateShiftModeByDate(input);
    }

    private Map<String, String> parseDateShiftModeByDate(String json) {
        return MesProScheduleCalendarRuleSupport.parseDateShiftModeByDate(json);
    }

    private String resolveDateShiftMode(LocalDate date,
                                        MesProScheduleCalendarRuleDO rule,
                                        Map<String, String> dateShiftModeByDate,
                                        Set<String> holidayDateSet) {
        return MesProScheduleCalendarRuleSupport.resolveDateShiftMode(
                date,
                rule.getSkipStatutoryHolidays(),
                rule.getWeekendRestMode(),
                dateShiftModeByDate,
                holidayDateSet);
    }

    private LocalDateTime buildShiftDateTime(LocalDate date, String hhmm) {
        LocalTime time = LocalTime.parse(hhmm != null && hhmm.length() == 5 ? hhmm : "00:00");
        return LocalDateTime.of(date, time);
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "" : LocalDateTimeUtil.format(value, DatePattern.NORM_DATETIME_PATTERN);
    }

    private boolean overlapsRange(MesProTaskDO task, LocalDateTime rangeStart, LocalDateTime rangeEnd) {
        return task != null
                && task.getStartTime() != null
                && task.getEndTime() != null
                && task.getStartTime().isBefore(rangeEnd)
                && task.getEndTime().isAfter(rangeStart);
    }

    private Map<String, List<DailyMaterialSummaryRow>> buildMaterialRowsByDate(LocalDate rangeStart,
                                                                               LocalDate rangeEnd,
                                                                               List<MesProTaskDO> tasksBeforeEnd,
                                                                               Map<Long, MesProWorkOrderDO> workOrderMap,
                                                                               Map<Long, List<MesProWorkOrderBomDO>> bomByWorkOrderId,
                                                                               Map<Long, BigDecimal> availableStockByItemId) {
        if (CollUtil.isEmpty(tasksBeforeEnd) || CollUtil.isEmpty(bomByWorkOrderId)) {
            return Collections.emptyMap();
        }

        Map<Long, LocalDate> firstStartDateByWorkOrder = new LinkedHashMap<>();
        for (MesProTaskDO task : tasksBeforeEnd) {
            if (task.getWorkOrderId() == null || task.getStartTime() == null) {
                continue;
            }
            LocalDate taskDate = task.getStartTime().toLocalDate();
            firstStartDateByWorkOrder.merge(task.getWorkOrderId(), taskDate,
                    (oldDate, newDate) -> oldDate.isAfter(newDate) ? newDate : oldDate);
        }
        if (firstStartDateByWorkOrder.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<LocalDate, Map<Long, DailyMaterialAccumulator>> accumulatorsByDate = new TreeMap<>();
        for (Map.Entry<Long, LocalDate> entry : firstStartDateByWorkOrder.entrySet()) {
            List<MesProWorkOrderBomDO> bomList = bomByWorkOrderId.get(entry.getKey());
            if (CollUtil.isEmpty(bomList)) {
                continue;
            }
            Map<Long, DailyMaterialAccumulator> dayAccumulators = accumulatorsByDate.computeIfAbsent(entry.getValue(), key -> new LinkedHashMap<>());
            for (MesProWorkOrderBomDO bom : bomList) {
                if (bom.getItemId() == null || bom.getQuantity() == null) {
                    continue;
                }
                DailyMaterialAccumulator accumulator = dayAccumulators.computeIfAbsent(bom.getItemId(),
                        key -> new DailyMaterialAccumulator(bom.getItemId()));
                accumulator.scheduledUsageQty = accumulator.scheduledUsageQty.add(bom.getQuantity());
                accumulator.workOrderIds.add(entry.getKey());
            }
        }
        if (accumulatorsByDate.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<Long, BigDecimal> consumedBeforeByMaterialId = new HashMap<>();
        Map<String, List<DailyMaterialSummaryRow>> materialRowsByDate = new LinkedHashMap<>();
        for (Map.Entry<LocalDate, Map<Long, DailyMaterialAccumulator>> dateEntry : accumulatorsByDate.entrySet()) {
            LocalDate date = dateEntry.getKey();
            for (DailyMaterialAccumulator accumulator : dateEntry.getValue().values()) {
                BigDecimal totalStock = availableStockByItemId.getOrDefault(accumulator.materialId, BigDecimal.ZERO);
                BigDecimal consumedBefore = consumedBeforeByMaterialId.getOrDefault(accumulator.materialId, BigDecimal.ZERO);
                BigDecimal remainingAvailableQty = totalStock.subtract(consumedBefore);
                if (remainingAvailableQty.compareTo(BigDecimal.ZERO) < 0) {
                    remainingAvailableQty = BigDecimal.ZERO;
                }
                BigDecimal shortageQty = accumulator.scheduledUsageQty.subtract(remainingAvailableQty);
                if (shortageQty.compareTo(BigDecimal.ZERO) < 0) {
                    shortageQty = BigDecimal.ZERO;
                }
                if (!date.isBefore(rangeStart) && !date.isAfter(rangeEnd)) {
                    DailyMaterialSummaryRow.DailyMaterialSummaryRowBuilder rowBuilder = DailyMaterialSummaryRow.builder()
                            .date(date.toString())
                            .materialId(accumulator.materialId)
                            .scheduledUsageQty(accumulator.scheduledUsageQty)
                            .remainingAvailableQty(remainingAvailableQty)
                            .shortageQty(shortageQty)
                            .affectedWorkOrderCount(accumulator.workOrderIds.size());
                    if (accumulator.workOrderIds.size() == 1) {
                        Long singleWorkOrderId = accumulator.workOrderIds.iterator().next();
                        rowBuilder.singleWorkOrderId(singleWorkOrderId);
                    }
                    materialRowsByDate.computeIfAbsent(date.toString(), key -> new ArrayList<>()).add(rowBuilder.build());
                }
                consumedBeforeByMaterialId.merge(accumulator.materialId, accumulator.scheduledUsageQty, BigDecimal::add);
            }
        }
        return materialRowsByDate;
    }

    private boolean hasPositive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    private String buildMaterialSummaryMessage(DailyMaterialSummaryRow row) {
        if (row == null) {
            return "";
        }
        if (hasPositive(row.shortageQty)) {
            return "鐗╂枡搴撳瓨涓嶈冻";
        }
        return "鐗╂枡搴撳瓨鍏呰冻";
    }

    private void validateCapacityPlanCoverage(LocalDateTime startDateTime, LocalDateTime endDateTime, List<TaskCalendarRow> taskRows) {
        if (taskRows.isEmpty()) {
            return;
        }
        Set<Long> lineIds = taskRows.stream().map(TaskCalendarRow::getLineId).filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
        List<MesProCapacityPlanDO> capacities = capacityPlanMapper.selectListByLineIdsAndDate(lineIds, startDateTime);
        Set<String> availableKeys = capacities.stream()
                .filter(capacity -> capacity.getCalendarDate() != null && capacity.getCalendarDate().isBefore(endDateTime))
                .map(capacity -> buildLineDateKey(capacity.getLineId(), capacity.getCalendarDate().toLocalDate()))
                .collect(Collectors.toSet());
        for (TaskCalendarRow row : taskRows) {
            LocalDate cursor = row.startTime.toLocalDate();
            LocalDate occupancyEnd = resolveTaskEndDate(row);
            while (!cursor.isAfter(occupancyEnd)) {
                if (!availableKeys.contains(buildLineDateKey(row.getLineId(), cursor))) {
                    throw exception(PRO_AUTO_SCHEDULE_CAPACITY_REQUIRED);
                }
                cursor = cursor.plusDays(1);
            }
        }
    }

    private Map<String, List<TaskCalendarRow>> buildTasksByDate(LocalDate rangeStart, LocalDate rangeEnd, List<TaskCalendarRow> taskRows) {
        Map<String, List<TaskCalendarRow>> tasksByDate = new LinkedHashMap<>();
        for (TaskCalendarRow row : taskRows) {
            LocalDate cursor = row.startTime.toLocalDate();
            if (cursor.isBefore(rangeStart)) {
                cursor = rangeStart;
            }
            LocalDate occupancyEnd = resolveTaskEndDate(row);
            if (occupancyEnd.isAfter(rangeEnd)) {
                occupancyEnd = rangeEnd;
            }
            while (!cursor.isAfter(occupancyEnd)) {
                tasksByDate.computeIfAbsent(cursor.toString(), key -> new ArrayList<>()).add(row);
                cursor = cursor.plusDays(1);
            }
        }
        return tasksByDate;
    }

    private LocalDate resolveTaskEndDate(TaskCalendarRow row) {
        if (row.endTime == null || !row.endTime.isAfter(row.startTime)) {
            return row.startTime.toLocalDate();
        }
        return row.endTime.minusNanos(1).toLocalDate();
    }

    private String buildLineDateKey(Long lineId, LocalDate date) {
        return lineId + "@" + date;
    }

    private void validateIdsFound(Set<Long> expectedIds, Map<Long, ?> actualMap, cn.iocoder.yudao.framework.common.exception.ErrorCode errorCode) {
        if (expectedIds.isEmpty()) {
            return;
        }
        if (actualMap == null || !actualMap.keySet().containsAll(expectedIds)) {
            throw exception(errorCode);
        }
    }

    private static class CalendarContext {
        private final MesProScheduleCalendarRuleDO rule;
        private final MesProScheduleCalendarSimulationDO simulation;
        private final Map<String, String> ruleMap;
        private final Set<String> holidayDateSet;
        private final List<TaskCalendarRow> taskRows;
        private final Map<String, List<TaskCalendarRow>> tasksByDate;
        private final Map<String, List<MesProScheduleIssueDO>> issuesByDate;
        private final Map<Long, MesProWorkOrderDO> workOrderMap;
        private final Map<Long, MesMdProductionLineDO> lineMap;
        private final Map<Long, MesMdWorkshopDO> workshopMap;
        private final Map<Long, MesMdItemDO> itemMap;
        private final Map<String, List<DailyMaterialSummaryRow>> materialRowsByDate;
        private final Integer totalCurrentTaskCount;
        private final LocalDateTime latestUpdatedAt;
        private final Boolean hasCurrentSchedule;

        private CalendarContext(MesProScheduleCalendarRuleDO rule,
                                MesProScheduleCalendarSimulationDO simulation,
                                Map<String, String> ruleMap,
                                Set<String> holidayDateSet,
                                List<TaskCalendarRow> taskRows,
                                Map<String, List<TaskCalendarRow>> tasksByDate,
                                Map<String, List<MesProScheduleIssueDO>> issuesByDate,
                                Map<Long, MesProWorkOrderDO> workOrderMap,
                                Map<Long, MesMdProductionLineDO> lineMap,
                                Map<Long, MesMdWorkshopDO> workshopMap,
                                Map<Long, MesMdItemDO> itemMap,
                                Map<String, List<DailyMaterialSummaryRow>> materialRowsByDate,
                                Integer totalCurrentTaskCount,
                                LocalDateTime latestUpdatedAt,
                                Boolean hasCurrentSchedule) {
            this.rule = rule;
            this.simulation = simulation;
            this.ruleMap = ruleMap;
            this.holidayDateSet = holidayDateSet;
            this.taskRows = taskRows;
            this.tasksByDate = tasksByDate;
            this.issuesByDate = issuesByDate;
            this.workOrderMap = workOrderMap;
            this.lineMap = lineMap;
            this.workshopMap = workshopMap;
            this.itemMap = itemMap;
            this.materialRowsByDate = materialRowsByDate;
            this.totalCurrentTaskCount = totalCurrentTaskCount;
            this.latestUpdatedAt = latestUpdatedAt;
            this.hasCurrentSchedule = hasCurrentSchedule;
        }
    }

    @Getter
    @Builder
    private static class DailyMaterialSummaryRow {
        private String date;
        private Long materialId;
        private Long singleWorkOrderId;
        private BigDecimal scheduledUsageQty;
        private BigDecimal remainingAvailableQty;
        private BigDecimal shortageQty;
        private Integer affectedWorkOrderCount;
    }

    private static class DailyMaterialAccumulator {
        private final Long materialId;
        private BigDecimal scheduledUsageQty = BigDecimal.ZERO;
        private final Set<Long> workOrderIds = new LinkedHashSet<>();

        private DailyMaterialAccumulator(Long materialId) {
            this.materialId = materialId;
        }
    }

    @Getter
    @Builder
    private static class TaskCalendarRow {
        private Long taskId;
        private String taskCode;
        private Long workOrderId;
        private String workOrderCode;
        private Long routeId;
        private String routeName;
        private Long workshopId;
        private String workshopCode;
        private String workshopName;
        private Long lineId;
        private String lineCode;
        private String lineName;
        private String processName;
        private String itemCode;
        private String itemName;
        private BigDecimal quantity;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private LocalDateTime updateTime;
        private String dateText;
        private String shiftCode;
        private String scheduleSource;
        private Boolean locked;
        private String riskStatus;
    }

}

