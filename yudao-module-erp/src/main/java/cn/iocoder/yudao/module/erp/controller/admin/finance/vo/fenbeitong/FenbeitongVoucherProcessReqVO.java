package cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong;

import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherProcessCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Schema(description = "管理后台 - 分贝通固定 JSON 凭证处理请求")
@Data
public class FenbeitongVoucherProcessReqVO {

    @Schema(description = "分贝通报销详情接口固定 JSON", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "固定 JSON 不能为空")
    private String fixedJson;

    @Schema(description = "凭证日期", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "凭证日期不能为空")
    private LocalDate voucherDate;

    @Schema(description = "会计年度", requiredMode = Schema.RequiredMode.REQUIRED)
    @Min(value = 1, message = "会计年度必须大于 0")
    private int year;

    @Schema(description = "会计期间", requiredMode = Schema.RequiredMode.REQUIRED)
    @Min(value = 1, message = "会计期间必须大于 0")
    private int period;

    @Schema(description = "账簿编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "账簿编码不能为空")
    private String accountBookNumber;

    @Schema(description = "凭证字编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "凭证字编码不能为空")
    private String voucherGroupNumber;

    @Schema(description = "凭证号；空值由金蝶生成")
    private String voucherGroupNo;

    @Schema(description = "金蝶凭证模板 FID，用于按已验证模板生成保存载荷",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "金蝶凭证模板 FID 不能为空")
    private String templateErpFid;

    @Schema(description = "分贝通币种编码到金蝶币种编码的映射",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "币种映射不能为空")
    private Map<String, String> currencyNumbers;

    @Schema(description = "分贝通费用类别编码到金蝶科目编码的映射",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "费用类别科目映射不能为空")
    private Map<String, String> categoryAccountNumbers;

    @Schema(description = "部门核算维度字段", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "部门核算维度字段不能为空")
    private String departmentDetailField;

    @Schema(description = "员工核算维度字段")
    private String employeeDetailField;

    @Schema(description = "贷方科目编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "贷方科目编码不能为空")
    private String creditAccountNumber;

    @Schema(description = "贷方科目核算维度", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "贷方科目核算维度不能为空")
    private Map<String, String> creditDetailNumbers;

    @Schema(description = "汇率类型编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "汇率类型编码不能为空")
    private String exchangeRateTypeNumber;

    @Schema(description = "汇率", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "汇率不能为空")
    @DecimalMin(value = "0", inclusive = false, message = "汇率必须大于 0")
    private BigDecimal exchangeRate;

    @Schema(description = "是否拆分可抵扣进项税", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "是否拆分可抵扣进项税不能为空")
    private Boolean splitDeductibleTax;

    @Schema(description = "进项税科目编码")
    private String taxAccountNumber;

    public FenbeitongVoucherProcessCommand toCommand() {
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
                categoryAccountNumbers,
                departmentDetailField,
                employeeDetailField,
                creditAccountNumber,
                creditDetailNumbers,
                exchangeRateTypeNumber,
                exchangeRate,
                Boolean.TRUE.equals(splitDeductibleTax),
                taxAccountNumber);
    }

}
