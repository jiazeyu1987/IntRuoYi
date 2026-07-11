package cn.iocoder.yudao.module.erp.service.finance.kingdee;

import cn.iocoder.yudao.module.erp.service.purchase.sync.ErpKingdeeProperties;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;

public interface ErpKingdeeVoucherClient {

    ErpKingdeeVoucherSaveResult saveVoucher(ErpKingdeeProperties properties,
                                            Map<String, Object> savePayload);

    ErpKingdeeVoucherViewResult viewVoucher(ErpKingdeeProperties properties, String erpFid);

    JsonNode queryVouchers(ErpKingdeeProperties properties, Map<String, Object> queryPayload);

    JsonNode queryVoucherBusinessInfo(ErpKingdeeProperties properties);

}
