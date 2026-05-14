package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import lombok.Data;

@Data
public class MesProBatchRecordExecutionPageReqVO extends PageParam {

    private Long templateId;

    private Long workOrderId;

    private String batchCode;

    private Integer status;
}
