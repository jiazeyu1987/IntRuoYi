package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import java.math.BigDecimal;
import java.util.Map;

public record FenbeitongVoucherPreview(
        String sourceId,
        String sourceCode,
        String marker,
        String idempotencyKey,
        String contentHash,
        BigDecimal totalAmount,
        BigDecimal deductibleTaxAmount,
        Map<String, Object> payload) {
}
