package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Value
@Builder
public class FenbeitongReimbursementDocument {

    Integer formType;
    String reimbursementId;
    String reimbursementCode;
    String thirdReimbursementId;
    FenbeitongPerson user;
    String currencyCode;
    BigDecimal totalAmount;
    BigDecimal paymentAmount;
    Integer expenseNumber;
    String reason;
    String remark;
    LocalDateTime createTime;
    List<FenbeitongExpense> expenses;

}
