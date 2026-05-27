package cn.iocoder.yudao.module.dcc.service.file;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DccControlledFileSignatureEvidenceCreateReq {

    private Long tenantId;
    private Long controlledFileId;
    private String taskId;
    private String taskActionResult;
    private String meaningCode;
    private Long signerUserId;
    private Long signerDeptId;
    private LocalDateTime signedAt;
    private String reasonText;
    private String controlledCopyHashStatus;
    private Long controlledCopyFileId;

}
