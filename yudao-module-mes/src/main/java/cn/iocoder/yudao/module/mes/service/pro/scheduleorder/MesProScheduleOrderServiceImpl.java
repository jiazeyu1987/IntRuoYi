package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProductService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.*;

@Service
@Validated
public class MesProScheduleOrderServiceImpl implements MesProScheduleOrderService {

    private static final int STATUS_PENDING = 0;
    private static final int RISK_NORMAL = 0;
    private static final int DIFF_NONE = 0;
    private static final int ACTIVE = 1;
    private static final String CAPACITY_SOURCE_UNCONFIGURED = "UNCONFIGURED";

    @Resource
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Resource
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;
    @Resource
    private MesProRouteProductService routeProductService;
    @Resource
    private MesProRouteService routeService;
    @Resource
    private MesProRouteProcessService routeProcessService;
    @Resource
    private MesProProcessService processService;
    @Resource
    private MesMdItemService itemService;
    @Resource
    private MesMdWorkstationService workstationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createFromWorkOrder(MesProScheduleOrderCreateReqVO createReqVO) {
        if (createReqVO.getPromisedDeliveryDate() == null) {
            throw exception(PRO_SCHEDULE_ORDER_PROMISED_DELIVERY_REQUIRED);
        }
        MesProWorkOrderDO workOrder = workOrderMapper.selectById(createReqVO.getWorkOrderId());
        if (workOrder == null) {
            throw exception(PRO_SCHEDULE_ORDER_WORK_ORDER_NOT_EXISTS);
        }
        if (scheduleOrderMapper.selectActiveBySourceWorkOrderId(workOrder.getId()) != null) {
            throw exception(PRO_SCHEDULE_ORDER_DUPLICATE_WORK_ORDER);
        }

        MesProRouteProductDO routeProduct = routeProductService.getRouteProductByItemId(workOrder.getProductId());
        if (routeProduct == null) {
            throw exception(PRO_SCHEDULE_ORDER_ROUTE_REQUIRED);
        }
        MesProRouteDO route = routeService.getRoute(routeProduct.getRouteId());
        if (route == null) {
            throw exception(PRO_SCHEDULE_ORDER_ROUTE_REQUIRED);
        }
        List<MesProRouteProcessDO> routeProcesses = routeProcessService.getRouteProcessListByRouteId(route.getId());
        if (CollUtil.isEmpty(routeProcesses)) {
            throw exception(PRO_SCHEDULE_ORDER_ROUTE_PROCESS_REQUIRED);
        }

        MesMdItemDO product = itemService.getItem(workOrder.getProductId());
        MesProScheduleOrderDO scheduleOrder = buildScheduleOrder(createReqVO, workOrder, route, product);
        scheduleOrderMapper.insert(scheduleOrder);
        scheduleOrderProcessMapper.insertBatch(buildProcesses(scheduleOrder, routeProcesses));
        return scheduleOrder.getId();
    }

    @Override
    public PageResult<MesProScheduleOrderDO> getScheduleOrderPage(MesProScheduleOrderPageReqVO pageReqVO) {
        return scheduleOrderMapper.selectPage(pageReqVO);
    }

    @Override
    public MesProScheduleOrderDO getScheduleOrder(Long id) {
        return scheduleOrderMapper.selectById(id);
    }

    @Override
    public List<MesProScheduleOrderProcessDO> getScheduleOrderProcessList(Long scheduleOrderId) {
        MesProScheduleOrderDO order = scheduleOrderMapper.selectById(scheduleOrderId);
        if (order == null) {
            throw exception(PRO_SCHEDULE_ORDER_NOT_EXISTS);
        }
        return scheduleOrderProcessMapper.selectListByScheduleOrderId(scheduleOrderId);
    }

    private MesProScheduleOrderDO buildScheduleOrder(MesProScheduleOrderCreateReqVO reqVO,
                                                     MesProWorkOrderDO workOrder,
                                                     MesProRouteDO route,
                                                     MesMdItemDO product) {
        return MesProScheduleOrderDO.builder()
                .code(buildScheduleOrderCode(workOrder))
                .sourceWorkOrderId(workOrder.getId())
                .sourceWorkOrderCode(workOrder.getCode())
                .sourceOrderCode(workOrder.getOrderSourceCode())
                .productId(workOrder.getProductId())
                .productCode(product != null ? product.getCode() : null)
                .productName(product != null ? product.getName() : null)
                .productSpecification(product != null ? product.getSpecification() : null)
                .routeId(route.getId())
                .routeCode(route.getCode())
                .routeName(route.getName())
                .plannedQuantity(workOrder.getQuantity())
                .promisedDeliveryDate(reqVO.getPromisedDeliveryDate())
                .priority(reqVO.getPriority() != null ? reqVO.getPriority() : 5)
                .status(STATUS_PENDING)
                .riskStatus(RISK_NORMAL)
                .diffStatus(DIFF_NONE)
                .activeFlag(ACTIVE)
                .scheduledQuantity(BigDecimal.ZERO)
                .reportedQuantity(BigDecimal.ZERO)
                .remark(reqVO.getRemark())
                .build();
    }

    private String buildScheduleOrderCode(MesProWorkOrderDO workOrder) {
        return "PC-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + workOrder.getId();
    }

    private List<MesProScheduleOrderProcessDO> buildProcesses(MesProScheduleOrderDO scheduleOrder,
                                                              List<MesProRouteProcessDO> routeProcesses) {
        List<Long> processIds = routeProcesses.stream()
                .map(MesProRouteProcessDO::getProcessId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, MesProProcessDO> processMap = processService.getProcessMap(processIds);
        Map<Long, MesMdWorkstationDO> workstationByProcessId = workstationService.getWorkstationListByProcessIds(processIds)
                .stream()
                .collect(Collectors.toMap(MesMdWorkstationDO::getProcessId, workstation -> workstation, (first, ignored) -> first));

        return routeProcesses.stream()
                .map(routeProcess -> buildProcess(scheduleOrder, routeProcess, processMap.get(routeProcess.getProcessId()),
                        workstationByProcessId.get(routeProcess.getProcessId())))
                .toList();
    }

    private MesProScheduleOrderProcessDO buildProcess(MesProScheduleOrderDO scheduleOrder,
                                                      MesProRouteProcessDO routeProcess,
                                                      MesProProcessDO process,
                                                      MesMdWorkstationDO workstation) {
        return MesProScheduleOrderProcessDO.builder()
                .scheduleOrderId(scheduleOrder.getId())
                .sourceWorkOrderId(scheduleOrder.getSourceWorkOrderId())
                .routeId(scheduleOrder.getRouteId())
                .routeProcessId(routeProcess.getId())
                .processId(routeProcess.getProcessId())
                .processCode(process != null ? process.getCode() : null)
                .processName(process != null ? process.getName() : null)
                .workstationId(workstation != null ? workstation.getId() : null)
                .workstationCode(workstation != null ? workstation.getCode() : null)
                .workstationName(workstation != null ? workstation.getName() : null)
                .sort(routeProcess.getSort())
                .previousNextRelation(routeProcess.getLinkType() != null ? String.valueOf(routeProcess.getLinkType()) : null)
                .schedulingEnabled(true)
                .plannedQuantity(scheduleOrder.getPlannedQuantity())
                .reportedQuantity(BigDecimal.ZERO)
                .status(STATUS_PENDING)
                .capacitySource(CAPACITY_SOURCE_UNCONFIGURED)
                .build();
    }

}
