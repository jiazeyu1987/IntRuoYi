package cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Schema(description = "管理后台 - 分贝通金蝶凭证映射配置保存请求")
@Data
public class FenbeitongVoucherConfigSaveReqVO {

    @Schema(description = "账簿编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "账簿编码不能为空")
    private String accountBookNumber;

    @Schema(description = "凭证字编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "凭证字编码不能为空")
    private String voucherGroupNumber;

    @Schema(description = "凭证号；空值时由金蝶生成")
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

    @Schema(description = "模拟分贝通报销详情固定 JSON，用于访问令牌就绪前的定时任务联调")
    private String mockFixedJson;

    @Schema(description = "模拟凭证日期")
    private LocalDate mockVoucherDate;

    @Schema(description = "模拟会计年度")
    private Integer mockYear;

    @Schema(description = "模拟会计期间")
    private Integer mockPeriod;

    @Schema(description = "Fenbeitong OpenAPI base URL")
    private String fenbeitongBaseUrl;

    @Schema(description = "Fenbeitong OpenAPI access-token")
    private String fenbeitongAccessToken;

    @Schema(description = "Fenbeitong reimbursement apply_state for real pull")
    private Integer fenbeitongReimbursementApplyState;

    @Schema(description = "Fenbeitong reimbursement page_size for real pull, max 20")
    private Integer fenbeitongReimbursementPageSize;

}
