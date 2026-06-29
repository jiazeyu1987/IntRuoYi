package cn.iocoder.yudao.module.mes.service.pro.schedulerworkbench;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.MesProRoutePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.MesProRouteRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.resource.MesProRouteResourcePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.resource.MesProRouteResourceRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.resource.MesProRouteResourceSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.scheduleconfig.MesProRouteScheduleConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedulerworkbench.vo.MesProSchedulerWorkbenchRouteConfigImportRespVO;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteResourceService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteScheduleConfigService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteUseConfigService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class MesProSchedulerWorkbenchRouteConfigPackageServiceImpl
        implements MesProSchedulerWorkbenchRouteConfigPackageService {

    private static final String PACKAGE_VERSION = "scheduler-route-config.v1";
    private static final String SCHEDULE_USE_TYPE = "SCHEDULE";

    @Resource
    private MesProRouteService routeService;
    @Resource
    private MesProRouteUseConfigService routeUseConfigService;
    @Resource
    private MesProRouteScheduleConfigService routeScheduleConfigService;
    @Resource
    private MesProRouteResourceService routeResourceService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public byte[] exportPackage() {
        MesProRoutePageReqVO pageReqVO = new MesProRoutePageReqVO();
        pageReqVO.setPageNo(1);
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<MesProRouteRespVO> routes = routeService.getRoutePageRespVO(pageReqVO).getList();

        RouteConfigPackage payload = new RouteConfigPackage();
        payload.setPackageVersion(PACKAGE_VERSION);
        payload.setExportedAt(OffsetDateTime.now().toString());
        payload.setRoutes(new ArrayList<>());
        for (MesProRouteRespVO route : routes) {
            if (route.getId() == null || route.getActiveRouteVersionId() == null) {
                continue;
            }
            RouteConfigRoutePayload routePayload = new RouteConfigRoutePayload();
            routePayload.setRouteId(route.getId());
            routePayload.setRouteCode(route.getCode());
            routePayload.setRouteName(route.getName());
            routePayload.setRouteVersionId(route.getActiveRouteVersionId());
            routePayload.setUseProcessConfigs(
                    routeUseConfigService.getRouteUseProcessConfigList(route.getId(), SCHEDULE_USE_TYPE));
            routePayload.setScheduleConfigs(
                    routeScheduleConfigService.getConfigRespListByRouteVersionId(route.getActiveRouteVersionId()));
            routePayload.setResources(loadAllResources(route.getId()));
            payload.getRoutes().add(routePayload);
        }
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(payload);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize scheduler route config package", ex);
        }
    }

    @Override
    public MesProSchedulerWorkbenchRouteConfigImportRespVO importPackage(byte[] content) {
        RouteConfigPackage payload = parsePackage(content);
        if (!PACKAGE_VERSION.equals(payload.getPackageVersion())) {
            throw new IllegalArgumentException("Unsupported route config package version: " + payload.getPackageVersion());
        }
        if (payload.getRoutes() == null || payload.getRoutes().isEmpty()) {
            throw new IllegalArgumentException("Route config package routes cannot be empty");
        }

        int useConfigProcessCount = 0;
        int scheduleConfigCount = 0;
        int resourceCount = 0;
        for (RouteConfigRoutePayload route : payload.getRoutes()) {
            validateRoutePayload(route);
            routeUseConfigService.saveRouteUseConfig(buildUseConfigSaveReq(route));
            useConfigProcessCount += route.getUseProcessConfigs().size();

            for (MesProRouteScheduleConfigRespVO scheduleConfig : route.getScheduleConfigs()) {
                routeScheduleConfigService.saveConfig(buildScheduleConfigSaveReq(route, scheduleConfig));
                scheduleConfigCount++;
            }

            for (MesProRouteResourceRespVO resource : route.getResources()) {
                if ("UNCONFIGURED".equals(resource.getResourceType())) {
                    continue;
                }
                routeResourceService.saveResource(buildResourceSaveReq(resource));
                resourceCount++;
            }
        }

        MesProSchedulerWorkbenchRouteConfigImportRespVO respVO =
                new MesProSchedulerWorkbenchRouteConfigImportRespVO();
        respVO.setRouteCount(payload.getRoutes().size());
        respVO.setUseConfigProcessCount(useConfigProcessCount);
        respVO.setScheduleConfigCount(scheduleConfigCount);
        respVO.setResourceCount(resourceCount);
        return respVO;
    }

    private List<MesProRouteResourceRespVO> loadAllResources(Long routeId) {
        MesProRouteResourcePageReqVO reqVO = new MesProRouteResourcePageReqVO();
        reqVO.setPageNo(1);
        reqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        reqVO.setRouteId(routeId);
        PageResult<MesProRouteResourceRespVO> page = routeResourceService.getResourcePage(reqVO);
        return page.getList();
    }

    private RouteConfigPackage parsePackage(byte[] content) {
        try {
            return objectMapper.readValue(content, RouteConfigPackage.class);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Invalid route config package JSON", ex);
        }
    }

    private void validateRoutePayload(RouteConfigRoutePayload route) {
        if (route.getRouteId() == null) {
            throw new IllegalArgumentException("Route config package missing routeId");
        }
        if (route.getRouteVersionId() == null) {
            throw new IllegalArgumentException("Route config package missing routeVersionId for routeId=" + route.getRouteId());
        }
        if (route.getUseProcessConfigs() == null) {
            throw new IllegalArgumentException("Route config package missing useProcessConfigs for routeId=" + route.getRouteId());
        }
        if (route.getScheduleConfigs() == null) {
            throw new IllegalArgumentException("Route config package missing scheduleConfigs for routeId=" + route.getRouteId());
        }
        if (route.getResources() == null) {
            throw new IllegalArgumentException("Route config package missing resources for routeId=" + route.getRouteId());
        }
    }

    private MesProRouteUseConfigSaveReqVO buildUseConfigSaveReq(RouteConfigRoutePayload route) {
        MesProRouteUseConfigSaveReqVO reqVO = new MesProRouteUseConfigSaveReqVO();
        reqVO.setRouteId(route.getRouteId());
        reqVO.setUseType(SCHEDULE_USE_TYPE);
        reqVO.setConfigVersion(PACKAGE_VERSION);
        reqVO.setRemark("Imported from scheduler workbench route config package");
        reqVO.setProcessConfigs(route.getUseProcessConfigs().stream().map(this::buildUseProcessConfigSaveReq).toList());
        return reqVO;
    }

    private MesProRouteUseProcessConfigSaveReqVO buildUseProcessConfigSaveReq(
            MesProRouteUseProcessConfigRespVO processConfig) {
        MesProRouteUseProcessConfigSaveReqVO reqVO = new MesProRouteUseProcessConfigSaveReqVO();
        reqVO.setRouteProcessId(processConfig.getRouteProcessId());
        reqVO.setEnabled(processConfig.getEnabled());
        reqVO.setExecutionMode(processConfig.getExecutionMode());
        reqVO.setRemark(processConfig.getRemark());
        reqVO.setBatchRecordReports(List.of());
        return reqVO;
    }

    private MesProRouteScheduleConfigSaveReqVO buildScheduleConfigSaveReq(
            RouteConfigRoutePayload route, MesProRouteScheduleConfigRespVO scheduleConfig) {
        MesProRouteScheduleConfigSaveReqVO reqVO = new MesProRouteScheduleConfigSaveReqVO();
        reqVO.setId(scheduleConfig.getId());
        reqVO.setRouteVersionId(route.getRouteVersionId());
        reqVO.setRouteProcessId(scheduleConfig.getRouteProcessId());
        reqVO.setCapacityMode(scheduleConfig.getCapacityMode());
        reqVO.setHourlyCapacity(scheduleConfig.getHourlyCapacity());
        reqVO.setInfiniteDurationQuantityFactor(scheduleConfig.getInfiniteDurationQuantityFactor());
        reqVO.setInfiniteDurationBaseMinutes(scheduleConfig.getInfiniteDurationBaseMinutes());
        reqVO.setNightShiftEnabled(scheduleConfig.getNightShiftEnabled());
        reqVO.setCalendarRuleId(scheduleConfig.getCalendarRuleId());
        reqVO.setConfigVersion(scheduleConfig.getConfigVersion());
        reqVO.setRemark(scheduleConfig.getRemark());
        return reqVO;
    }

    private MesProRouteResourceSaveReqVO buildResourceSaveReq(MesProRouteResourceRespVO resource) {
        MesProRouteResourceSaveReqVO reqVO = new MesProRouteResourceSaveReqVO();
        reqVO.setResourceType(resource.getResourceType());
        reqVO.setWorkstationId(resource.getWorkstationId());
        reqVO.setWorkstationMachineId(resource.getWorkstationMachineId());
        reqVO.setMachineryQuantity(resource.getMachineryQuantity());
        reqVO.setMachineryStandardHourlyCapacity(resource.getMachineryStandardHourlyCapacity());
        reqVO.setWorkstationWorkerId(resource.getWorkstationWorkerId());
        reqVO.setWorkerQuantity(resource.getWorkerQuantity());
        reqVO.setSingleStandardHourlyCapacity(resource.getSingleStandardHourlyCapacity());
        return reqVO;
    }

    public static class RouteConfigPackage {
        private String packageVersion;
        private String exportedAt;
        private List<RouteConfigRoutePayload> routes;

        public String getPackageVersion() {
            return packageVersion;
        }

        public void setPackageVersion(String packageVersion) {
            this.packageVersion = packageVersion;
        }

        public String getExportedAt() {
            return exportedAt;
        }

        public void setExportedAt(String exportedAt) {
            this.exportedAt = exportedAt;
        }

        public List<RouteConfigRoutePayload> getRoutes() {
            return routes;
        }

        public void setRoutes(List<RouteConfigRoutePayload> routes) {
            this.routes = routes;
        }
    }

    public static class RouteConfigRoutePayload {
        private Long routeId;
        private String routeCode;
        private String routeName;
        private Long routeVersionId;
        private List<MesProRouteUseProcessConfigRespVO> useProcessConfigs;
        private List<MesProRouteScheduleConfigRespVO> scheduleConfigs;
        private List<MesProRouteResourceRespVO> resources;

        public Long getRouteId() {
            return routeId;
        }

        public void setRouteId(Long routeId) {
            this.routeId = routeId;
        }

        public String getRouteCode() {
            return routeCode;
        }

        public void setRouteCode(String routeCode) {
            this.routeCode = routeCode;
        }

        public String getRouteName() {
            return routeName;
        }

        public void setRouteName(String routeName) {
            this.routeName = routeName;
        }

        public Long getRouteVersionId() {
            return routeVersionId;
        }

        public void setRouteVersionId(Long routeVersionId) {
            this.routeVersionId = routeVersionId;
        }

        public List<MesProRouteUseProcessConfigRespVO> getUseProcessConfigs() {
            return useProcessConfigs;
        }

        public void setUseProcessConfigs(List<MesProRouteUseProcessConfigRespVO> useProcessConfigs) {
            this.useProcessConfigs = useProcessConfigs;
        }

        public List<MesProRouteScheduleConfigRespVO> getScheduleConfigs() {
            return scheduleConfigs;
        }

        public void setScheduleConfigs(List<MesProRouteScheduleConfigRespVO> scheduleConfigs) {
            this.scheduleConfigs = scheduleConfigs;
        }

        public List<MesProRouteResourceRespVO> getResources() {
            return resources;
        }

        public void setResources(List<MesProRouteResourceRespVO> resources) {
            this.resources = resources;
        }
    }
}
