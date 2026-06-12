package cn.iocoder.yudao.module.infra.service.runtimecontrol;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlActionReqVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOperationRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestoreCandidateRespVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RuntimeNightlyReleaseServiceTest extends BaseMockitoUnitTest {

    @Mock
    private RuntimeControlService runtimeControlService;
    @Mock
    private RuntimeControlOperationStore operationStore;
    @Mock
    private RuntimeOpsCandidateService candidateService;

    private final Map<String, RuntimeControlOperationRespVO> operationsById = new LinkedHashMap<>();
    private final List<RuntimeControlActionReqVO> submittedRequests = new ArrayList<>();
    private RuntimeNightlyReleaseServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RuntimeNightlyReleaseServiceImpl(
                runtimeControlService,
                operationStore,
                candidateService,
                Clock.fixed(Instant.parse("2026-06-11T18:00:00Z"), ZoneId.of("Asia/Shanghai")),
                Duration.ZERO,
                Duration.ofSeconds(5));
        when(operationStore.listLatest(anyInt())).thenReturn(List.of());
    }

    @Test
    void executeShouldSubmitExpectedActionSequenceWithCodeOnlyDefaults() {
        mockSuccessfulOperations();
        when(candidateService.listRestoreCandidates()).thenReturn(List.of(availableRestoreCandidate("restore:20260612-010000")));

        RuntimeNightlyReleaseRunResult result = service.executeNightlyRelease("");

        assertEquals("SUCCEEDED", result.getStatus());
        assertEquals("20260612_nightly_code_only_020000", result.getReleaseTag());
        assertEquals(List.of("build-release", "publish-test", "mark-release-tested", "promote-backup"),
                submittedRequests.stream().map(RuntimeControlActionReqVO::getAction).toList());

        RuntimeControlActionReqVO build = submittedRequests.get(0);
        assertEquals("code-only", build.getPublishScope());
        assertEquals(false, build.getIncludeOnlyOffice());
        assertEquals(false, build.getIncludeShowroomBuildPackage());
        assertEquals("20260612_nightly_code_only_020000", build.getReleaseTag());

        RuntimeControlActionReqVO markTested = submittedRequests.get(2);
        assertEquals("restore:20260612-010000", markTested.getSelectedRecoverySetCandidateId());
        assertTrue(markTested.getTestConclusion().contains("20260612_nightly_code_only_020000"));

        RuntimeControlActionReqVO promoteBackup = submittedRequests.get(3);
        assertEquals("PROD", promoteBackup.getProdConfirmText());
        assertTrue(submittedRequests.stream().noneMatch(request -> "promote-prod".equals(request.getAction())));
        assertTrue(submittedRequests.stream().noneMatch(request -> "prod".equals(request.getTargetEnvironment())));
    }

    @Test
    void executeShouldStopWhenPublishTestFails() {
        mockOperationsWithFailure("publish-test");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.executeNightlyRelease(""));

        assertTrue(exception.getMessage().contains("publish-test"));
        assertTrue(exception.getMessage().contains("operationId=op-2"));
        assertTrue(exception.getMessage().contains("logPath=logs/op-2.log"));
        assertEquals(List.of("build-release", "publish-test"),
                submittedRequests.stream().map(RuntimeControlActionReqVO::getAction).toList());
        verify(candidateService, never()).listRestoreCandidates();
    }

    @Test
    void executeShouldFailFastWhenNoAvailableRecoverySetCandidateExists() {
        mockSuccessfulOperations();
        when(candidateService.listRestoreCandidates()).thenReturn(List.of(blockedRestoreCandidate("restore:blocked")));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.executeNightlyRelease(""));

        assertTrue(exception.getMessage().contains("selectedRecoverySetCandidateId"));
        assertEquals(List.of("build-release", "publish-test"),
                submittedRequests.stream().map(RuntimeControlActionReqVO::getAction).toList());
    }

    @Test
    void executeShouldFailFastWhenPreviousNightlyReleaseOperationIsStillRunning() {
        RuntimeControlOperationRespVO running = operation("old-op", "build-release", "running");
        running.setRequestedBy(RuntimeNightlyReleaseServiceImpl.JOB_HANDLER_NAME);
        when(operationStore.listLatest(anyInt())).thenReturn(List.of(running));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> service.executeNightlyRelease(""));

        assertTrue(exception.getMessage().contains("运行中"));
        verify(runtimeControlService, never()).executeAction(any(), eq(RuntimeNightlyReleaseServiceImpl.JOB_HANDLER_NAME));
    }

    private void mockSuccessfulOperations() {
        mockOperationsWithFailure("");
    }

    private void mockOperationsWithFailure(String failedAction) {
        when(operationStore.findById(any())).thenAnswer(invocation -> operationsById.get(invocation.getArgument(0)));
        AtomicInteger sequence = new AtomicInteger(1);
        doAnswer(invocation -> {
            RuntimeControlActionReqVO request = invocation.getArgument(0);
            submittedRequests.add(request);
            RuntimeControlOperationRespVO operation = operation("op-" + sequence.getAndIncrement(), request.getAction(),
                    failedAction.equals(request.getAction()) ? "failed" : "succeeded");
            operationsById.put(operation.getOperationId(), operation);
            return operation;
        }).when(runtimeControlService).executeAction(any(), eq(RuntimeNightlyReleaseServiceImpl.JOB_HANDLER_NAME));
    }

    private static RuntimeControlOperationRespVO operation(String operationId, String action, String status) {
        RuntimeControlOperationRespVO operation = new RuntimeControlOperationRespVO();
        operation.setOperationId(operationId);
        operation.setAction(action);
        operation.setStatus(status);
        operation.setSummary(action + " " + status);
        operation.setResultLogPath("logs/" + operationId + ".log");
        return operation;
    }

    private static RuntimeControlRestoreCandidateRespVO availableRestoreCandidate(String candidateId) {
        RuntimeControlRestoreCandidateRespVO candidate = new RuntimeControlRestoreCandidateRespVO();
        candidate.setCandidateId(candidateId);
        candidate.setStatus("AVAILABLE");
        candidate.setBackupId("20260612-010000");
        return candidate;
    }

    private static RuntimeControlRestoreCandidateRespVO blockedRestoreCandidate(String candidateId) {
        RuntimeControlRestoreCandidateRespVO candidate = availableRestoreCandidate(candidateId);
        candidate.setStatus("BLOCKED");
        candidate.setBlockedReasons(List.of("manifest 缺失"));
        return candidate;
    }
}
