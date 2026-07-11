package cn.iocoder.yudao.module.erp.controller.admin.finance.vo.fenbeitong;

import cn.iocoder.yudao.module.erp.service.finance.fenbeitong.FenbeitongVoucherProcessRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 分贝通凭证处理追溯响应")
@Data
public class FenbeitongVoucherProcessRespVO {

    private String sourceSystem;
    private String sourceType;
    private String sourceId;
    private String sourceCode;
    private String idempotencyKey;
    private String contentHash;
    private Integer processStatus;
    private String processStage;
    private String marker;
    private String erpFid;
    private String erpNumber;
    private String erpDocumentStatus;
    private Integer errorCode;
    private String errorMessage;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public static FenbeitongVoucherProcessRespVO from(
            FenbeitongVoucherProcessRecord record) {
        FenbeitongVoucherProcessRespVO response =
                new FenbeitongVoucherProcessRespVO();
        response.setSourceSystem(record.sourceSystem());
        response.setSourceType(record.sourceType());
        response.setSourceId(record.sourceId());
        response.setSourceCode(record.sourceCode());
        response.setIdempotencyKey(record.idempotencyKey());
        response.setContentHash(record.contentHash());
        response.setProcessStatus(record.processStatus());
        response.setProcessStage(record.processStage());
        response.setMarker(record.marker());
        response.setErpFid(record.erpFid());
        response.setErpNumber(record.erpNumber());
        response.setErpDocumentStatus(record.erpDocumentStatus());
        response.setErrorCode(record.errorCode());
        response.setErrorMessage(record.errorMessage());
        response.setCreateTime(record.createTime());
        response.setUpdateTime(record.updateTime());
        return response;
    }

}
