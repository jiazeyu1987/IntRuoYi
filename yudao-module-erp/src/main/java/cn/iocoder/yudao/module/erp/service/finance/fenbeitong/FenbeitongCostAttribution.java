package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class FenbeitongCostAttribution {

    Integer type;
    String id;
    String name;
    String code;
    String thirdId;
    BigDecimal amount;

}
