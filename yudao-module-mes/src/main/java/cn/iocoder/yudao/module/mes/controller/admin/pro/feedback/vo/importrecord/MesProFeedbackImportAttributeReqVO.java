package cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - MES 第三方报工确认归属 Request VO")
@Data
public class MesProFeedbackImportAttributeReqVO {

    @NotNull(message = "待归属记录不能为空")
    private Long importRecordId;

    @NotNull(message = "排产工单不能为空")
    private Long scheduleOrderId;

    @NotNull(message = "排产工单工序不能为空")
    private Long scheduleOrderProcessId;
}
