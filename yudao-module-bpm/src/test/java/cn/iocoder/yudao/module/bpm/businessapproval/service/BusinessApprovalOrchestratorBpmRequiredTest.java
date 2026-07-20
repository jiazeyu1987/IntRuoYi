package cn.iocoder.yudao.module.bpm.businessapproval.service;

import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalException;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalPolicyMode;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalRequest;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalRequestStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BusinessApprovalOrchestratorBpmRequiredTest {

    @Test
    void submitBpmRequiredPolicyStartsProcessAndMarksDomainPending() {
        RecordingExecutor executor = new RecordingExecutor("MES_ROUTE_VERSION_PUBLISH");
        InMemoryBusinessApprovalRequestStore store = new InMemoryBusinessApprovalRequestStore();
        RecordingBpmStarter bpmStarter = new RecordingBpmStarter("bpm-001");
        BusinessApprovalOrchestrator orchestrator = new BusinessApprovalOrchestrator(
                new BusinessApprovalPolicyResolveService(List.of(BusinessApprovalPolicyResolveServiceTest.basePolicy()
                        .mode(BusinessApprovalPolicyMode.BPM_REQUIRED)
                        .processDefinitionKey("mes-route-version-approval-v1")
                        .build())),
                new BusinessApprovalEffectExecutorRegistry(List.of(executor)),
                store,
                bpmStarter);

        BusinessApprovalRequest request = orchestrator.submit(BusinessApprovalPolicyResolveServiceTest.baseContext().build());

        assertEquals(BusinessApprovalRequestStatus.PENDING_BPM, request.getStatus());
        assertEquals("bpm-001", request.getProcessInstanceId());
        assertEquals("mes-route-version-approval-v1", bpmStarter.getLastProcessDefinitionKey());
        assertEquals("122", String.valueOf(bpmStarter.getLastVariables().get("tenantId")));
        assertEquals("ROUTE_VERSION", bpmStarter.getLastVariables().get("objectType"));
        assertEquals("PUBLISH", bpmStarter.getLastVariables().get("actionCode"));
        assertEquals(1, executor.getPendingMarks());
        assertEquals("bpm-001", executor.getLastPendingRequest().getProcessInstanceId());
        assertEquals(0, executor.getDirectExecutions());
    }

    @Test
    void submitBpmRequiredPolicyCancelsStartedProcessWhenDomainPendingFails() {
        RecordingExecutor executor = new RecordingExecutor("MES_ROUTE_VERSION_PUBLISH").failOnMarkPending();
        InMemoryBusinessApprovalRequestStore store = new InMemoryBusinessApprovalRequestStore();
        RecordingBpmStarter bpmStarter = new RecordingBpmStarter("bpm-failed-pending");
        BusinessApprovalOrchestrator orchestrator = new BusinessApprovalOrchestrator(
                new BusinessApprovalPolicyResolveService(List.of(BusinessApprovalPolicyResolveServiceTest.basePolicy()
                        .mode(BusinessApprovalPolicyMode.BPM_REQUIRED)
                        .processDefinitionKey("mes-route-version-approval-v1")
                        .build())),
                new BusinessApprovalEffectExecutorRegistry(List.of(executor)),
                store,
                bpmStarter);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> orchestrator.submit(BusinessApprovalPolicyResolveServiceTest.baseContext().build()));

        assertEquals("domain pending failed", ex.getMessage());
        assertEquals(1, executor.getPendingMarks());
        assertEquals(1, bpmStarter.getCancelCount());
        assertEquals("bpm-failed-pending", bpmStarter.getLastCancelledProcessInstanceId());
    }

    @Test
    void submitBpmRequiredPolicyFailsFastWhenProcessDefinitionKeyIsMissing() {
        RecordingExecutor executor = new RecordingExecutor("MES_ROUTE_VERSION_PUBLISH");
        BusinessApprovalOrchestrator orchestrator = new BusinessApprovalOrchestrator(
                new BusinessApprovalPolicyResolveService(List.of(BusinessApprovalPolicyResolveServiceTest.basePolicy()
                        .mode(BusinessApprovalPolicyMode.BPM_REQUIRED)
                        .processDefinitionKey(null)
                        .build())),
                new BusinessApprovalEffectExecutorRegistry(List.of(executor)),
                new InMemoryBusinessApprovalRequestStore(),
                new RecordingBpmStarter("bpm-001"));

        BusinessApprovalException ex = assertThrows(BusinessApprovalException.class,
                () -> orchestrator.submit(BusinessApprovalPolicyResolveServiceTest.baseContext().build()));

        assertEquals(BusinessApprovalErrorCode.BUSINESS_APPROVAL_PROCESS_DEFINITION_MISSING, ex.getErrorCode());
        assertEquals(0, executor.getDirectExecutions());
        assertEquals(0, executor.getPendingMarks());
    }

}
