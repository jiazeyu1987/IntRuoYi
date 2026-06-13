package cn.iocoder.yudao.module.mes;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.MesProRouteSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteServiceImpl;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteVersionAndCopyTest {

    @InjectMocks
    private MesProRouteServiceImpl routeService;

    @Mock
    private MesProRouteMapper routeMapper;
    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProRouteVersionMapper routeVersionMapper;
    @Mock
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Mock
    private MesProScheduleOrderMapper scheduleOrderMapper;

    @Test
    void updateRoute_shouldCreateNewVersionWhenActiveVersionIsReferencedByScheduleOrder() {
        Long routeId = 10L;
        MesProRouteDO existing = MesProRouteDO.builder()
                .id(routeId)
                .code("R-001")
                .name("old route")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
        MesProRouteVersionDO oldVersion = MesProRouteVersionDO.builder()
                .id(100L)
                .routeId(routeId)
                .versionNo("R-001-V1")
                .active(Boolean.TRUE)
                .routeSnapshotJson("{\"name\":\"old route\"}")
                .build();
        MesProRouteSaveReqVO reqVO = new MesProRouteSaveReqVO();
        reqVO.setId(routeId);
        reqVO.setCode("R-001");
        reqVO.setName("new route");
        reqVO.setDescription("new description");

        when(routeMapper.selectById(routeId)).thenReturn(existing);
        when(routeMapper.selectByCode("R-001")).thenReturn(existing);
        when(routeVersionMapper.selectActiveByRouteId(routeId)).thenReturn(oldVersion);
        when(scheduleOrderMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(routeVersionMapper.selectMaxVersionNoByRouteId(routeId)).thenReturn("R-001-V1");
        doAnswer(invocation -> {
            MesProRouteVersionDO data = invocation.getArgument(0);
            data.setId(101L);
            return 1;
        }).when(routeVersionMapper).insert(any(MesProRouteVersionDO.class));

        routeService.updateRoute(reqVO);

        ArgumentCaptor<MesProRouteDO> routeCaptor = ArgumentCaptor.forClass(MesProRouteDO.class);
        verify(routeMapper).updateById(routeCaptor.capture());
        assertEquals("new route", routeCaptor.getValue().getName());

        ArgumentCaptor<MesProRouteVersionDO> versionUpdateCaptor = ArgumentCaptor.forClass(MesProRouteVersionDO.class);
        verify(routeVersionMapper).updateById(versionUpdateCaptor.capture());
        assertEquals(100L, versionUpdateCaptor.getValue().getId());
        assertEquals(Boolean.FALSE, versionUpdateCaptor.getValue().getActive());

        ArgumentCaptor<MesProRouteVersionDO> versionInsertCaptor = ArgumentCaptor.forClass(MesProRouteVersionDO.class);
        verify(routeVersionMapper).insert(versionInsertCaptor.capture());
        MesProRouteVersionDO newVersion = versionInsertCaptor.getValue();
        assertEquals(routeId, newVersion.getRouteId());
        assertEquals("R-001-V2", newVersion.getVersionNo());
        assertEquals(Boolean.TRUE, newVersion.getActive());
        assertEquals(100L, newVersion.getSourceRouteVersionId());
        assertTrue(newVersion.getRouteSnapshotJson().contains("new route"));
    }

    @Test
    void copyRoute_shouldCopyScheduleConfigsToIndependentNewConfigs() {
        Long sourceRouteId = 20L;
        Long targetRouteId = 21L;
        MesProRouteDO sourceRoute = MesProRouteDO.builder()
                .id(sourceRouteId)
                .code("R-COPY")
                .name("source")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
        MesProRouteProcessDO sourceProcess = MesProRouteProcessDO.builder()
                .id(200L)
                .routeId(sourceRouteId)
                .processId(300L)
                .sort(1)
                .keyFlag(true)
                .build();
        MesProRouteVersionDO sourceVersion = MesProRouteVersionDO.builder()
                .id(400L)
                .routeId(sourceRouteId)
                .versionNo("R-COPY-V1")
                .active(Boolean.TRUE)
                .build();
        MesProRouteScheduleConfigDO sourceConfig = MesProRouteScheduleConfigDO.builder()
                .id(500L)
                .routeVersionId(400L)
                .routeProcessId(200L)
                .capacityMode("FINITE_HOURLY")
                .hourlyCapacity(new BigDecimal("12"))
                .nightShiftEnabled(Boolean.TRUE)
                .configVersion("CFG-V1")
                .build();

        when(routeMapper.selectById(sourceRouteId)).thenReturn(sourceRoute);
        when(routeMapper.selectByCode("R-COPY-2")).thenReturn(null);
        when(routeProcessMapper.selectListByRouteId(sourceRouteId)).thenReturn(List.of(sourceProcess));
        when(routeVersionMapper.selectActiveByRouteId(sourceRouteId)).thenReturn(sourceVersion);
        when(routeScheduleConfigMapper.selectListByRouteVersionId(400L)).thenReturn(List.of(sourceConfig));
        doAnswer(invocation -> {
            MesProRouteDO data = invocation.getArgument(0);
            data.setId(targetRouteId);
            return 1;
        }).when(routeMapper).insert(any(MesProRouteDO.class));
        doAnswer(invocation -> {
            MesProRouteProcessDO data = invocation.getArgument(0);
            data.setId(201L);
            return 1;
        }).when(routeProcessMapper).insert(any(MesProRouteProcessDO.class));
        doAnswer(invocation -> {
            MesProRouteVersionDO data = invocation.getArgument(0);
            data.setId(401L);
            return 1;
        }).when(routeVersionMapper).insert(any(MesProRouteVersionDO.class));

        Long copiedRouteId = routeService.copyRoute(sourceRouteId, "R-COPY-2", "copied");

        assertEquals(targetRouteId, copiedRouteId);
        ArgumentCaptor<MesProRouteScheduleConfigDO> configCaptor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper).insert(configCaptor.capture());
        MesProRouteScheduleConfigDO copiedConfig = configCaptor.getValue();
        assertNotEquals(500L, copiedConfig.getId());
        assertEquals(401L, copiedConfig.getRouteVersionId());
        assertEquals(201L, copiedConfig.getRouteProcessId());
        assertEquals(500L, copiedConfig.getCopiedFromConfigId());
        assertEquals("FINITE_HOURLY", copiedConfig.getCapacityMode());
        assertEquals(new BigDecimal("12"), copiedConfig.getHourlyCapacity());
        assertEquals(Boolean.TRUE, copiedConfig.getNightShiftEnabled());
    }
}
