package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.service.file.access.FileDirectLinkAccessGuard;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class DccFileDirectLinkAccessGuard implements FileDirectLinkAccessGuard {

    @Resource
    private DccControlledFileQueryService controlledFileQueryService;

    @Override
    public void assertAllowed(FileDO file) {
        if (controlledFileQueryService.identifyControlledFileScope(file.getId()).controlled()) {
            throw new ControlledFileDirectLinkBlockedException(file.getId());
        }
    }
}
