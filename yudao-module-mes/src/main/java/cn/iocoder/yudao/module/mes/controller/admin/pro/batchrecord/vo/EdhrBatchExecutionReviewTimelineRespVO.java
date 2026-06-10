package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Accessors(chain = true)
public class EdhrBatchExecutionReviewTimelineRespVO {

    private Long batchExecutionId;

    private List<BatchEvent> batchEvents;

    private List<TaskEvent> taskEvents;

    private List<SignatureRecord> signatureRecords;

    private List<ApprovalRecord> approvalRecords;

    private List<EdhrBatchExecutionArchiveRespVO> archiveVersions;

    private List<ExecutionReview> executionReviews;

    @Data
    @Accessors(chain = true)
    public static class BatchEvent {

        private Long batchExecutionId;

        private String batchExecutionCode;

        private Integer status;

        private String aggregateHash;

        private LocalDateTime closedAt;

        private LocalDateTime createTime;
    }

    @Data
    @Accessors(chain = true)
    public static class TaskEvent {

        private Long taskId;

        private Integer routeProcessSort;

        private String processCode;

        private String processName;

        private String batchRecordReportId;

        private String batchRecordReportName;

        private Long executionId;

        private Integer status;

        private String blockerCode;

        private String blockerMessage;

        private LocalDateTime openedAt;

        private LocalDateTime submittedAt;

        private LocalDateTime approvedAt;
    }

    @Data
    @Accessors(chain = true)
    public static class SignatureRecord {

        private Long id;

        private Long executionId;

        private String executionCode;

        private Long actorId;

        private String actorName;

        private String actionType;

        private String signatureMode;

        private Boolean passwordVerified;

        private String comment;

        private String aggregateHash;

        private LocalDateTime signedAt;
    }

    @Data
    @Accessors(chain = true)
    public static class ApprovalRecord {

        private Long executionId;

        private String executionCode;

        private String processCode;

        private String processName;

        private String actorName;

        private String comment;

        private String bpmTaskId;

        private String bpmTaskName;

        private String approvalResult;

        private LocalDateTime signedAt;
    }

    @Data
    @Accessors(chain = true)
    public static class ExecutionReview {

        private Long taskId;

        private Integer routeProcessSort;

        private String processCode;

        private String processName;

        private String batchRecordReportId;

        private String batchRecordReportName;

        private Long executionId;

        private String executionCode;

        private Integer status;

        private LocalDateTime submittedAt;

        private LocalDateTime approvedAt;

        private FormViewModel formViewModel;

        private FieldAuditSummary fieldAuditSummary;

        private SignatureSummary signatureSummary;

        private List<SignatureRecord> signatureRecords;

        private ApprovalSummary approvalSummary;

        private DomainTraceSummary domainTraceSummary;
    }

    @Data
    @Accessors(chain = true)
    public static class FormViewModel {

        private String sheetLayoutJson;

        private String metaJson;

        private String executionSnapshotJson;

        private String cellValuesJson;

        private String remark;

        private List<SignatureCellMarker> signatureCellMarkers;
    }

    @Data
    @Accessors(chain = true)
    public static class SignatureCellMarker {

        private Integer rowIndex;

        private Integer columnIndex;

        private Boolean enabled;

        private String actionType;

        private String label;

        private String displayFormat;
    }

    @Data
    @Accessors(chain = true)
    public static class FieldAuditSummary {

        private Integer batchCount;

        private Long revision;

        private Long lastBatchId;

        private String headHash;
    }

    @Data
    @Accessors(chain = true)
    public static class SignatureSummary {

        private Integer totalCount;

        private Integer fieldChangeCount;

        private Integer formReviewCount;

        private Integer submitCount;

        private Integer approveCount;

        private LocalDateTime lastSignedAt;
    }

    @Data
    @Accessors(chain = true)
    public static class ApprovalSummary {

        private String processInstanceId;

        private String approvalSnapshotStatus;

        private String currentBpmTaskId;

        private ApprovalRecord approvedRecord;
    }

    @Data
    @Accessors(chain = true)
    public static class DomainTraceSummary {

        private Long snapshotId;

        private String status;

        private String snapshotHash;

        private LocalDateTime verifiedAt;
    }
}
