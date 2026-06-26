package cn.iocoder.yudao.module.dcc.controller.admin.productcatalog;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogPageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogRespVO;
import cn.iocoder.yudao.module.dcc.service.productcatalog.DccProductCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - DCC 产品目录")
@RestController
@RequestMapping("/dcc/product-catalog")
@Validated
public class DccProductCatalogController {

    @Resource
    private DccProductCatalogService productCatalogService;

    @GetMapping("/page")
    @Operation(summary = "获得 DCC 产品目录分页")
    @PreAuthorize("@ss.hasPermission('dcc:project-code:query')")
    public CommonResult<PageResult<DccProductCatalogRespVO>> getProductCatalogPage(
            @Valid DccProductCatalogPageReqVO pageReqVO) {
        return success(productCatalogService.getProductCatalogPage(pageReqVO));
    }
}
