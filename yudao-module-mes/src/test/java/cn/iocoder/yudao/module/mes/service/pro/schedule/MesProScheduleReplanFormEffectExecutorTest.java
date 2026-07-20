package cn.iocoder.yudao.module.mes.service.pro.schedule;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.bpm.formcenter.model.BusinessActionContext;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionInstance;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionPolicy;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionResolution;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormControlledActionApprovalOutcome;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormPolicyType;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectPrecheck;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.MesProAutoScheduleApplyRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.MesProAutoScheduleReplanReqVO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MesProScheduleReplanFormEffectExecutorTest extends BaseMockitoUnitTest {

    @Mock
    private MesProAutoScheduleService autoScheduleService;

    @InjectMocks
    private MesProScheduleReplanFormEffectExecutor executor;

    @Test
    void lifecyclePreflightValidatesScheduleReplanScopeBeforeBpmStarts() {
        FormActionInstance instance = replanInstance();

        FormBusinessEffectPrecheck precheck = executor.preflight(instance);

        assertTrue(precheck.isPassed());
        verify(autoScheduleService, never()).replanApplyAfterApproval(any());
    }

    @Test
    void lifecyclePreflightRejectsWrongContextAndMismatchedScope() {
        FormActionInstance wrongContext = instance("MES", "SCHEDULE_ORDER", "REPLAN", "READY");

        FormBusinessEffectPrecheck wrongContextResult = executor.preflight(wrongContext);

        assertFalse(wrongContextResult.isPassed());
        assertEquals("MES_SCHEDULE_REPLAN lifecycle adapter only accepts MES SCHEDULE_REPLAN_SCOPE REPLAN actions",
                wrongContextResult.getFailureReason());

        FormActionInstance mismatchedScope = replanInstance();
        mismatchedScope.setFormData(formData(List.of(501L, 503L)));

        FormBusinessEffectPrecheck mismatchResult = executor.preflight(mismatchedScope);

        assertFalse(mismatchResult.isPassed());
        assertEquals("SCHEDULE_REPLAN_SCOPE objectId must match sorted scheduleOrderIds", mismatchResult.getFailureReason());
        verify(autoScheduleService, never()).replanApplyAfterApproval(any());
    }

    @Test
    void executeScheduleReplanAppliesExistingDomainServiceAfterApprovalOnly() {
        FormActionInstance instance = replanInstance();
        MesProAutoScheduleApplyRespVO applyResp = new MesProAutoScheduleApplyRespVO();
        applyResp.setApplied(Boolean.TRUE);
        when(autoScheduleService.replanApplyAfterApproval(any())).thenReturn(applyResp);

        FormBusinessEffectResult result = executor.execute(instance, "IDEM-SCHEDULE-REPLAN-1");

        assertTrue(result.isSuccess());
        assertEquals("501,502", result.getResultRef());
        ArgumentCaptor<MesProAutoScheduleReplanReqVO> reqCaptor =
                ArgumentCaptor.forClass(MesProAutoScheduleReplanReqVO.class);
        verify(autoScheduleService).replanApplyAfterApproval(reqCaptor.capture());
        assertEquals(List.of(501L, 502L), reqCaptor.getValue().getScheduleOrderIds());
        assertEquals(LocalDateTime.of(2026, 5, 14, 8, 0), reqCaptor.getValue().getStartTime());
        assertEquals("PLANNED", reqCaptor.getValue().getRuntimeCapacityBasis());
        assertEquals("token-501-502", reqCaptor.getValue().getCalendarContextToken());
        assertEquals("业务原因：手动重排", reqCaptor.getValue().getReason());
    }

    @Test
    void executeScheduleReplanDomainFailureBecomesQueryableEffectFailure() {
        doThrow(new IllegalStateException("replan apply failed"))
                .when(autoScheduleService).replanApplyAfterApproval(any());

        FormBusinessEffectResult result = executor.execute(replanInstance(), "IDEM-SCHEDULE-REPLAN-1");

        assertFalse(result.isSuccess());
        assertEquals("replan apply failed", result.getFailureReason());
    }

    @Test
    void pendingClosureRejectedOrWithdrawnDoesNotApplyReplan() {
        executor.onPendingApprovalClosed(replanInstance(), FormControlledActionApprovalOutcome.REJECTED, "reject");

        verify(autoScheduleService, never()).replanApplyAfterApproval(any());
    }

    private FormActionInstance replanInstance() {
        FormActionInstance instance = instance("MES", "SCHEDULE_REPLAN_SCOPE", "REPLAN", "READY");
        instance.setFormData(formData(List.of(501L, 502L)));
        return instance;
    }

    private FormActionInstance instance(String systemCode, String objectType, String actionCode, String objectState) {
        FormActionPolicy policy = FormActionPolicy.builder()
                .policyId(51L)
                .tenantId(122L)
                .dataDomain(systemCode)
                .systemCode(systemCode)
                .objectType(objectType)
                .actionCode(actionCode)
                .objectState(objectState)
                .policyType(FormPolicyType.REQUIRED)
                .bpmProcessKey("mes-schedule-replan-approval-v1")
                .effectExecutorCode("MES_SCHEDULE_REPLAN")
                .status(FormActionPolicy.STATUS_PUBLISHED)
                .build();
        return new FormActionInstance("FCI-SCHEDULE-REPLAN-1", FormActionResolution.from(policy),
                BusinessActionContext.builder()
                        .tenantId(122L)
                        .dataDomain(systemCode)
                        .systemCode(systemCode)
                        .objectType(objectType)
                        .objectId("501,502")
                        .objectVersion("scope-v1")
                        .actionCode(actionCode)
                        .objectState(objectState)
                        .reason("业务原因：手动重排")
                        .build(),
                99L, "IDEM-SCHEDULE-REPLAN-1");
    }

    private Map<String, Object> formData(List<Long> scheduleOrderIds) {
        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("scheduleOrderIds", scheduleOrderIds);
        formData.put("startTime", "2026-05-14T08:00:00");
        formData.put("runtimeCapacityBasis", "PLANNED");
        formData.put("preserveManualLockedTasks", true);
        formData.put("calendarContextToken", "token-501-502");
        formData.put("reason", "业务原因：手动重排");
        return formData;
    }
}
