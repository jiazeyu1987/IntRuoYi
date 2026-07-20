package cn.iocoder.yudao.module.bpm.businessapproval.service;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalContext;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalEffectResult;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalException;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalPolicy;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalPolicyMode;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalPolicyResolution;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalRequest;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalRequestStatus;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class BusinessApprovalOrchestrator {

    private final BusinessApprovalPolicyResolveService policyResolveService;
    private final BusinessApprovalEffectExecutorRegistry executorRegistry;
    private final BusinessApprovalRequestStore requestStore;
    private final BusinessApprovalBpmStarter bpmStarter;

    public BusinessApprovalOrchestrator(BusinessApprovalPolicyResolveService policyResolveService,
                                        BusinessApprovalEffectExecutorRegistry executorRegistry,
                                        BusinessApprovalRequestStore requestStore,
                                        BusinessApprovalBpmStarter bpmStarter) {
        this.policyResolveService = policyResolveService;
        this.executorRegistry = executorRegistry;
        this.requestStore = requestStore;
        this.bpmStarter = bpmStarter;
    }

    public BusinessApprovalRequest submit(BusinessApprovalContext context) {
        BusinessApprovalPolicyResolution resolution = policyResolveService.resolve(context);
        BusinessApprovalPolicy policy = resolution.getPolicy();
        BusinessApprovalEffectExecutor executor = executorRegistry.requireExecutor(resolution.getEffectExecutorCode());
        executor.precheck(context);
        if (resolution.getMode() == BusinessApprovalPolicyMode.DIRECT) {
            return executeDirect(context, policy, executor);
        }
        if (resolution.getMode() == BusinessApprovalPolicyMode.BPM_REQUIRED) {
            return startBpmRequired(context, policy, executor);
        }
        throw new BusinessApprovalException(BusinessApprovalErrorCode.BUSINESS_APPROVAL_MODE_INVALID,
                "Unsupported business approval mode: " + resolution.getMode());
    }

    private BusinessApprovalRequest executeDirect(BusinessApprovalContext context,
                                                  BusinessApprovalPolicy policy,
                                                  BusinessApprovalEffectExecutor executor) {
        BusinessApprovalRequest request = requestStore.createDirectRequest(context, policy);
        BusinessApprovalEffectResult result = executor.executeDirect(context, request);
        return requestStore.update(request.withStatus(BusinessApprovalRequestStatus.DIRECT_EXECUTED, result));
    }

    private BusinessApprovalRequest startBpmRequired(BusinessApprovalContext context,
                                                    BusinessApprovalPolicy policy,
                                                    BusinessApprovalEffectExecutor executor) {
        if (StrUtil.isBlank(policy.getProcessDefinitionKey())) {
            throw new BusinessApprovalException(
                    BusinessApprovalErrorCode.BUSINESS_APPROVAL_PROCESS_DEFINITION_MISSING,
                    "BPM process definition key is required for BPM_REQUIRED policy");
        }
        BusinessApprovalRequest request = requestStore.createPendingRequest(context, policy);
        String processInstanceId = bpmStarter.start(request, policy.getProcessDefinitionKey(),
                buildBpmVariables(request));
        if (StrUtil.isBlank(processInstanceId)) {
            throw new BusinessApprovalException(BusinessApprovalErrorCode.BUSINESS_APPROVAL_PROCESS_NOT_STARTED,
                    "BPM process instance was not started for request " + request.getRequestId());
        }
        BusinessApprovalRequest attached = requestStore.attachProcessInstance(request.getRequestId(),
                StrUtil.trim(processInstanceId));
        try {
            BusinessApprovalEffectResult result = executor.markPending(context, attached);
            return requestStore.update(attached.withStatus(BusinessApprovalRequestStatus.PENDING_BPM, result));
        } catch (RuntimeException ex) {
            cancelStartedProcess(attached, StrUtil.trim(processInstanceId), ex);
            throw ex;
        }
    }

    private void cancelStartedProcess(BusinessApprovalRequest request,
                                      String processInstanceId,
                                      RuntimeException pendingFailure) {
        try {
            bpmStarter.cancel(request, processInstanceId,
                    "business approval mark pending failed: requestId=" + request.getRequestId());
        } catch (RuntimeException cancelFailure) {
            cancelFailure.addSuppressed(pendingFailure);
            throw cancelFailure;
        }
    }

    private Map<String, Object> buildBpmVariables(BusinessApprovalRequest request) {
        BusinessApprovalContext context = request.getContext();
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("tenantId", context.getTenantId());
        variables.put("businessType", context.getSystemCode() + "_" + context.getObjectType() + "_" + context.getActionCode());
        variables.put("approvalRequestId", request.getRequestId());
        variables.put("dataDomain", context.getDataDomain());
        variables.put("systemCode", context.getSystemCode());
        variables.put("objectType", context.getObjectType());
        variables.put("objectId", context.getObjectId());
        variables.put("objectVersion", context.getObjectVersion());
        variables.put("actionCode", context.getActionCode());
        variables.put("objectState", context.getObjectState());
        variables.put("businessKey", context.getObjectType() + ":" + context.getObjectId() + ":" + context.getActionCode());
        return variables;
    }

}
