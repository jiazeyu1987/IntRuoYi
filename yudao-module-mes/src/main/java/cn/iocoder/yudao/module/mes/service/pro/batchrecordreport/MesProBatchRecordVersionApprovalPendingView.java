package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import java.time.LocalDateTime;

public record MesProBatchRecordVersionApprovalPendingView(
        Long definitionId,
        String batchRecordName,
        String routeKey,
        Long currentVersionId,
        Long sourceVersionId,
        String sourceVersionNo,
        Long versionId,
        String versionNo,
        String status,
        String sourceFileName,
        Long submittedBy,
        LocalDateTime submittedAt,
        String approvalInstanceId
) {
}
