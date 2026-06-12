package cn.iocoder.yudao.module.erp.service.product.sync;

import java.time.LocalDateTime;

public interface ErpKingdeeProductSyncService {

    ErpKingdeeProductSyncResult syncProducts();

    ErpKingdeeProductSyncResult syncProductsModifiedBetween(LocalDateTime windowStart, LocalDateTime windowEnd);

}
