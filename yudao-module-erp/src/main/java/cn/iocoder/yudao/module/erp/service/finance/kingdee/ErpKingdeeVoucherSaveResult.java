package cn.iocoder.yudao.module.erp.service.finance.kingdee;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ErpKingdeeVoucherSaveResult {

    String erpFid;
    String erpNumber;
    boolean saved;

}
