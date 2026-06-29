package cn.iocoder.yudao.module.srm.controller.admin.naslocator.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - SRM NAS定位状态摘要 Response VO")
@Data
public class SrmNasLocatorStatusRespVO {

    @Schema(description = "受保护共享 UNC 路径", requiredMode = Schema.RequiredMode.REQUIRED,
            example = "\\\\172.30.30.4\\质量体系文件")
    private String scopeShare;

    @Schema(description = "刷新起始相对路径", requiredMode = Schema.RequiredMode.REQUIRED, example = "")
    private String rootPath;

    @Schema(description = "最新任务状态", requiredMode = Schema.RequiredMode.REQUIRED, example = "SUCCESS")
    private String latestTaskStatus;

    @Schema(description = "最近一次成功刷新完成时间", example = "1710000000000")
    private Long latestSuccessTime;

    @Schema(description = "最近一次成功快照文件数", example = "128")
    private Long fileCount;

    @Schema(description = "最近一次成功快照目录数", example = "64")
    private Long directoryCount;

    @Schema(description = "状态消息或失败原因", example = "最近一次刷新成功")
    private String message;
}
