package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileDistributionRecipientAckReqVO;

public interface DccDistributionReceiptService {

    void acknowledgeElectronicDistribution(Long userId, Long controlledFileId, Long distributionId,
                                           Long recipientId,
                                           DccControlledFileDistributionRecipientAckReqVO reqVO);

}
