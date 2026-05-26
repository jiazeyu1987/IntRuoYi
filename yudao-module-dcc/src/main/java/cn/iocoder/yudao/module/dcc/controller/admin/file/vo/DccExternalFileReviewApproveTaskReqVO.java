package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DccExternalFileReviewApproveTaskReqVO extends DccControlledFileApproveTaskReqVO {

    private String reviewConclusion;

    private String conclusionComment;

    private Long outputFileId;
}
