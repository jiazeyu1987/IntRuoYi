package cn.iocoder.yudao.module.infra.job.runtimecontrol;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.quartz.core.handler.JobHandler;
import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import cn.iocoder.yudao.module.infra.service.runtimecontrol.RuntimeNightlyReleaseRunResult;
import cn.iocoder.yudao.module.infra.service.runtimecontrol.RuntimeNightlyReleaseService;
import cn.iocoder.yudao.module.infra.service.runtimecontrol.RuntimeNightlyReleaseServiceImpl;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

@Component(RuntimeNightlyReleaseServiceImpl.JOB_HANDLER_NAME)
public class RuntimeNightlyReleaseJob implements JobHandler {

    @Resource
    private RuntimeNightlyReleaseService nightlyReleaseService;

    @Override
    @TenantIgnore
    public String execute(String param) {
        RuntimeNightlyReleaseRunResult result = nightlyReleaseService.executeNightlyRelease(param);
        return JsonUtils.toJsonString(result);
    }
}
