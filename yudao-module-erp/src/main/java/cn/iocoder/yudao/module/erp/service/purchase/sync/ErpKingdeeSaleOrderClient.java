package cn.iocoder.yudao.module.erp.service.purchase.sync;

import java.util.List;

public interface ErpKingdeeSaleOrderClient {

    List<ErpKingdeeSaleOrder> fetchSaleOrders(ErpKingdeeProperties properties);

}
