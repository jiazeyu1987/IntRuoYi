package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - MES 批记录执行归档 Response VO")
@Data
public class MesProBatchRecordExecutionArchiveRespVO {

    private Long id;
    private Long executionId;
    private String archiveCode;
    private Integer archiveVersion;
    private String artifactType;
    private String archiveStatus;
    private Long fileId;
    private String fileName;
    private String contentType;
    private Long fileSize;
    private String sha256;
    private String renderSourceVersion;
    private String executionSnapshotHash;
    private String cellValuesHash;
    private Long fieldAuditRevision;
    private String fieldAuditHeadHash;
    private String signatureHash;
    private Long approvalSnapshotId;
    private String approvalSnapshotHash;
    private Long generatedBy;
    private LocalDateTime generatedAt;
    private Long sealedBy;
    private LocalDateTime sealedAt;
    private Long sealSignatureId;
    private String failureReason;
    private String remark;
    private Boolean created;
}
