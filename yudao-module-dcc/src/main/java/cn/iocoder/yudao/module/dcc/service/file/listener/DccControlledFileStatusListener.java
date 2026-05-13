package cn.iocoder.yudao.module.dcc.service.file.listener;

import cn.iocoder.yudao.module.bpm.api.event.BpmProcessInstanceStatusEvent;
import cn.iocoder.yudao.module.bpm.api.event.BpmProcessInstanceStatusEventListener;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileFinalizationService;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileWorkflowServiceImpl;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

@Component
public class DccControlledFileStatusListener extends BpmProcessInstanceStatusEventListener {

    @Resource
    private DccControlledFileFinalizationService finalizationService;

    @Override
    public String getProcessDefinitionKey() {
        return DccControlledFileWorkflowServiceImpl.BPM_PROCESS_DEFINITION_KEY;
    }

    @Override
    protected void onEvent(BpmProcessInstanceStatusEvent event) {
        finalizationService.handleProcessInstanceStatusChanged(event);
    }
}
