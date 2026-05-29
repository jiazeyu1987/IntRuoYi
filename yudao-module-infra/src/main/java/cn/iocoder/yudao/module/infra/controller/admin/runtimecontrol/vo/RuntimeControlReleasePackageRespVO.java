package cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 运行控制台发布包候选 Response VO")
@Data
public class RuntimeControlReleasePackageRespVO {

    @Schema(description = "发布包编号（NAS 目录名）", requiredMode = Schema.RequiredMode.REQUIRED,
            example = "26-05-29_21-05-42")
    private String releaseTag;
}
