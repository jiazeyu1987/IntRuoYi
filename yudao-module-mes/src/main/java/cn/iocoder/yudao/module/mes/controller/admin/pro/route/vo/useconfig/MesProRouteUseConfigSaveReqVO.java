package cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - MES 工艺路线用途配置保存 Request VO")
@Data
public class MesProRouteUseConfigSaveReqVO {

    @Schema(description = "工艺路线ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    @NotNull(message = "工艺路线不能为空")
    private Long routeId;

    @Schema(description = "用途类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "SCHEDULE")
    @NotBlank(message = "用途类型不能为空")
    private String useType;

    @Schema(description = "用途配置版本", example = "ROUTE-20260610-SCHEDULE-V1")
    private String configVersion;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "工序用途配置列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "工序用途配置不能为空")
    @Valid
    private List<MesProRouteUseProcessConfigSaveReqVO> processConfigs;

}
