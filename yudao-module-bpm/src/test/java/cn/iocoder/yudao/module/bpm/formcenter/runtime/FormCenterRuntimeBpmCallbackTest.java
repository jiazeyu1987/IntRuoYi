package cn.iocoder.yudao.module.bpm.formcenter.runtime;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.BusinessActionContextReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormBpmProcessApprovedReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormBpmTaskCompletedReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormBpmTaskCreatedReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormEffectExecutionRespVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormInstanceSubmitReqVO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.formcenter.FormActionInstanceDO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.formcenter.FormActionPolicyDO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.formcenter.FormEffectExecutionDO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.formcenter.FormTaskPermissionDO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.formcenter.FormTemplateVersionDO;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormActionInstanceMapper;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormActionPolicyMapper;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormActionSnapshotMapper;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormEffectExecutionMapper;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormTaskPermissionMapper;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormTemplateVersionMapper;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionInstance;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionPolicy;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormEffectStatus;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormInstanceStatus;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormPolicySlot;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormPolicyType;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormTaskPermissionCode;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormTemplateStatus;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormTemplateVersionRef;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectExecutor;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectResult;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormTemplateRecognizer;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.flowable.engine.TaskService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FormCenterRuntimeBpmCallbackTest extends BaseMockitoUnitTest {

    @Mock
    private FormTemplateVersionMapper templateVersionMapper;
    @Mock
    private FormActionPolicyMapper actionPolicyMapper;
    @Mock
    private FormActionInstanceMapper actionInstanceMapper;
    @Mock
    private FormActionSnapshotMapper actionSnapshotMapper;
    @Mock
    private FormTaskPermissionMapper taskPermissionMapper;
    @Mock
    private FormEffectExecutionMapper effectExecutionMapper;
    @Mock
    private FormTemplateRecognizer templateRecognizer;
    @Mock
    private BpmProcessInstanceApi processInstanceApi;
    @Mock
    private TaskService flowableTaskService;
    @Mock
    private TaskQuery taskQuery;
    @Mock
    private Task activeTask;

    @InjectMocks
    private FormCenterRuntimeServiceImpl runtimeService;

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void taskCreatedPersistsActivePermissionsForEachHandler() {
        TenantContextHolder.setTenantId(122L);
        when(actionInstanceMapper.selectByProcessInstanceId(122L, "PI-1001")).thenReturn(instance());

        FormBpmTaskCreatedReqVO reqVO = new FormBpmTaskCreatedReqVO();
        reqVO.setProcessInstanceId("PI-1001");
        reqVO.setTaskId("TASK-1");
        reqVO.setHandlerUserIds(List.of(101L, 102L));

        runtimeService.onBpmTaskCreated(reqVO);

        ArgumentCaptor<FormTaskPermissionDO> captor = ArgumentCaptor.forClass(FormTaskPermissionDO.class);
        verify(taskPermissionMapper).selectByTaskIdAndUserId(122L, 10L, "TASK-1", 101L);
        verify(taskPermissionMapper).selectByTaskIdAndUserId(122L, 10L, "TASK-1", 102L);
        verify(taskPermissionMapper, org.mockito.Mockito.times(2)).insert(captor.capture());
        assertEquals(List.of(101L, 102L), captor.getAllValues().stream().map(FormTaskPermissionDO::getUserId).toList());
        assertEquals(EnumSet.allOf(FormTaskPermissionCode.class).size(),
                JsonUtils.parseArray(captor.getAllValues().get(0).getPermissionCodesJson(), FormTaskPermissionCode.class).size());
        assertEquals(FormTaskPermissionDO.STATUS_ACTIVE, captor.getAllValues().get(0).getStatus());
    }

    @Test
    void taskCompletedRevokesOnlyCurrentTaskPermissionsAndDoesNotApplyEffect() {
        TenantContextHolder.setTenantId(122L);
        FormActionInstanceDO instance = instance();
        FormTaskPermissionDO permission = FormTaskPermissionDO.builder()
                .tenantId(122L)
                .instanceId(10L)
                .bpmProcessInstanceId("PI-1001")
                .taskId("TASK-1")
                .userId(101L)
                .permissionCodesJson("[]")
                .status(FormTaskPermissionDO.STATUS_ACTIVE)
                .build();
        when(actionInstanceMapper.selectByProcessInstanceId(122L, "PI-1001")).thenReturn(instance);
        when(taskPermissionMapper.selectActiveByTaskId(122L, 10L, "TASK-1")).thenReturn(List.of(permission));

        FormBpmTaskCompletedReqVO reqVO = new FormBpmTaskCompletedReqVO();
        reqVO.setProcessInstanceId("PI-1001");
        reqVO.setTaskId("TASK-1");

        runtimeService.onBpmTaskCompleted(reqVO);

        assertEquals(FormTaskPermissionDO.STATUS_REVOKED, permission.getStatus());
        verify(taskPermissionMapper).updateById(permission);
        verify(actionInstanceMapper, never()).updateById(any(FormActionInstanceDO.class));
        verifyNoInteractions(effectExecutionMapper);
    }

    @Test
    void processApprovedAppliesBusinessEffectAfterRevokingActivePermissions() {
        TenantContextHolder.setTenantId(122L);
        FormActionInstanceDO instance = instance();
        FormTaskPermissionDO permission = FormTaskPermissionDO.builder()
                .tenantId(122L)
                .instanceId(10L)
                .bpmProcessInstanceId("PI-1001")
                .taskId("TASK-1")
                .userId(101L)
                .permissionCodesJson("[]")
                .status(FormTaskPermissionDO.STATUS_ACTIVE)
                .build();
        ReflectionTestUtils.setField(runtimeService, "effectExecutors",
                List.of(new FixedEffectExecutor("DCC_UPLOAD", FormBusinessEffectResult.success("FILE-1001"))));
        when(actionInstanceMapper.selectByProcessInstanceId(122L, "PI-1001")).thenReturn(instance);
        when(taskPermissionMapper.selectActiveByProcessInstanceId(122L, "PI-1001")).thenReturn(List.of(permission));
        when(actionPolicyMapper.selectById(20L)).thenReturn(policy());
        mockLatestTemplate();

        FormBpmProcessApprovedReqVO reqVO = new FormBpmProcessApprovedReqVO();
        reqVO.setProcessInstanceId("PI-1001");
        FormEffectExecutionRespVO response = runtimeService.onBpmProcessApproved(reqVO);

        assertEquals(FormTaskPermissionDO.STATUS_REVOKED, permission.getStatus());
        assertEquals(FormEffectStatus.APPLIED.name(), response.getStatus());
        assertEquals("FILE-1001", response.getResultRef());
        assertEquals(FormInstanceStatus.EFFECTIVE.name(), instance.getStatus());
        ArgumentCaptor<FormEffectExecutionDO> executionCaptor = ArgumentCaptor.forClass(FormEffectExecutionDO.class);
        verify(effectExecutionMapper).insert(executionCaptor.capture());
        assertEquals(FormEffectStatus.APPLIED.name(), executionCaptor.getValue().getStatus());
        assertEquals("FILE-1001", executionCaptor.getValue().getResultRef());
    }

    @Test
    void processApprovedPersistsPendingRecordWhenEffectExecutorFails() {
        TenantContextHolder.setTenantId(122L);
        FormActionInstanceDO instance = instance();
        ReflectionTestUtils.setField(runtimeService, "effectExecutors",
                List.of(new FixedEffectExecutor("DCC_UPLOAD", FormBusinessEffectResult.failure("downstream locked"))));
        when(actionInstanceMapper.selectByProcessInstanceId(122L, "PI-1001")).thenReturn(instance);
        when(actionPolicyMapper.selectById(20L)).thenReturn(policy());
        mockLatestTemplate();

        FormBpmProcessApprovedReqVO reqVO = new FormBpmProcessApprovedReqVO();
        reqVO.setProcessInstanceId("PI-1001");
        FormEffectExecutionRespVO response = runtimeService.onBpmProcessApproved(reqVO);

        assertEquals(FormEffectStatus.FAILED_PENDING.name(), response.getStatus());
        assertEquals("downstream locked", response.getFailureReason());
        assertEquals(FormInstanceStatus.EFFECT_FAILED_PENDING.name(), instance.getStatus());
        ArgumentCaptor<FormEffectExecutionDO> executionCaptor = ArgumentCaptor.forClass(FormEffectExecutionDO.class);
        verify(effectExecutionMapper).insert(executionCaptor.capture());
        assertEquals(FormEffectStatus.FAILED_PENDING.name(), executionCaptor.getValue().getStatus());
        assertEquals("downstream locked", executionCaptor.getValue().getFailureReason());
    }

    @Test
    void submitInstancePersistsFirstActiveTaskPermissionsAfterBpmStartsSynchronously() {
        TenantContextHolder.setTenantId(122L);
        FormActionInstanceDO instance = instance();
        instance.setStatus(FormInstanceStatus.DRAFT.name());
        when(actionInstanceMapper.selectById(10L)).thenReturn(instance);
        when(actionInstanceMapper.selectByProcessInstanceId(122L, "PI-1001")).thenReturn(instance);
        when(actionPolicyMapper.selectById(20L)).thenReturn(policy());
        when(processInstanceApi.createProcessInstance(any(), any())).thenReturn("PI-1001");
        when(flowableTaskService.createTaskQuery()).thenReturn(taskQuery);
        when(taskQuery.processInstanceId("PI-1001")).thenReturn(taskQuery);
        when(taskQuery.active()).thenReturn(taskQuery);
        when(taskQuery.list()).thenReturn(List.of(activeTask));
        when(activeTask.getId()).thenReturn("TASK-1");
        when(activeTask.getAssignee()).thenReturn("101");
        when(actionSnapshotMapper.selectCountByInstanceId(122L, 10L)).thenReturn(0L);

        FormInstanceSubmitReqVO reqVO = new FormInstanceSubmitReqVO();
        reqVO.setFormData(Map.of("reason", "upload"));

        runtimeService.submitInstance(10L, reqVO, 100L);

        ArgumentCaptor<FormTaskPermissionDO> captor = ArgumentCaptor.forClass(FormTaskPermissionDO.class);
        verify(taskPermissionMapper).selectByTaskIdAndUserId(122L, 10L, "TASK-1", 101L);
        verify(taskPermissionMapper).insert(captor.capture());
        assertEquals(FormTaskPermissionDO.STATUS_ACTIVE, captor.getValue().getStatus());
        assertEquals("PI-1001", captor.getValue().getBpmProcessInstanceId());
        assertEquals("TASK-1", captor.getValue().getTaskId());
        assertEquals(101L, captor.getValue().getUserId());
    }

    private FormActionInstanceDO instance() {
        BusinessActionContextReqVO context = new BusinessActionContextReqVO();
        context.setTenantId(122L);
        context.setDataDomain("DCC");
        context.setSystemCode("DCC");
        context.setObjectType("CONTROLLED_FILE");
        context.setObjectId("FILE-1001");
        context.setObjectVersion("V1");
        context.setActionCode("UPLOAD");
        context.setObjectState("DRAFT");
        return FormActionInstanceDO.builder()
                .id(10L)
                .tenantId(122L)
                .instanceCode("FCI-1001")
                .policyId(20L)
                .applicantUserId(100L)
                .status(FormInstanceStatus.IN_APPROVAL.name())
                .bpmProcessInstanceId("PI-1001")
                .idempotencyKey("IDEM-1001")
                .businessContextJson(JsonUtils.toJsonString(context))
                .formDataJson("{\"reason\":\"upload\"}")
                .build();
    }

    private FormActionPolicyDO policy() {
        return FormActionPolicyDO.builder()
                .id(20L)
                .tenantId(122L)
                .dataDomain("DCC")
                .systemCode("DCC")
                .objectType("CONTROLLED_FILE")
                .actionCode("UPLOAD")
                .objectState("DRAFT")
                .policyType(FormPolicyType.REQUIRED.name())
                .bpmProcessKey("form-change-approval")
                .effectExecutorCode("DCC_UPLOAD")
                .status(FormActionPolicy.STATUS_PUBLISHED)
                .slotsJson(JsonUtils.toJsonString(List.of(FormPolicySlot.required("change-request",
                        FormTemplateVersionRef.of(1001L, "200", "V1", "Change Form")))))
                .build();
    }

    private void mockLatestTemplate() {
        when(templateVersionMapper.selectLatestPublishedByTemplateId(122L, 200L))
                .thenReturn(FormTemplateVersionDO.builder()
                        .id(1001L)
                        .templateId(200L)
                        .tenantId(122L)
                        .templateName("Change Form")
                        .versionNo("V1")
                        .status(FormTemplateStatus.PUBLISHED.name())
                        .build());
    }

    private static final class FixedEffectExecutor implements FormBusinessEffectExecutor {

        private final String executorCode;
        private final FormBusinessEffectResult result;

        private FixedEffectExecutor(String executorCode, FormBusinessEffectResult result) {
            this.executorCode = executorCode;
            this.result = result;
        }

        @Override
        public String getExecutorCode() {
            return executorCode;
        }

        @Override
        public FormBusinessEffectResult execute(FormActionInstance instance, String idempotencyKey) {
            return result;
        }
    }
}
