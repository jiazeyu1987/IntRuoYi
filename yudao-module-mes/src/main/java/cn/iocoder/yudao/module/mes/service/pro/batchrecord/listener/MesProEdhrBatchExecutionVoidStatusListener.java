package cn.iocoder.yudao.module.mes.service.pro.batchrecord.listener;

import cn.iocoder.yudao.module.bpm.api.event.BpmProcessInstanceStatusEvent;
import cn.iocoder.yudao.module.bpm.api.event.BpmProcessInstanceStatusEventListener;
import cn.iocoder.yudao.module.bpm.enums.task.BpmProcessInstanceStatusEnum;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrRecordChangeService;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrRecordChangeServiceImpl;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

@Component
public class MesProEdhrBatchExecutionVoidStatusListener extends BpmProcessInstanceStatusEventListener {

    @Resource
    private MesProEdhrRecordChangeService recordChangeService;

    @Override
    protected String getProcessDefinitionKey() {
        return MesProEdhrRecordChangeServiceImpl.BATCH_EXECUTION_VOID_PROCESS_DEFINITION_KEY;
    }

    @Override
    protected void onEvent(BpmProcessInstanceStatusEvent event) {
        if (BpmProcessInstanceStatusEnum.APPROVE.getStatus().equals(event.getStatus())) {
            handleFinalStatus(event, "APPROVED", null);
            return;
        }
        if (BpmProcessInstanceStatusEnum.REJECT.getStatus().equals(event.getStatus())) {
            handleFinalStatus(event, "REJECTED", event.getReason());
            return;
        }
        if (BpmProcessInstanceStatusEnum.CANCEL.getStatus().equals(event.getStatus())) {
            handleFinalStatus(event, "CANCELLED", event.getReason());
        }
    }

    private void handleFinalStatus(BpmProcessInstanceStatusEvent event, String approvalResult, String rejectReason) {
        recordChangeService.handleVoidBatchExecutionApprovalCallback(
                event.getId(),
                "BPM-" + event.getId() + "-" + event.getStatus(),
                approvalResult,
                rejectReason,
                null);
    }
}
