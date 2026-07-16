package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteVersionApprovalServiceTest {

    @InjectMocks
    private MesProRouteVersionApprovalServiceImpl approvalService;

    @Mock
    private MesProRouteVersionMapper routeVersionMapper;
    @Mock
    private MesProRouteVersionLifecycleService lifecycleService;

    @Test
    void approveCallback_shouldPublishOnlyMatchingCandidateIdempotently() {
        MesProRouteVersionDO pending = pendingCandidate();
        MesProRouteVersionDO published = MesProRouteVersionDO.builder()
                .id(pending.getId())
                .routeId(pending.getRouteId())
                .versionNo(pending.getVersionNo())
                .active(Boolean.TRUE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_ACTIVE)
                .approvalProcessInstanceId(pending.getApprovalProcessInstanceId())
                .build();
        when(routeVersionMapper.selectByApprovalProcessInstanceId(88001L)).thenReturn(pending);
        when(lifecycleService.publishCandidate(pending.getId())).thenReturn(published);

        MesProRouteVersionApprovalResult result = approvalService.handleApprovalCallback(
                88001L, "BPM-88001-APPROVE", "APPROVED", null, 501L);

        assertEquals(pending.getId(), result.routeVersionId());
        assertEquals(MesProRouteVersionLifecycleServiceImpl.STATUS_ACTIVE, result.lifecycleStatus());
        assertEquals("APPROVED", result.approvalResult());
        assertEquals("PROCESSED", result.processedResult());
        verify(lifecycleService).publishCandidate(pending.getId());

        MesProRouteVersionDO alreadyActive = published;
        when(routeVersionMapper.selectByApprovalProcessInstanceId(88001L)).thenReturn(alreadyActive);

        MesProRouteVersionApprovalResult duplicate = approvalService.handleApprovalCallback(
                88001L, "BPM-88001-APPROVE", "APPROVED", null, 501L);

        assertEquals("DUPLICATE", duplicate.processedResult());
        verify(lifecycleService).publishCandidate(pending.getId());
    }

    @Test
    void rejectCallback_shouldKeepCurrentActiveVersion() {
        MesProRouteVersionDO pending = pendingCandidate();
        when(routeVersionMapper.selectByApprovalProcessInstanceId(88001L)).thenReturn(pending);

        MesProRouteVersionApprovalResult result = approvalService.handleApprovalCallback(
                88001L, "BPM-88001-REJECT", "REJECTED", "资料不完整", 502L);

        ArgumentCaptor<MesProRouteVersionDO> captor = ArgumentCaptor.forClass(MesProRouteVersionDO.class);
        verify(routeVersionMapper).updateById(captor.capture());
        assertEquals(pending.getId(), captor.getValue().getId());
        assertEquals(MesProRouteVersionLifecycleServiceImpl.STATUS_REJECTED, captor.getValue().getLifecycleStatus());
        assertEquals("资料不完整", captor.getValue().getRemark());
        assertEquals(MesProRouteVersionLifecycleServiceImpl.STATUS_REJECTED, result.lifecycleStatus());
        assertEquals("REJECTED", result.approvalResult());
        verify(lifecycleService, never()).publishCandidate(pending.getId());
    }

    @Test
    void callback_shouldRejectUnknownApprovalInstance() {
        when(routeVersionMapper.selectByApprovalProcessInstanceId(88002L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> approvalService.handleApprovalCallback(88002L, "BPM-88002-APPROVE",
                        "APPROVED", null, 501L));

        assertEquals(ErrorCodeConstants.PRO_ROUTE_VERSION_APPROVAL_NOT_EXISTS.getCode(), ex.getCode());
    }

    private MesProRouteVersionDO pendingCandidate() {
        return MesProRouteVersionDO.builder()
                .id(77001L)
                .routeId(9001L)
                .versionNo("V2")
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_PENDING_APPROVAL)
                .sourceRouteVersionId(77000L)
                .approvalProcessInstanceId(88001L)
                .routeSnapshotJson("{\"routeId\":9001,\"configSnapshots\":{\"flowGraph\":{},\"products\":[],\"scheduleConfigs\":[],\"batchUseConfigs\":[]}}")
                .build();
    }
}
