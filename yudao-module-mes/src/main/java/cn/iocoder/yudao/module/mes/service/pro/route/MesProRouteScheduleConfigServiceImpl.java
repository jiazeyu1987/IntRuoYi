package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteResourceCapacityPreviewRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdProductionLineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationMachineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationWorkerDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProScheduleCalendarRuleDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProScheduleCalendarRuleMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleCapacityModeEnum;
import cn.iocoder.yudao.module.mes.service.dv.machinery.MesDvMachineryProcessService;
import cn.iocoder.yudao.module.mes.service.dv.machinery.MesDvMachineryService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdProductionLineService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationMachineService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationWorkerService;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMultiMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_CAPACITY_MODE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_CALENDAR_RULE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_CONFIG_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_INFINITE_DURATION_FORMULA_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_MANUAL_CAPACITY_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_NIGHT_SHIFT_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_SHIFT_HOURS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_STALE;

@Service
@Validated
public class MesProRouteScheduleConfigServiceImpl implements MesProRouteScheduleConfigService {

    private static final String NIGHT_SHIFT_MARK = "DAY_AND_NIGHT";
    private static final BigDecimal DEFAULT_SHIFT_HOURS = new BigDecimal("10.5");
    private static final String CAPACITY_SOURCE_MACHINE = "MACHINE";
    private static final String CAPACITY_SOURCE_WORKER = "WORKER";
    private static final String CAPACITY_SOURCE_UNCONFIGURED = "UNCONFIGURED";

    @Value("${mes.schedule.allow-legacy-finite-hourly-write:false}")
    private boolean allowLegacyFiniteHourlyWrite = false;

