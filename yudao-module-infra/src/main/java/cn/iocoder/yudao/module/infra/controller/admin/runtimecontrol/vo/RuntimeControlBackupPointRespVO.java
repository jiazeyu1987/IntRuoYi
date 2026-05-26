package cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "管理后台 - 运行控制台备份点 Response VO")
@Data
public class RuntimeControlBackupPointRespVO {

    @Schema(description = "备份点编号")
    private String backupId;

    @Schema(description = "manifest 路径")
    private String manifestPath;

    @Schema(description = "checksum 路径")
    private String checksumPath;

    @Schema(description = "恢复演练报告路径")
    private String rehearsalReportPath;

    @Schema(description = "现场快照路径")
    private String snapshotPath;

    @Schema(description = "最近验证时间")
    private LocalDateTime lastVerifiedAt;

    @Schema(description = "可恢复状态：RECOVERABLE/UNRECOVERABLE")
    private String recoverabilityStatus;

    @Schema(description = "不可恢复原因")
    private List<String> unrecoverableReasons;
}
