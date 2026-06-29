package cn.iocoder.yudao.module.mes.service.pro.schedulerworkbench;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.MesProRouteRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.resource.MesProRouteResourceRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedulerworkbench.vo.MesProSchedulerWorkbenchRouteConfigImportRespVO;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteResourceService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteScheduleConfigService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteUseConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProSchedulerWorkbenchRouteConfigPackageServiceTest {

    @InjectMocks
    private MesProSchedulerWorkbenchRouteConfigPackageServiceImpl service;

    @Mock
    private MesProRouteService routeService;
    @Mock
    private MesProRouteUseConfigService routeUseConfigService;
    @Mock
    private MesProRouteScheduleConfigService routeScheduleConfigService;
    @Mock
    private MesProRouteResourceService routeResourceService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void exportPackage_shouldContainScheduleUseConfigScheduleConfigAndResources() throws Exception {
        MesProRouteRespVO route = new MesProRouteRespVO()
                .setId(10L)
                .setCode("ROUTE-001")
                .setName("导管路线")
                .setActiveRouteVersionId(100L);
        when(routeService.getRoutePageRespVO(any())).thenReturn(new PageResult<>(List.of(route), 1L));
        when(routeUseConfigService.getRouteUseProcessConfigList(10L, "SCHEDULE"))
                .thenReturn(List.of(useProcess(200L)));
        when(routeScheduleConfigService.getConfigRespListByRouteVersionId(100L))
                .thenReturn(List.of(scheduleConfig(200L)));
        when(routeResourceService.getResourcePage(any()))
                .thenReturn(new PageResult<>(List.of(resourceRow()), 1L));

        byte[] exported = service.exportPackage();
        JsonNode root = objectMapper.readTree(new String(exported, StandardCharsets.UTF_8));

        assertEquals("scheduler-route-config.v1", root.path("packageVersion").asText());
        assertEquals(1, root.path("routes").size());
        JsonNode routeNode = root.path("routes").get(0);
        assertEquals(10L, routeNode.path("routeId").asLong());
        assertEquals(1, routeNode.path("useProcessConfigs").size());
        assertEquals(1, routeNode.path("scheduleConfigs").size());
        assertEquals(1, routeNode.path("resources").size());
    }

    @Test
    void importPackage_shouldFailFastWhenRoutesMissing() {
        byte[] invalid = "{\"packageVersion\":\"scheduler-route-config.v1\",\"routes\":[]}"
                .getBytes(StandardCharsets.UTF_8);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.importPackage(invalid));

        assertEquals("Route config package routes cannot be empty", ex.getMessage());
    }

    @Test
    void importPackage_shouldReplayUseScheduleAndResourceConfigs() throws Exception {
        MesProSchedulerWorkbenchRouteConfigPackageServiceImpl.RouteConfigPackage payload =
                new MesProSchedulerWorkbenchRouteConfigPackageServiceImpl.RouteConfigPackage();
        payload.setPackageVersion("scheduler-route-config.v1");
        MesProSchedulerWorkbenchRouteConfigPackageServiceImpl.RouteConfigRoutePayload route =
                new MesProSchedulerWorkbenchRouteConfigPackageServiceImpl.RouteConfigRoutePayload();
        route.setRouteId(10L);
        route.setRouteVersionId(100L);
        route.setUseProcessConfigs(List.of(useProcess(200L)));
        route.setScheduleConfigs(List.of(scheduleConfig(200L)));
        route.setResources(List.of(resourceRow()));
        payload.setRoutes(List.of(route));

        MesProSchedulerWorkbenchRouteConfigImportRespVO respVO =
                service.importPackage(objectMapper.writeValueAsBytes(payload));

        ArgumentCaptor<MesProRouteUseConfigSaveReqVO> useConfigCaptor =
                ArgumentCaptor.forClass(MesProRouteUseConfigSaveReqVO.class);
        verify(routeUseConfigService).saveRouteUseConfig(useConfigCaptor.capture());
        verify(routeScheduleConfigService).saveConfig(any());
        verify(routeResourceService).saveResource(any());
        assertEquals(10L, useConfigCaptor.getValue().getRouteId());
        assertEquals(1, respVO.getRouteCount());
        assertEquals(1, respVO.getUseConfigProcessCount());
        assertEquals(1, respVO.getScheduleConfigCount());
        assertEquals(1, respVO.getResourceCount());
    }

    private MesProRouteUseProcessConfigRespVO useProcess(Long routeProcessId) {
        MesProRouteUseProcessConfigRespVO vo = new MesProRouteUseProcessConfigRespVO();
        vo.setRouteProcessId(routeProcessId);
        vo.setEnabled(true);
        vo.setRemark("schedule");
        return vo;
    }

    private MesProRouteScheduleConfigRespVO scheduleConfig(Long routeProcessId) {
        MesProRouteScheduleConfigRespVO vo = new MesProRouteScheduleConfigRespVO();
        vo.setId(300L);
        vo.setRouteProcessId(routeProcessId);
        vo.setCapacityMode("FINITE_HOURLY");
        vo.setHourlyCapacity(new BigDecimal("25"));
        vo.setNightShiftEnabled(false);
        vo.setConfigVersion("CFG-1");
        return vo;
    }

    private MesProRouteResourceRespVO resourceRow() {
        MesProRouteResourceRespVO vo = new MesProRouteResourceRespVO();
        vo.setResourceType("WORKER");
        vo.setWorkstationId(400L);
        vo.setWorkstationWorkerId(401L);
        vo.setWorkerQuantity(5);
        vo.setSingleStandardHourlyCapacity(new BigDecimal("30"));
        return vo;
    }
}
