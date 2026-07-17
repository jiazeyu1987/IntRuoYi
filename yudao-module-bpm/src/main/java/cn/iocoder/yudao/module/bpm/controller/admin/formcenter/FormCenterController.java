package cn.iocoder.yudao.module.bpm.controller.admin.formcenter;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.*;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormCenterException;
import cn.iocoder.yudao.module.bpm.formcenter.runtime.FormCenterRuntimeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 表单中心")
@RestController
@RequestMapping("/form-center")
@Validated
public class FormCenterController {

    @Resource
    private FormCenterRuntimeService formCenterRuntimeService;

    @GetMapping("/template-pool")
    @Operation(summary = "查询表单模板发布池")
    @PreAuthorize("@ss.hasPermission('form:template:query')")
    public CommonResult<PageResult<FormCenterTemplateRespVO>> getTemplatePool(
            @Valid FormCenterTemplatePoolPageReqVO reqVO) {
        return success(formCenterRuntimeService.getTemplatePool(reqVO));
    }

    @GetMapping("/policies")
    @Operation(summary = "查询表单策略")
    @PreAuthorize("@ss.hasPermission('form:policy:query')")
    public CommonResult<PageResult<FormPolicyRespVO>> getPolicyPage(@Valid FormPolicyPageReqVO reqVO) {
        return success(formCenterRuntimeService.getPolicyPage(reqVO));
    }

    @PostMapping("/policies")
    @Operation(summary = "保存表单策略")
    @PreAuthorize("@ss.hasPermission('form:policy:create')")
    public CommonResult<FormPolicyRespVO> savePolicy(@Valid @RequestBody FormPolicySaveReqVO reqVO) {
        return success(formCenterRuntimeService.savePolicy(reqVO));
    }

    @PostMapping("/policies/{policyId}/publish")
    @Operation(summary = "发布表单策略")
    @PreAuthorize("@ss.hasPermission('form:policy:publish')")
    public CommonResult<Boolean> publishPolicy(@PathVariable("policyId") Long policyId) {
        formCenterRuntimeService.publishPolicy(policyId);
        return success(true);
    }

    @PostMapping("/templates/import-doc")
    @Operation(summary = "导入 doc/docx 表单模板")
    @PreAuthorize("@ss.hasPermission('form:template:create')")
    public CommonResult<FormCenterTemplateImportRespVO> importDoc(@Valid FormCenterTemplateImportReqVO reqVO) {
        return success(formCenterRuntimeService.importDoc(reqVO));
    }

    @PutMapping("/templates/{templateId}/versions/{versionNo}/jimu-schema")
    @Operation(summary = "保存模板 Jimu 调整结果")
    @PreAuthorize("@ss.hasPermission('form:template:update')")
    public CommonResult<Boolean> saveJimuSchema(@PathVariable("templateId") Long templateId,
            @PathVariable("versionNo") String versionNo, @Valid @RequestBody FormCenterTemplateJimuSchemaReqVO reqVO) {
        formCenterRuntimeService.saveJimuSchema(templateId, versionNo, reqVO);
        return success(true);
    }

    @PostMapping("/templates/{templateId}/versions/{versionNo}/publish")
    @Operation(summary = "发布模板版本")
    @PreAuthorize("@ss.hasPermission('form:template:publish')")
    public CommonResult<Boolean> publishTemplate(@PathVariable("templateId") Long templateId,
            @PathVariable("versionNo") String versionNo) {
        formCenterRuntimeService.publishTemplate(templateId, versionNo);
        return success(true);
    }

    @PostMapping("/templates/{templateId}/versions/{versionNo}/disable")
    @Operation(summary = "停用模板版本")
    @PreAuthorize("@ss.hasPermission('form:template:disable')")
    public CommonResult<Boolean> disableTemplate(@PathVariable("templateId") Long templateId,
            @PathVariable("versionNo") String versionNo) {
        formCenterRuntimeService.disableTemplate(templateId, versionNo);
        return success(true);
    }

