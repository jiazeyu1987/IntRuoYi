package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MesProBatchRecordTemplateUpdateReqVO {

    @NotNull(message = "模板编号不能为空")
    private Long id;

    @NotBlank(message = "模板编码不能为空")
    private String templateCode;

    @NotBlank(message = "模板名称不能为空")
    private String templateName;

    private Integer sort;

    private Integer status;

    private Long processId;

    private String productName;

    private String remark;
}
