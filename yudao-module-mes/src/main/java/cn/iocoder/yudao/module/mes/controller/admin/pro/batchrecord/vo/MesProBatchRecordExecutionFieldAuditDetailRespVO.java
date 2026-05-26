package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Accessors(chain = true)
public class MesProBatchRecordExecutionFieldAuditDetailRespVO {

    private Long executionId;
    private String executionCode;
    private MesProBatchRecordExecutionFieldAuditBatchRespVO auditBatch;
    private List<MesProBatchRecordExecutionFieldAuditItemRespVO> items;
    private MesProBatchRecordExecutionFieldAuditSignatureRespVO signature;
    private MesProBatchRecordExecutionFieldAuditHashVerificationRespVO hashVerification;
}
