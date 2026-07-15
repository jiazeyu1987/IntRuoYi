package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_PROCESS_IDENTITY_AMBIGUOUS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_PROCESS_IDENTITY_NOT_FOUND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MesProRouteProcessServiceImplTest {

    @InjectMocks
    private MesProRouteProcessServiceImpl routeProcessService;

    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProProcessMapper processMapper;
    @Mock
    private MesProRouteProductService routeProductService;
    @Mock
    private MesProProcessService processService;
    @Mock
    private MesProRouteService routeService;
    @Mock
    private MesProRouteProcessFlowService routeProcessFlowService;

    @Test
    void deleteRouteProcess_shouldCleanupFlowEdgesAndLayoutForDeletedProcess() {
        Long routeId = 9101L;
        Long routeProcessId = 9102L;
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(routeProcessId)
                .routeId(routeId)
                .processId(9103L)
                .sort(1)
                .build();
        when(routeProcessMapper.selectById(routeProcessId)).thenReturn(routeProcess);

        routeProcessService.deleteRouteProcess(routeProcessId);

        verify(routeProcessMapper).deleteById(routeProcessId);
        verify(routeProcessFlowService).deleteByRouteProcessId(routeId, routeProcessId);
        verify(routeService).maintainRouteVersionAfterProcessChange(routeId);
    }

    @Test
    void resolveCurrentRouteProcess_shouldReturnDirectCurrentRelation() {
        MesProRouteProcessDO current = MesProRouteProcessDO.builder()
                .id(101L).routeId(11L).processId(21L).build();
        when(routeProcessMapper.selectByRouteIdAndProcessId(11L, 21L)).thenReturn(current);

        MesProRouteProcessDO result = routeProcessService.resolveCurrentRouteProcess(null, 11L, 21L);

        assertSame(current, result);
        verifyNoInteractions(processMapper);
    }

    @Test
    void resolveCurrentRouteProcess_shouldUseHistoricalRouteProcessIdentity() {
        MesProRouteProcessDO historical = MesProRouteProcessDO.builder()
                .id(102L).routeId(11L).processId(22L).build();
        MesProProcessDO legacyProcess = MesProProcessDO.builder()
                .id(22L).code("OP-10").name("旧工序").build();
        MesProProcessDO currentProcess = MesProProcessDO.builder()
                .id(23L).code("OP-10").name("当前工序").build();
        MesProRouteProcessDO current = MesProRouteProcessDO.builder()
                .id(103L).routeId(11L).processId(23L).build();
        when(routeProcessMapper.selectById(102L)).thenReturn(null);
        when(routeProcessMapper.selectByIdIgnoreDeleted(102L)).thenReturn(historical);
        when(routeProcessMapper.selectByRouteIdAndProcessId(11L, 22L)).thenReturn(null);
        when(processMapper.selectByIdIgnoreDeleted(22L)).thenReturn(legacyProcess);
        when(processMapper.selectListByCode("OP-10")).thenReturn(List.of(currentProcess));
        when(routeProcessMapper.selectListByRouteIdAndProcessIds(11L, List.of(23L))).thenReturn(List.of(current));

        MesProRouteProcessDO result = routeProcessService.resolveCurrentRouteProcess(102L, 11L, 999L);

        assertSame(current, result);
    }

    @Test
    void resolveCurrentRouteProcess_shouldResolveCurrentRelationWhenRouteIdMissing() {
        MesProRouteProcessDO current = MesProRouteProcessDO.builder()
                .id(101L).routeId(11L).processId(21L).build();
        when(routeProcessMapper.selectById(101L)).thenReturn(current);

        MesProRouteProcessDO result = routeProcessService.resolveCurrentRouteProcess(101L, null, null);

        assertSame(current, result);
        verifyNoInteractions(processMapper);
    }

    @Test
    void resolveCurrentRouteProcess_shouldUseHistoricalRouteFromSnapshotWhenRouteIdMissing() {
        MesProRouteProcessDO historical = MesProRouteProcessDO.builder()
                .id(102L).routeId(11L).processId(22L).build();
        MesProProcessDO legacyProcess = MesProProcessDO.builder()
                .id(22L).code("OP-10").name("旧工序").build();
        MesProProcessDO currentProcess = MesProProcessDO.builder()
                .id(23L).code("OP-10").name("当前工序").build();
        MesProRouteProcessDO current = MesProRouteProcessDO.builder()
                .id(103L).routeId(11L).processId(23L).build();
        when(routeProcessMapper.selectById(102L)).thenReturn(null);
        when(routeProcessMapper.selectByIdIgnoreDeleted(102L)).thenReturn(historical);
        when(routeProcessMapper.selectByRouteIdAndProcessId(11L, 22L)).thenReturn(null);
        when(processMapper.selectByIdIgnoreDeleted(22L)).thenReturn(legacyProcess);
        when(processMapper.selectListByCode("OP-10")).thenReturn(List.of(currentProcess));
        when(routeProcessMapper.selectListByRouteIdAndProcessIds(11L, List.of(23L))).thenReturn(List.of(current));

        MesProRouteProcessDO result = routeProcessService.resolveCurrentRouteProcess(102L, null, null);

        assertSame(current, result);
    }

    @Test
    void resolveCurrentRouteProcess_shouldMapLegacyProcessCodeWithoutRouteProcessSnapshot() {
        MesProProcessDO legacyProcess = MesProProcessDO.builder()
                .id(22L).code("OP-10").name("旧工序").build();
        MesProProcessDO currentProcess = MesProProcessDO.builder()
                .id(23L).code("OP-10").name("当前工序").build();
        MesProRouteProcessDO current = MesProRouteProcessDO.builder()
                .id(103L).routeId(11L).processId(23L).build();
        when(routeProcessMapper.selectByRouteIdAndProcessId(11L, 22L)).thenReturn(null);
        when(processMapper.selectByIdIgnoreDeleted(22L)).thenReturn(legacyProcess);
        when(processMapper.selectListByCode("OP-10")).thenReturn(List.of(currentProcess));
        when(routeProcessMapper.selectListByRouteIdAndProcessIds(11L, List.of(23L))).thenReturn(List.of(current));

        MesProRouteProcessDO result = routeProcessService.resolveCurrentRouteProcess(null, 11L, 22L);

        assertSame(current, result);
    }

    @Test
    void resolveCurrentRouteProcess_shouldFailWhenIdentityIsMissing() {
        when(routeProcessMapper.selectByRouteIdAndProcessId(11L, 22L)).thenReturn(null);
        when(processMapper.selectByIdIgnoreDeleted(22L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> routeProcessService.resolveCurrentRouteProcess(null, 11L, 22L));

        assertEquals(PRO_ROUTE_PROCESS_IDENTITY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void resolveCurrentRouteProcess_shouldFailWhenIdentityIsAmbiguous() {
        MesProProcessDO legacyProcess = MesProProcessDO.builder()
                .id(22L).code("OP-10").name("旧工序").build();
        MesProProcessDO currentProcess1 = MesProProcessDO.builder()
                .id(23L).code("OP-10").name("当前工序1").build();
        MesProProcessDO currentProcess2 = MesProProcessDO.builder()
                .id(24L).code("OP-10").name("当前工序2").build();
        MesProRouteProcessDO candidate1 = MesProRouteProcessDO.builder()
                .id(103L).routeId(11L).processId(23L).build();
        MesProRouteProcessDO candidate2 = MesProRouteProcessDO.builder()
                .id(104L).routeId(11L).processId(24L).build();
        when(routeProcessMapper.selectByRouteIdAndProcessId(11L, 22L)).thenReturn(null);
        when(processMapper.selectByIdIgnoreDeleted(22L)).thenReturn(legacyProcess);
        when(processMapper.selectListByCode("OP-10")).thenReturn(List.of(currentProcess1, currentProcess2));
        when(routeProcessMapper.selectListByRouteIdAndProcessIds(11L, List.of(23L, 24L)))
                .thenReturn(List.of(candidate1, candidate2));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> routeProcessService.resolveCurrentRouteProcess(null, 11L, 22L));

        assertEquals(PRO_ROUTE_PROCESS_IDENTITY_AMBIGUOUS.getCode(), ex.getCode());
    }

    @Test
    void getProcessIdentityMap_shouldMapHistoricalAliasesToRequestedProcess() {
        MesProProcessDO currentProcess = MesProProcessDO.builder()
                .id(23L).code("OP-10").name("当前工序").build();
        MesProProcessDO legacyProcess = MesProProcessDO.builder()
                .id(22L).code("OP-10").name("旧工序").build();
        when(processMapper.selectListByIdsIgnoreDeleted(List.of(23L))).thenReturn(List.of(currentProcess));
        when(processMapper.selectListByCodesIgnoreDeleted(
                argThat(codes -> codes.size() == 1 && codes.contains("OP-10"))))
                .thenReturn(List.of(legacyProcess, currentProcess));

        Map<Long, Long> identityMap = routeProcessService.getProcessIdentityMap(List.of(23L));

        assertEquals(Map.of(22L, 23L, 23L, 23L), identityMap);
    }

    @Test
    void getProcessIdentityMap_shouldPreserveExplicitTargetsWhenTargetCodesDuplicate() {
        MesProProcessDO historicalTarget = MesProProcessDO.builder()
                .id(900394L).code("Z2630").name("历史吹球囊成型").build();
        MesProProcessDO currentTarget = MesProProcessDO.builder()
                .id(922894L).code("Z2630").name("当前吹球囊成型").build();
        when(processMapper.selectListByIdsIgnoreDeleted(List.of(900394L, 922894L)))
                .thenReturn(List.of(historicalTarget, currentTarget));
        when(processMapper.selectListByCodesIgnoreDeleted(
                argThat(codes -> codes.size() == 1 && codes.contains("Z2630"))))
                .thenReturn(List.of(historicalTarget, currentTarget));

        Map<Long, Long> identityMap =
                routeProcessService.getProcessIdentityMap(List.of(900394L, 922894L));

        assertEquals(Map.of(900394L, 900394L, 922894L, 922894L), identityMap);
    }

    @Test
    void getProcessIdentityMap_shouldMapExternalAliasToOnlyActiveTargetWhenDuplicateCodeContainsDeletedSnapshot() {
        MesProProcessDO deletedSnapshotTarget = MesProProcessDO.builder()
                .id(922864L).code("Z3710").name("球囊裁剪-快照工序").build();
        deletedSnapshotTarget.setDeleted(true);
        MesProProcessDO activeTarget = MesProProcessDO.builder()
                .id(922895L).code("Z3710").name("球囊裁剪-当前工序").build();
        activeTarget.setDeleted(false);
        MesProProcessDO deletedExternalAlias = MesProProcessDO.builder()
                .id(900400L).code("Z3710").name("球囊裁剪-旧工序").build();
        deletedExternalAlias.setDeleted(true);
        when(processMapper.selectListByIdsIgnoreDeleted(List.of(922864L, 922895L)))
                .thenReturn(List.of(deletedSnapshotTarget, activeTarget));
        when(processMapper.selectListByCodesIgnoreDeleted(
                argThat(codes -> codes.size() == 1 && codes.contains("Z3710"))))
                .thenReturn(List.of(deletedExternalAlias, deletedSnapshotTarget, activeTarget));

        Map<Long, Long> identityMap =
                routeProcessService.getProcessIdentityMap(List.of(922864L, 922895L));

        assertEquals(Map.of(900400L, 922895L, 922864L, 922864L, 922895L, 922895L), identityMap);
    }

    @Test
    void getProcessIdentityMap_shouldIgnoreDeletedExternalAliasWhenActiveTargetsDuplicate() {
        MesProProcessDO firstActiveTarget = MesProProcessDO.builder()
                .id(922912L).code("Z2490").name("球囊压握").build();
        firstActiveTarget.setDeleted(false);
        MesProProcessDO secondActiveTarget = MesProProcessDO.builder()
                .id(922935L).code("Z2490").name("球囊压握").build();
        secondActiveTarget.setDeleted(false);
        MesProProcessDO deletedExternalAlias = MesProProcessDO.builder()
                .id(922861L).code("Z2490").name("球囊压握").build();
        deletedExternalAlias.setDeleted(true);
        when(processMapper.selectListByIdsIgnoreDeleted(List.of(922912L, 922935L)))
                .thenReturn(List.of(firstActiveTarget, secondActiveTarget));
        when(processMapper.selectListByCodesIgnoreDeleted(
                argThat(codes -> codes.size() == 1 && codes.contains("Z2490"))))
                .thenReturn(List.of(deletedExternalAlias, firstActiveTarget, secondActiveTarget));

        Map<Long, Long> identityMap =
                routeProcessService.getProcessIdentityMap(List.of(922912L, 922935L));

        assertEquals(Map.of(922912L, 922912L, 922935L, 922935L), identityMap);
    }

    @Test
    void getProcessIdentityMap_shouldFailAliasMappingWhenTargetCodesDuplicate() {
        MesProProcessDO historicalTarget = MesProProcessDO.builder()
                .id(900394L).code("Z2630").name("历史吹球囊成型").build();
        MesProProcessDO currentTarget = MesProProcessDO.builder()
                .id(922894L).code("Z2630").name("当前吹球囊成型").build();
        MesProProcessDO externalAlias = MesProProcessDO.builder()
                .id(800001L).code("Z2630").name("外部绑定旧工序").build();
        when(processMapper.selectListByIdsIgnoreDeleted(List.of(900394L, 922894L)))
                .thenReturn(List.of(historicalTarget, currentTarget));
        when(processMapper.selectListByCodesIgnoreDeleted(
                argThat(codes -> codes.size() == 1 && codes.contains("Z2630"))))
                .thenReturn(List.of(externalAlias, historicalTarget, currentTarget));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> routeProcessService.getProcessIdentityMap(List.of(900394L, 922894L)));

        assertEquals(PRO_ROUTE_PROCESS_IDENTITY_AMBIGUOUS.getCode(), ex.getCode());
    }
}
