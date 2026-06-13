package cn.iocoder.yudao.module.mes.controller.admin.pro.workorder;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.kingdee.MesKingdeeProductionMaterialListPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.workorder.vo.kingdee.MesKingdeeProductionMaterialListRespVO;
import cn.iocoder.yudao.module.mes.service.pro.workorder.kingdee.MesKingdeeProductionMaterialListQueryService;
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

@Tag(name = "管理后台 - ERP 生产用料清单")
@RestController
@RequestMapping("/erp/production-material-list")
@Validated
public class MesKingdeeProductionMaterialListController {

    @Resource
    private MesKingdeeProductionMaterialListQueryService productionMaterialListQueryService;

    @GetMapping("/page")
    @Operation(summary = "分页查询 ERP 生产用料清单")
    @PreAuthorize("@ss.hasPermission('erp:production-material-list:query')")
    public CommonResult<PageResult<MesKingdeeProductionMaterialListRespVO>> getPage(
            @Valid MesKingdeeProductionMaterialListPageReqVO pageReqVO) {
        return success(productionMaterialListQueryService.getPage(pageReqVO));
    }

}
