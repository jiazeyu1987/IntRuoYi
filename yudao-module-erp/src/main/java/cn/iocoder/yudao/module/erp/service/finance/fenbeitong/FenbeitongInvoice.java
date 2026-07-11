package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class FenbeitongInvoice {

    String id;
    BigDecimal totalAmount;
    BigDecimal taxAmount;
    BigDecimal deductibleTaxAmount;

}
