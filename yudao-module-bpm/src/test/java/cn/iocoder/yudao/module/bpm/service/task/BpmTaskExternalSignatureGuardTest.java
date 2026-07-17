package cn.iocoder.yudao.module.bpm.service.task;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.bpm.enums.ErrorCodeConstants.TASK_APPROVAL_REQUIRES_DCC_SIGNATURE;
import static cn.iocoder.yudao.module.bpm.enums.ErrorCodeConstants.TASK_APPROVAL_REQUIRES_EDHR_SIGNATURE;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BpmTaskExternalSignatureGuardTest extends BaseMockitoUnitTest {

    @Mock
    private cn.iocoder.yudao.module.bpm.service.definition.BpmProcessDefinitionService processDefinitionService;

    @InjectMocks
    private BpmTaskExternalSignatureGuard guard;

    @Test
    void assertGenericApproveOrRejectAllowed_blocksDccControlledFileProcess() {
        Task task = mock(Task.class);
        ProcessDefinition definition = mock(ProcessDefinition.class);
        when(task.getProcessDefinitionId()).thenReturn("definition-1");
        when(processDefinitionService.getProcessDefinition("definition-1")).thenReturn(definition);
        when(definition.getKey()).thenReturn("dcc-controlled-file-approval");

        assertServiceException(() -> guard.assertGenericApproveOrRejectAllowed(task),
                TASK_APPROVAL_REQUIRES_DCC_SIGNATURE);
    }

    @Test
    void assertGenericTaskMutationAllowed_blocksDccControlledFileProcess() {
        Task task = mock(Task.class);
        ProcessDefinition definition = mock(ProcessDefinition.class);
        when(task.getProcessDefinitionId()).thenReturn("definition-1");
        when(processDefinitionService.getProcessDefinition("definition-1")).thenReturn(definition);
        when(definition.getKey()).thenReturn("dcc-controlled-file-approval");

        assertServiceException(() -> guard.assertGenericTaskMutationAllowed(task),
                TASK_APPROVAL_REQUIRES_DCC_SIGNATURE);
    }

    @Test
    void assertGenericApproveOrRejectAllowed_blocksEdhrBatchRecordProcess() {
        Task task = mock(Task.class);
        ProcessDefinition definition = mock(ProcessDefinition.class);
        when(task.getProcessDefinitionId()).thenReturn("definition-edhr");
        when(processDefinitionService.getProcessDefinition("definition-edhr")).thenReturn(definition);
        when(definition.getKey()).thenReturn("mes-edhr-approval-v1");

        assertServiceException(() -> guard.assertGenericApproveOrRejectAllowed(task),
                TASK_APPROVAL_REQUIRES_EDHR_SIGNATURE);
    }
}
