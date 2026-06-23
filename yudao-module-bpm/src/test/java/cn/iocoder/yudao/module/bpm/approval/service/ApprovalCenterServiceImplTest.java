package cn.iocoder.yudao.module.bpm.approval.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalModuleCode;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskCapability;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskViewType;
import cn.iocoder.yudao.module.bpm.approval.service.provider.ApprovalTaskProvider;
import cn.iocoder.yudao.module.bpm.approval.service.provider.ApprovalTaskProviderRegistry;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApprovalCenterServiceImplTest {

    @Test
    void getTaskPageFailsFastWhenRequestedModuleIsNotRegistered() {
        ApprovalCenterService service = new ApprovalCenterServiceImpl(new ApprovalTaskProviderRegistry(List.of()));
        ApprovalTaskQuery query = new ApprovalTaskQuery()
                .setViewType(ApprovalTaskViewType.TODO)
                .setModuleCode(ApprovalModuleCode.DCC)
                .setPageNo(1)
                .setPageSize(10);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.getTaskPage(100L, query));

        assertTrue(ex.getMessage().contains("APPROVAL_ADAPTER_NOT_REGISTERED"));
        assertTrue(ex.getMessage().contains("DCC"));
    }

    @Test
    void getTaskPageFailsFastWhenModuleDoesNotSupportViewType() {
        ApprovalTaskProvider provider = provider(ApprovalModuleCode.SHOWROOM, Set.of(ApprovalTaskViewType.TODO),
                List.of(summary("showroom-old", LocalDateTime.parse("2026-06-23T09:00:00"))));
        ApprovalCenterService service = new ApprovalCenterServiceImpl(new ApprovalTaskProviderRegistry(List.of(provider)));
        ApprovalTaskQuery query = new ApprovalTaskQuery()
                .setViewType(ApprovalTaskViewType.CC)
                .setModuleCode(ApprovalModuleCode.SHOWROOM)
                .setPageNo(1)
                .setPageSize(10);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.getTaskPage(100L, query));

        assertTrue(ex.getMessage().contains("APPROVAL_VIEW_TYPE_UNSUPPORTED"));
        assertTrue(ex.getMessage().contains("SHOWROOM"));
        assertTrue(ex.getMessage().contains("CC"));
    }

    @Test
    void getTaskPageAggregatesProvidersAndSortsByTaskCreatedAtDesc() {
        ApprovalTaskProvider showroom = provider(ApprovalModuleCode.SHOWROOM, Set.of(ApprovalTaskViewType.TODO),
                List.of(summary("showroom-new", LocalDateTime.parse("2026-06-23T11:00:00"))));
        ApprovalTaskProvider edhr = provider(ApprovalModuleCode.EDHR, Set.of(ApprovalTaskViewType.TODO),
                List.of(summary("edhr-old", LocalDateTime.parse("2026-06-23T10:00:00"))));
        ApprovalCenterService service = new ApprovalCenterServiceImpl(
                new ApprovalTaskProviderRegistry(List.of(showroom, edhr)));
        ApprovalTaskQuery query = new ApprovalTaskQuery()
                .setViewType(ApprovalTaskViewType.TODO)
                .setPageNo(1)
                .setPageSize(10);

        PageResult<ApprovalTaskSummary> page = service.getTaskPage(100L, query);

        assertEquals(2L, page.getTotal());
        assertEquals("showroom-new", page.getList().get(0).getId());
        assertEquals("edhr-old", page.getList().get(1).getId());
    }

    private static ApprovalTaskProvider provider(ApprovalModuleCode moduleCode,
                                                 Set<ApprovalTaskViewType> supportedViewTypes,
                                                 List<ApprovalTaskSummary> rows) {
        return new ApprovalTaskProvider() {

            @Override
            public ApprovalModuleCode getModuleCode() {
                return moduleCode;
            }

            @Override
            public String getModuleName() {
                return moduleCode.name();
            }

            @Override
            public String getProviderCode() {
                return moduleCode.name().toLowerCase() + "-provider";
            }

            @Override
            public String getProviderVersion() {
                return "phase1";
            }

            @Override
            public Set<ApprovalTaskViewType> getSupportedViewTypes() {
                return supportedViewTypes;
            }

            @Override
            public Set<ApprovalTaskCapability> getCapabilities() {
                return Set.of(ApprovalTaskCapability.TIMELINE);
            }

            @Override
            public PageResult<ApprovalTaskSummary> page(ApprovalTaskQueryContext context) {
                assertEquals(100L, context.getLoginUserId());
                assertEquals(ApprovalTaskViewType.TODO, context.getViewType());
                return new PageResult<>(rows, (long) rows.size());
            }

            @Override
            public List<ApprovalTaskTimelineEntry> listTimeline(ApprovalTaskTimelineQueryContext context) {
                return List.of();
            }
        };
    }

    private static ApprovalTaskSummary summary(String id, LocalDateTime taskCreatedAt) {
        return ApprovalTaskSummary.builder()
                .id(id)
                .moduleCode(ApprovalModuleCode.SHOWROOM)
                .sourceTaskType("TEST_TASK")
                .sourceTaskId(id)
                .businessTitle(id)
                .detailRoute("/test/detail")
                .taskCreatedAt(taskCreatedAt)
                .capabilities(Set.of(ApprovalTaskCapability.TIMELINE))
                .build();
    }
}
