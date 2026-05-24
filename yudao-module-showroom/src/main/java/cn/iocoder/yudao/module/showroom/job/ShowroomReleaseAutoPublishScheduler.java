package cn.iocoder.yudao.module.showroom.job;

import cn.iocoder.yudao.framework.tenant.core.service.TenantFrameworkService;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.showroom.release.ShowroomReleaseAutoPublishService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ShowroomReleaseAutoPublishScheduler {

    @Resource
    private TenantFrameworkService tenantFrameworkService;

    @Resource
    private ShowroomReleaseAutoPublishService autoPublishService;

    @Scheduled(cron = "0 * * * * ?")
    public void schedule() {
        for (Long tenantId : tenantFrameworkService.getTenantIds()) {
            TenantUtils.execute(tenantId, () -> {
                ShowroomReleaseAutoPublishService.ReleaseAutoPublishResult result =
                        autoPublishService.processDirtyReleaseIfDue();
                if (result.action() == ShowroomReleaseAutoPublishService.ReleaseAutoPublishAction.PUBLISHED) {
                    log.info("[schedule][tenantId({}) showroom release 自动发布成功][releaseId({})]",
                            tenantId, result.releaseId());
                } else if (result.action() == ShowroomReleaseAutoPublishService.ReleaseAutoPublishAction.FAILED) {
                    log.error("[schedule][tenantId({}) showroom release 自动发布失败][message({})]",
                            tenantId, result.message());
                }
            });
        }
    }
}
