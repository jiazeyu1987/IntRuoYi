package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleCapacityModeEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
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
