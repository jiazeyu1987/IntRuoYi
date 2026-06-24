package cn.iocoder.yudao.module.mes.controller.admin.pro.schedulerworkbench.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Schema(description = "管理后台 - MES 排产员工作台策略设置 Response VO")
@Data
public class MesProSchedulerWorkbenchPolicySettingsRespVO {

    @Schema(description = "ERP 工单同步时间", requiredMode = Schema.RequiredMode.REQUIRED, example = "02:00")
    @NotBlank(message = "ERP工单同步时间不能为空")
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "ERP工单同步时间必须为 HH:mm")
    private String erpWorkOrderSyncTime;

    @Schema(description = "自动重排时间", requiredMode = Schema.RequiredMode.REQUIRED, example = "02:00")
    @NotBlank(message = "自动重排时间不能为空")
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "自动重排时间必须为 HH:mm")
    private String nightlyReplanTime;

    @Schema(description = "排产优先级规则", requiredMode = Schema.RequiredMode.REQUIRED, example = "PROMISE_DATE")
    @NotBlank(message = "排产优先级规则不能为空")
    private String priorityRule;

    @Schema(description = "保护已报工任务", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "保护已报工任务不能为空")
    private Boolean protectReportedTasks;

    @Schema(description = "保护已完成任务", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "保护已完成任务不能为空")
    private Boolean protectCompletedTasks;

    @Schema(description = "保护手工锁定任务", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "保护手工锁定任务不能为空")
    private Boolean protectLockedTasks;

}
