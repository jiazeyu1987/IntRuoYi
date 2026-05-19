package cn.iocoder.yudao.module.bpm.service.message;

import cn.iocoder.yudao.framework.web.config.WebProperties;
import cn.iocoder.yudao.module.bpm.convert.message.BpmMessageConvert;
import cn.iocoder.yudao.module.bpm.enums.message.BpmMessageEnum;
import cn.iocoder.yudao.module.bpm.service.message.dto.BpmMessageSendWhenProcessInstanceApproveReqDTO;
import cn.iocoder.yudao.module.bpm.service.message.dto.BpmMessageSendWhenProcessInstanceRejectReqDTO;
import cn.iocoder.yudao.module.bpm.service.message.dto.BpmMessageSendWhenTaskCreatedReqDTO;
import cn.iocoder.yudao.module.bpm.service.message.dto.BpmMessageSendWhenTaskTimeoutReqDTO;
import cn.iocoder.yudao.module.system.api.notify.NotifyMessageSendApi;
import cn.iocoder.yudao.module.system.api.notify.dto.NotifySendSingleToUserReqDTO;
import cn.iocoder.yudao.module.system.api.sms.SmsSendApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * BPM 消息 Service 实现类
 *
 * @author 瑛泰源码
 */
@Service
@Validated
@Slf4j
public class BpmMessageServiceImpl implements BpmMessageService {

    static final String DCC_CONTROLLED_FILE_PROCESS_DEFINITION_KEY = "dcc-controlled-file-approval";
    static final String DCC_TASK_ASSIGNED_NOTIFY_TEMPLATE_CODE = "dcc_task_assigned";
    static final String DCC_PROCESS_INSTANCE_APPROVE_NOTIFY_TEMPLATE_CODE = "dcc_controlled_file_approved";
    static final String DCC_PROCESS_INSTANCE_REJECT_NOTIFY_TEMPLATE_CODE = "dcc_controlled_file_rejected";
    static final String DCC_TASK_TIMEOUT_NOTIFY_TEMPLATE_CODE = "dcc_task_timeout";

    @Resource
    private SmsSendApi smsSendApi;
    @Resource
    private NotifyMessageSendApi notifyMessageSendApi;

    @Resource
    private WebProperties webProperties;

    @Override
    public void sendMessageWhenProcessInstanceApprove(BpmMessageSendWhenProcessInstanceApproveReqDTO reqDTO) {
        Map<String, Object> templateParams = new HashMap<>();
        templateParams.put("processInstanceName", reqDTO.getProcessInstanceName());
        templateParams.put("detailUrl", getProcessInstanceDetailUrl(reqDTO.getProcessInstanceId()));
        if (DCC_CONTROLLED_FILE_PROCESS_DEFINITION_KEY.equals(reqDTO.getProcessDefinitionKey())) {
            NotifySendSingleToUserReqDTO notifyReqDTO = new NotifySendSingleToUserReqDTO();
            notifyReqDTO.setUserId(reqDTO.getStartUserId());
            notifyReqDTO.setTemplateCode(DCC_PROCESS_INSTANCE_APPROVE_NOTIFY_TEMPLATE_CODE);
            notifyReqDTO.setTemplateParams(templateParams);
            notifyMessageSendApi.sendSingleMessageToAdmin(notifyReqDTO);
            return;
        }
        smsSendApi.sendSingleSmsToAdmin(BpmMessageConvert.INSTANCE.convert(reqDTO.getStartUserId(),
                BpmMessageEnum.PROCESS_INSTANCE_APPROVE.getSmsTemplateCode(), templateParams));
    }

