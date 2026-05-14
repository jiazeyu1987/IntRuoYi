package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class MesProBatchRecordExecutionRespVO {

    private Long id;

    private String executionCode;

    private Long templateId;

    private String templateCode;

    private String templateName;

    private Long workOrderId;

    private String workOrderCode;

    private String batchCode;

    private Integer status;

    private String sheetLayoutJson;

    private String metaJson;

    private List<MesProBatchRecordExecutionCellValueVO> cellValues;

    private String remark;

    private String creator;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
