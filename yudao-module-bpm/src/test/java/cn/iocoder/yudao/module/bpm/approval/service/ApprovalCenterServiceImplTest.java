package cn.iocoder.yudao.module.bpm.approval.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalModuleCode;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskReviewResult;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskCapability;
import cn.iocoder.yudao.module.bpm.approval.core.ApprovalTaskViewType;
import cn.iocoder.yudao.module.bpm.approval.service.provider.ApprovalTaskProvider;
import cn.iocoder.yudao.module.bpm.approval.service.provider.ApprovalTaskProviderRegistry;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.enums.permission.RoleCodeEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApprovalCenterServiceImplTest {

    @Mock
    private PermissionApi permissionApi;
    @Mock
    private AdminUserApi adminUserApi;

    @Test
    void getTaskPageFailsFastWhenRequestedModuleIsNotRegistered() {
        ApprovalCenterService service = new ApprovalCenterServiceImpl(new ApprovalTaskProviderRegistry(List.of()),
                permissionApi, adminUserApi);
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
                List.of(summary("showroom-old", LocalDateTime.parse("2026-06-23T09:00:00"))),
                loginUserId -> true);
        ApprovalCenterService service = new ApprovalCenterServiceImpl(
                new ApprovalTaskProviderRegistry(List.of(provider)), permissionApi, adminUserApi);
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
                List.of(summary("showroom-new", LocalDateTime.parse("2026-06-23T11:00:00"))),
                loginUserId -> true);
        ApprovalTaskProvider edhr = provider(ApprovalModuleCode.EDHR, Set.of(ApprovalTaskViewType.TODO),
                List.of(summary("edhr-old", LocalDateTime.parse("2026-06-23T10:00:00"))),
                loginUserId -> true);
        ApprovalCenterService service = new ApprovalCenterServiceImpl(
                new ApprovalTaskProviderRegistry(List.of(showroom, edhr)), permissionApi, adminUserApi);
        ApprovalTaskQuery query = new ApprovalTaskQuery()
                .setViewType(ApprovalTaskViewType.TODO)
                .setPageNo(1)
                .setPageSize(10);

        PageResult<ApprovalTaskSummary> page = service.getTaskPage(100L, query);

        assertEquals(2L, page.getTotal());
        assertEquals("showroom-new", page.getList().get(0).getId());
        assertEquals("edhr-old", page.getList().get(1).getId());
    }

    @Test
    void listProvidersHidesSrmModuleWhenUserLacksSrmAdminRole() {
        ApprovalTaskProvider showroom = provider(ApprovalModuleCode.SHOWROOM, Set.of(ApprovalTaskViewType.TODO),
                List.of(summary("showroom-new", LocalDateTime.parse("2026-06-23T11:00:00"))),
                loginUserId -> true);
        ApprovalTaskProvider srm = provider(ApprovalModuleCode.SRM, Set.of(ApprovalTaskViewType.TODO),
                List.of(summary("srm-new", LocalDateTime.parse("2026-06-23T12:00:00"))),
                loginUserId -> false);
        ApprovalCenterService service = new ApprovalCenterServiceImpl(
                new ApprovalTaskProviderRegistry(List.of(showroom, srm)), permissionApi, adminUserApi);

        List<ApprovalProviderDescriptor> descriptors = service.listProviders(100L);

        assertEquals(1, descriptors.size());
        assertEquals(ApprovalModuleCode.SHOWROOM, descriptors.get(0).getModuleCode());
    }

    @Test
    void listProvidersKeepsSrmModuleWhenUserHasSrmAdminRole() {
        ApprovalTaskProvider showroom = provider(ApprovalModuleCode.SHOWROOM, Set.of(ApprovalTaskViewType.TODO),
                List.of(summary("showroom-new", LocalDateTime.parse("2026-06-23T11:00:00"))),
                loginUserId -> true);
        ApprovalTaskProvider srm = provider(ApprovalModuleCode.SRM, Set.of(ApprovalTaskViewType.TODO),
                List.of(summary("srm-new", LocalDateTime.parse("2026-06-23T12:00:00"))),
                loginUserId -> true);
        ApprovalCenterService service = new ApprovalCenterServiceImpl(
                new ApprovalTaskProviderRegistry(List.of(showroom, srm)), permissionApi, adminUserApi);

        List<ApprovalProviderDescriptor> descriptors = service.listProviders(100L);

        assertEquals(2, descriptors.size());
        assertTrue(descriptors.stream().anyMatch(item -> item.getModuleCode() == ApprovalModuleCode.SRM));
    }

    @Test
    void getTaskPageMarksGlobalViewWhenLoginUserHasApprovalAdminRole() {
        when(permissionApi.hasAnyRolesOrSuperAdmin(100L, RoleCodeEnum.APPROVAL_ADMIN.getCode())).thenReturn(true);
        ApprovalTaskProvider provider = provider(ApprovalModuleCode.BPM, Set.of(ApprovalTaskViewType.TODO),
                List.of(summary("global-row", LocalDateTime.parse("2026-06-23T11:00:00"))), loginUserId -> true);
        ApprovalCenterService service = new ApprovalCenterServiceImpl(
                new ApprovalTaskProviderRegistry(List.of(provider)), permissionApi, adminUserApi);

        PageResult<ApprovalTaskSummary> page = service.getTaskPage(100L, new ApprovalTaskQuery()
                .setModuleCode(ApprovalModuleCode.BPM)
                .setViewType(ApprovalTaskViewType.TODO)
                .setPageNo(1)
                .setPageSize(10));

        assertEquals(1L, page.getTotal());
    }

    @Test
    void reviewTaskRejectRequiresReasonBeforeProviderDispatch() {
        AtomicBoolean dispatched = new AtomicBoolean(false);
        ApprovalTaskProvider provider = reviewProvider(ApprovalModuleCode.MES_FEEDBACK, loginUserId -> true,
                context -> dispatched.set(true));
        ApprovalCenterService service = new ApprovalCenterServiceImpl(
                new ApprovalTaskProviderRegistry(List.of(provider)), permissionApi, adminUserApi);
        ApprovalTaskReviewCommand command = new ApprovalTaskReviewCommand()
                .setModuleCode(ApprovalModuleCode.MES_FEEDBACK)
                .setSourceTaskType("MES_PRO_FEEDBACK")
                .setSourceTaskId("9001")
                .setResult(ApprovalTaskReviewResult.REJECT)
                .setReason("  ")
                .setSignaturePassword("secret");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.reviewTask(100L, command));

        assertEquals("APPROVAL_REJECT_REASON_REQUIRED", ex.getMessage());
        assertFalse(dispatched.get());
    }

    @Test
    void reviewTaskRequiresSignaturePasswordBeforeProviderDispatch() {
        AtomicBoolean dispatched = new AtomicBoolean(false);
        ApprovalTaskProvider provider = reviewProvider(ApprovalModuleCode.MES_FEEDBACK, loginUserId -> true,
                context -> dispatched.set(true));
        ApprovalCenterService service = new ApprovalCenterServiceImpl(
                new ApprovalTaskProviderRegistry(List.of(provider)), permissionApi, adminUserApi);

        ApprovalTaskReviewCommand command = new ApprovalTaskReviewCommand()
                .setModuleCode(ApprovalModuleCode.MES_FEEDBACK)
                .setSourceTaskType("MES_PRO_FEEDBACK")
                .setSourceTaskId("9001")
                .setResult(ApprovalTaskReviewResult.APPROVE);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.reviewTask(100L, command));

        assertEquals("APPROVAL_SIGNATURE_PASSWORD_REQUIRED", ex.getMessage());
        assertFalse(dispatched.get());
    }

    @Test
    void reviewTaskDispatchesToVisibleProviderWithGlobalFlag() {
        when(permissionApi.hasAnyRolesOrSuperAdmin(100L, RoleCodeEnum.APPROVAL_ADMIN.getCode())).thenReturn(true);
        AtomicReference<ApprovalTaskReviewContext> captured = new AtomicReference<>();
        ApprovalTaskProvider provider = reviewProvider(ApprovalModuleCode.MES_FEEDBACK, loginUserId -> true,
                captured::set);
        ApprovalCenterService service = new ApprovalCenterServiceImpl(
                new ApprovalTaskProviderRegistry(List.of(provider)), permissionApi, adminUserApi);

        service.reviewTask(100L, new ApprovalTaskReviewCommand()
                .setModuleCode(ApprovalModuleCode.MES_FEEDBACK)
                .setSourceTaskType("MES_PRO_FEEDBACK")
                .setSourceTaskId("9001")
                .setBusinessKey("9001")
                .setResult(ApprovalTaskReviewResult.APPROVE)
                .setSignaturePassword("secret"));

        assertEquals(100L, captured.get().getLoginUserId());
        assertEquals(ApprovalModuleCode.MES_FEEDBACK, captured.get().getModuleCode());
        assertEquals("MES_PRO_FEEDBACK", captured.get().getSourceTaskType());
        assertEquals("9001", captured.get().getSourceTaskId());
        assertEquals(ApprovalTaskReviewResult.APPROVE, captured.get().getResult());
        assertEquals("secret", captured.get().getSignaturePassword());
        assertTrue(captured.get().isGlobalView());
        verify(adminUserApi).validatePassword(100L, "secret");
    }

    private static ApprovalTaskProvider provider(ApprovalModuleCode moduleCode,
                                                  Set<ApprovalTaskViewType> supportedViewTypes,
                                                  List<ApprovalTaskSummary> rows,
                                                  Predicate<Long> visibilityPredicate) {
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
            public boolean isVisibleTo(Long loginUserId) {
                return visibilityPredicate.test(loginUserId);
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

    private static ApprovalTaskProvider reviewProvider(ApprovalModuleCode moduleCode,
                                                       Predicate<Long> visibilityPredicate,
                                                       Consumer<ApprovalTaskReviewContext> reviewer) {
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
                return Set.of(ApprovalTaskViewType.TODO);
            }

            @Override
            public Set<ApprovalTaskCapability> getCapabilities() {
                return Set.of(ApprovalTaskCapability.TIMELINE);
            }

            @Override
            public boolean isVisibleTo(Long loginUserId) {
                return visibilityPredicate.test(loginUserId);
            }

            @Override
            public PageResult<ApprovalTaskSummary> page(ApprovalTaskQueryContext context) {
                return new PageResult<>(List.of(), 0L);
            }

            @Override
            public List<ApprovalTaskTimelineEntry> listTimeline(ApprovalTaskTimelineQueryContext context) {
                return List.of();
            }

            @Override
            public void review(ApprovalTaskReviewContext context) {
                reviewer.accept(context);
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
