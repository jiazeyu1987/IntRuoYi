package cn.iocoder.yudao.module.mes.job.workorder;

import cn.iocoder.yudao.module.mes.service.pro.workorder.sync.MesKingdeeProductionOrderSyncResult;
import cn.iocoder.yudao.module.mes.service.pro.workorder.sync.MesKingdeeProductionOrderSyncService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KingdeeProductionOrderSyncJobTest {

    @Test
    void execute_shouldDelegateToKingdeeProductionOrderSyncService() {
        MesKingdeeProductionOrderSyncService syncService = mock(MesKingdeeProductionOrderSyncService.class);
        MesKingdeeProductionOrderSyncResult result = new MesKingdeeProductionOrderSyncResult();
        result.addCreated(100L);
        result.addUpdated(101L);
        result.addFinished(102L);
        result.addCanceled(103L);
        when(syncService.syncWorkOrders()).thenReturn(result);
        KingdeeProductionOrderSyncJob job = new KingdeeProductionOrderSyncJob(syncService);

        String output = job.execute("");

        assertTrue(output.contains("created=1"));
        assertTrue(output.contains("updated=1"));
        assertTrue(output.contains("finished=1"));
        assertTrue(output.contains("canceled=1"));
        assertTrue(output.contains("skipped=0"));
        verify(syncService).syncWorkOrders();
    }

}
