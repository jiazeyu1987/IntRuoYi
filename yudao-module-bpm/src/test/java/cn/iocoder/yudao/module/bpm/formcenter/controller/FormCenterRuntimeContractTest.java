package cn.iocoder.yudao.module.bpm.formcenter.controller;

import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.FormCenterController;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.BusinessActionContextReqVO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormCenterTemplateImportReqVO;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormCenterErrorCode;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormCenterException;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FormCenterRuntimeContractTest {

    @Test
    void controllerRoutesAndPermissionsMatchFrontendContract() throws Exception {
        assertArrayEquals(new String[]{"/form-center"},
                FormCenterController.class.getAnnotation(RequestMapping.class).value());

        Method templatePool = FormCenterController.class.getDeclaredMethod("getTemplatePool",
                cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormCenterTemplatePoolPageReqVO.class);
        assertArrayEquals(new String[]{"/template-pool"}, templatePool.getAnnotation(GetMapping.class).value());
        assertEquals("@ss.hasPermission('form:template:query')",
                templatePool.getAnnotation(PreAuthorize.class).value());

        Method importDoc = FormCenterController.class.getDeclaredMethod("importDoc", FormCenterTemplateImportReqVO.class);
        assertArrayEquals(new String[]{"/templates/import-doc"}, importDoc.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('form:template:create')",
                importDoc.getAnnotation(PreAuthorize.class).value());

        Method resolve = FormCenterController.class.getDeclaredMethod("resolveAction",
                cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.BusinessActionContextReqVO.class);
        assertArrayEquals(new String[]{"/actions/resolve"}, resolve.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('form:instance:create')",
                resolve.getAnnotation(PreAuthorize.class).value());

        Method saveJimuSchema = FormCenterController.class.getDeclaredMethod("saveJimuSchema", Long.class,
                String.class, cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormCenterTemplateJimuSchemaReqVO.class);
        assertArrayEquals(new String[]{"/templates/{templateId}/versions/{versionNo}/jimu-schema"},
                saveJimuSchema.getAnnotation(PutMapping.class).value());
        assertEquals("@ss.hasPermission('form:template:update')",
                saveJimuSchema.getAnnotation(PreAuthorize.class).value());

        Method publishTemplate = FormCenterController.class.getDeclaredMethod("publishTemplate", Long.class,
                String.class);
        assertArrayEquals(new String[]{"/templates/{templateId}/versions/{versionNo}/publish"},
                publishTemplate.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('form:template:publish')",
                publishTemplate.getAnnotation(PreAuthorize.class).value());

        Method disableTemplate = FormCenterController.class.getDeclaredMethod("disableTemplate", Long.class,
                String.class);
        assertArrayEquals(new String[]{"/templates/{templateId}/versions/{versionNo}/disable"},
                disableTemplate.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('form:template:disable')",
                disableTemplate.getAnnotation(PreAuthorize.class).value());

        Method obsoleteTemplate = FormCenterController.class.getDeclaredMethod("obsoleteTemplate", Long.class,
                String.class);
        assertArrayEquals(new String[]{"/templates/{templateId}/versions/{versionNo}/obsolete"},
                obsoleteTemplate.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('form:template:obsolete')",
                obsoleteTemplate.getAnnotation(PreAuthorize.class).value());

        Method saveDraft = FormCenterController.class.getDeclaredMethod("saveDraft", Long.class,
                cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormInstanceDraftReqVO.class);
        assertArrayEquals(new String[]{"/instances/{instanceId}/draft"},
                saveDraft.getAnnotation(PutMapping.class).value());
        assertEquals("@ss.hasPermission('form:instance:update')",
                saveDraft.getAnnotation(PreAuthorize.class).value());

        Method policyPage = FormCenterController.class.getDeclaredMethod("getPolicyPage",
                cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormPolicyPageReqVO.class);
        assertArrayEquals(new String[]{"/policies"}, policyPage.getAnnotation(GetMapping.class).value());
        assertEquals("@ss.hasPermission('form:policy:query')",
                policyPage.getAnnotation(PreAuthorize.class).value());

        Method savePolicy = FormCenterController.class.getDeclaredMethod("savePolicy",
                cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.FormPolicySaveReqVO.class);
        assertArrayEquals(new String[]{"/policies"}, savePolicy.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('form:policy:create')",
                savePolicy.getAnnotation(PreAuthorize.class).value());

        Method publishPolicy = FormCenterController.class.getDeclaredMethod("publishPolicy", Long.class);
        assertArrayEquals(new String[]{"/policies/{policyId}/publish"},
                publishPolicy.getAnnotation(PostMapping.class).value());
        assertEquals("@ss.hasPermission('form:policy:publish')",
                publishPolicy.getAnnotation(PreAuthorize.class).value());
    }

    @Test
    void controllerReturnsStructuredFormCenterErrorInsteadOfGenericInternalError() {
        FormCenterController controller = new FormCenterController();

        CommonResult<?> result = controller.handleFormCenterException(new FormCenterException(
                FormCenterErrorCode.FORM_POLICY_NOT_FOUND, "未找到业务动作表单策略"));

        Assertions.assertEquals(FormCenterErrorCode.FORM_POLICY_NOT_FOUND.getCode(), result.getCode());
        Assertions.assertEquals("未找到业务动作表单策略", result.getMsg());
    }

    @Test
    void controllerDeclaresFormCenterExceptionHandler() throws Exception {
        Method handler = FormCenterController.class.getDeclaredMethod("handleFormCenterException",
                FormCenterException.class);

        assertArrayEquals(new Class[]{FormCenterException.class}, handler.getAnnotation(ExceptionHandler.class).value());
    }

    @Test
    void businessActionTenantIsDerivedFromAuthenticatedTenantContext() throws Exception {
        assertNull(BusinessActionContextReqVO.class.getDeclaredField("tenantId").getAnnotation(NotNull.class),
                "tenantId must not be required from the client; runtime resolves it from TenantContextHolder");
    }

}
