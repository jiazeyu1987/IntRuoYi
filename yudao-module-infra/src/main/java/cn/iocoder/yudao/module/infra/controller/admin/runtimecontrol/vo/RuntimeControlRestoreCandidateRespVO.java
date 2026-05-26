package cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - 运行控制台恢复备份候选 Response VO")
@Data
public class RuntimeControlRestoreCandidateRespVO {

    @Schema(description = "服务端生成候选编号", requiredMode = Schema.RequiredMode.REQUIRED)
    private String candidateId;

    @Schema(description = "备份点编号", requiredMode = Schema.RequiredMode.REQUIRED)
    private String backupId;

    @Schema(description = "镜像标签")
    private String imageTag;

    @Schema(description = "manifest 路径")
    private String manifestPath;

    @Schema(description = "checksum 路径")
    private String checksumPath;

    @Schema(description = "恢复演练报告路径")
    private String rehearsalReportPath;

    @Schema(description = "现场快照路径")
    private String snapshotPath;

    @Schema(description = "候选状态：AVAILABLE/BLOCKED", requiredMode = Schema.RequiredMode.REQUIRED)
    private String status;

    @Schema(description = "阻断原因")
    private List<String> blockedReasons;
}
