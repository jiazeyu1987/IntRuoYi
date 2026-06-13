package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigSaveReqVO;

import jakarta.validation.Valid;

public interface MesProRouteScheduleConfigService {

    Long saveConfig(@Valid MesProRouteScheduleConfigSaveReqVO reqVO);

}
