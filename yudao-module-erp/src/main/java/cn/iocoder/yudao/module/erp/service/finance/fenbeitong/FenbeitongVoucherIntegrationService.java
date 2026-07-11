package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherSaveResult;
import com.fasterxml.jackson.databind.JsonNode;

public interface FenbeitongVoucherIntegrationService {

    FenbeitongVoucherPreview previewFixedJson(FenbeitongVoucherProcessCommand command);

    ErpKingdeeVoucherSaveResult saveFixedJson(FenbeitongVoucherProcessCommand command);

    FenbeitongVoucherProcessRecord getProcessBySourceId(String sourceId);

    JsonNode viewErpVoucher(String erpFid);

    JsonNode queryErpVoucherBusinessInfo();

}
