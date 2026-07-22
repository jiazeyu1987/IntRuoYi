package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.bpm.formcenter.model.BusinessActionContext;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionInstance;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormControlledActionApprovalOutcome;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectExecutor;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectPrecheck;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectResult;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormControlledActionLifecycleAdapter;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrRecordChangeRequestReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrRecordChangeRespVO;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class MesProEdhrBatchVoidFormEffectExecutor
        implements FormBusinessEffectExecutor, FormControlledActionLifecycleAdapter {

    public static final String EXECUTOR_CODE = "EDHR_BATCH_VOID";
    private static final String LIFECYCLE_CONTEXT_ERROR =
            "EDHR_BATCH_VOID lifecycle adapter only accepts MES EDHR_BATCH_EXECUTION VOID actions";

    private final MesProEdhrRecordChangeService recordChangeService;

    public MesProEdhrBatchVoidFormEffectExecutor(MesProEdhrRecordChangeService recordChangeService) {
        this.recordChangeService = recordChangeService;
    }

    @Override
    public String getExecutorCode() {
        return EXECUTOR_CODE;
    }

    @Override
    public FormBusinessEffectResult execute(FormActionInstance instance, String idempotencyKey) {
        if (!supports(instance)) {
            return FormBusinessEffectResult.failure(
                    "EDHR_BATCH_VOID executor only accepts MES EDHR_BATCH_EXECUTION VOID actions");
        }
        try {
            EdhrRecordChangeRespVO event;
            if (instance.getBpmBinding() == null || StrUtil.isBlank(instance.getBpmBinding().getProcessInstanceId())) {
                event = recordChangeService.executeDirectPlatformVoidBatchExecution(toRequest(instance),
                        instance.getApplicantUserId());
            } else {
                event = recordChangeService.handleVoidBatchExecutionApprovalCallback(requiredProcessInstanceId(instance),
                        null, "APPROVED", null, instance.getApplicantUserId());
            }
            if (event == null || event.getId() == null) {
                throw new IllegalStateException("Missing eDHR batch void domain event id");
            }
            return FormBusinessEffectResult.success(String.valueOf(event.getId()));
        } catch (RuntimeException ex) {
            return FormBusinessEffectResult.failure(ex.getMessage());
        }
    }

    @Override
    public boolean supports(FormActionInstance instance) {
        BusinessActionContext context = instance == null ? null : instance.getBusinessContext();
        return context != null
                && "MES".equals(context.getSystemCode())
                && "EDHR_BATCH_EXECUTION".equals(context.getObjectType())
                && "VOID".equals(context.getActionCode())
                && "CLOSED".equals(context.getObjectState());
    }

    @Override
    public FormBusinessEffectPrecheck preflight(FormActionInstance instance) {
        if (!supports(instance)) {
            return FormBusinessEffectPrecheck.fail(LIFECYCLE_CONTEXT_ERROR);
        }
        try {
            recordChangeService.precheckPlatformVoidBatchExecution(toRequest(instance));
            return FormBusinessEffectPrecheck.pass();
        } catch (RuntimeException ex) {
            return FormBusinessEffectPrecheck.fail(ex.getMessage());
        }
    }

    @Override
    public void onPendingApprovalStarted(FormActionInstance instance) {
        if (!supports(instance)) {
            throw new IllegalArgumentException(LIFECYCLE_CONTEXT_ERROR);
        }
        recordChangeService.requestPlatformVoidBatchExecution(toRequest(instance), requiredProcessInstanceId(instance));
    }

    @Override
    public void onPendingApprovalClosed(FormActionInstance instance, FormControlledActionApprovalOutcome outcome,
            String reason) {
        if (outcome == null) {
            throw new IllegalArgumentException("EDHR_BATCH_VOID lifecycle outcome is required");
        }
        if (!supports(instance)) {
            throw new IllegalArgumentException(LIFECYCLE_CONTEXT_ERROR);
        }
        if (outcome == FormControlledActionApprovalOutcome.REJECTED) {
            String rejectReason = StrUtil.blankToDefault(reason, StrUtil.blankToDefault(
                    optionalString(instance.getFormData(), "comment"), requiredString(instance.getFormData(), "reasonText")));
            recordChangeService.handleVoidBatchExecutionApprovalCallback(requiredProcessInstanceId(instance),
                    null, "REJECTED", rejectReason, instance.getApplicantUserId());
            return;
        }
        if (outcome == FormControlledActionApprovalOutcome.CANCELLED) {
            recordChangeService.handleVoidBatchExecutionApprovalCallback(requiredProcessInstanceId(instance),
                    null, "CANCELLED",
                    requiredCloseReason(reason, "Missing eDHR batch void cancellation reason"),
                    instance.getApplicantUserId());
        }
    }

    private EdhrRecordChangeRequestReqVO toRequest(FormActionInstance instance) {
        return new EdhrRecordChangeRequestReqVO()
                .setBatchExecutionId(requiredBatchExecutionId(instance))
                .setReasonCategory(requiredString(instance.getFormData(), "reasonCategory"))
                .setReasonText(requiredString(instance.getFormData(), "reasonText"))
                .setPassword(requiredString(instance.getFormData(), "password"))
                .setComment(optionalString(instance.getFormData(), "comment"));
    }

    private Long requiredBatchExecutionId(FormActionInstance instance) {
        Long contextBatchExecutionId = Long.valueOf(requiredObjectId(instance));
        Long formBatchExecutionId = requiredLong(instance.getFormData(), "batchExecutionId");
        if (!contextBatchExecutionId.equals(formBatchExecutionId)) {
            throw new IllegalArgumentException("EDHR batch void batchExecutionId must match context objectId");
        }
        return contextBatchExecutionId;
    }

    private Long requiredLong(Map<String, Object> formData, String key) {
        Object value = formData == null ? null : formData.get(key);
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException("Missing eDHR batch void form field: " + key);
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.valueOf(String.valueOf(value));
    }

    private String requiredString(Map<String, Object> formData, String key) {
        Object value = formData == null ? null : formData.get(key);
        String text = value == null ? null : String.valueOf(value);
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Missing eDHR batch void form field: " + key);
        }
        return text;
    }

    private String optionalString(Map<String, Object> formData, String key) {
        Object value = formData == null ? null : formData.get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value);
        return text.isBlank() ? null : text;
    }

    private String requiredCloseReason(String reason, String message) {
        String text = StrUtil.trimToNull(reason);
        if (text == null) {
            throw new IllegalArgumentException(message);
        }
        return text;
    }

    private String requiredObjectId(FormActionInstance instance) {
        String objectId = instance.getBusinessContext() == null ? null : instance.getBusinessContext().getObjectId();
        if (StrUtil.isBlank(objectId)) {
            throw new IllegalArgumentException("Missing eDHR batch void objectId");
        }
        return objectId;
    }

    private String requiredProcessInstanceId(FormActionInstance instance) {
        if (instance.getBpmBinding() == null || StrUtil.isBlank(instance.getBpmBinding().getProcessInstanceId())) {
            throw new IllegalArgumentException("Missing eDHR batch void BPM processInstanceId");
        }
        return instance.getBpmBinding().getProcessInstanceId();
    }
}
