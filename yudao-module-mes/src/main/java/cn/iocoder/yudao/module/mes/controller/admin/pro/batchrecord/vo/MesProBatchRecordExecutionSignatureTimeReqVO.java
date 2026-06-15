package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

@Data
@Accessors(chain = true)
public class MesProBatchRecordExecutionSignatureTimeReqVO {

    private LocalDateTime selectedSignedAt;

    private String selectedTimeZone;

    private String selectedTimeReason;
}
