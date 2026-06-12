package cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Schema(description = "管理后台 - 运行控制台夜间定时发布最近运行 Response VO")
@Data
public class RuntimeNightlyReleaseRunRespVO {

    @Schema(description = "运行状态：SUCCEEDED/RUNNING/FAILED/PARTIAL")
    private String status;

    @Schema(description = "发布包编号")
    private String releaseTag;

    @Schema(description = "动作到 operationId 的映射")
    private Map<String, String> operationIds;

    @Schema(description = "摘要")
    private String summary;

    @Schema(description = "失败原因")
    private String failureReason;

    @Schema(description = "最近运行时间")
    private LocalDateTime requestedAt;
}
