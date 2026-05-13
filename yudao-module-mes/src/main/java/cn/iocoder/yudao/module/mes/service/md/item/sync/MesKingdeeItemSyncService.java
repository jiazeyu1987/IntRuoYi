package cn.iocoder.yudao.module.mes.service.md.item.sync;

import jakarta.validation.Valid;

public interface MesKingdeeItemSyncService {

    @Valid
    MesKingdeeItemSyncResult syncItems();

}
