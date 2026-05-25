package cn.iocoder.yudao.module.dcc.service.file;

public interface DccPaperDistributionAckService {

    void acknowledgePaperDistribution(Long userId, Long controlledFileId, Long distributionId);

    void recoverPaperDistribution(Long userId, Long controlledFileId, Long distributionId);
}
