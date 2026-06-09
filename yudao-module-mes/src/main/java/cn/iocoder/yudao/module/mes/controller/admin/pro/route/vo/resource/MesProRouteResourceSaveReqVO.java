package cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.resource;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Schema(description = "管理后台 - MES 产品工艺资源保存 Request VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesProRouteResourceSaveReqVO {

    @Schema(description = "资源类型：MACHINE/WORKER", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "资源类型不能为空")
    private String resourceType;

    @Schema(description = "工位编号")
    private Long workstationId;

    @Schema(description = "工位设备绑定编号")
    private Long workstationMachineId;

    @Schema(description = "设备数量")
    @Min(value = 0, message = "设备数量不能小于 0")
    private Integer machineryQuantity;

    @Schema(description = "设备单台标准小时产能")
    @DecimalMin(value = "0", message = "设备产能不能小于 0")
    private BigDecimal machineryStandardHourlyCapacity;

    @Schema(description = "工位人员绑定编号")
    private Long workstationWorkerId;

    @Schema(description = "岗位编号")
    private Long postId;

    @Schema(description = "人工人数")
    @Min(value = 1, message = "人工人数不能小于 1")
    private Integer workerQuantity;

    @Schema(description = "人工单人标准小时产能")
    @DecimalMin(value = "0", message = "人工单人产能不能小于 0")
    private BigDecimal singleStandardHourlyCapacity;

    @Schema(description = "班次小时数")
    @DecimalMin(value = "0.01", message = "班次小时数必须大于 0")
    private BigDecimal shiftHours;

    @Schema(description = "备注")
    private String remark;
}
