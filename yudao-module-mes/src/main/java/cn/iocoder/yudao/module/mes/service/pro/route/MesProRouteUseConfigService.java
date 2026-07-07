package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigRespVO;
import jakarta.validation.Valid;

import java.util.List;

public interface MesProRouteUseConfigService {

    List<MesProRouteUseProcessConfigRespVO> getRouteUseProcessConfigList(Long routeId, String useType);

    void saveRouteUseConfig(@Valid MesProRouteUseConfigSaveReqVO saveReqVO);

    void saveRouteUseConfigForConfigPackageImport(@Valid MesProRouteUseConfigSaveReqVO saveReqVO);

    void updateRouteUseEnabled(Long routeId, String useType, Boolean enabled);

}
