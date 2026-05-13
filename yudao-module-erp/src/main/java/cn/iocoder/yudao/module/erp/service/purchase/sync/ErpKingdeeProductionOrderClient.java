package cn.iocoder.yudao.module.erp.service.purchase.sync;

import java.util.List;

public interface ErpKingdeeProductionOrderClient {

    List<ErpKingdeeProductionOrder> fetchProductionOrders(ErpKingdeeProperties properties);

}