    @PostMapping("/templates/{templateId}/versions/{versionNo}/obsolete")
    @Operation(summary = "作废模板版本")
    @PreAuthorize("@ss.hasPermission('form:template:obsolete')")
    public CommonResult<Boolean> obsoleteTemplate(@PathVariable("templateId") Long templateId,
            @PathVariable("versionNo") String versionNo) {
        formCenterRuntimeService.obsoleteTemplate(templateId, versionNo);
        return success(true);
    }

    @GetMapping("/templates/{templateId}/versions/{versionNo}/source-file")
    @Operation(summary = "下载模板源文件")
    @PreAuthorize("@ss.hasPermission('form:template-source:download')")
    public void downloadSourceFile(@PathVariable("templateId") Long templateId,
            @PathVariable("versionNo") String versionNo, HttpServletResponse response) throws IOException {
        byte[] bytes = formCenterRuntimeService.getTemplateSourceFile(templateId, versionNo);
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"form-template-" + templateId
                + "-" + versionNo + ".docx\"");
        response.getOutputStream().write(bytes);
    }

    @PostMapping("/actions/resolve")
    @Operation(summary = "解析业务动作表单策略")
    @PreAuthorize("@ss.hasPermission('form:instance:create')")
    public CommonResult<FormActionResolutionRespVO> resolveAction(@Valid @RequestBody BusinessActionContextReqVO reqVO) {
        return success(formCenterRuntimeService.resolveAction(reqVO));
    }

    @PostMapping("/instances")
    @Operation(summary = "创建表单实例草稿")
    @PreAuthorize("@ss.hasPermission('form:instance:create')")
    public CommonResult<FormInstanceRespVO> createInstance(@Valid @RequestBody FormInstanceCreateReqVO reqVO) {
        return success(formCenterRuntimeService.createInstance(reqVO, WebFrameworkUtils.getLoginUserId()));
    }

    @PutMapping("/instances/{instanceId}/draft")
    @Operation(summary = "保存表单实例草稿")
    @PreAuthorize("@ss.hasPermission('form:instance:update')")
    public CommonResult<Boolean> saveDraft(@PathVariable("instanceId") Long instanceId,
            @Valid @RequestBody FormInstanceDraftReqVO reqVO) {
        formCenterRuntimeService.saveDraft(instanceId, reqVO, WebFrameworkUtils.getLoginUserId());
        return success(true);
    }

    @PostMapping("/instances/{instanceId}/submit")
    @Operation(summary = "提交表单实例")
    @PreAuthorize("@ss.hasPermission('form:instance:submit')")
    public CommonResult<Boolean> submitInstance(@PathVariable("instanceId") Long instanceId,
            @Valid @RequestBody FormInstanceSubmitReqVO reqVO) {
        formCenterRuntimeService.submitInstance(instanceId, reqVO, WebFrameworkUtils.getLoginUserId());
        return success(true);
    }

    @PostMapping("/instances/{instanceId}/rework-submit")
    @Operation(summary = "返工重提表单实例")
    @PreAuthorize("@ss.hasPermission('form:instance:submit')")
    public CommonResult<Boolean> reworkSubmitInstance(@PathVariable("instanceId") Long instanceId,
            @Valid @RequestBody FormInstanceSubmitReqVO reqVO) {
        formCenterRuntimeService.reworkSubmitInstance(instanceId, reqVO, WebFrameworkUtils.getLoginUserId());
        return success(true);
    }

    @PostMapping("/instances/{instanceId}/abandon")
    @Operation(summary = "放弃表单实例")
    @PreAuthorize("@ss.hasPermission('form:instance:abandon')")
    public CommonResult<Boolean> abandonInstance(@PathVariable("instanceId") Long instanceId) {
        formCenterRuntimeService.abandonInstance(instanceId, WebFrameworkUtils.getLoginUserId());
        return success(true);
    }

    @ExceptionHandler(FormCenterException.class)
    public CommonResult<?> handleFormCenterException(FormCenterException ex) {
        return CommonResult.error(ex.getErrorCode().getCode(), ex.getMessage());
    }

}
