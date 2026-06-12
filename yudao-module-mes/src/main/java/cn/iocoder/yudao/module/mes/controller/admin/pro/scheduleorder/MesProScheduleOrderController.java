package cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateFromWorkOrderReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderProcessRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import cn.iocoder.yudao.module.mes.service.pro.scheduleorder.MesProScheduleOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;

@Tag(name = "管理后台 - MES 排产工单")
@RestController
@RequestMapping("/mes/pro/schedule-order")
@Validated
public class MesProScheduleOrderController {

    @Resource
    private MesProScheduleOrderService scheduleOrderService;
    @Resource
    private MesMdItemService itemService;
    @Resource
    private MesProRouteService routeService;
    @Resource
    private MesProProcessService processService;

    @PostMapping("/create-from-work-order")
    @Operation(summary = "从生产工单生成排产工单")
    @PreAuthorize("@ss.hasPermission('mes:pro-schedule-order:create')")
    public CommonResult<Long> createFromWorkOrder(
            @Valid @RequestBody MesProScheduleOrderCreateFromWorkOrderReqVO createReqVO) {
        return success(scheduleOrderService.createFromWorkOrder(createReqVO));
    }

    @GetMapping("/get")
    @Operation(summary = "获得排产工单")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('mes:pro-schedule-order:query')")
    public CommonResult<MesProScheduleOrderRespVO> getScheduleOrder(@RequestParam("id") Long id) {
        MesProScheduleOrderDO scheduleOrder = scheduleOrderService.getScheduleOrder(id);
        if (scheduleOrder == null) {
            return success(null);
        }
        return success(buildScheduleOrderRespVOList(List.of(scheduleOrder)).get(0));
    }

    @GetMapping("/page")
    @Operation(summary = "获得排产工单分页")
    @PreAuthorize("@ss.hasPermission('mes:pro-schedule-order:query')")
    public CommonResult<PageResult<MesProScheduleOrderRespVO>> getScheduleOrderPage(
            @Valid MesProScheduleOrderPageReqVO pageReqVO) {
        PageResult<MesProScheduleOrderDO> pageResult = scheduleOrderService.getScheduleOrderPage(pageReqVO);
        return success(new PageResult<>(buildScheduleOrderRespVOList(pageResult.getList()), pageResult.getTotal()));
    }

    @GetMapping("/process-list")
    @Operation(summary = "获得排产工单工序快照列表")
    @Parameter(name = "scheduleOrderId", description = "排产工单编号", required = true)
    @PreAuthorize("@ss.hasPermission('mes:pro-schedule-order:query')")
    public CommonResult<List<MesProScheduleOrderProcessRespVO>> getProcessList(
            @RequestParam("scheduleOrderId") Long scheduleOrderId) {
        List<MesProScheduleOrderProcessDO> processes =
                scheduleOrderService.getScheduleOrderProcessList(scheduleOrderId);
        Map<Long, MesProProcessDO> processMap = processService.getProcessMap(
                convertSet(processes, MesProScheduleOrderProcessDO::getProcessId));
        return success(BeanUtils.toBean(processes, MesProScheduleOrderProcessRespVO.class, vo -> {
            MesProProcessDO process = processMap.get(vo.getProcessId());
            if (process != null) {
                vo.setProcessCode(process.getCode());
                vo.setProcessName(process.getName());
            }
        }));
    }

    private List<MesProScheduleOrderRespVO> buildScheduleOrderRespVOList(List<MesProScheduleOrderDO> list) {
        if (CollUtil.isEmpty(list)) {
            return Collections.emptyList();
        }
        Map<Long, MesMdItemDO> itemMap = itemService.getItemMap(convertSet(list, MesProScheduleOrderDO::getProductId));
        Map<Long, MesProRouteDO> routeMap = routeService.getRouteMap(convertSet(list, MesProScheduleOrderDO::getRouteId));
        Map<Long, List<MesProScheduleOrderProcessDO>> processMap = scheduleOrderService
                .getScheduleOrderProcessListByScheduleOrderIds(convertSet(list, MesProScheduleOrderDO::getId))
                .stream()
                .collect(Collectors.groupingBy(MesProScheduleOrderProcessDO::getScheduleOrderId));
        return BeanUtils.toBean(list, MesProScheduleOrderRespVO.class, vo -> {
            MesMdItemDO item = itemMap.get(vo.getProductId());
            if (item != null) {
                vo.setProductCode(item.getCode());
                vo.setProductName(item.getName());
                vo.setProductSpecification(item.getSpecification());
            }
            MesProRouteDO route = routeMap.get(vo.getRouteId());
            if (route != null) {
                vo.setRouteCode(route.getCode());
                vo.setRouteName(route.getName());
            }
            vo.setProgressPercent(calculateProgressPercent(processMap.getOrDefault(vo.getId(), Collections.emptyList())));
        });
    }

    private Integer calculateProgressPercent(List<MesProScheduleOrderProcessDO> processes) {
        BigDecimal plannedQuantity = BigDecimal.ZERO;
        BigDecimal reportedQuantity = BigDecimal.ZERO;
        for (MesProScheduleOrderProcessDO process : processes) {
            plannedQuantity = plannedQuantity.add(nullToZero(process.getPlannedQuantity()));
            reportedQuantity = reportedQuantity.add(nullToZero(process.getReportedQuantity()));
        }
        if (plannedQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        BigDecimal percent = reportedQuantity.multiply(BigDecimal.valueOf(100))
                .divide(plannedQuantity, 0, RoundingMode.HALF_UP);
        return percent.intValue();
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

}
