package cn.iocoder.yudao.module.bpm.businessapproval.service;

import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class BusinessApprovalEffectExecutorRegistry {

    private final Map<String, BusinessApprovalEffectExecutor> executors;

    public BusinessApprovalEffectExecutorRegistry(List<BusinessApprovalEffectExecutor> executorList) {
        Map<String, BusinessApprovalEffectExecutor> byCode = new LinkedHashMap<>();
        for (BusinessApprovalEffectExecutor executor : executorList == null
                ? List.<BusinessApprovalEffectExecutor>of() : executorList) {
            String executorCode = executor == null ? null : executor.getExecutorCode();
            if (executorCode == null || executorCode.isBlank()) {
                throw new BusinessApprovalException(BusinessApprovalErrorCode.BUSINESS_APPROVAL_EXECUTOR_MISSING,
                        "Business approval executor code is required");
            }
            BusinessApprovalEffectExecutor duplicated = byCode.putIfAbsent(executorCode, executor);
            if (duplicated != null) {
                throw new BusinessApprovalException(BusinessApprovalErrorCode.BUSINESS_APPROVAL_EXECUTOR_CONFLICT,
                        "Business approval executor duplicated: " + executorCode);
            }
        }
        this.executors = Map.copyOf(byCode);
    }

    public BusinessApprovalEffectExecutor requireExecutor(String executorCode) {
        if (executorCode == null || executorCode.isBlank()) {
            throw new BusinessApprovalException(BusinessApprovalErrorCode.BUSINESS_APPROVAL_EXECUTOR_MISSING,
                    "Business approval executor code is required");
        }
        BusinessApprovalEffectExecutor executor = executors.get(executorCode);
        if (executor == null) {
            throw new BusinessApprovalException(BusinessApprovalErrorCode.BUSINESS_APPROVAL_EXECUTOR_MISSING,
                    "Business approval executor is not registered: " + executorCode);
        }
        return executor;
    }

}
