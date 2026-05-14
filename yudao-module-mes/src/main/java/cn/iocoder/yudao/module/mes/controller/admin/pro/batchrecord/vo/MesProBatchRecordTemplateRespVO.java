package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MesProBatchRecordTemplateRespVO {

    private Long id;

    private String templateCode;

    private String templateName;

    private Long importId;

    private Integer sort;

    private Integer status;

    private Long processId;

    private String processName;

    private String productName;

    private Integer sourceTableIndex;

    private String tableTitle;

    private String sheetLayoutJson;

    private String metaJson;

    private String remark;

    private String creator;

    private LocalDateTime createTime;
}
