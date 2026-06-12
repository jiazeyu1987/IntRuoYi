package cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "管理后台 - 运行控制台夜间定时发布状态 Response VO")
@Data
public class RuntimeNightlyReleaseStatusRespVO {

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "系统定时任务状态")
    private Integer status;

    @Schema(description = "CRON 表达式")
    private String cronExpression;

    @Schema(description = "后续运行时间")
    private List<LocalDateTime> nextRunTimes;

    @Schema(description = "默认执行计划")
    private List<String> defaultPlan;

    @Schema(description = "最近一次运行结果")
    private RuntimeNightlyReleaseRunRespVO lastRun;
}
