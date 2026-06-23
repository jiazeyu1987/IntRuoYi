package cn.iocoder.yudao.module.bpm.approval.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskViewType;
import cn.iocoder.yudao.module.bpm.approval.service.provider.ApprovalTaskProvider;
import cn.iocoder.yudao.module.bpm.approval.service.provider.ApprovalTaskProviderRegistry;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class ApprovalCenterServiceImpl implements ApprovalCenterService {

    private final ApprovalTaskProviderRegistry providerRegistry;

    public ApprovalCenterServiceImpl(ApprovalTaskProviderRegistry providerRegistry) {
        this.providerRegistry = providerRegistry;
    }

    @Override
    public List<ApprovalProviderDescriptor> listProviders() {
        return providerRegistry.listProviderDescriptors();
    }

    @Override
    public PageResult<ApprovalTaskSummary> getTaskPage(Long loginUserId, ApprovalTaskQuery query) {
        Objects.requireNonNull(loginUserId, "APPROVAL_LOGIN_USER_REQUIRED");
        ApprovalTaskQuery safeQuery = query == null ? new ApprovalTaskQuery() : query;
        ApprovalTaskViewType viewType = Objects.requireNonNull(safeQuery.getViewType(),
                "APPROVAL_VIEW_TYPE_REQUIRED");
        if (safeQuery.getModuleCode() != null) {
            ApprovalTaskProvider provider = providerRegistry.requireProvider(safeQuery.getModuleCode());
            assertViewSupported(provider, viewType);
            return requirePage(provider.page(toContext(loginUserId, provider, safeQuery)));
        }

        List<ApprovalTaskProvider> matchedProviders = providerRegistry.listProviders().stream()
                .filter(provider -> provider.getSupportedViewTypes().contains(viewType))
                .toList();
        if (matchedProviders.isEmpty()) {
            throw new IllegalArgumentException("APPROVAL_VIEW_TYPE_UNSUPPORTED: no provider supports " + viewType);
        }
        List<ApprovalTaskSummary> rows = matchedProviders.stream()
                .flatMap(provider -> requirePage(provider.page(toContext(loginUserId, provider, safeQuery)))
                        .getList().stream())
                .sorted(Comparator.comparing(ApprovalCenterServiceImpl::sortTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        return pageRows(rows, safeQuery.getPageNo(), safeQuery.getPageSize());
    }

    private static ApprovalTaskQueryContext toContext(Long loginUserId, ApprovalTaskProvider provider,
                                                      ApprovalTaskQuery query) {
        return ApprovalTaskQueryContext.of(loginUserId, query.getViewType(), provider.getModuleCode(),
                query.getKeyword(), query.getPageNo(), query.getPageSize());
    }

    private static void assertViewSupported(ApprovalTaskProvider provider, ApprovalTaskViewType viewType) {
        if (!provider.getSupportedViewTypes().contains(viewType)) {
            throw new IllegalArgumentException("APPROVAL_VIEW_TYPE_UNSUPPORTED: "
                    + provider.getModuleCode() + " does not support " + viewType);
        }
    }

    private static PageResult<ApprovalTaskSummary> requirePage(PageResult<ApprovalTaskSummary> page) {
        Objects.requireNonNull(page, "APPROVAL_ADAPTER_PAGE_REQUIRED");
        Objects.requireNonNull(page.getList(), "APPROVAL_ADAPTER_PAGE_LIST_REQUIRED");
        return page;
    }

    private static PageResult<ApprovalTaskSummary> pageRows(List<ApprovalTaskSummary> rows,
                                                            Integer pageNo, Integer pageSize) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
        int fromIndex = Math.min((safePageNo - 1) * safePageSize, rows.size());
        int toIndex = Math.min(fromIndex + safePageSize, rows.size());
        return new PageResult<>(rows.subList(fromIndex, toIndex), (long) rows.size());
    }

    private static LocalDateTime sortTime(ApprovalTaskSummary summary) {
        if (summary.getTaskCreatedAt() != null) {
            return summary.getTaskCreatedAt();
        }
        return summary.getInitiatedAt();
    }
}
