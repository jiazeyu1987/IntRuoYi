package cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderProcessRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.service.pro.scheduleorder.MesProScheduleOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - MES 排产工单")
@RestController
@RequestMapping("/mes/pro/schedule-order")
public class MesProScheduleOrderController {

    @Resource
    private MesProScheduleOrderService scheduleOrderService;

    @PostMapping("/create-from-work-order")
    @Operation(summary = "从生产工单生成排产工单")
    @PreAuthorize("@ss.hasPermission('mes:pro-schedule-order:create')")
    public CommonResult<Long> createFromWorkOrder(@Valid @RequestBody MesProScheduleOrderCreateReqVO createReqVO) {
        return success(scheduleOrderService.createFromWorkOrder(createReqVO));
    }

    @GetMapping("/page")
    @Operation(summary = "获得排产工单分页")
    @PreAuthorize("@ss.hasPermission('mes:pro-schedule-order:query')")
    public CommonResult<PageResult<MesProScheduleOrderRespVO>> getScheduleOrderPage(
            @Valid MesProScheduleOrderPageReqVO pageReqVO) {
        PageResult<MesProScheduleOrderDO> pageResult = scheduleOrderService.getScheduleOrderPage(pageReqVO);
        return success(BeanUtils.toBean(pageResult, MesProScheduleOrderRespVO.class));
    }

    @GetMapping("/get")
    @Operation(summary = "获得排产工单")
    @PreAuthorize("@ss.hasPermission('mes:pro-schedule-order:query')")
    public CommonResult<MesProScheduleOrderRespVO> getScheduleOrder(@RequestParam("id") Long id) {
        return success(BeanUtils.toBean(scheduleOrderService.getScheduleOrder(id), MesProScheduleOrderRespVO.class));
    }

    @GetMapping("/process/list")
    @Operation(summary = "获得排产工单工序明细")
    @PreAuthorize("@ss.hasPermission('mes:pro-schedule-order:query')")
    public CommonResult<List<MesProScheduleOrderProcessRespVO>> getScheduleOrderProcessList(
            @RequestParam("scheduleOrderId") Long scheduleOrderId) {
        return success(BeanUtils.toBean(scheduleOrderService.getScheduleOrderProcessList(scheduleOrderId),
                MesProScheduleOrderProcessRespVO.class));
    }

}
