package cn.iocoder.yudao.module.mes.controller.admin.pro.feedback.vo.importrecord;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "管理后台 - MES 第三方报工待归属分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class MesProFeedbackImportRecordPageReqVO extends PageParam {

    @Schema(description = "归属状态", example = "PENDING")
    private String attributionStatus;
}