    @Resource
    private MesProRouteVersionMapper routeVersionMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProRouteProcessService routeProcessService;
    @Resource
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Resource
    private MesProScheduleCalendarRuleMapper scheduleCalendarRuleMapper;
    @Resource
    private MesMdWorkstationService workstationService;
    @Resource
    private MesMdWorkstationMachineService workstationMachineService;
    @Resource
    private MesMdWorkstationWorkerService workstationWorkerService;
    @Resource
    private MesDvMachineryService machineryService;
    @Resource
    private MesDvMachineryProcessService machineryProcessService;
    @Resource
    private MesMdProductionLineService productionLineService;
    @Resource
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Resource
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Resource
    private MesProRouteCandidateConfigService routeCandidateConfigService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveConfig(MesProRouteScheduleConfigSaveReqVO reqVO) {
        MesProRouteVersionDO routeVersion = routeVersionMapper.selectById(reqVO.getRouteVersionId());
        if (routeVersion == null) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED);
        }
        MesProRouteProcessDO routeProcess = routeProcessService.resolveCurrentRouteProcess(
                reqVO.getRouteProcessId(), routeVersion.getRouteId(), null);
        if (routeProcess == null || !routeVersion.getRouteId().equals(routeProcess.getRouteId())) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED);
        }
        validateNightShiftExplicit(reqVO);
        validateCapacity(reqVO);
        if (isDraftCandidate(routeVersion)) {
            rejectLegacyFiniteHourlyWriteAfterMigration(reqVO, null);
            routeCandidateConfigService.saveConfigSnapshot(routeVersion.getId(), "scheduleConfigs",
                    buildScheduleConfigSnapshot(reqVO, routeVersion, routeProcess));
            return routeVersion.getId();
        }
        validateActiveRouteVersion(routeVersion, reqVO.getRouteVersionId());

        MesProRouteScheduleConfigDO config = BeanUtils.toBean(reqVO, MesProRouteScheduleConfigDO.class);
        config.setItemId(null);
        config.setRouteProcessId(routeProcess.getId());
        // Ignore caller-provided ids so create/update semantics are decided only by the
        // current tenant's routeVersionId + routeProcessId mapping.
        config.setId(null);
        MesProRouteScheduleConfigDO existing = findCurrentConfig(
                routeVersion, routeProcess.getId());
        if (existing == null) {
            throw exception(PRO_ROUTE_SCHEDULE_CONFIG_REQUIRED,
                    reqVO.getRouteVersionId(), reqVO.getRouteProcessId());
        }
        rejectLegacyFiniteHourlyWriteAfterMigration(reqVO, existing);
        normalizeConfig(config, existing);
        config.setId(existing.getId());
        routeScheduleConfigMapper.updateById(config);
        syncActiveWipSnapshots(config, routeVersion.getRouteId());
        return existing.getId();
    }

    private boolean isDraftCandidate(MesProRouteVersionDO routeVersion) {
        return Boolean.FALSE.equals(routeVersion.getActive())
                && MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT.equals(routeVersion.getLifecycleStatus());
    }

    private Map<String, Object> buildScheduleConfigSnapshot(MesProRouteScheduleConfigSaveReqVO reqVO,
                                                            MesProRouteVersionDO routeVersion,
                                                            MesProRouteProcessDO routeProcess) {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("routeVersionId", routeVersion.getId());
        config.put("routeId", routeVersion.getRouteId());
        config.put("routeProcessId", routeProcess.getId());
        config.put("capacityMode", reqVO.getCapacityMode());
        config.put("hourlyCapacity", reqVO.getHourlyCapacity());
        config.put("infiniteDurationQuantityFactor", reqVO.getInfiniteDurationQuantityFactor());
        config.put("infiniteDurationBaseMinutes", reqVO.getInfiniteDurationBaseMinutes());
        config.put("nightShiftEnabled", reqVO.getNightShiftEnabled());
        config.put("calendarRuleId", reqVO.getCalendarRuleId());
        config.put("configVersion", reqVO.getConfigVersion());
        config.put("remark", reqVO.getRemark());
        Map<String, Object> keyed = new LinkedHashMap<>();
        keyed.put(String.valueOf(routeProcess.getId()), config);
        return keyed;
    }

    private void validateActiveRouteVersion(MesProRouteVersionDO routeVersion, Long expectedRouteVersionId) {
        MesProRouteVersionDO activeRouteVersion = routeVersionMapper.selectActiveByRouteId(routeVersion.getRouteId());
        Long activeRouteVersionId = activeRouteVersion == null ? null : activeRouteVersion.getId();
        if (!Objects.equals(activeRouteVersionId, expectedRouteVersionId)) {
            throw exception(PRO_ROUTE_VERSION_STALE, routeVersion.getRouteId(), expectedRouteVersionId, activeRouteVersionId);
        }
    }

    private MesProRouteScheduleConfigDO findCurrentConfig(MesProRouteVersionDO routeVersion,
                                                          Long routeProcessId) {
        MesProRouteScheduleConfigDO direct = routeScheduleConfigMapper
                .selectByRouteVersionIdAndRouteProcessId(routeVersion.getId(), routeProcessId);
        if (direct != null) {
            return direct;
        }
        return routeScheduleConfigMapper.selectListByRouteVersionId(routeVersion.getId()).stream()
                .filter(item -> item.getRouteProcessId() != null)
                .filter(item -> Objects.equals(routeProcessId,
                        routeProcessService.resolveCurrentRouteProcess(
                                item.getRouteProcessId(), routeVersion.getRouteId(), null).getId()))
                .findFirst()
                .orElse(null);
    }

    private void syncActiveWipSnapshots(MesProRouteScheduleConfigDO config, Long routeId) {
        List<MesProScheduleOrderDO> scheduleOrders = scheduleOrderMapper.selectListForProcessWip().stream()
                .filter(order -> !Boolean.TRUE.equals(order.getManualFinished()))
                .filter(order -> Objects.equals(order.getRouteVersionId(), config.getRouteVersionId()))
                .toList();
        if (scheduleOrders.isEmpty()) {
            return;
        }
        Map<Long, MesProScheduleOrderDO> scheduleOrderMap = scheduleOrders.stream()
                .collect(Collectors.toMap(MesProScheduleOrderDO::getId, item -> item, (left, right) -> left,
                        LinkedHashMap::new));
        List<MesProScheduleOrderProcessDO> processes = scheduleOrderProcessMapper
                .selectListByScheduleOrderIds(scheduleOrderMap.keySet());
        for (MesProScheduleOrderProcessDO process : processes) {
            MesProScheduleOrderDO scheduleOrder = scheduleOrderMap.get(process.getScheduleOrderId());
            Long routeVersionId = process.getRouteVersionId() == null
                    ? scheduleOrder.getRouteVersionId() : process.getRouteVersionId();
            MesProRouteProcessDO currentRouteProcess = process.getRouteProcessId() == null
                    ? null : routeProcessService.resolveCurrentRouteProcess(
                            process.getRouteProcessId(), routeId, process.getProcessId());
            if (!Boolean.TRUE.equals(process.getEnabled())
                    || (process.getProgressPercent() != null
                    && process.getProgressPercent().compareTo(new BigDecimal("100")) >= 0)
                    || !Objects.equals(routeVersionId, config.getRouteVersionId())
                    || currentRouteProcess == null
                    || !Objects.equals(currentRouteProcess.getId(), config.getRouteProcessId())) {
                continue;
            }
            MesProScheduleOrderProcessDO updateObj = new MesProScheduleOrderProcessDO();
            updateObj.setId(process.getId());
            updateObj.setRouteProcessId(currentRouteProcess.getId());
            updateObj.setProcessId(currentRouteProcess.getProcessId());
            updateObj.setRouteScheduleConfigId(config.getId());
            applyActiveWipCapacitySnapshot(updateObj, config, currentRouteProcess, process);
            updateObj.setNightShiftEnabled(Boolean.TRUE.equals(config.getNightShiftEnabled()));
            updateObj.setCalendarRuleId(config.getCalendarRuleId());
            scheduleOrderProcessMapper.updateById(updateObj);
        }
    }

    private void applyActiveWipCapacitySnapshot(MesProScheduleOrderProcessDO updateObj,
                                                MesProRouteScheduleConfigDO config,
                                                MesProRouteProcessDO routeProcess,
                                                MesProScheduleOrderProcessDO process) {
        BigDecimal shiftHours = resolveShiftHours(process.getShiftHours());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("routeScheduleConfigId", config.getId());
        payload.put("routeProcessId", routeProcess.getId());
        payload.put("processId", routeProcess.getProcessId());
        payload.put("capacityMode", config.getCapacityMode());
        payload.put("configVersion", config.getConfigVersion());
        payload.put("shiftHours", shiftHours);
        payload.put("nightShiftEnabled", Boolean.TRUE.equals(config.getNightShiftEnabled()));
        payload.put("calendarRuleId", config.getCalendarRuleId());

        updateObj.setCapacityMode(config.getCapacityMode());
        updateObj.setInfiniteDurationQuantityFactor(config.getInfiniteDurationQuantityFactor());
        updateObj.setInfiniteDurationBaseMinutes(config.getInfiniteDurationBaseMinutes());
        if (MesProScheduleCapacityModeEnum.isManualOverrideLike(config.getCapacityMode())) {
            BigDecimal hourlyCapacity = config.getHourlyCapacity();
            BigDecimal shiftCapacity = hourlyCapacity == null ? null : hourlyCapacity.multiply(shiftHours);
            updateObj.setCapacitySource(process.getCapacitySource());
            updateObj.setHourlyCapacityTotal(hourlyCapacity);
            updateObj.setShiftCapacityTotal(shiftCapacity);
            payload.put("capacitySource", process.getCapacitySource());
            payload.put("hourlyCapacityTotal", hourlyCapacity);
            payload.put("shiftCapacityTotal", shiftCapacity);
            updateObj.setResourceSnapshotJson(JsonUtils.toJsonString(payload));
            return;
        }
        if (MesProScheduleCapacityModeEnum.RESOURCE_CALCULATED.getMode().equals(config.getCapacityMode())) {
            MesProRouteResourceCapacityPreviewRespVO preview = getResourcePreview(routeProcess.getId());
            BigDecimal hourlyCapacity = nullToZero(preview.getResourceCapacityHourly());
            BigDecimal shiftCapacity = hourlyCapacity.multiply(shiftHours);
            updateObj.setCapacitySource(preview.getCapacitySource());
            updateObj.setHourlyCapacityTotal(hourlyCapacity);
            updateObj.setShiftCapacityTotal(shiftCapacity);
            payload.put("capacitySource", preview.getCapacitySource());
            payload.put("hourlyCapacityTotal", hourlyCapacity);
            payload.put("shiftCapacityTotal", shiftCapacity);
            payload.put("workstationRows", preview.getWorkstationRows());
            payload.put("blockingIssues", preview.getBlockingIssues());
            updateObj.setResourceSnapshotJson(JsonUtils.toJsonString(payload));
            return;
        }
        if (MesProScheduleCapacityModeEnum.INFINITE_FORMULA.getMode().equals(config.getCapacityMode())) {
            updateObj.setCapacitySource(process.getCapacitySource());
            updateObj.setHourlyCapacityTotal(process.getHourlyCapacityTotal());
            updateObj.setShiftCapacityTotal(process.getShiftCapacityTotal());
            payload.put("capacitySource", process.getCapacitySource());
            payload.put("hourlyCapacityTotal", process.getHourlyCapacityTotal());
            payload.put("shiftCapacityTotal", process.getShiftCapacityTotal());
            payload.put("infiniteDurationQuantityFactor", config.getInfiniteDurationQuantityFactor());
            payload.put("infiniteDurationBaseMinutes", config.getInfiniteDurationBaseMinutes());
            updateObj.setResourceSnapshotJson(JsonUtils.toJsonString(payload));
            return;
        }
        throw new IllegalStateException("未知排产产能模式，routeScheduleConfigId=" + config.getId());
    }

    @Override
    public List<MesProRouteScheduleConfigDO> getConfigListByRouteVersionId(Long routeVersionId) {
        MesProRouteVersionDO routeVersion = routeVersionMapper.selectById(routeVersionId);
        if (routeVersion == null) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED);
        }
        return normalizeConfigRouteProcessIds(routeVersion,
                routeScheduleConfigMapper.selectListByRouteVersionId(routeVersionId));
    }

    @Override
    public List<MesProRouteScheduleConfigRespVO> getConfigRespListByRouteVersionId(Long routeVersionId) {
        MesProRouteVersionDO routeVersion = routeVersionMapper.selectById(routeVersionId);
        if (routeVersion == null) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED);
        }
        List<MesProRouteScheduleConfigDO> configs = normalizeConfigRouteProcessIds(routeVersion,
                routeScheduleConfigMapper.selectListByRouteVersionId(routeVersionId));
        Map<Long, BigDecimal> shiftHoursMap = loadShiftHoursMap(routeVersion.getRouteId());
        return BeanUtils.toBean(configs, MesProRouteScheduleConfigRespVO.class, vo -> {
            BigDecimal shiftHours = shiftHoursMap.get(vo.getRouteProcessId());
            shiftHours = resolveShiftHours(shiftHours);
            vo.setShiftHours(shiftHours);
            if (MesProScheduleCapacityModeEnum.isManualOverrideLike(vo.getCapacityMode())
                    && vo.getHourlyCapacity() != null) {
                vo.setStandardShiftCapacity(vo.getHourlyCapacity().multiply(shiftHours));
            }
        });
    }

    @Override
    public MesProRouteResourceCapacityPreviewRespVO getResourcePreview(Long routeProcessId) {
        MesProRouteProcessDO routeProcess = routeProcessService.getRouteProcess(routeProcessId);
        if (routeProcess == null || routeProcess.getProcessId() == null) {
            throw exception(PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED);
        }
        MesProRouteResourceCapacityPreviewRespVO preview = new MesProRouteResourceCapacityPreviewRespVO();
        preview.setRouteProcessId(routeProcess.getId());
        preview.setProcessId(routeProcess.getProcessId());

        List<MesMdWorkstationDO> workstations = workstationService.getWorkstationListByProcessIds(
                Set.of(routeProcess.getProcessId()));
        if (workstations == null || workstations.isEmpty()) {
            preview.setCapacitySource(CAPACITY_SOURCE_UNCONFIGURED);
            addIssue(preview, null, "BLOCKED_NO_WORKSTATION", "No workstation configured", null, null);
            return preview;
        }

        List<Long> workstationIds = workstations.stream()
                .map(MesMdWorkstationDO::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, List<MesMdWorkstationMachineDO>> machineMap = convertMultiMap(
                workstationMachineService.getWorkstationMachineListByWorkstationIds(workstationIds),
                MesMdWorkstationMachineDO::getWorkstationId);
        Map<Long, List<MesMdWorkstationWorkerDO>> workerMap = convertMultiMap(
                workstationWorkerService.getWorkstationWorkerListByWorkstationIds(workstationIds),
                MesMdWorkstationWorkerDO::getWorkstationId);
        Set<Long> productionLineIds = workstations.stream()
                .map(MesMdWorkstationDO::getProductionLineId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
        Map<Long, MesMdProductionLineDO> productionLineMap = productionLineService.getProductionLineMap(productionLineIds);
        Set<Long> machineryIds = machineMap.values().stream()
                .flatMap(List::stream)
                .map(MesMdWorkstationMachineDO::getMachineryId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
        Map<Long, MesDvMachineryDO> machineryMap = machineryService.getMachineryMap(machineryIds);
        Map<String, MesDvMachineryProcessDO> machineryProcessMap = buildMachineryProcessMap(
                machineryProcessService.getMachineryProcessListByMachineryIdsAndProcessIds(
                        machineryIds, Set.of(routeProcess.getProcessId())));

        BigDecimal resourceCapacityHourly = BigDecimal.ZERO;
        boolean hasMachine = false;
        boolean hasWorker = false;
        for (MesMdWorkstationDO workstation : workstations.stream()
                .sorted(Comparator.comparing(MesMdWorkstationDO::getId, Comparator.nullsLast(Long::compareTo)))
                .toList()) {
            MesProRouteResourceCapacityPreviewRespVO.WorkstationRow row = new MesProRouteResourceCapacityPreviewRespVO.WorkstationRow();
            row.setWorkstationId(workstation.getId());
            row.setWorkstationCode(workstation.getCode());
            row.setWorkstationName(workstation.getName());
            row.setProductionLineId(workstation.getProductionLineId());
            MesMdProductionLineDO productionLine = workstation.getProductionLineId() == null
                    ? null : productionLineMap.get(workstation.getProductionLineId());
            row.setProductionLineName(productionLine == null ? null : productionLine.getName());
            row.setShiftHours(resolveShiftHours(workstation.getShiftHours()));
            if (workstation.getProductionLineId() == null || productionLine == null) {
                addIssue(preview, row, "BLOCKED_NO_LINE", "Production line missing", null, null);
            }

            List<MesMdWorkstationMachineDO> machines = machineMap.getOrDefault(workstation.getId(), Collections.emptyList());
            if (!machines.isEmpty()) {
                hasMachine = true;
                row.setResourceType(CAPACITY_SOURCE_MACHINE);
                BigDecimal rowCapacity = BigDecimal.ZERO;
                for (MesMdWorkstationMachineDO machineBinding : machines.stream()
                        .sorted(Comparator.comparing(MesMdWorkstationMachineDO::getId, Comparator.nullsLast(Long::compareTo)))
                        .toList()) {
                    MesProRouteResourceCapacityPreviewRespVO.MachineRow machineRow = new MesProRouteResourceCapacityPreviewRespVO.MachineRow();
                    machineRow.setWorkstationMachineId(machineBinding.getId());
                    machineRow.setMachineryId(machineBinding.getMachineryId());
                    machineRow.setQuantity(machineBinding.getQuantity());
                    MesDvMachineryDO machinery = machineryMap.get(machineBinding.getMachineryId());
                    if (machinery != null) {
                        machineRow.setMachineryCode(machinery.getCode());
                        machineRow.setMachineryName(machinery.getName());
                    }
                    MesDvMachineryProcessDO machineryProcess = machineryProcessMap.get(
                            buildMachineryProcessKey(machineBinding.getMachineryId(), routeProcess.getProcessId()));
                    BigDecimal standardHourlyCapacity = machineryProcess == null
                            ? null : machineryProcess.getStandardHourlyCapacity();
                    machineRow.setStandardHourlyCapacity(standardHourlyCapacity);
                    if (standardHourlyCapacity == null || standardHourlyCapacity.compareTo(BigDecimal.ZERO) <= 0) {
                        addIssue(preview, row, "BLOCKED_NO_MACHINERY_PROCESS_CAPACITY",
                                "Machinery process capacity missing", machineBinding, machinery);
                    } else if (machineBinding.getQuantity() == null || machineBinding.getQuantity() <= 0) {
                        addIssue(preview, row, "BLOCKED_NO_RESOURCE_QUANTITY",
                                "Machinery quantity missing", machineBinding, machinery);
                    } else {
                        BigDecimal machineCapacity = standardHourlyCapacity.multiply(BigDecimal.valueOf(machineBinding.getQuantity()));
                        machineRow.setHourlyCapacity(machineCapacity);
                        rowCapacity = rowCapacity.add(machineCapacity);
                    }
                    row.getMachineRows().add(machineRow);
                }
                row.setHourlyCapacity(rowCapacity);
                resourceCapacityHourly = resourceCapacityHourly.add(rowCapacity);
            } else {
                hasWorker = true;
                row.setResourceType(CAPACITY_SOURCE_WORKER);
                int workerQuantity = workerMap.getOrDefault(workstation.getId(), Collections.emptyList()).stream()
                        .map(MesMdWorkstationWorkerDO::getQuantity)
                        .filter(Objects::nonNull)
                        .reduce(0, Integer::sum);
                row.setWorkerQuantity(workerQuantity);
                row.setSingleStandardHourlyCapacity(workstation.getSingleStandardHourlyCapacity());
                if (workerQuantity <= 0 || !positive(workstation.getSingleStandardHourlyCapacity())) {
                    addIssue(preview, row, "BLOCKED_NO_WORKER_CAPACITY", "Worker capacity missing", null, null);
                } else {
                    BigDecimal workerCapacity = workstation.getSingleStandardHourlyCapacity()
                            .multiply(BigDecimal.valueOf(workerQuantity));
                    row.setHourlyCapacity(workerCapacity);
                    resourceCapacityHourly = resourceCapacityHourly.add(workerCapacity);
                }
            }
            preview.getWorkstationRows().add(row);
        }
        preview.setResourceCapacityHourly(resourceCapacityHourly);
        preview.setCapacitySource(hasMachine ? CAPACITY_SOURCE_MACHINE : hasWorker ? CAPACITY_SOURCE_WORKER : CAPACITY_SOURCE_UNCONFIGURED);
        return preview;
    }

    private Map<String, MesDvMachineryProcessDO> buildMachineryProcessMap(List<MesDvMachineryProcessDO> rows) {
        Map<String, MesDvMachineryProcessDO> result = new LinkedHashMap<>();
        if (rows == null) {
            return result;
        }
        for (MesDvMachineryProcessDO row : rows) {
            result.merge(buildMachineryProcessKey(row.getMachineryId(), row.getProcessId()), row,
                    this::pickProcessCapacityRow);
        }
        return result;
    }

    private MesDvMachineryProcessDO pickProcessCapacityRow(MesDvMachineryProcessDO existing,
                                                           MesDvMachineryProcessDO current) {
        if (existing == null || existing.getStandardHourlyCapacity() == null) {
            return current;
        }
        if (current.getStandardHourlyCapacity() == null
                || existing.getStandardHourlyCapacity().compareTo(current.getStandardHourlyCapacity()) == 0) {
            return existing;
        }
        throw new IllegalStateException(String.format("Machinery process capacity conflict: machineryId=%s, processId=%s",
                current.getMachineryId(), current.getProcessId()));
    }

    private void addIssue(MesProRouteResourceCapacityPreviewRespVO preview,
                          MesProRouteResourceCapacityPreviewRespVO.WorkstationRow row,
                          String code,
                          String message,
                          MesMdWorkstationMachineDO machineBinding,
                          MesDvMachineryDO machinery) {
        MesProRouteResourceCapacityPreviewRespVO.BlockingIssue issue = new MesProRouteResourceCapacityPreviewRespVO.BlockingIssue();
        issue.setCode(code);
        issue.setMessage(message);
        issue.setRouteProcessId(preview.getRouteProcessId());
        if (row != null) {
            issue.setWorkstationId(row.getWorkstationId());
            issue.setWorkstationCode(row.getWorkstationCode());
        }
        if (machineBinding != null) {
            issue.setMachineryId(machineBinding.getMachineryId());
        }
        if (machinery != null) {
            issue.setMachineryCode(machinery.getCode());
        }
        preview.getBlockingIssues().add(issue);
        if (row != null) {
            row.getBlockingIssues().add(issue);
        }
    }

    private String buildMachineryProcessKey(Long machineryId, Long processId) {
        return machineryId + ":" + processId;
    }
    private List<MesProRouteScheduleConfigDO> normalizeConfigRouteProcessIds(
            MesProRouteVersionDO routeVersion, List<MesProRouteScheduleConfigDO> configs) {
        for (MesProRouteScheduleConfigDO config : configs) {
            if (config.getRouteProcessId() == null) {
                continue;
            }
            config.setRouteProcessId(routeProcessService.resolveCurrentRouteProcess(
                    config.getRouteProcessId(), routeVersion.getRouteId(), null).getId());
        }
        return configs;
    }

    private void validateNightShiftExplicit(MesProRouteScheduleConfigSaveReqVO reqVO) {
        if (reqVO.getNightShiftEnabled() == null) {
            throw exception(PRO_ROUTE_SCHEDULE_NIGHT_SHIFT_REQUIRED, reqVO.getRouteProcessId());
        }
    }

    private void validateCapacity(MesProRouteScheduleConfigSaveReqVO reqVO) {
        if (MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode().equals(reqVO.getCapacityMode())) {
            if (!allowLegacyFiniteHourlyWrite) {
                throw exception(PRO_ROUTE_SCHEDULE_CAPACITY_MODE_INVALID, reqVO.getRouteProcessId());
            }
            if (!positive(reqVO.getHourlyCapacity())) {
                throw exception(PRO_ROUTE_SCHEDULE_MANUAL_CAPACITY_REQUIRED, reqVO.getRouteProcessId());
            }
            return;
        }
        if (MesProScheduleCapacityModeEnum.MANUAL_OVERRIDE.getMode().equals(reqVO.getCapacityMode())) {
            if (!positive(reqVO.getHourlyCapacity())) {
                throw exception(PRO_ROUTE_SCHEDULE_MANUAL_CAPACITY_REQUIRED, reqVO.getRouteProcessId());
            }
            return;
        }
        if (MesProScheduleCapacityModeEnum.RESOURCE_CALCULATED.getMode().equals(reqVO.getCapacityMode())) {
            return;
        }
        if (MesProScheduleCapacityModeEnum.INFINITE_FORMULA.getMode().equals(reqVO.getCapacityMode())) {
            if (!positive(reqVO.getInfiniteDurationQuantityFactor())
                    || reqVO.getInfiniteDurationBaseMinutes() == null
                    || reqVO.getInfiniteDurationBaseMinutes().compareTo(BigDecimal.ZERO) < 0) {
                throw exception(PRO_ROUTE_SCHEDULE_INFINITE_DURATION_FORMULA_REQUIRED, reqVO.getRouteProcessId());
            }
            return;
        }
        throw exception(PRO_ROUTE_SCHEDULE_CAPACITY_MODE_INVALID, reqVO.getRouteProcessId());
    }

    private void rejectLegacyFiniteHourlyWriteAfterMigration(MesProRouteScheduleConfigSaveReqVO reqVO,
                                                            MesProRouteScheduleConfigDO existing) {
        if (!MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode().equals(reqVO.getCapacityMode())) {
            return;
        }
        if (allowLegacyFiniteHourlyWrite) {
            return;
        }
        throw exception(PRO_ROUTE_SCHEDULE_CAPACITY_MODE_INVALID, reqVO.getRouteProcessId());
    }
    private void normalizeConfig(MesProRouteScheduleConfigDO config, MesProRouteScheduleConfigDO existing) {
        if (MesProScheduleCapacityModeEnum.isManualOverrideLike(config.getCapacityMode())) {
            config.setInfiniteDurationQuantityFactor(null);
            config.setInfiniteDurationBaseMinutes(null);
        } else if (MesProScheduleCapacityModeEnum.RESOURCE_CALCULATED.getMode().equals(config.getCapacityMode())) {
            config.setHourlyCapacity(null);
            config.setInfiniteDurationQuantityFactor(null);
            config.setInfiniteDurationBaseMinutes(null);
        } else {
            config.setHourlyCapacity(null);
        }
        if (Boolean.TRUE.equals(config.getNightShiftEnabled())) {
            config.setCalendarRuleId(resolveCalendarRuleId(config.getCalendarRuleId()));
            config.setRemark(appendNightShiftMark(config.getRemark()));
        } else {
            config.setCalendarRuleId(null);
            config.setRemark(removeNightShiftMark(config.getRemark()));
        }
        if (StrUtil.isBlank(config.getConfigVersion()) && existing != null
                && !MesProRouteServiceImpl.DEFAULT_SCHEDULE_CONFIG_VERSION.equals(existing.getConfigVersion())) {
            config.setConfigVersion(existing.getConfigVersion());
        }
    }

    private Long resolveCalendarRuleId(Long calendarRuleId) {
        if (calendarRuleId != null) {
            MesProScheduleCalendarRuleDO rule = scheduleCalendarRuleMapper.selectById(calendarRuleId);
            if (rule == null) {
                throw exception(PRO_ROUTE_SCHEDULE_CALENDAR_RULE_REQUIRED);
            }
            return calendarRuleId;
        }
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        MesProScheduleCalendarRuleDO rule = scheduleCalendarRuleMapper.selectByTenantId(tenantId);
        if (rule == null || rule.getId() == null) {
            throw exception(PRO_ROUTE_SCHEDULE_CALENDAR_RULE_REQUIRED);
        }
        return rule.getId();
    }

    private boolean positive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private Map<Long, BigDecimal> loadShiftHoursMap(Long routeId) {
        List<MesProRouteProcessDO> routeProcesses = routeProcessMapper.selectListByRouteId(routeId);
        if (routeProcesses == null || routeProcesses.isEmpty()) {
            return Collections.emptyMap();
        }
        List<MesMdWorkstationDO> workstations = workstationService.getWorkstationListByProcessIds(
                convertSet(routeProcesses, MesProRouteProcessDO::getProcessId));
        Map<Long, List<MesMdWorkstationDO>> workstationMap = new LinkedHashMap<>();
        for (MesMdWorkstationDO workstation : workstations) {
            workstationMap.computeIfAbsent(workstation.getProcessId(), key -> new java.util.ArrayList<>())
                    .add(workstation);
        }
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            result.put(routeProcess.getId(), resolveProcessShiftHours(
                    routeProcess.getProcessId(),
                    workstationMap.getOrDefault(routeProcess.getProcessId(), Collections.emptyList())));
        }
        return result;
    }

    private BigDecimal resolveProcessShiftHours(Long processId, List<MesMdWorkstationDO> workstations) {
        BigDecimal shiftHours = null;
        for (MesMdWorkstationDO workstation : workstations) {
            if (workstation.getShiftHours() == null) {
                continue;
            }
            if (shiftHours == null) {
                shiftHours = workstation.getShiftHours();
                continue;
            }
            if (shiftHours.compareTo(workstation.getShiftHours()) != 0) {
                throw exception(PRO_ROUTE_SCHEDULE_SHIFT_HOURS_REQUIRED, processId);
            }
        }
        return resolveShiftHours(shiftHours);
    }

    private BigDecimal resolveShiftHours(BigDecimal shiftHours) {
        if (shiftHours == null || shiftHours.compareTo(BigDecimal.ZERO) <= 0) {
            return DEFAULT_SHIFT_HOURS;
        }
        return shiftHours;
    }

    private String appendNightShiftMark(String remark) {
        if (StrUtil.isBlank(remark)) {
            return NIGHT_SHIFT_MARK;
        }
        if (remark.contains(NIGHT_SHIFT_MARK)) {
            return remark;
        }
        return remark + "\n" + NIGHT_SHIFT_MARK;
    }

    private String removeNightShiftMark(String remark) {
        if (StrUtil.isBlank(remark) || !remark.contains(NIGHT_SHIFT_MARK)) {
            return remark;
        }
        return StrUtil.trim(remark.replace(NIGHT_SHIFT_MARK, ""));
    }

}
