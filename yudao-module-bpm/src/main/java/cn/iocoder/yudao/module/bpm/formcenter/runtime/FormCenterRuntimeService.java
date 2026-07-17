package cn.iocoder.yudao.module.bpm.formcenter.runtime;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.*;

public interface FormCenterRuntimeService {

    PageResult<FormCenterTemplateRespVO> getTemplatePool(FormCenterTemplatePoolPageReqVO reqVO);

    PageResult<FormPolicyRespVO> getPolicyPage(FormPolicyPageReqVO reqVO);

    FormCenterTemplateImportRespVO importDoc(FormCenterTemplateImportReqVO reqVO);

    FormPolicyRespVO savePolicy(FormPolicySaveReqVO reqVO);

    void publishPolicy(Long policyId);

    void saveJimuSchema(Long templateId, String versionNo, FormCenterTemplateJimuSchemaReqVO reqVO);

    void publishTemplate(Long templateId, String versionNo);

    void disableTemplate(Long templateId, String versionNo);

    void obsoleteTemplate(Long templateId, String versionNo);

    byte[] getTemplateSourceFile(Long templateId, String versionNo);

    FormActionResolutionRespVO resolveAction(BusinessActionContextReqVO reqVO);

    FormInstanceRespVO createInstance(FormInstanceCreateReqVO reqVO, Long userId);

    void saveDraft(Long instanceId, FormInstanceDraftReqVO reqVO, Long userId);

    void submitInstance(Long instanceId, FormInstanceSubmitReqVO reqVO, Long userId);

    void reworkSubmitInstance(Long instanceId, FormInstanceSubmitReqVO reqVO, Long userId);

    void abandonInstance(Long instanceId, Long userId);

}
