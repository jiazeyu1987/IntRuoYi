package cn.iocoder.yudao.module.erp.service.purchase.sync;

import java.util.List;

public interface ErpKingdeeInventoryClient {

    List<ErpKingdeeInventoryRow> fetchInventoryRows(ErpKingdeeProperties properties);

}
