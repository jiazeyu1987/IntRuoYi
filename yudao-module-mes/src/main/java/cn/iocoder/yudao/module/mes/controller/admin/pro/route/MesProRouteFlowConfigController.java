package cn.iocoder.yudao.module.mes.controller.admin.pro.route;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.flowconfig.MesProRouteFlowProcessConfigRespVO;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteFlowConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - MES 工艺流程配置")
@RestController
@RequestMapping("/mes/pro/route/flow-config")
@Validated
public class MesProRouteFlowConfigController {

    @Resource
    private MesProRouteFlowConfigService routeFlowConfigService;

    @GetMapping
    @Operation(summary = "获得工艺流程工序配置列表")
    @Parameter(name = "routeId", description = "工艺路线编号", required = true)
    @Parameter(name = "useType", description = "用途类型：SCHEDULE/BATCH", required = true)
    @PreAuthorize("@ss.hasAnyPermissions('mes:pro-route:schedule-config:query', 'mes:pro-route:batch-record-config:query')")
    public CommonResult<List<MesProRouteFlowProcessConfigRespVO>> getRouteFlowProcessConfigList(
            @RequestParam("routeId") Long routeId,
            @RequestParam("useType") String useType) {
        return success(routeFlowConfigService.getRouteFlowProcessConfigList(routeId, useType));
    }

    @PostMapping("/schedule/save")
    @Operation(summary = "保存工艺流程排产配置")
    @PreAuthorize("@ss.hasPermission('mes:pro-route:schedule-config:update')")
    public CommonResult<Boolean> saveRouteFlowScheduleConfig(@Valid @RequestBody MesProRouteFlowConfigSaveReqVO saveReqVO) {
        saveReqVO.setUseType("SCHEDULE");
        routeFlowConfigService.saveRouteFlowConfig(saveReqVO);
        return success(true);
    }

    @PostMapping("/batch-record/save")
    @Operation(summary = "保存工艺流程批记录配置")
    @PreAuthorize("@ss.hasPermission('mes:pro-route:batch-record-config:update')")
    public CommonResult<Boolean> saveRouteFlowBatchRecordConfig(@Valid @RequestBody MesProRouteFlowConfigSaveReqVO saveReqVO) {
        saveReqVO.setUseType("BATCH");
        routeFlowConfigService.saveRouteFlowConfig(saveReqVO);
        return success(true);
    }

    @PutMapping("/enabled")
    @Operation(summary = "更新工艺流程启用状态")
    @Parameters({
            @Parameter(name = "routeId", description = "工艺路线编号", required = true),
            @Parameter(name = "useType", description = "用途类型：SCHEDULE/BATCH", required = true),
            @Parameter(name = "enabled", description = "是否启用", required = true)
    })
    @PreAuthorize("(#p1 == 'SCHEDULE' and @ss.hasPermission('mes:pro-route:schedule-config:update'))"
            + " or (#p1 == 'BATCH' and @ss.hasPermission('mes:pro-route:batch-record-config:update'))")
    public CommonResult<Boolean> updateRouteFlowConfigEnabled(@RequestParam("routeId") Long routeId,
                                                              @RequestParam("useType") String useType,
                                                              @RequestParam("enabled") Boolean enabled) {
        routeFlowConfigService.updateRouteFlowConfigEnabled(routeId, useType, enabled);
        return success(true);
    }

}
