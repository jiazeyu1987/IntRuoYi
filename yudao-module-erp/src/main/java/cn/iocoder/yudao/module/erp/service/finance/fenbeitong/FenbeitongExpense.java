package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.util.List;

@Value
@Builder
public class FenbeitongExpense {

    String id;
    Integer paymentType;
    String categoryId;
    String categoryCode;
    String categoryName;
    BigDecimal amount;
    String reason;
    List<FenbeitongCostAttribution> costAttributions;
    List<FenbeitongInvoice> invoices;

}
