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

    private List<EdhrBatchExecutionArchiveRespVO> archiveVersions;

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

        private Long actorId;

        private String actorName;

        private String actionType;

        private String signatureMode;

        private Boolean passwordVerified;

        private String comment;

        private String aggregateHash;

        private LocalDateTime signedAt;
    }
}
