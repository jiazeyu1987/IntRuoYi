package cn.iocoder.yudao.module.bpm.service.task;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.bpm.service.definition.BpmProcessDefinitionService;
import jakarta.annotation.Resource;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.task.api.Task;
import org.springframework.stereotype.Component;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.bpm.enums.ErrorCodeConstants.TASK_APPROVAL_REQUIRES_DCC_SIGNATURE;

@Component
public class BpmTaskExternalSignatureGuard {

    static final String DCC_CONTROLLED_FILE_PROCESS_DEFINITION_KEY = "dcc-controlled-file-approval";

    @Resource
    private BpmProcessDefinitionService processDefinitionService;

    public void assertGenericApproveOrRejectAllowed(Task task) {
        if (task == null || StrUtil.isBlank(task.getProcessDefinitionId())) {
            return;
        }
        ProcessDefinition definition = processDefinitionService.getProcessDefinition(task.getProcessDefinitionId());
        if (definition != null && StrUtil.equals(definition.getKey(), DCC_CONTROLLED_FILE_PROCESS_DEFINITION_KEY)) {
            throw exception(TASK_APPROVAL_REQUIRES_DCC_SIGNATURE);
        }
    }
}
