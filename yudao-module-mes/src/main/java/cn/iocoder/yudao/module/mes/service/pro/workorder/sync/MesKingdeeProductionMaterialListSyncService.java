package cn.iocoder.yudao.module.mes.service.pro.workorder.sync;

import java.time.LocalDateTime;

public interface MesKingdeeProductionMaterialListSyncService {

    MesKingdeeProductionMaterialListSyncResult syncModifiedBetween(LocalDateTime windowStart, LocalDateTime windowEnd);

}

