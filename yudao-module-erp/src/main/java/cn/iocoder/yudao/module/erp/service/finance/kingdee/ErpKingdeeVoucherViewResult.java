package cn.iocoder.yudao.module.erp.service.finance.kingdee;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ErpKingdeeVoucherViewResult {

    String erpFid;
    JsonNode model;

}
