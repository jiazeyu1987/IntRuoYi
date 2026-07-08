package cn.iocoder.yudao.module.mes.controller.admin.pro.route;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigRespVO;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteUseConfigService;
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

@Tag(name = "管理后台 - MES 工艺路线用途配置")
@RestController
@RequestMapping("/mes/pro/route-use-config")
@Validated
public class MesProRouteUseConfigController {

    @Resource
    private MesProRouteUseConfigService routeUseConfigService;

    @GetMapping("/process-config-list")
    @Operation(summary = "获得工艺路线用途工序配置列表")
    @Parameter(name = "routeId", description = "工艺路线编号", required = true)
    @Parameter(name = "useType", description = "用途类型：SCHEDULE/BATCH", required = true)
    @PreAuthorize("@ss.hasAnyPermissions('mes:pro-schedule-route:query', 'mes:pro-batch-record-route:query')")
    public CommonResult<List<MesProRouteUseProcessConfigRespVO>> getRouteUseProcessConfigList(
            @RequestParam("routeId") Long routeId,
            @RequestParam("useType") String useType) {
        return success(routeUseConfigService.getRouteUseProcessConfigList(routeId, useType));
    }

    @PostMapping("/save")
    @Operation(summary = "保存工艺路线用途配置")
    @PreAuthorize("@ss.hasAnyPermissions('mes:pro-schedule-route:update', 'mes:pro-batch-record-route:update')")
    public CommonResult<Boolean> saveRouteUseConfig(@Valid @RequestBody MesProRouteUseConfigSaveReqVO saveReqVO) {
        routeUseConfigService.saveRouteUseConfig(saveReqVO);
        return success(true);
    }

    @PutMapping("/update-enabled")
    @Operation(summary = "更新工艺路线用途启用状态")
    @Parameters({
            @Parameter(name = "routeId", description = "工艺路线编号", required = true),
            @Parameter(name = "useType", description = "用途类型：SCHEDULE/BATCH", required = true),
            @Parameter(name = "enabled", description = "是否启用", required = true)
    })
    @PreAuthorize("(#p1 == 'SCHEDULE' and @ss.hasPermission('mes:pro-schedule-route:query'))"
            + " or (#p1 == 'BATCH' and @ss.hasPermission('mes:pro-batch-record-route:query'))")
    public CommonResult<Boolean> updateRouteUseEnabled(@RequestParam("routeId") Long routeId,
                                                       @RequestParam("useType") String useType,
                                                       @RequestParam("enabled") Boolean enabled) {
        routeUseConfigService.updateRouteUseEnabled(routeId, useType, enabled);
        return success(true);
    }

}
