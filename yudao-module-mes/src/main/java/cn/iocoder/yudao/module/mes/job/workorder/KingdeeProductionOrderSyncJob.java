package cn.iocoder.yudao.module.mes.job.workorder;

import cn.iocoder.yudao.framework.quartz.core.handler.JobHandler;
import cn.iocoder.yudao.framework.tenant.core.job.TenantJob;
import cn.iocoder.yudao.module.mes.service.pro.workorder.sync.MesKingdeeProductionOrderSyncResult;
import cn.iocoder.yudao.module.mes.service.pro.workorder.sync.MesKingdeeProductionOrderSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component("kingdeeProductionOrderSyncJob")
@RequiredArgsConstructor
public class KingdeeProductionOrderSyncJob implements JobHandler {

    private final MesKingdeeProductionOrderSyncService syncService;

    @Override
    @TenantJob
    public String execute(String param) {
        MesKingdeeProductionOrderSyncResult result = syncService.syncWorkOrders();
        return String.format("ERP production order sync: created=%d, updated=%d, finished=%d, canceled=%d, skipped=%d",
                result.getCreatedCount(), result.getUpdatedCount(), result.getFinishedCount(),
                result.getCanceledCount(), result.getSkippedCount());
    }

}
