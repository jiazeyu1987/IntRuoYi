package cn.iocoder.yudao.module.erp.service.purchase.sync;

import java.util.List;

public interface ErpKingdeeBomClient {

    List<ErpKingdeeBomLine> fetchApprovedBomByParentMaterialNumber(ErpKingdeeProperties properties,
                                                                   String parentMaterialNumber);

}
