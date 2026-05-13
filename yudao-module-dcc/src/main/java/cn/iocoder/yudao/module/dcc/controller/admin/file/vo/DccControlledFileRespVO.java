package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class DccControlledFileRespVO {

    private Long id;
    private Long categoryId;
    private Long directoryId;
    private Long originalFileId;
    private Long stampedFileId;
    private String title;
    private String versionNo;
    private LocalDate effectiveDate;
    private String remark;
    private String status;
    private Long requesterId;
    private String processInstanceId;
    private String processDefinitionKey;
    private LocalDateTime submittedTime;
    private LocalDateTime approvedTime;
    private LocalDateTime rejectedTime;
    private LocalDateTime stampedTime;
    private String rejectReason;
    private List<DccControlledFileRouteSnapshotRespVO> routeSnapshots;
}