    @Override
    public void sendMessageWhenProcessInstanceReject(BpmMessageSendWhenProcessInstanceRejectReqDTO reqDTO) {
        Map<String, Object> templateParams = new HashMap<>();
        templateParams.put("processInstanceName", reqDTO.getProcessInstanceName());
        templateParams.put("reason", reqDTO.getReason());
        templateParams.put("detailUrl", getProcessInstanceDetailUrl(reqDTO.getProcessInstanceId()));
        if (DCC_CONTROLLED_FILE_PROCESS_DEFINITION_KEY.equals(reqDTO.getProcessDefinitionKey())) {
            NotifySendSingleToUserReqDTO notifyReqDTO = new NotifySendSingleToUserReqDTO();
            notifyReqDTO.setUserId(reqDTO.getStartUserId());
            notifyReqDTO.setTemplateCode(DCC_PROCESS_INSTANCE_REJECT_NOTIFY_TEMPLATE_CODE);
            notifyReqDTO.setTemplateParams(templateParams);
            notifyMessageSendApi.sendSingleMessageToAdmin(notifyReqDTO);
            return;
        }
        smsSendApi.sendSingleSmsToAdmin(BpmMessageConvert.INSTANCE.convert(reqDTO.getStartUserId(),
                BpmMessageEnum.PROCESS_INSTANCE_REJECT.getSmsTemplateCode(), templateParams));
    }

    @Override
    public void sendMessageWhenTaskAssigned(BpmMessageSendWhenTaskCreatedReqDTO reqDTO) {
        Map<String, Object> templateParams = new HashMap<>();
        templateParams.put("processInstanceName", reqDTO.getProcessInstanceName());
        templateParams.put("taskName", reqDTO.getTaskName());
        templateParams.put("startUserNickname", reqDTO.getStartUserNickname());
        templateParams.put("detailUrl", getProcessInstanceDetailUrl(reqDTO.getProcessInstanceId()));
        if (DCC_CONTROLLED_FILE_PROCESS_DEFINITION_KEY.equals(reqDTO.getProcessDefinitionKey())) {
            NotifySendSingleToUserReqDTO notifyReqDTO = new NotifySendSingleToUserReqDTO();
            notifyReqDTO.setUserId(reqDTO.getAssigneeUserId());
            notifyReqDTO.setTemplateCode(DCC_TASK_ASSIGNED_NOTIFY_TEMPLATE_CODE);
            notifyReqDTO.setTemplateParams(templateParams);
            notifyMessageSendApi.sendSingleMessageToAdmin(notifyReqDTO);
            return;
        }
        smsSendApi.sendSingleSmsToAdmin(BpmMessageConvert.INSTANCE.convert(reqDTO.getAssigneeUserId(),
                BpmMessageEnum.TASK_ASSIGNED.getSmsTemplateCode(), templateParams));
    }

    @Override
    public void sendMessageWhenTaskTimeout(BpmMessageSendWhenTaskTimeoutReqDTO reqDTO) {
        Map<String, Object> templateParams = new HashMap<>();
        templateParams.put("processInstanceName", reqDTO.getProcessInstanceName());
        templateParams.put("taskName", reqDTO.getTaskName());
        templateParams.put("detailUrl", getProcessInstanceDetailUrl(reqDTO.getProcessInstanceId()));
        if (DCC_CONTROLLED_FILE_PROCESS_DEFINITION_KEY.equals(reqDTO.getProcessDefinitionKey())) {
            NotifySendSingleToUserReqDTO notifyReqDTO = new NotifySendSingleToUserReqDTO();
            notifyReqDTO.setUserId(reqDTO.getAssigneeUserId());
            notifyReqDTO.setTemplateCode(DCC_TASK_TIMEOUT_NOTIFY_TEMPLATE_CODE);
            notifyReqDTO.setTemplateParams(templateParams);
            notifyMessageSendApi.sendSingleMessageToAdmin(notifyReqDTO);
            return;
        }
        smsSendApi.sendSingleSmsToAdmin(BpmMessageConvert.INSTANCE.convert(reqDTO.getAssigneeUserId(),
                BpmMessageEnum.TASK_TIMEOUT.getSmsTemplateCode(), templateParams));
    }

    private String getProcessInstanceDetailUrl(String taskId) {
        return webProperties.getAdminUi().getUrl() + "/bpm/process-instance/detail?id=" + taskId;
    }

}
