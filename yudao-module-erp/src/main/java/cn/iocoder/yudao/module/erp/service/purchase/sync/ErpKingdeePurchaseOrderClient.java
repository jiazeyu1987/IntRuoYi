package cn.iocoder.yudao.module.erp.service.purchase.sync;

import java.util.List;

public interface ErpKingdeePurchaseOrderClient {

    List<ErpKingdeePurchaseOrder> fetchPurchaseOrders(ErpKingdeeProperties properties);

}
