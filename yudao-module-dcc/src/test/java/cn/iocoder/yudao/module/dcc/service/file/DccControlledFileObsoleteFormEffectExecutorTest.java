package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.bpm.formcenter.model.BusinessActionContext;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionInstance;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionPolicy;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionResolution;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormPolicyType;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectResult;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileObsoleteReqVO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class DccControlledFileObsoleteFormEffectExecutorTest extends BaseMockitoUnitTest {

    @Mock
    private DccControlledFileObsoleteService obsoleteService;

    @InjectMocks
    private DccControlledFileObsoleteFormEffectExecutor executor;

    @Test
    void executeDccObsolete_appliesApprovedFormThroughDomainService() {
        FormActionInstance instance = dccObsoleteInstance();
        instance.setFormData(Map.of("reason", "Obsolete by form approval"));

        FormBusinessEffectResult result = executor.execute(instance, "IDEM-OBS-1");

        assertTrue(result.isSuccess());
        assertEquals("900", result.getResultRef());
        ArgumentCaptor<DccControlledFileObsoleteReqVO> reqCaptor =
                ArgumentCaptor.forClass(DccControlledFileObsoleteReqVO.class);
        verify(obsoleteService).obsoleteControlledFileFromApprovedForm(eq(99L), eq(900L), reqCaptor.capture(),
                eq("IDEM-OBS-1"));
        assertEquals("Obsolete by form approval", reqCaptor.getValue().getReason());
    }

    @Test
    void executeDccObsolete_wrongBusinessContextFailsBeforeDomainService() {
        FormActionInstance instance = instance("DCC", "CONTROLLED_FILE", "UPLOAD", "DCC_OBSOLETE");

        FormBusinessEffectResult result = executor.execute(instance, "IDEM-OBS-2");

        assertFalse(result.isSuccess());
        assertEquals("DCC_OBSOLETE executor only accepts DCC CONTROLLED_FILE OBSOLETE actions",
                result.getFailureReason());
        verify(obsoleteService, never()).obsoleteControlledFileFromApprovedForm(any(), any(), any(), any());
    }

    private FormActionInstance dccObsoleteInstance() {
        return instance("DCC", "CONTROLLED_FILE", "OBSOLETE", "DCC_OBSOLETE");
    }

    private FormActionInstance instance(String systemCode, String objectType, String actionCode, String executorCode) {
        FormActionPolicy policy = FormActionPolicy.builder()
                .policyId(30L)
                .tenantId(122L)
                .dataDomain(systemCode)
                .systemCode(systemCode)
                .objectType(objectType)
                .actionCode(actionCode)
                .objectState("ACTIVE")
                .policyType(FormPolicyType.REQUIRED)
                .bpmProcessKey("dcc-obsolete-approval")
                .effectExecutorCode(executorCode)
                .status(FormActionPolicy.STATUS_PUBLISHED)
                .build();
        return new FormActionInstance("FCI-OBS-1", FormActionResolution.from(policy),
                BusinessActionContext.builder()
                        .tenantId(122L)
                        .dataDomain(systemCode)
                        .systemCode(systemCode)
                        .objectType(objectType)
                        .objectId("900")
                        .objectVersion("V1.0")
                        .actionCode(actionCode)
                        .objectState("ACTIVE")
                        .reason("Obsolete from context")
                        .build(),
                99L, "IDEM-OBS-1");
    }
}
