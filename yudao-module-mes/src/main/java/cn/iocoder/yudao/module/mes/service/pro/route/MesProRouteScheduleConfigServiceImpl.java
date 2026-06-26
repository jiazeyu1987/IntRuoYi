package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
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
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_SHIFT_HOURS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED;

@Service
@Validated
public class MesProRouteScheduleConfigServiceImpl implements MesProRouteScheduleConfigService {

    private static final String NIGHT_SHIFT_MARK = "DAY_AND_NIGHT";
    @Resource
    private MesProRouteVersionMapper routeVersionMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Resource
    private MesMdWorkstationService workstationService;

    @Override
    public Long saveConfig(MesProRouteScheduleConfigSaveReqVO reqVO) {
        MesProRouteVersionDO routeVersion = routeVersionMapper.selectById(reqVO.getRouteVersionId());
        MesProRouteProcessDO routeProcess = routeProcessMapper.selectById(reqVO.getRouteProcessId());
        if (routeVersion == null || routeProcess == null || !routeVersion.getRouteId().equals(routeProcess.getRouteId())) {
            throw exception(PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED);
        }
        validateCapacity(reqVO);

        MesProRouteScheduleConfigDO config = BeanUtils.toBean(reqVO, MesProRouteScheduleConfigDO.class);
        if (Boolean.TRUE.equals(reqVO.getNightShiftEnabled())) {
            config.setRemark(appendNightShiftMark(config.getRemark()));
        }
        MesProRouteScheduleConfigDO existing = routeScheduleConfigMapper
                .selectByRouteVersionIdAndRouteProcessId(reqVO.getRouteVersionId(), reqVO.getRouteProcessId());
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
        Map<Long, BigDecimal> shiftHoursMap = loadShiftHoursMap(routeVersion.getRouteId());
        return BeanUtils.toBean(configs, MesProRouteScheduleConfigRespVO.class, vo -> {
            BigDecimal shiftHours = shiftHoursMap.get(vo.getRouteProcessId());
            if (shiftHours == null) {
                throw exception(PRO_ROUTE_SCHEDULE_SHIFT_HOURS_REQUIRED, vo.getRouteProcessId());
            }
            vo.setShiftHours(shiftHours);
            if (MesProScheduleCapacityModeEnum.FINITE_HOURLY.getMode().equals(vo.getCapacityMode())
                    && vo.getHourlyCapacity() != null) {
                vo.setStandardShiftCapacity(vo.getHourlyCapacity().multiply(shiftHours));
            }
        });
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
                throw new IllegalStateException("Workstation shift hours conflict: processId=" + processId);
            }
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

}
