package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProScheduleCalendarRuleDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProScheduleCalendarRuleMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleCapacityModeEnum;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_CALENDAR_RULE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_SHIFT_HOURS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED;

@Service
@Validated
public class MesProRouteScheduleConfigServiceImpl implements MesProRouteScheduleConfigService {

    private static final String NIGHT_SHIFT_MARK = "DAY_AND_NIGHT";
    private static final BigDecimal DEFAULT_SHIFT_HOURS = new BigDecimal("10.5");
    @Resource
    private MesProRouteVersionMapper routeVersionMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProRouteProductMapper routeProductMapper;
    @Resource
    private MesMdItemMapper itemMapper;
    @Resource
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Resource
    private MesProScheduleCalendarRuleMapper scheduleCalendarRuleMapper;
    @Resource
    private MesMdWorkstationService workstationService;

    @Override
    public Long saveConfig(MesProRouteScheduleConfigSaveReqVO reqVO) {
        MesProRouteVersionDO routeVersion = routeVersionMapper.selectById(reqVO.getRouteVersionId());
        MesProRouteProcessDO routeProcess = routeProcessMapper.selectById(reqVO.getRouteProcessId());
        if (routeVersion == null || routeProcess == null || !routeVersion.getRouteId().equals(routeProcess.getRouteId())) {
            throw exception(PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED);
        }
        MesProRouteProductDO routeProduct = routeProductMapper
                .selectByRouteIdAndItemId(routeVersion.getRouteId(), reqVO.getItemId());
        if (routeProduct == null) {
            throw exception(PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED);
        }
        validateCapacity(reqVO);

        MesProRouteScheduleConfigDO config = BeanUtils.toBean(reqVO, MesProRouteScheduleConfigDO.class);
        // Ignore caller-provided ids so create/update semantics are decided only by the
        // current tenant's routeVersionId + itemId + routeProcessId mapping.
        config.setId(null);
        MesProRouteScheduleConfigDO existing = routeScheduleConfigMapper
                .selectByRouteVersionIdAndItemIdAndRouteProcessId(reqVO.getRouteVersionId(),
                        reqVO.getItemId(), reqVO.getRouteProcessId());
        normalizeConfig(config, existing);
        if (existing == null) {
            routeScheduleConfigMapper.insert(config);
            return config.getId();
        }
        config.setId(existing.getId());
        routeScheduleConfigMapper.updateById(config);
        return existing.getId();
    }

    @Override
    public List<MesProRouteScheduleConfigDO> getConfigListByRouteVersionId(Long routeVersionId) {
        MesProRouteVersionDO routeVersion = routeVersionMapper.selectById(routeVersionId);
        if (routeVersion == null) {
            throw exception(PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED);
        }
        return routeScheduleConfigMapper.selectListByRouteVersionId(routeVersionId);
    }

    @Override
    public List<MesProRouteScheduleConfigRespVO> getConfigRespListByRouteVersionId(Long routeVersionId) {
        MesProRouteVersionDO routeVersion = routeVersionMapper.selectById(routeVersionId);
        if (routeVersion == null) {
            throw exception(PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED);
        }
        List<MesProRouteScheduleConfigDO> configs = routeScheduleConfigMapper.selectListByRouteVersionId(routeVersionId);
        Map<Long, MesMdItemDO> itemMap = loadRouteItemMap(routeVersion.getRouteId());
        Map<Long, BigDecimal> shiftHoursMap = loadShiftHoursMap(routeVersion.getRouteId());
        return BeanUtils.toBean(configs, MesProRouteScheduleConfigRespVO.class, vo -> {
            MesMdItemDO item = itemMap.get(vo.getItemId());
            if (item != null) {
                vo.setItemCode(item.getCode());
                vo.setItemName(item.getName());
                vo.setItemSpecification(item.getSpecification());
            }
            BigDecimal shiftHours = shiftHoursMap.get(vo.getRouteProcessId());
            shiftHours = resolveShiftHours(shiftHours);
            vo.setShiftHours(shiftHours);
            if (MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode().equals(vo.getCapacityMode())
                    && vo.getHourlyCapacity() != null) {
                vo.setStandardShiftCapacity(vo.getHourlyCapacity().multiply(shiftHours));
            }
        });
    }

    private Map<Long, MesMdItemDO> loadRouteItemMap(Long routeId) {
        List<MesProRouteProductDO> routeProducts = routeProductMapper.selectListByRouteId(routeId);
        if (routeProducts == null || routeProducts.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> itemIds = routeProducts.stream()
                .map(MesProRouteProductDO::getItemId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (itemIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, MesMdItemDO> result = new LinkedHashMap<>();
        for (MesMdItemDO item : itemMapper.selectListByIds(itemIds)) {
            result.put(item.getId(), item);
        }
        return result;
    }

    private void validateCapacity(MesProRouteScheduleConfigSaveReqVO reqVO) {
        if (MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode().equals(reqVO.getCapacityMode())) {
            if (!positive(reqVO.getHourlyCapacity())) {
                throw exception(PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED);
            }
            return;
        }
        if (MesProScheduleCapacityModeEnum.INFINITE_FORMULA.getMode().equals(reqVO.getCapacityMode())) {
            if (!positive(reqVO.getInfiniteDurationQuantityFactor())
                    || reqVO.getInfiniteDurationBaseMinutes() == null
                    || reqVO.getInfiniteDurationBaseMinutes().compareTo(BigDecimal.ZERO) < 0) {
                throw exception(PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED);
            }
            return;
        }
        throw exception(PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED);
    }

    private void normalizeConfig(MesProRouteScheduleConfigDO config, MesProRouteScheduleConfigDO existing) {
        boolean finiteCapacityMode = MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode().equals(config.getCapacityMode());
        if (finiteCapacityMode) {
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
