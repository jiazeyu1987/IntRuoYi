package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DccControlledFileSignatureSummaryRespVO {

    private Long id;
    private String taskId;
    private Long actorId;
    private String actionType;
    private String signatureMode;
    private String comment;
    private LocalDateTime signedAt;
}
