package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record FenbeitongVoucherProcessCommand(
        String fixedJson,
        LocalDate voucherDate,
        int year,
        int period,
        String accountBookNumber,
        String voucherGroupNumber,
        String voucherGroupNo,
        String templateErpFid,
        Map<String, String> currencyNumbers,
        Map<String, String> categoryAccountNumbers,
        String departmentDetailField,
        String employeeDetailField,
        String creditAccountNumber,
        Map<String, String> creditDetailNumbers,
        String exchangeRateTypeNumber,
        BigDecimal exchangeRate,
        boolean splitDeductibleTax,
        String taxAccountNumber) {

    public FenbeitongVoucherProcessCommand withCategoryAccountNumbers(
            Map<String, String> newCategoryAccountNumbers) {
        return new FenbeitongVoucherProcessCommand(
                fixedJson,
                voucherDate,
                year,
                period,
                accountBookNumber,
                voucherGroupNumber,
                voucherGroupNo,
                templateErpFid,
                currencyNumbers,
                newCategoryAccountNumbers,
                departmentDetailField,
                employeeDetailField,
                creditAccountNumber,
                creditDetailNumbers,
                exchangeRateTypeNumber,
                exchangeRate,
                splitDeductibleTax,
                taxAccountNumber);
    }

}
