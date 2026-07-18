package cn.iocoder.yudao.module.bpm.formcenter.runtime;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.api.task.dto.BpmProcessInstanceCreateReqDTO;
import cn.iocoder.yudao.module.bpm.controller.admin.formcenter.vo.*;
import cn.iocoder.yudao.module.bpm.dal.dataobject.formcenter.FormActionInstanceDO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.formcenter.FormActionPolicyDO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.formcenter.FormTemplateVersionDO;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormActionInstanceMapper;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormActionPolicyMapper;
import cn.iocoder.yudao.module.bpm.dal.mysql.formcenter.FormTemplateVersionMapper;
import cn.iocoder.yudao.module.bpm.framework.flowable.core.enums.BpmnVariableConstants;
import cn.iocoder.yudao.module.bpm.formcenter.model.*;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormActionPolicyResolveService;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormTemplateRecognizer;
import com.fasterxml.jackson.core.type.TypeReference;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class FormCenterRuntimeServiceImpl implements FormCenterRuntimeService {

    private static final String BUSINESS_KEY_PREFIX = "FORM_ACTION:";

    @Resource
    private FormTemplateVersionMapper templateVersionMapper;
    @Resource
    private FormActionPolicyMapper actionPolicyMapper;
    @Resource
    private FormActionInstanceMapper actionInstanceMapper;
    @Resource
    private FormTemplateRecognizer templateRecognizer;
    @Resource
    private BpmProcessInstanceApi processInstanceApi;

    @Override
    public PageResult<FormCenterTemplateRespVO> getTemplatePool(FormCenterTemplatePoolPageReqVO reqVO) {
        reqVO.setTenantId(resolveTenantId(reqVO.getTenantId()));
        PageResult<FormTemplateVersionDO> pageResult = templateVersionMapper.selectPage(reqVO);
        return new PageResult<>(pageResult.getList().stream().map(this::toTemplateResp).toList(),
                pageResult.getTotal());
    }

    @Override
    public PageResult<FormPolicyRespVO> getPolicyPage(FormPolicyPageReqVO reqVO) {
        reqVO.setTenantId(resolveTenantId(reqVO.getTenantId()));
        PageResult<FormActionPolicyDO> pageResult = actionPolicyMapper.selectPage(reqVO);
        return new PageResult<>(pageResult.getList().stream().map(this::toPolicyResp).toList(),
                pageResult.getTotal());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormCenterTemplateImportRespVO importDoc(FormCenterTemplateImportReqVO reqVO) {
        byte[] sourceBytes = readSourceBytes(reqVO);
        FormTemplateImportCommand command = FormTemplateImportCommand.of(reqVO.getTemplateName(), reqVO.getVersionNo(),
                reqVO.getFile().getOriginalFilename(), sourceBytes, reqVO.getRemark());
        validateDocSource(command);
        FormTemplateRecognition recognition = templateRecognizer.recognize(command);
        if (!recognition.isSuccess() || recognition.getFields().isEmpty()) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_RECOGNITION_FAILED,
                    "Template recognition failed: " + recognition.getFailureReason());
        }
        FormTemplateVersionDO insertObj = FormTemplateVersionDO.builder()
                .tenantId(TenantContextHolder.getRequiredTenantId())
                .templateName(reqVO.getTemplateName())
                .versionNo(reqVO.getVersionNo())
                .status(FormTemplateStatus.DRAFT.name())
                .sourceFileName(command.getSourceFileName())
                .sourceFileContent(Base64.getEncoder().encodeToString(sourceBytes))
                .recognizedSchemaJson(JsonUtils.toJsonString(recognition.getFields()))
                .remark(reqVO.getRemark())
                .build();
        templateVersionMapper.insert(insertObj);
        insertObj.setTemplateId(insertObj.getId());
        templateVersionMapper.updateById(insertObj);

        FormCenterTemplateImportRespVO respVO = new FormCenterTemplateImportRespVO();
        respVO.setTemplateId(insertObj.getTemplateId());
        respVO.setVersionNo(insertObj.getVersionNo());
        respVO.setStatus(insertObj.getStatus());
        respVO.setRecognizedFields(recognition.getFields());
        respVO.setWarnings(List.of());
        return respVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormPolicyRespVO savePolicy(FormPolicySaveReqVO reqVO) {
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        FormPolicyType policyType = parsePolicyType(reqVO.getPolicyType());
        List<FormPolicySlot> slots = reqVO.getSlots().stream().map(this::toPolicySlot).toList();
        validatePolicySlots(slots);

        FormActionPolicyDO insertObj = FormActionPolicyDO.builder()
                .tenantId(tenantId)
                .dataDomain(reqVO.getDataDomain())
                .systemCode(reqVO.getSystemCode())
                .objectType(reqVO.getObjectType())
                .actionCode(reqVO.getActionCode())
                .objectState(reqVO.getObjectState())
                .policyType(policyType.name())
                .bpmProcessKey(reqVO.getBpmProcessKey())
                .effectExecutorCode(reqVO.getEffectExecutorCode())
                .status("DRAFT")
                .slotsJson(JsonUtils.toJsonString(slots))
                .remark(reqVO.getRemark())
                .build();
        actionPolicyMapper.insert(insertObj);
        return toPolicyResp(insertObj);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishPolicy(Long policyId) {
        FormActionPolicyDO policy = requirePolicy(policyId);
        if (policy.getBpmProcessKey() == null || policy.getBpmProcessKey().isBlank()) {
            throw new FormCenterException(FormCenterErrorCode.BPM_BINDING_MISSING,
                    "BPM process key is required before publishing form policy");
        }
        if (policy.getEffectExecutorCode() == null || policy.getEffectExecutorCode().isBlank()) {
            throw new FormCenterException(FormCenterErrorCode.EFFECT_EXECUTOR_MISSING,
                    "Effect executor code is required before publishing form policy");
        }
        List<FormPolicySlot> slots = parsePolicySlots(policy.getSlotsJson());
        validatePolicySlots(slots);
        for (FormPolicySlot slot : slots) {
            FormTemplateVersionDO version = requireLatestPublishedTemplateVersion(policy.getTenantId(), slot);
            if (!FormTemplateStatus.PUBLISHED.name().equals(version.getStatus())) {
                throw new FormCenterException(FormCenterErrorCode.TEMPLATE_VERSION_IMMUTABLE,
                        "Only published template versions can be bound to published form policy: "
                                + version.getTemplateId() + "/" + version.getVersionNo());
            }
        }
        policy.setStatus(FormActionPolicy.STATUS_PUBLISHED);
        actionPolicyMapper.updateById(policy);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveJimuSchema(Long templateId, String versionNo, FormCenterTemplateJimuSchemaReqVO reqVO) {
        FormTemplateVersionDO version = requireTemplateVersion(templateId, versionNo);
        if (!FormTemplateStatus.DRAFT.name().equals(version.getStatus())) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_VERSION_IMMUTABLE,
                    "Only draft template versions can be adjusted: " + templateId + "/" + versionNo);
        }
        version.setJimuSchemaJson(reqVO.getJimuSchema());
        templateVersionMapper.updateById(version);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishTemplate(Long templateId, String versionNo) {
        FormTemplateVersionDO version = requireTemplateVersion(templateId, versionNo);
        if (FormTemplateStatus.OBSOLETE.name().equals(version.getStatus())) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_VERSION_IMMUTABLE,
                    "Obsolete template versions cannot be published: " + templateId + "/" + versionNo);
        }
        version.setStatus(FormTemplateStatus.PUBLISHED.name());
        templateVersionMapper.updateById(version);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableTemplate(Long templateId, String versionNo) {
        FormTemplateVersionDO version = requireTemplateVersion(templateId, versionNo);
        if (FormTemplateStatus.OBSOLETE.name().equals(version.getStatus())) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_VERSION_IMMUTABLE,
                    "Obsolete template versions cannot be disabled: " + templateId + "/" + versionNo);
        }
        version.setStatus(FormTemplateStatus.DISABLED.name());
        templateVersionMapper.updateById(version);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void obsoleteTemplate(Long templateId, String versionNo) {
        FormTemplateVersionDO version = requireTemplateVersion(templateId, versionNo);
        version.setStatus(FormTemplateStatus.OBSOLETE.name());
        templateVersionMapper.updateById(version);
    }

    @Override
    public byte[] getTemplateSourceFile(Long templateId, String versionNo) {
        FormTemplateVersionDO version = requireTemplateVersion(templateId, versionNo);
        if (version.getSourceFileContent() == null) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_INVALID,
                    "Template source file not found: " + templateId + "/" + versionNo);
        }
        return Base64.getDecoder().decode(version.getSourceFileContent());
    }

    @Override
    public FormActionResolutionRespVO resolveAction(BusinessActionContextReqVO reqVO) {
        reqVO.setTenantId(resolveTenantId(reqVO.getTenantId()));
        BusinessActionContext context = toContext(reqVO);
        List<FormActionPolicy> policies = actionPolicyMapper.selectPublishedByAction(reqVO.getTenantId(),
                        reqVO.getDataDomain(), reqVO.getSystemCode(), reqVO.getObjectType(), reqVO.getActionCode(),
                        reqVO.getObjectState())
                .stream().map(this::toPolicy).toList();
        FormActionResolution resolution = new FormActionPolicyResolveService(policies).resolve(context);
        return toResolutionResp(resolution);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormInstanceRespVO createInstance(FormInstanceCreateReqVO reqVO, Long userId) {
        reqVO.getContext().setTenantId(resolveTenantId(reqVO.getContext().getTenantId()));
        FormActionResolutionRespVO resolution = resolveAction(reqVO.getContext());
        List<FormActionInstanceDO> sameInstances = actionInstanceMapper.selectSameBusinessAction(
                reqVO.getContext().getTenantId(), reqVO.getContext().getSystemCode(), reqVO.getContext().getObjectType(),
                reqVO.getContext().getObjectId(), reqVO.getContext().getObjectVersion(), reqVO.getContext().getActionCode());
        for (FormActionInstanceDO sameInstance : sameInstances) {
            if (sameInstance.getApplicantUserId().equals(userId) && FormInstanceStatus.DRAFT.name().equals(sameInstance.getStatus())) {
                return toInstanceResp(sameInstance);
            }
            if (FormInstanceStatus.IN_APPROVAL.name().equals(sameInstance.getStatus())
                    || FormInstanceStatus.REWORKING.name().equals(sameInstance.getStatus())) {
                throw new FormCenterException(FormCenterErrorCode.DUPLICATE_APPLICATION_ACTIVE,
                        "Active duplicate form action instance exists: " + sameInstance.getInstanceCode());
            }
        }
        FormActionInstanceDO insertObj = FormActionInstanceDO.builder()
                .instanceCode("FCI-" + reqVO.getContext().getTenantId() + "-" + System.currentTimeMillis())
                .tenantId(reqVO.getContext().getTenantId())
                .policyId(resolution.getPolicyId())
                .applicantUserId(userId)
                .status(FormInstanceStatus.DRAFT.name())
                .dataDomain(reqVO.getContext().getDataDomain())
                .systemCode(reqVO.getContext().getSystemCode())
                .objectType(reqVO.getContext().getObjectType())
                .objectId(reqVO.getContext().getObjectId())
                .objectVersion(reqVO.getContext().getObjectVersion())
                .actionCode(reqVO.getContext().getActionCode())
                .objectState(reqVO.getContext().getObjectState())
                .idempotencyKey(reqVO.getIdempotencyKey())
                .businessContextJson(JsonUtils.toJsonString(reqVO.getContext()))
                .formDataJson(JsonUtils.toJsonString(reqVO.getFormData()))
                .build();
        actionInstanceMapper.insert(insertObj);
        return toInstanceResp(insertObj);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveDraft(Long instanceId, FormInstanceDraftReqVO reqVO, Long userId) {
        FormActionInstanceDO instance = requireInstance(instanceId);
        requireStatus(instance, FormInstanceStatus.DRAFT, FormInstanceStatus.REWORKING);
        instance.setFormDataJson(JsonUtils.toJsonString(reqVO.getFormData()));
        actionInstanceMapper.updateById(instance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitInstance(Long instanceId, FormInstanceSubmitReqVO reqVO, Long userId) {
        FormActionInstanceDO instance = requireInstance(instanceId);
        requireStatus(instance, FormInstanceStatus.DRAFT, FormInstanceStatus.REWORKING);
        FormActionPolicyDO policy = actionPolicyMapper.selectById(instance.getPolicyId());
        if (policy == null || policy.getBpmProcessKey() == null || policy.getBpmProcessKey().isBlank()) {
            throw new FormCenterException(FormCenterErrorCode.BPM_BINDING_MISSING,
                    "BPM process key is required before form action submit");
        }
        String processInstanceId = processInstanceApi.createProcessInstance(userId,
                buildBpmRequest(instance, policy, reqVO.getStartUserSelectAssignees()));
        instance.setStatus(FormInstanceStatus.IN_APPROVAL.name());
        instance.setFormDataJson(JsonUtils.toJsonString(reqVO.getFormData()));
        instance.setBpmProcessInstanceId(processInstanceId);
        actionInstanceMapper.updateById(instance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reworkSubmitInstance(Long instanceId, FormInstanceSubmitReqVO reqVO, Long userId) {
        FormActionInstanceDO instance = requireInstance(instanceId);
        requireStatus(instance, FormInstanceStatus.REWORKING);
        if (instance.getBpmProcessInstanceId() == null || instance.getBpmProcessInstanceId().isBlank()) {
            throw new FormCenterException(FormCenterErrorCode.BPM_BINDING_MISSING,
                    "Existing BPM process binding is required for rework submit");
        }
        instance.setStatus(FormInstanceStatus.IN_APPROVAL.name());
        instance.setFormDataJson(JsonUtils.toJsonString(reqVO.getFormData()));
        actionInstanceMapper.updateById(instance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void abandonInstance(Long instanceId, Long userId) {
        FormActionInstanceDO instance = requireInstance(instanceId);
        requireStatus(instance, FormInstanceStatus.DRAFT, FormInstanceStatus.REWORKING, FormInstanceStatus.REJECTED);
        instance.setStatus(FormInstanceStatus.ABANDONED.name());
        actionInstanceMapper.updateById(instance);
    }

    private byte[] readSourceBytes(FormCenterTemplateImportReqVO reqVO) {
        try {
            return reqVO.getFile().getBytes();
        } catch (IOException ex) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_INVALID,
                    "Template source file cannot be read: " + ex.getMessage());
        }
    }

    private void validateDocSource(FormTemplateImportCommand command) {
        String fileName = command.getSourceFileName();
        if (fileName == null || !(fileName.endsWith(".doc") || fileName.endsWith(".docx"))) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_TYPE_UNSUPPORTED,
                    "Only doc/docx template source files are supported: " + fileName);
        }
        if (command.getSourceBytes().length == 0) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_INVALID,
                    "Template source file is empty: " + fileName);
        }
    }

    private BpmProcessInstanceCreateReqDTO buildBpmRequest(FormActionInstanceDO instance, FormActionPolicyDO policy,
            Map<String, List<Long>> startUserSelectAssignees) {
        BpmProcessInstanceCreateReqDTO reqDTO = new BpmProcessInstanceCreateReqDTO();
        reqDTO.setProcessDefinitionKey(policy.getBpmProcessKey());
        reqDTO.setBusinessKey(BUSINESS_KEY_PREFIX + instance.getInstanceCode());
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("formInstanceId", instance.getId());
        variables.put("objectId", instance.getObjectId());
        variables.put("objectVersion", instance.getObjectVersion());
        variables.put("actionCode", instance.getActionCode());
        Map<String, Object> businessContext = JsonUtils.parseObject(instance.getBusinessContextJson(),
                new TypeReference<Map<String, Object>>() {});
        variables.put("businessContext", businessContext);
        variables.put("tenantId", businessContext.get("tenantId"));
        variables.put("dataDomain", businessContext.get("dataDomain"));
        variables.put("systemCode", businessContext.get("systemCode"));
        variables.put("objectType", businessContext.get("objectType"));
        variables.put("objectState", businessContext.get("objectState"));
        variables.put("orgCode", businessContext.get("orgCode"));
        variables.put("deptCode", businessContext.get("deptCode"));
        variables.put("roleCodes", businessContext.get("roleCodes"));
        variables.put("productCode", businessContext.get("productCode"));
        variables.put("categoryCode", businessContext.get("categoryCode"));
        variables.put("reason", businessContext.get("reason"));
        if (startUserSelectAssignees != null && !startUserSelectAssignees.isEmpty()) {
            variables.put(BpmnVariableConstants.PROCESS_INSTANCE_VARIABLE_START_USER_SELECT_ASSIGNEES,
                    startUserSelectAssignees);
            reqDTO.setStartUserSelectAssignees(startUserSelectAssignees);
        }
        reqDTO.setVariables(variables);
        return reqDTO;
    }

    private FormActionInstanceDO requireInstance(Long instanceId) {
        FormActionInstanceDO instance = actionInstanceMapper.selectById(instanceId);
        if (instance == null) {
            throw new FormCenterException(FormCenterErrorCode.FORM_ACTION_CONTEXT_INVALID,
                    "Form action instance not found: " + instanceId);
        }
        return instance;
    }

    private FormActionPolicyDO requirePolicy(Long policyId) {
        FormActionPolicyDO policy = actionPolicyMapper.selectById(policyId);
        Long currentTenantId = TenantContextHolder.getRequiredTenantId();
        if (policy == null || !Objects.equals(policy.getTenantId(), currentTenantId)) {
            throw new FormCenterException(FormCenterErrorCode.FORM_POLICY_NOT_FOUND,
                    "Form policy not found: " + policyId);
        }
        return policy;
    }

    private FormTemplateVersionDO requireTemplateVersion(Long templateId, String versionNo) {
        FormTemplateVersionDO version = templateVersionMapper.selectByTemplateIdAndVersionNo(templateId, versionNo);
        if (version == null) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_INVALID,
                    "Template version not found: " + templateId + "/" + versionNo);
        }
        return version;
    }

    private FormTemplateVersionDO requireTenantTemplateVersion(Long versionId) {
        FormTemplateVersionDO version = templateVersionMapper.selectById(versionId);
        Long currentTenantId = TenantContextHolder.getRequiredTenantId();
        if (version == null || !Objects.equals(version.getTenantId(), currentTenantId)) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_INVALID,
                    "Template version not found: " + versionId);
        }
        return version;
    }

    private FormTemplateVersionDO requireLatestPublishedTemplateVersion(Long tenantId, FormPolicySlot slot) {
        Long templateId = parseTemplateId(slot, slot.getTemplateVersionRef());
        FormTemplateVersionDO latestVersion = templateVersionMapper.selectLatestPublishedByTemplateId(tenantId, templateId);
        if (latestVersion == null) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_INVALID,
                    "Latest published template version not found: " + templateId);
        }
        return latestVersion;
    }

    private void requireStatus(FormActionInstanceDO instance, FormInstanceStatus... allowedStatuses) {
        for (FormInstanceStatus allowedStatus : allowedStatuses) {
            if (allowedStatus.name().equals(instance.getStatus())) {
                return;
            }
        }
        throw new FormCenterException(FormCenterErrorCode.FORM_INSTANCE_STATUS_INVALID,
                "Form instance status invalid: " + instance.getStatus());
    }

    private Long resolveTenantId(Long requestedTenantId) {
        Long currentTenantId = TenantContextHolder.getRequiredTenantId();
        if (requestedTenantId != null && !Objects.equals(requestedTenantId, currentTenantId)) {
            throw new FormCenterException(FormCenterErrorCode.FORM_ACTION_CONTEXT_INVALID,
                    "Request tenant does not match current tenant context: " + requestedTenantId);
        }
        return currentTenantId;
    }

    private FormPolicyType parsePolicyType(String policyType) {
        try {
            return FormPolicyType.valueOf(policyType);
        } catch (IllegalArgumentException ex) {
            throw new FormCenterException(FormCenterErrorCode.FORM_ACTION_CONTEXT_INVALID,
                    "Unsupported form policy type: " + policyType);
        }
    }

    private FormPolicySlot toPolicySlot(FormPolicySlotReqVO slotReqVO) {
        FormTemplateVersionDO version = templateVersionMapper.selectLatestPublishedByTemplateId(
                TenantContextHolder.getRequiredTenantId(), slotReqVO.getTemplateId());
        if (version == null) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_INVALID,
                    "Latest published template version not found: " + slotReqVO.getTemplateId());
        }
        return new FormPolicySlot(slotReqVO.getSlotCode(), Boolean.TRUE.equals(slotReqVO.getRequired()),
                FormTemplateVersionRef.of(version.getId(), String.valueOf(version.getTemplateId()),
                        version.getVersionNo(), version.getTemplateName()));
    }

    private List<FormPolicySlot> parsePolicySlots(String slotsJson) {
        if (slotsJson == null || slotsJson.isBlank()) {
            return List.of();
        }
        return JsonUtils.parseArray(slotsJson, FormPolicySlot.class);
    }

    private void validatePolicySlots(List<FormPolicySlot> slots) {
        if (slots.isEmpty()) {
            throw new FormCenterException(FormCenterErrorCode.FORM_TEMPLATE_SLOT_CONFLICT,
                    "Form policy must bind at least one template slot");
        }
        Set<String> slotCodes = new HashSet<>();
        for (FormPolicySlot slot : slots) {
            if (slot.getTemplateVersionRef() == null || slot.getTemplateVersionRef().getVersionId() == null) {
                throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_INVALID,
                        "Form policy slot must bind a template version: " + slot.getSlotCode());
            }
            if (!slotCodes.add(slot.getSlotCode())) {
                throw new FormCenterException(FormCenterErrorCode.FORM_TEMPLATE_SLOT_CONFLICT,
                        "Form policy slot matched more than one template: " + slot.getSlotCode());
            }
        }
    }

    private BusinessActionContext toContext(BusinessActionContextReqVO reqVO) {
        return BusinessActionContext.builder()
                .tenantId(reqVO.getTenantId())
                .dataDomain(reqVO.getDataDomain())
                .systemCode(reqVO.getSystemCode())
                .objectType(reqVO.getObjectType())
                .objectId(reqVO.getObjectId())
                .objectVersion(reqVO.getObjectVersion())
                .actionCode(reqVO.getActionCode())
                .objectState(reqVO.getObjectState())
                .orgCode(reqVO.getOrgCode())
                .deptCode(reqVO.getDeptCode())
                .roleCodes(reqVO.getRoleCodes())
                .productCode(reqVO.getProductCode())
                .categoryCode(reqVO.getCategoryCode())
                .reason(reqVO.getReason())
                .build();
    }

    private FormActionPolicy toPolicy(FormActionPolicyDO policyDO) {
        return FormActionPolicy.builder()
                .policyId(policyDO.getId())
                .tenantId(policyDO.getTenantId())
                .dataDomain(policyDO.getDataDomain())
                .systemCode(policyDO.getSystemCode())
                .objectType(policyDO.getObjectType())
                .actionCode(policyDO.getActionCode())
                .objectState(policyDO.getObjectState())
                .policyType(FormPolicyType.valueOf(policyDO.getPolicyType()))
                .bpmProcessKey(policyDO.getBpmProcessKey())
                .effectExecutorCode(policyDO.getEffectExecutorCode())
                .status(policyDO.getStatus())
                .slots(resolveLatestPublishedSlots(policyDO.getTenantId(),
                        JsonUtils.parseArray(policyDO.getSlotsJson(), FormPolicySlot.class)))
                .build();
    }

    private List<FormPolicySlot> resolveLatestPublishedSlots(Long tenantId, List<FormPolicySlot> slots) {
        return slots.stream()
                .map(slot -> resolveLatestPublishedSlot(tenantId, slot))
                .toList();
    }

    private FormPolicySlot resolveLatestPublishedSlot(Long tenantId, FormPolicySlot slot) {
        FormTemplateVersionDO latestVersion = requireLatestPublishedTemplateVersion(tenantId, slot);
        return new FormPolicySlot(slot.getSlotCode(), slot.isRequired(),
                FormTemplateVersionRef.of(latestVersion.getId(), String.valueOf(latestVersion.getTemplateId()),
                        latestVersion.getVersionNo(), latestVersion.getTemplateName()));
    }

    private Long parseTemplateId(FormPolicySlot slot, FormTemplateVersionRef ref) {
        if (ref == null || ref.getTemplateCode() == null || ref.getTemplateCode().isBlank()) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_INVALID,
                    "Form policy slot must carry template identity: " + slot.getSlotCode());
        }
        try {
            return Long.valueOf(ref.getTemplateCode());
        } catch (NumberFormatException ex) {
            throw new FormCenterException(FormCenterErrorCode.TEMPLATE_SOURCE_INVALID,
                    "Form policy slot template identity is invalid: " + slot.getSlotCode());
        }
    }

    private FormCenterTemplateRespVO toTemplateResp(FormTemplateVersionDO version) {
        FormCenterTemplateRespVO respVO = new FormCenterTemplateRespVO();
        respVO.setTemplateId(version.getTemplateId());
        respVO.setTemplateName(version.getTemplateName());
        respVO.setVersionNo(version.getVersionNo());
        respVO.setStatus(version.getStatus());
        respVO.setUpdatedTime(version.getUpdateTime());
        respVO.setRemark(version.getRemark());
        return respVO;
    }

    private FormActionResolutionRespVO toResolutionResp(FormActionResolution resolution) {
        FormActionResolutionRespVO respVO = new FormActionResolutionRespVO();
        respVO.setPolicyId(resolution.getPolicyId());
        respVO.setPolicyType(resolution.getPolicyType().name());
        respVO.setRequiresForm(resolution.requiresForm());
        respVO.setRequiresBpm(resolution.getBpmProcessKey() != null && !resolution.getBpmProcessKey().isBlank());
        respVO.setBpmProcessKey(resolution.getBpmProcessKey());
        respVO.setSlots(resolution.getSlots());
        return respVO;
    }

    private FormPolicyRespVO toPolicyResp(FormActionPolicyDO policy) {
        FormPolicyRespVO respVO = new FormPolicyRespVO();
        respVO.setId(policy.getId());
        respVO.setDataDomain(policy.getDataDomain());
        respVO.setSystemCode(policy.getSystemCode());
        respVO.setObjectType(policy.getObjectType());
        respVO.setActionCode(policy.getActionCode());
        respVO.setObjectState(policy.getObjectState());
        respVO.setPolicyType(policy.getPolicyType());
        respVO.setBpmProcessKey(policy.getBpmProcessKey());
        respVO.setEffectExecutorCode(policy.getEffectExecutorCode());
        respVO.setStatus(policy.getStatus());
        respVO.setSlots(parsePolicySlots(policy.getSlotsJson()));
        respVO.setRemark(policy.getRemark());
        respVO.setUpdatedTime(policy.getUpdateTime());
        return respVO;
    }

    private FormInstanceRespVO toInstanceResp(FormActionInstanceDO instance) {
        FormInstanceRespVO respVO = new FormInstanceRespVO();
        respVO.setId(instance.getId());
        respVO.setInstanceCode(instance.getInstanceCode());
        respVO.setStatus(instance.getStatus());
        respVO.setBpmProcessInstanceId(instance.getBpmProcessInstanceId());
        respVO.setContext(JsonUtils.parseObject(instance.getBusinessContextJson(), BusinessActionContextReqVO.class));
        return respVO;
    }

}
