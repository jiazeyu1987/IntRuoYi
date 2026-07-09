package cn.iocoder.yudao.module.mes;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteScheduleConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteVersionDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.schedule.MesProScheduleCalendarRuleDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteScheduleConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteVersionMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.schedule.MesProScheduleCalendarRuleMapper;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteScheduleConfigServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_CALENDAR_RULE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_SCHEDULE_SHIFT_HOURS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteScheduleConfigServiceTest {

    @InjectMocks
    private MesProRouteScheduleConfigServiceImpl service;

    @Mock
    private MesProRouteVersionMapper routeVersionMapper;
    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProRouteScheduleConfigMapper routeScheduleConfigMapper;
    @Mock
    private MesProScheduleCalendarRuleMapper scheduleCalendarRuleMapper;
    @Mock
    private MesMdWorkstationService workstationService;

    @Test
    void saveConfig_shouldRejectFiniteCapacityWhenHourlyCapacityIsNotPositive() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("FINITE_HOURLY");
        reqVO.setHourlyCapacity(BigDecimal.ZERO);

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessMapper.selectById(200L)).thenReturn(process());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));

        assertEquals(PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED.getCode(), ex.getCode());
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void saveConfig_shouldRejectInfiniteFormulaWhenFactorOrBaseIsInvalid() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("INFINITE_FORMULA");
        reqVO.setInfiniteDurationQuantityFactor(new BigDecimal("-1"));
        reqVO.setInfiniteDurationBaseMinutes(new BigDecimal("5"));

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessMapper.selectById(200L)).thenReturn(process());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));

        assertEquals(PRO_ROUTE_FLOW_CONFIG_PROCESS_REQUIRED.getCode(), ex.getCode());
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void saveConfig_shouldPersistInfiniteFormulaAndNightShiftRequirementWithoutItemDimension() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setId(108L);
        reqVO.setItemId(9001L);
        reqVO.setCapacityMode("INFINITE_FORMULA");
        reqVO.setInfiniteDurationQuantityFactor(new BigDecimal("2.5"));
        reqVO.setInfiniteDurationBaseMinutes(new BigDecimal("8"));
        reqVO.setNightShiftEnabled(Boolean.TRUE);

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessMapper.selectById(200L)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L)).thenReturn(null);
        when(scheduleCalendarRuleMapper.selectByTenantId(1L)).thenReturn(MesProScheduleCalendarRuleDO.builder()
                .id(900L)
                .build());

        TenantContextHolder.setTenantId(1L);
        try {
            service.saveConfig(reqVO);
        } finally {
            TenantContextHolder.clear();
        }

        ArgumentCaptor<MesProRouteScheduleConfigDO> captor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper).insert(captor.capture());
        MesProRouteScheduleConfigDO saved = captor.getValue();
        assertNull(saved.getItemId());
        assertEquals("INFINITE_FORMULA", saved.getCapacityMode());
        assertEquals(new BigDecimal("2.5"), saved.getInfiniteDurationQuantityFactor());
        assertEquals(new BigDecimal("8"), saved.getInfiniteDurationBaseMinutes());
        assertEquals(Boolean.TRUE, saved.getNightShiftEnabled());
        assertEquals(900L, saved.getCalendarRuleId());
        assertEquals("DAY_AND_NIGHT", saved.getRemark());
        assertNull(saved.getId());
    }

    @Test
    void saveConfig_shouldUpdateSameRouteProcessConfigAcrossDifferentItems() {
        MesProRouteScheduleConfigSaveReqVO firstReq = baseReq();
        firstReq.setItemId(9001L);
        firstReq.setCapacityMode("FINITE_HOURLY");
        firstReq.setHourlyCapacity(new BigDecimal("12"));
        MesProRouteScheduleConfigSaveReqVO secondReq = baseReq();
        secondReq.setItemId(9002L);
        secondReq.setCapacityMode("FINITE_HOURLY");
        secondReq.setHourlyCapacity(new BigDecimal("25"));
        MesProRouteScheduleConfigDO existing = MesProRouteScheduleConfigDO.builder()
                .id(701L)
                .routeVersionId(100L)
                .routeProcessId(200L)
                .capacityMode("FINITE_HOURLY")
                .hourlyCapacity(new BigDecimal("12"))
                .build();

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessMapper.selectById(200L)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L))
                .thenReturn(null)
                .thenReturn(existing);

        service.saveConfig(firstReq);
        service.saveConfig(secondReq);

        ArgumentCaptor<MesProRouteScheduleConfigDO> insertCaptor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        ArgumentCaptor<MesProRouteScheduleConfigDO> updateCaptor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper, times(1)).insert(insertCaptor.capture());
        verify(routeScheduleConfigMapper, times(1)).updateById(updateCaptor.capture());
        assertNull(insertCaptor.getValue().getItemId());
        assertEquals(701L, updateCaptor.getValue().getId());
        assertNull(updateCaptor.getValue().getItemId());
        assertEquals(0, updateCaptor.getValue().getHourlyCapacity().compareTo(new BigDecimal("25")));
    }

    @Test
    void saveConfig_shouldIgnoreItemThatDoesNotBelongToRoute() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setItemId(9999L);
        reqVO.setCapacityMode("FINITE_HOURLY");
        reqVO.setHourlyCapacity(new BigDecimal("12"));

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessMapper.selectById(200L)).thenReturn(process());
        when(routeScheduleConfigMapper.selectByRouteVersionIdAndRouteProcessId(100L, 200L)).thenReturn(null);

        service.saveConfig(reqVO);

        ArgumentCaptor<MesProRouteScheduleConfigDO> captor =
                ArgumentCaptor.forClass(MesProRouteScheduleConfigDO.class);
        verify(routeScheduleConfigMapper).insert(captor.capture());
        assertNull(captor.getValue().getItemId());
    }

    @Test
    void saveConfig_shouldReturnBusinessErrorWhenNightShiftCalendarRuleIsMissing() {
        MesProRouteScheduleConfigSaveReqVO reqVO = baseReq();
        reqVO.setCapacityMode("FINITE_HOURLY");
        reqVO.setHourlyCapacity(new BigDecimal("12"));
        reqVO.setNightShiftEnabled(Boolean.TRUE);

        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeProcessMapper.selectById(200L)).thenReturn(process());
        when(scheduleCalendarRuleMapper.selectByTenantId(1L)).thenReturn(null);

        TenantContextHolder.setTenantId(1L);
        ServiceException ex;
        try {
            ex = assertThrows(ServiceException.class, () -> service.saveConfig(reqVO));
        } finally {
            TenantContextHolder.clear();
        }

        assertEquals(PRO_ROUTE_SCHEDULE_CALENDAR_RULE_REQUIRED.getCode(), ex.getCode());
        verify(routeScheduleConfigMapper, never()).insert(any(MesProRouteScheduleConfigDO.class));
    }

    @Test
    void getConfigRespListByRouteVersionId_shouldExposeShiftHoursAndStandardShiftCapacityForFiniteConfig() {
        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeScheduleConfigMapper.selectListByRouteVersionId(100L)).thenReturn(List.of(
                MesProRouteScheduleConfigDO.builder()
                        .id(700L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("FINITE_HOURLY")
                        .hourlyCapacity(new BigDecimal("47.619048"))
                        .build()
        ));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(process()));
        when(workstationService.getWorkstationListByProcessIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(MesMdWorkstationDO.builder()
                        .id(800L)
                        .processId(300L)
                        .shiftHours(new BigDecimal("10.5"))
                        .build()));

        List<MesProRouteScheduleConfigRespVO> rows = service.getConfigRespListByRouteVersionId(100L);

        assertEquals(1, rows.size());
        assertEquals(0, rows.get(0).getShiftHours().compareTo(new BigDecimal("10.5")));
        assertEquals(0, rows.get(0).getStandardShiftCapacity().compareTo(new BigDecimal("500.0000040")));
    }

    @Test
    void routeScheduleConfigResponse_shouldNotExposeProductDimensionFields() {
        Set<String> fieldNames = Arrays.stream(MesProRouteScheduleConfigRespVO.class.getDeclaredFields())
                .map(java.lang.reflect.Field::getName)
                .collect(Collectors.toSet());

        assertFalse(fieldNames.contains("itemId"));
        assertFalse(fieldNames.contains("itemCode"));
        assertFalse(fieldNames.contains("itemName"));
        assertFalse(fieldNames.contains("itemSpecification"));
    }

    @Test
    void routeScheduleConfigResponseJson_shouldNotSerializeProductDimensionFields() {
        MesProRouteScheduleConfigRespVO row = new MesProRouteScheduleConfigRespVO();
        row.setId(700L);
        row.setRouteVersionId(100L);
        row.setRouteProcessId(200L);
        row.setCapacityMode("FINITE_HOURLY");
        row.setHourlyCapacity(new BigDecimal("47.619048"));

        JsonNode json = new ObjectMapper().valueToTree(row);

        assertEquals(200L, json.path("routeProcessId").asLong());
        assertFalse(json.has("itemId"));
        assertFalse(json.has("itemCode"));
        assertFalse(json.has("itemName"));
        assertFalse(json.has("itemSpecification"));
    }

    @Test
    void getConfigRespListByRouteVersionId_shouldUseDefaultShiftHoursWhenMissing() {
        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeScheduleConfigMapper.selectListByRouteVersionId(100L)).thenReturn(List.of(
                MesProRouteScheduleConfigDO.builder()
                        .id(700L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("FINITE_HOURLY")
                        .hourlyCapacity(new BigDecimal("47.619048"))
                        .build()
        ));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(process()));
        when(workstationService.getWorkstationListByProcessIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of());

        List<MesProRouteScheduleConfigRespVO> rows = service.getConfigRespListByRouteVersionId(100L);

        assertEquals(1, rows.size());
        assertEquals(0, rows.get(0).getShiftHours().compareTo(new BigDecimal("10.5")));
        assertEquals(0, rows.get(0).getStandardShiftCapacity().compareTo(new BigDecimal("500.0000040")));
    }

    @Test
    void getConfigRespListByRouteVersionId_shouldReturnBusinessErrorWhenWorkstationShiftHoursConflict() {
        when(routeVersionMapper.selectById(100L)).thenReturn(version());
        when(routeScheduleConfigMapper.selectListByRouteVersionId(100L)).thenReturn(List.of(
                MesProRouteScheduleConfigDO.builder()
                        .id(700L)
                        .routeVersionId(100L)
                        .routeProcessId(200L)
                        .capacityMode("FINITE_HOURLY")
                        .hourlyCapacity(new BigDecimal("47.619048"))
                        .build()
        ));
        when(routeProcessMapper.selectListByRouteId(10L)).thenReturn(List.of(process()));
        when(workstationService.getWorkstationListByProcessIds(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(
                        MesMdWorkstationDO.builder()
                                .id(800L)
                                .processId(300L)
                                .shiftHours(new BigDecimal("10.5"))
                                .build(),
                        MesMdWorkstationDO.builder()
                                .id(801L)
                                .processId(300L)
                                .shiftHours(new BigDecimal("8"))
                                .build()));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.getConfigRespListByRouteVersionId(100L));

        assertEquals(PRO_ROUTE_SCHEDULE_SHIFT_HOURS_REQUIRED.getCode(), ex.getCode());
    }

    private MesProRouteScheduleConfigSaveReqVO baseReq() {
        MesProRouteScheduleConfigSaveReqVO reqVO = new MesProRouteScheduleConfigSaveReqVO();
        reqVO.setRouteVersionId(100L);
        reqVO.setRouteProcessId(200L);
        reqVO.setConfigVersion("CFG-1");
        return reqVO;
    }

    private MesProRouteVersionDO version() {
        return MesProRouteVersionDO.builder().id(100L).routeId(10L).active(Boolean.TRUE).build();
    }

    private MesProRouteProcessDO process() {
        return MesProRouteProcessDO.builder().id(200L).routeId(10L).processId(300L).build();
    }
}
