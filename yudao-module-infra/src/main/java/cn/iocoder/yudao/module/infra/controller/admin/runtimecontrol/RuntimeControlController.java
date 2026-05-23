package cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOperationRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlOverviewRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.runtimecontrol.vo.RuntimeControlRestartReqVO;
import cn.iocoder.yudao.module.infra.service.runtimecontrol.RuntimeControlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

@Tag(name = "管理后台 - 运行控制台")
@RestController
@RequestMapping("/infra/runtime-control")
public class RuntimeControlController {

    @Resource
    private RuntimeControlService runtimeControlService;

    @GetMapping("/overview")
    @Operation(summary = "获得运行控制台总览")
    @PreAuthorize("@ss.hasPermission('infra:runtime-control:query')")
    public CommonResult<RuntimeControlOverviewRespVO> getOverview() {
        return success(runtimeControlService.getOverview());
    }

    @PostMapping("/restart")
    @Operation(summary = "重启运行组件")
    @PreAuthorize("@ss.hasPermission('infra:runtime-control:restart')")
    public CommonResult<RuntimeControlOperationRespVO> restart(@Valid @RequestBody RuntimeControlRestartReqVO reqVO) {
        Long loginUserId = getLoginUserId();
        return success(runtimeControlService.restart(reqVO, loginUserId == null ? "unknown" : loginUserId.toString()));
    }

    @GetMapping("/operations")
    @Operation(summary = "获得运行控制台操作记录")
    @PreAuthorize("@ss.hasPermission('infra:runtime-control:query')")
    public CommonResult<List<RuntimeControlOperationRespVO>> getOperations() {
        return success(runtimeControlService.getOperations());
    }
}
