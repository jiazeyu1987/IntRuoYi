package cn.iocoder.yudao.module.mes.service.pro.schedule;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.BusinessActionContextReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormInstanceCreateReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormInstanceRespVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormInstanceSubmitReqVO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.formcenter.FormActionInstanceDO;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormActionInstanceMapper;
import cn.iocoder.yudao.module.bpm.formcenter.runtime.FormCenterRuntimeService;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.MesProAutoScheduleReplanReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.service.pro.schedule.component.ScheduleApplyGuard;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_AUTO_SCHEDULE_REPLAN_SCOPE_LOCKED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MesProScheduleReplanApprovalSubmitServiceTest extends BaseMockitoUnitTest {

    @Mock
    private FormCenterRuntimeService formCenterRuntimeService;
    @Mock
    private ScheduleApplyGuard scheduleApplyGuard;
    @Mock
    private FormActionInstanceMapper formActionInstanceMapper;
    @Mock
    private MesProTaskMapper taskMapper;

    @InjectMocks
    private MesProAutoScheduleServiceImpl autoScheduleService;

    @Test
    void replanSubmitApproval_submitsFormCenterActionWithoutApplyingScheduleEffect() {
        MesProAutoScheduleReplanReqVO reqVO = buildReq(List.of(502L, 501L));
        FormInstanceRespVO draft = new FormInstanceRespVO();
        draft.setId(9001L);
        draft.setStatus("DRAFT");
        FormInstanceRespVO submitted = new FormInstanceRespVO();
        submitted.setId(9001L);
        submitted.setStatus("IN_APPROVAL");
        submitted.setBpmProcessInstanceId("mes-replan-process-9001");
        when(formActionInstanceMapper.selectList(any())).thenReturn(List.of());
        when(formCenterRuntimeService.createInstance(any(FormInstanceCreateReqVO.class), eq(99L)))
                .thenReturn(draft);
        when(formCenterRuntimeService.submitInstance(eq(9001L), any(FormInstanceSubmitReqVO.class), eq(99L)))
                .thenReturn(submitted);

        FormInstanceRespVO result;
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            result = autoScheduleService.replanSubmitApproval(reqVO);
        }

        assertEquals("IN_APPROVAL", result.getStatus());
        assertEquals("mes-replan-process-9001", result.getBpmProcessInstanceId());
        verify(scheduleApplyGuard).validateCalendarContextTokenProvided("token-501-502");
        ArgumentCaptor<FormInstanceCreateReqVO> createCaptor = ArgumentCaptor.forClass(FormInstanceCreateReqVO.class);
        verify(formCenterRuntimeService).createInstance(createCaptor.capture(), eq(99L));
        BusinessActionContextReqVO context = createCaptor.getValue().getContext();
        assertEquals("MES", context.getDataDomain());
        assertEquals("MES", context.getSystemCode());
        assertEquals("SCHEDULE_REPLAN_SCOPE", context.getObjectType());
        assertEquals("501,502", context.getObjectId());
        assertEquals("scope-v1", context.getObjectVersion());
        assertEquals("REPLAN", context.getActionCode());
        assertEquals("READY", context.getObjectState());
        assertEquals("业务原因：手动重排", context.getReason());
        assertEquals("MES-REPLAN-501-502", createCaptor.getValue().getIdempotencyKey());
        assertEquals(List.of(501L, 502L), createCaptor.getValue().getFormData().get("scheduleOrderIds"));
        assertEquals("2026-05-14T08:00", createCaptor.getValue().getFormData().get("startTime"));
        assertEquals("PLANNED", createCaptor.getValue().getFormData().get("runtimeCapacityBasis"));
        assertEquals(Boolean.TRUE, createCaptor.getValue().getFormData().get("preserveManualLockedTasks"));
        assertEquals("token-501-502", createCaptor.getValue().getFormData().get("calendarContextToken"));
        assertEquals("业务原因：手动重排", createCaptor.getValue().getFormData().get("reason"));

        ArgumentCaptor<FormInstanceSubmitReqVO> submitCaptor = ArgumentCaptor.forClass(FormInstanceSubmitReqVO.class);
        verify(formCenterRuntimeService).submitInstance(eq(9001L), submitCaptor.capture(), eq(99L));
        assertEquals(createCaptor.getValue().getFormData(), submitCaptor.getValue().getFormData());
        assertEquals(Map.of("SCHEDULE_REPLAN_REVIEW", List.of(914518L)),
                submitCaptor.getValue().getStartUserSelectAssignees());
        verify(taskMapper, never()).insert(any(MesProTaskDO.class));
    }

    @Test
    void replanSubmitApproval_overlappingActiveScopeFailsBeforeBpmStart() {
        when(formActionInstanceMapper.selectList(any())).thenReturn(List.of(activeInstance("501,502")));
        MesProAutoScheduleReplanReqVO reqVO = buildReq(List.of(502L, 503L));

        assertServiceException(() -> autoScheduleService.replanSubmitApproval(reqVO),
                PRO_AUTO_SCHEDULE_REPLAN_SCOPE_LOCKED, "502 / FCI-M5-REPLAN-1");

        verify(formCenterRuntimeService, never()).createInstance(any(), any());
        verify(formCenterRuntimeService, never()).submitInstance(any(), any(), any());
        verify(taskMapper, never()).insert(any(MesProTaskDO.class));
    }

    @Test
    void replanSubmitApproval_unrelatedActiveScopeAllowsRequest() {
        MesProAutoScheduleReplanReqVO reqVO = buildReq(List.of(601L, 602L));
        FormInstanceRespVO draft = new FormInstanceRespVO();
        draft.setId(9002L);
        FormInstanceRespVO submitted = new FormInstanceRespVO();
        submitted.setId(9002L);
        submitted.setStatus("IN_APPROVAL");
        when(formActionInstanceMapper.selectList(any())).thenReturn(List.of(activeInstance("501,502")));
        when(formCenterRuntimeService.createInstance(any(FormInstanceCreateReqVO.class), eq(99L))).thenReturn(draft);
        when(formCenterRuntimeService.submitInstance(eq(9002L), any(FormInstanceSubmitReqVO.class), eq(99L)))
                .thenReturn(submitted);

        FormInstanceRespVO result;
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(99L);
            result = autoScheduleService.replanSubmitApproval(reqVO);
        }

        assertEquals("IN_APPROVAL", result.getStatus());
        verify(formCenterRuntimeService).createInstance(any(FormInstanceCreateReqVO.class), eq(99L));
    }

    private MesProAutoScheduleReplanReqVO buildReq(List<Long> scheduleOrderIds) {
        MesProAutoScheduleReplanReqVO reqVO = new MesProAutoScheduleReplanReqVO();
        reqVO.setScheduleOrderIds(scheduleOrderIds);
        reqVO.setStartTime(LocalDateTime.of(2026, 5, 14, 8, 0));
        reqVO.setRuntimeCapacityBasis("PLANNED");
        reqVO.setPreserveManualLockedTasks(Boolean.TRUE);
        reqVO.setCalendarContextToken("token-501-502");
        reqVO.setReason("业务原因：手动重排");
        reqVO.setIdempotencyKey("MES-REPLAN-501-502");
        reqVO.setStartUserSelectAssignees(Map.of("SCHEDULE_REPLAN_REVIEW", List.of(914518L)));
        return reqVO;
    }

    private FormActionInstanceDO activeInstance(String objectId) {
        return FormActionInstanceDO.builder()
                .id(41L)
                .tenantId(122L)
                .instanceCode("FCI-M5-REPLAN-1")
                .status("IN_APPROVAL")
                .dataDomain("MES")
                .systemCode("MES")
                .objectType("SCHEDULE_REPLAN_SCOPE")
                .objectId(objectId)
                .objectVersion("scope-v1")
                .actionCode("REPLAN")
                .objectState("READY")
                .build();
    }
}
