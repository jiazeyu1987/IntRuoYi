package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOperationRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOverviewRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestartReqVO;

import java.util.List;

public interface RuntimeControlService {

    RuntimeControlOverviewRespVO getOverview();

    RuntimeControlOperationRespVO restart(RuntimeControlRestartReqVO reqVO, String requestedBy);

    List<RuntimeControlOperationRespVO> getOperations();
}
