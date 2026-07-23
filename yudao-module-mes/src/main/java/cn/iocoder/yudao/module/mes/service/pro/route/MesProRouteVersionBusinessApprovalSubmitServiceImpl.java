package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.bpm.businessapproval.model.BusinessApprovalContext;
import cn.iocoder.yudao.module.bpm.businessapproval.service.BusinessApprovalOrchestrator;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE;

@Service
@Validated
public class MesProRouteVersionBusinessApprovalSubmitServiceImpl
        implements MesProRouteVersionBusinessApprovalSubmitService {

    private static final String DATA_DOMAIN = "MES";
    private static final String SYSTEM_CODE = "MES";
    private static final String OBJECT_TYPE = "ROUTE_VERSION";
    private static final String ACTION_CODE = "PUBLISH";

    @Resource
    private MesProRouteVersionWorkflowService workflowService;
    @Resource
    private BusinessApprovalOrchestrator businessApprovalOrchestrator;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProRouteVersionDO submitAndPublishCandidate(Long routeVersionId) {
        MesProRouteVersionDO candidate = workflowService.getVersion(routeVersionId);
        if (isAlreadyActive(candidate)) {
            return candidate;
        }
        requireDraftCandidate(candidate);
        businessApprovalOrchestrator.submit(buildPublishContext(candidate, requireApplicantUserId()));
        return workflowService.getVersion(routeVersionId);
    }

    private BusinessApprovalContext buildPublishContext(MesProRouteVersionDO candidate, Long applicantUserId) {
        return BusinessApprovalContext.builder()
                .tenantId(TenantContextHolder.getRequiredTenantId())
                .dataDomain(DATA_DOMAIN)
                .systemCode(SYSTEM_CODE)
                .objectType(OBJECT_TYPE)
                .objectId(String.valueOf(candidate.getId()))
                .objectVersion(candidate.getVersionNo())
                .actionCode(ACTION_CODE)
                .objectState(candidate.getLifecycleStatus())
                .applicantUserId(applicantUserId)
                .reason("publish route version")
                .build();
    }

    private void requireDraftCandidate(MesProRouteVersionDO candidate) {
        if (!MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT.equals(candidate.getLifecycleStatus())) {
            throw exception(PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE,
                    candidate.getId(), candidate.getLifecycleStatus());
        }
    }

    private boolean isAlreadyActive(MesProRouteVersionDO candidate) {
        return Boolean.TRUE.equals(candidate.getActive())
                && MesProRouteVersionLifecycleServiceImpl.STATUS_ACTIVE.equals(candidate.getLifecycleStatus());
    }

    private Long requireApplicantUserId() {
        Long applicantUserId = SecurityFrameworkUtils.getLoginUserId();
        if (applicantUserId == null) {
            throw new IllegalStateException("route version publish applicant is required");
        }
        return applicantUserId;
    }

}
