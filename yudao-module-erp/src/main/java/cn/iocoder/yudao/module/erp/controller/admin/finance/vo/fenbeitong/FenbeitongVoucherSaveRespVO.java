package cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong;

import cn.iocoder.yudao.module.erp.service.finance.kingdee.ErpKingdeeVoucherSaveResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 分贝通凭证保存响应")
@Data
public class FenbeitongVoucherSaveRespVO {

    private String erpFid;
    private String erpNumber;
    private boolean saved;

    public static FenbeitongVoucherSaveRespVO from(ErpKingdeeVoucherSaveResult result) {
        FenbeitongVoucherSaveRespVO response = new FenbeitongVoucherSaveRespVO();
        response.setErpFid(result.getErpFid());
        response.setErpNumber(result.getErpNumber());
        response.setSaved(result.isSaved());
        return response;
    }

}
