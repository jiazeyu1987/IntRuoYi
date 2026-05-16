package cn.iocoder.yudao.module.dcc.controller.admin.signature;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.vo.DccElectronicSignatureAuthorizationPageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.vo.DccElectronicSignatureAuthorizationRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.vo.DccElectronicSignatureAuthorizationUpdateReqVO;
import cn.iocoder.yudao.module.dcc.service.file.DccElectronicSignatureManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - DCC电子签名授权")
@RestController
@RequestMapping("/dcc/electronic-signature-authorizations")
@Validated
public class DccElectronicSignatureAuthorizationController {

    @Resource
    private DccElectronicSignatureManagementService managementService;

    @GetMapping("/page")
    @Operation(summary = "获取DCC电子签名授权分页")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:signature:manage')")
    public CommonResult<PageResult<DccElectronicSignatureAuthorizationRespVO>> getAuthorizationPage(
            @Valid DccElectronicSignatureAuthorizationPageReqVO reqVO) {
        return success(managementService.getAuthorizationPage(reqVO));
    }

    @PutMapping("/{userId}")
    @Operation(summary = "更新DCC电子签名授权")
    @PreAuthorize("@ss.hasPermission('dcc:controlled-file:signature:manage')")
    public CommonResult<Boolean> updateAuthorization(@PathVariable("userId") Long userId,
                                                     @Valid @RequestBody DccElectronicSignatureAuthorizationUpdateReqVO reqVO) {
        managementService.updateAuthorization(userId, Boolean.TRUE.equals(reqVO.getElectronicSignatureEnabled()));
        return success(true);
    }
}
