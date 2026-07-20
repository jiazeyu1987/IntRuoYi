package cn.iocoder.yudao.module.bpm.formcenter.service;

import cn.iocoder.yudao.module.bpm.formcenter.model.BusinessActionContext;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionInstance;

import java.util.Map;

public interface FormControlledActionLifecycleAdapter {

    boolean supports(BusinessActionContext context);

    void preflight(BusinessActionContext context, Long applicantUserId, Map<String, Object> formData);

    void openPending(FormActionInstance instance);

    void closePending(FormActionInstance instance, FormControlledActionCloseReason reason);

}
