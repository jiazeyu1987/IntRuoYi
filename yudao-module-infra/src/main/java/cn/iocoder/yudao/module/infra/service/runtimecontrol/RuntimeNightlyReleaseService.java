package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeNightlyReleaseStatusRespVO;

public interface RuntimeNightlyReleaseService {

    RuntimeNightlyReleaseRunResult executeNightlyRelease(String param);

    RuntimeNightlyReleaseStatusRespVO getStatus();
}
