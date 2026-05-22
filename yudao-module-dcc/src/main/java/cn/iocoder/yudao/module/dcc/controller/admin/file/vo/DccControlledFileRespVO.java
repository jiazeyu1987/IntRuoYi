package cn.iocoder.yudao.module.dcc.controller.admin.file.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class DccControlledFileRespVO {

    private Long id;
    private Long masterId;
    private Long categoryId;
    private Long directoryId;
    private Long originalFileId;
    private Long publishedFileId;
    private Long stampedFileId;
    private String title;
    private String fileName;
    private String contentType;
    private String previewKind;
    private String fileNumber;
    private String versionNo;
    private LocalDate effectiveDate;
    private String remark;
    private String status;
    private Long requesterId;
    private String processInstanceId;
    private String processDefinitionKey;
    private LocalDateTime submittedTime;
    private LocalDateTime approvedTime;
    private LocalDateTime publishedTime;
    private LocalDateTime rejectedTime;
    private LocalDateTime stampedTime;
    private Long obsoletedBy;
    private LocalDateTime obsoletedTime;
    private String obsoleteReason;
    private Long supersededByFileId;
    private String rejectReason;
    private String finalizationError;
    private Boolean canPreview;
    private Boolean canDownload;
    private Boolean canObsolete;
    private Boolean canManualRelease;
    private Boolean hasPendingTrainingAcknowledgement;
    private List<DccControlledFileRouteSnapshotRespVO> routeSnapshots;
    private List<DccControlledFileVersionHistoryRespVO> versionHistory;
    private List<DccControlledFileDistributionStatusRespVO> distributionStatuses;
    private List<DccControlledFileTrainingStatusRespVO> trainingStatuses;
    private List<DccControlledFileSignatureSummaryRespVO> signatureSummaries;
}
