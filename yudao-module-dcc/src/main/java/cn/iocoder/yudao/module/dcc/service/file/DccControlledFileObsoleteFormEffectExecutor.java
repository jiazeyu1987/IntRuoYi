package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.module.bpm.formcenter.model.BusinessActionContext;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionInstance;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectExecutor;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectResult;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileObsoleteReqVO;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class DccControlledFileObsoleteFormEffectExecutor implements FormBusinessEffectExecutor {

    public static final String EXECUTOR_CODE = "DCC_OBSOLETE";

    private final DccControlledFileObsoleteService obsoleteService;

    public DccControlledFileObsoleteFormEffectExecutor(DccControlledFileObsoleteService obsoleteService) {
        this.obsoleteService = obsoleteService;
    }

    @Override
    public String getExecutorCode() {
        return EXECUTOR_CODE;
    }

    @Override
    public FormBusinessEffectResult execute(FormActionInstance instance, String idempotencyKey) {
        BusinessActionContext context = instance.getBusinessContext();
        if (!isDccObsolete(context)) {
            return FormBusinessEffectResult.failure("DCC_OBSOLETE executor only accepts DCC CONTROLLED_FILE OBSOLETE actions");
        }
        try {
            Long controlledFileId = Long.valueOf(context.getObjectId());
            DccControlledFileObsoleteReqVO reqVO = new DccControlledFileObsoleteReqVO();
            reqVO.setReason(resolveReason(instance.getFormData(), context));
            obsoleteService.obsoleteControlledFileFromApprovedForm(instance.getApplicantUserId(), controlledFileId, reqVO,
                    idempotencyKey);
            return FormBusinessEffectResult.success(String.valueOf(controlledFileId));
        } catch (RuntimeException ex) {
            return FormBusinessEffectResult.failure(ex.getMessage());
        }
    }

    private boolean isDccObsolete(BusinessActionContext context) {
        return context != null
                && DccControlledFileFormActionPendingService.SYSTEM_CODE.equals(context.getSystemCode())
                && DccControlledFileFormActionPendingService.OBJECT_TYPE_CONTROLLED_FILE.equals(context.getObjectType())
                && DccControlledFileFormActionPendingService.ACTION_OBSOLETE.equals(context.getActionCode());
    }

    private String resolveReason(Map<String, Object> formData, BusinessActionContext context) {
        Object formReason = formData == null ? null : formData.get("reason");
        if (formReason != null && !String.valueOf(formReason).isBlank()) {
            return String.valueOf(formReason);
        }
        return context.getReason();
    }

}
