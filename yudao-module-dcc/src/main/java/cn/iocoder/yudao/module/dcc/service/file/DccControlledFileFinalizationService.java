package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.bpm.api.event.BpmProcessInstanceStatusEvent;

public interface DccControlledFileFinalizationService {

    void handleProcessInstanceStatusChanged(BpmProcessInstanceStatusEvent event);

    DccControlledFileBinary readPreviewFile(Long userId, Long id);

    DccControlledFileBinary readDownloadFile(Long userId, Long id);
}
