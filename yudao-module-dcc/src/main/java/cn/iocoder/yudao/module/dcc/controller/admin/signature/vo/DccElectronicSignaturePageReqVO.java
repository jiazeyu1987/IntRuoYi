package cn.iocoder.yudao.module.dcc.controller.admin.signature.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - DCC电子签名记录分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class DccElectronicSignaturePageReqVO extends PageParam {

    @Schema(description = "受控文件ID", example = "900")
    private Long controlledFileId;

    @Schema(description = "签名人用户ID", example = "99")
    private Long actorId;

    @Schema(description = "签名动作", example = "APPROVE")
    private String actionType;

    @Schema(description = "签名时间范围")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] signedAt;
}
