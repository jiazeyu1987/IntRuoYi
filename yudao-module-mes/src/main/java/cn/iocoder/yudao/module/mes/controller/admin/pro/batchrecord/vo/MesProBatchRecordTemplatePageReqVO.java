package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import lombok.Data;

@Data
public class MesProBatchRecordTemplatePageReqVO extends PageParam {

    private String templateCode;

    private String templateName;

    private String tableTitle;

    private Integer status;

    private Long processId;

    private Long importId;
}
