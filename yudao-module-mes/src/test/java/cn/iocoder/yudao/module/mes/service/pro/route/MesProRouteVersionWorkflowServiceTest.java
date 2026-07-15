package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.version.MesProRouteVersionBlockerRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.version.MesProRouteVersionCreateReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteVersionWorkflowServiceTest {

    @InjectMocks
    private MesProRouteVersionWorkflowServiceImpl service;

    @Mock
    private MesProRouteVersionMapper routeVersionMapper;

    @Test
    void createCandidate_shouldCopyCurrentActiveSnapshotAsDraft() {
        MesProRouteVersionDO active = activeVersion();
        when(routeVersionMapper.selectActiveByRouteId(9001L)).thenReturn(active);
        when(routeVersionMapper.selectMaxVersionNoByRouteId(9001L)).thenReturn("V1");
        MesProRouteVersionCreateReqVO reqVO = new MesProRouteVersionCreateReqVO();
        reqVO.setRouteId(9001L);
        reqVO.setSourceRouteVersionId(1001L);
        reqVO.setChangeReason("调整排产能力");

        MesProRouteVersionDO candidate = service.createCandidate(reqVO);

        ArgumentCaptor<MesProRouteVersionDO> captor = ArgumentCaptor.forClass(MesProRouteVersionDO.class);
        verify(routeVersionMapper).insert(captor.capture());
        assertEquals("V2", captor.getValue().getVersionNo());
        assertEquals(Boolean.FALSE, captor.getValue().getActive());
        assertEquals(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT, captor.getValue().getLifecycleStatus());
        assertEquals(active.getId(), captor.getValue().getSourceRouteVersionId());
        assertEquals(active.getRouteSnapshotJson(), captor.getValue().getRouteSnapshotJson());
        assertEquals("V2", candidate.getVersionNo());
    }

    @Test
    void createCandidate_shouldRejectSourceDrift() {
        MesProRouteVersionDO active = activeVersion();
        when(routeVersionMapper.selectActiveByRouteId(9001L)).thenReturn(active);
        MesProRouteVersionCreateReqVO reqVO = new MesProRouteVersionCreateReqVO();
        reqVO.setRouteId(9001L);
        reqVO.setSourceRouteVersionId(9999L);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.createCandidate(reqVO));

        assertEquals(ErrorCodeConstants.PRO_ROUTE_VERSION_CONFLICT.getCode(), ex.getCode());
    }

    @Test
    void submitCandidate_shouldRequireCompleteSnapshotAndMarkReadyToPublish() {
        MesProRouteVersionDO active = activeVersion();
        MesProRouteVersionDO candidate = draftCandidate(active);
        when(routeVersionMapper.selectById(candidate.getId())).thenReturn(candidate);
        when(routeVersionMapper.selectActiveByRouteId(candidate.getRouteId())).thenReturn(active);

        MesProRouteVersionDO submitted = service.submitCandidate(candidate.getId());

        ArgumentCaptor<MesProRouteVersionDO> captor = ArgumentCaptor.forClass(MesProRouteVersionDO.class);
        verify(routeVersionMapper).updateById(captor.capture());
        assertEquals(candidate.getId(), captor.getValue().getId());
        assertEquals(MesProRouteVersionLifecycleServiceImpl.STATUS_READY_TO_PUBLISH, captor.getValue().getLifecycleStatus());
        assertNotNull(captor.getValue().getSubmittedTime());
        assertEquals(MesProRouteVersionLifecycleServiceImpl.STATUS_READY_TO_PUBLISH, submitted.getLifecycleStatus());
    }

    @Test
    void getPublishBlockers_shouldExposeDriftAndSnapshotProblems() {
        MesProRouteVersionDO candidate = draftCandidate(activeVersion());
        candidate.setSourceRouteVersionId(1111L);
        candidate.setRouteSnapshotJson("{\"routeId\":9001}");
        when(routeVersionMapper.selectById(candidate.getId())).thenReturn(candidate);
        when(routeVersionMapper.selectActiveByRouteId(candidate.getRouteId())).thenReturn(activeVersion());

        MesProRouteVersionBlockerRespVO blockers = service.getPublishBlockers(candidate.getId());

        assertFalse(blockers.getPublishable());
        assertTrue(blockers.getBlockers().contains("source active version drifted"));
        assertTrue(blockers.getBlockers().contains("route version snapshot is incomplete"));
    }

    @Test
    void cancelCandidate_shouldNotAllowActiveVersion() {
        MesProRouteVersionDO active = activeVersion();
        when(routeVersionMapper.selectById(active.getId())).thenReturn(active);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.cancelCandidate(active.getId()));

        assertEquals(ErrorCodeConstants.PRO_ROUTE_VERSION_CANDIDATE_NOT_PUBLISHABLE.getCode(), ex.getCode());
    }

    @Test
    void listByRouteId_shouldDelegateToMapper() {
        when(routeVersionMapper.selectListByRouteId(9001L)).thenReturn(List.of(activeVersion()));

        assertEquals(1, service.listByRouteId(9001L).size());
    }

    private MesProRouteVersionDO activeVersion() {
        return MesProRouteVersionDO.builder()
                .id(1001L)
                .routeId(9001L)
                .versionNo("V1")
                .active(Boolean.TRUE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_ACTIVE)
                .routeSnapshotJson("{\"routeId\":9001,\"configSnapshots\":{\"flowGraph\":{},\"products\":[],\"scheduleConfigs\":[],\"batchUseConfigs\":[]}}")
                .build();
    }

    private MesProRouteVersionDO draftCandidate(MesProRouteVersionDO active) {
        return MesProRouteVersionDO.builder()
                .id(1002L)
                .routeId(active.getRouteId())
                .versionNo("V2")
                .active(Boolean.FALSE)
                .lifecycleStatus(MesProRouteVersionLifecycleServiceImpl.STATUS_DRAFT)
                .sourceRouteVersionId(active.getId())
                .routeSnapshotJson(active.getRouteSnapshotJson())
                .build();
    }
}
