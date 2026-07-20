package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileObsoleteReqVO;

public interface DccControlledFileObsoleteService {

    void obsoleteControlledFile(Long userId, Long id, DccControlledFileObsoleteReqVO reqVO);

    void obsoleteControlledFileFromApprovedForm(Long userId, Long id, DccControlledFileObsoleteReqVO reqVO,
            String idempotencyKey);
}
