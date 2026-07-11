package cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Schema(description = "管理后台 - 使用已保存映射配置处理分贝通固定 JSON 请求")
@Data
public class FenbeitongVoucherConfiguredProcessReqVO {

    @Schema(description = "分贝通报销详情接口固定 JSON",
            requiredMode = Schema.RequiredMode.REQUIRED)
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

}
