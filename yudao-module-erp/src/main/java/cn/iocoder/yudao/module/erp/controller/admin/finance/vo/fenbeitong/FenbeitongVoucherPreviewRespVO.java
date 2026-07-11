package cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong;

import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherPreview;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Schema(description = "管理后台 - 分贝通凭证预览响应")
@Data
public class FenbeitongVoucherPreviewRespVO {

    private String sourceId;
    private String sourceCode;
    private String marker;
    private String idempotencyKey;
    private String contentHash;
    private BigDecimal totalAmount;
    private BigDecimal deductibleTaxAmount;
    private Map<String, Object> payload;

    public static FenbeitongVoucherPreviewRespVO from(FenbeitongVoucherPreview preview) {
        FenbeitongVoucherPreviewRespVO response = new FenbeitongVoucherPreviewRespVO();
        response.setSourceId(preview.sourceId());
        response.setSourceCode(preview.sourceCode());
        response.setMarker(preview.marker());
        response.setIdempotencyKey(preview.idempotencyKey());
        response.setContentHash(preview.contentHash());
        response.setTotalAmount(preview.totalAmount());
        response.setDeductibleTaxAmount(preview.deductibleTaxAmount());
        response.setPayload(preview.payload());
        return response;
    }

}
