package cn.iocoder.yudao.module.erp.service.finance.fenbeitong;

import java.time.LocalDateTime;

public record FenbeitongVoucherProcessRecord(
        String sourceSystem,
        String sourceType,
        String sourceId,
        String sourceCode,
        String idempotencyKey,
        String contentHash,
        Integer processStatus,
        String processStage,
        String marker,
        String erpFid,
        String erpNumber,
        String erpDocumentStatus,
        Integer errorCode,
        String errorMessage,
        LocalDateTime createTime,
        LocalDateTime updateTime) {
}
