package cn.iocoder.yudao.module.erp.service.purchase.sync;

import java.util.List;

public interface ErpKingdeeMaterialClient {

    List<ErpKingdeeMaterial> fetchMaterials(ErpKingdeeProperties properties);

}
