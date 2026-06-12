package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotBlank;

@Data
@Accessors(chain = true)
public class EdhrRecordChangeRequestReqVO {

    private Long batchExecutionId;
    private Long executionId;
    private Long sourceArchiveId;

    @NotBlank(message = "原因分类不能为空")
    private String reasonCategory;

    @NotBlank(message = "原因说明不能为空")
    private String reasonText;

    @NotBlank(message = "电子签名密码不能为空")
    private String password;

    private String comment;

}
