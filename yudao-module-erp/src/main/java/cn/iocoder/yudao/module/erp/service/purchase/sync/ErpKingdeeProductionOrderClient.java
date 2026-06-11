package cn.iocoder.yudao.module.erp.service.purchase.sync;

import java.util.List;
import java.util.Collection;
import java.time.LocalDate;

public interface ErpKingdeeProductionOrderClient {

    List<ErpKingdeeProductionOrder> fetchProductionOrders(ErpKingdeeProperties properties);

    List<ErpKingdeeProductionOrder> fetchUnfinishedProductionOrders(ErpKingdeeProperties properties,
                                                                     LocalDate fromDate,
                                                                     LocalDate toDate);

    List<ErpKingdeeProductionOrder> fetchProductionOrdersByBillNos(ErpKingdeeProperties properties,
                                                                    Collection<String> billNos);

    ErpKingdeeProductionOrder getProductionOrderByBillNo(ErpKingdeeProperties properties, String billNo);

    ErpKingdeeProductionOrderCreateResult createAndSubmitProductionOrder(
            ErpKingdeeProperties properties, ErpKingdeeProductionOrderCreateRequest request);

}
