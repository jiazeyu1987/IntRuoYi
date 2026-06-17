package cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrReleaseCheckItemPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrReleaseCheckItemRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrReleasePageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrReleasePrecheckReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProEdhrReleaseRespVO;
import cn.iocoder.yudao.module.mes.service.pro.batchrecord.MesProEdhrReleaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - eDHR放行管理")
@RestController
@RequestMapping("/mes/pro/edhr-release")
@Validated
public class MesProEdhrReleaseController {

    @Resource
    private MesProEdhrReleaseService releaseService;

    @GetMapping("/page")
    @Operation(summary = "分页查询 eDHR 放行候选")
    @PreAuthorize("@ss.hasPermission('mes:pro-edhr-release:query')")
    public CommonResult<PageResult<MesProEdhrReleaseRespVO>> getPage(@Valid MesProEdhrReleasePageReqVO reqVO) {
        return success(releaseService.getPage(reqVO));
    }

    @GetMapping("/get")
    @Operation(summary = "获得 eDHR 放行预检事务")
    @PreAuthorize("@ss.hasPermission('mes:pro-edhr-release:query')")
    public CommonResult<MesProEdhrReleaseRespVO> get(@RequestParam("id") Long id) {
        return success(releaseService.get(id));
    }

    @PostMapping("/precheck")
    @Operation(summary = "执行 eDHR 放行前检查")
    @PreAuthorize("@ss.hasPermission('mes:pro-edhr-release:precheck')")
    public CommonResult<MesProEdhrReleaseRespVO> precheck(@Valid @RequestBody MesProEdhrReleasePrecheckReqVO reqVO) {
        return success(releaseService.precheck(reqVO));
    }

    @GetMapping("/check-item/page")
    @Operation(summary = "分页查询 eDHR 放行前检查项")
    @PreAuthorize("@ss.hasPermission('mes:pro-edhr-release:query')")
    public CommonResult<PageResult<MesProEdhrReleaseCheckItemRespVO>> getCheckItemPage(
            @Valid MesProEdhrReleaseCheckItemPageReqVO reqVO) {
        return success(releaseService.getCheckItemPage(reqVO));
    }
}
