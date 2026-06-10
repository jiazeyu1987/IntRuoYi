package cn.iocoder.yudao.module.mes.service.pro.scheduleorder;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderCreateFromWorkOrderReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.scheduleorder.vo.MesProScheduleOrderPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.scheduleorder.MesProScheduleOrderProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.scheduleorder.MesProScheduleOrderProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.workorder.MesProWorkOrderMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderDiffStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderRiskStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProScheduleOrderStatusEnum;
import cn.iocoder.yudao.module.mes.enums.pro.MesProWorkOrderStatusEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_PROMISE_DATE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_ROUTE_PROCESS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_ROUTE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_WORK_ORDER_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_WORK_ORDER_FROZEN;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_SCHEDULE_ORDER_WORK_ORDER_NOT_CONFIRMED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_WORK_ORDER_NOT_EXISTS;

/**
 * MES 排产工单 Service 实现类
 */
@Service
@Validated
public class MesProScheduleOrderServiceImpl implements MesProScheduleOrderService {

    private static final DateTimeFormatter CODE_DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    @Resource
    private MesProScheduleOrderMapper scheduleOrderMapper;
    @Resource
    private MesProScheduleOrderProcessMapper scheduleOrderProcessMapper;
    @Resource
    private MesProWorkOrderMapper workOrderMapper;
    @Resource
    private MesProRouteProductMapper routeProductMapper;
    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createFromWorkOrder(MesProScheduleOrderCreateFromWorkOrderReqVO reqVO) {
        if (reqVO.getPromiseDate() == null) {
            throw exception(PRO_SCHEDULE_ORDER_PROMISE_DATE_REQUIRED);
        }

        MesProWorkOrderDO workOrder = workOrderMapper.selectById(reqVO.getWorkOrderId());
        if (workOrder == null) {
            throw exception(PRO_WORK_ORDER_NOT_EXISTS);
        }
        validateWorkOrderSchedulable(workOrder);
        if (scheduleOrderMapper.selectEffectiveByWorkOrderId(workOrder.getId()) != null) {
            throw exception(PRO_SCHEDULE_ORDER_WORK_ORDER_DUPLICATE);
        }

        MesProRouteProductDO routeProduct = routeProductMapper.selectByItemId(workOrder.getProductId());
        if (routeProduct == null) {
            throw exception(PRO_SCHEDULE_ORDER_ROUTE_REQUIRED);
        }
        MesProRouteDO route = routeMapper.selectById(routeProduct.getRouteId());
        if (route == null || ObjUtil.notEqual(route.getStatus(), CommonStatusEnum.ENABLE.getStatus())) {
            throw exception(PRO_SCHEDULE_ORDER_ROUTE_REQUIRED);
        }
        List<MesProRouteProcessDO> routeProcesses = routeProcessMapper.selectListByRouteId(route.getId());
        if (CollUtil.isEmpty(routeProcesses)) {
            throw exception(PRO_SCHEDULE_ORDER_ROUTE_PROCESS_REQUIRED);
        }

        MesProScheduleOrderDO scheduleOrder = buildScheduleOrder(reqVO, workOrder, route, routeProcesses);
        scheduleOrderMapper.insert(scheduleOrder);
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            scheduleOrderProcessMapper.insert(buildProcessSnapshot(scheduleOrder.getId(), workOrder, routeProcess));
        }
        return scheduleOrder.getId();
    }

    @Override
    public MesProScheduleOrderDO getScheduleOrder(Long id) {
        return scheduleOrderMapper.selectById(id);
    }

    @Override
    public PageResult<MesProScheduleOrderDO> getScheduleOrderPage(MesProScheduleOrderPageReqVO pageReqVO) {
        return scheduleOrderMapper.selectPage(pageReqVO);
    }

    @Override
    public List<MesProScheduleOrderProcessDO> getScheduleOrderProcessList(Long scheduleOrderId) {
        return scheduleOrderProcessMapper.selectListByScheduleOrderId(scheduleOrderId);
    }

    private void validateWorkOrderSchedulable(MesProWorkOrderDO workOrder) {
        if (Boolean.TRUE.equals(workOrder.getTemporaryFrozen())) {
            throw exception(PRO_SCHEDULE_ORDER_WORK_ORDER_FROZEN);
        }
        Integer status = workOrder.getStatus();
        if (ObjUtil.equal(status, MesProWorkOrderStatusEnum.FINISHED.getStatus())
                || ObjUtil.equal(status, MesProWorkOrderStatusEnum.CANCELED.getStatus())) {
            throw exception(PRO_SCHEDULE_ORDER_WORK_ORDER_NOT_CONFIRMED);
        }
    }

    private MesProScheduleOrderDO buildScheduleOrder(MesProScheduleOrderCreateFromWorkOrderReqVO reqVO,
                                                     MesProWorkOrderDO workOrder,
                                                     MesProRouteDO route,
                                                     List<MesProRouteProcessDO> routeProcesses) {
        return MesProScheduleOrderDO.builder()
                .code(nextCode(workOrder.getCode()))
                .workOrderId(workOrder.getId())
                .erpWorkOrderCode(workOrder.getCode())
                .productId(workOrder.getProductId())
                .quantity(workOrder.getQuantity())
                .promiseDate(reqVO.getPromiseDate())
                .priorityNo(reqVO.getPriorityNo() == null ? 100 : reqVO.getPriorityNo())
                .status(MesProScheduleOrderStatusEnum.PREPARE.getStatus())
                .diffStatus(MesProScheduleOrderDiffStatusEnum.NONE.getStatus())
                .riskStatus(MesProScheduleOrderRiskStatusEnum.NONE.getStatus())
                .routeId(route.getId())
                .routeVersion(route.getCode())
                .scheduleConfigVersion(route.getCode())
                .sourceSnapshotJson(buildSourceSnapshot(workOrder))
                .routeSnapshotJson(buildRouteSnapshot(route, routeProcesses))
                .capacitySnapshotJson(JsonUtils.toJsonString(new LinkedHashMap<>()))
                .remark(reqVO.getRemark())
                .build();
    }

    private MesProScheduleOrderProcessDO buildProcessSnapshot(Long scheduleOrderId,
                                                              MesProWorkOrderDO workOrder,
                                                              MesProRouteProcessDO routeProcess) {
        BigDecimal quantity = workOrder.getQuantity();
        return MesProScheduleOrderProcessDO.builder()
                .scheduleOrderId(scheduleOrderId)
                .routeProcessId(routeProcess.getId())
                .processId(routeProcess.getProcessId())
                .sort(routeProcess.getSort())
                .enabled(Boolean.TRUE)
                .capacitySource(null)
                .plannedQuantity(quantity)
                .reportedQuantity(BigDecimal.ZERO)
                .remainingQuantity(quantity)
                .bottleneckFlag(Boolean.FALSE)
                .remark(routeProcess.getRemark())
                .build();
    }

    private String nextCode(String workOrderCode) {
        String normalizedWorkOrderCode = workOrderCode.trim().replaceAll("\\s+", "");
        String prefix = "SCH-" + normalizedWorkOrderCode + "-" + LocalDate.now().format(CODE_DATE_FORMATTER) + "-";
        String maxCode = scheduleOrderMapper.selectMaxCodeByPrefix(prefix);
        int nextSerial = 1;
        if (maxCode != null) {
            nextSerial = Integer.parseInt(maxCode.substring(prefix.length())) + 1;
        }
        return prefix + String.format("%04d", nextSerial);
    }

    private String buildSourceSnapshot(MesProWorkOrderDO workOrder) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("workOrderId", workOrder.getId());
        payload.put("workOrderCode", workOrder.getCode());
        payload.put("workOrderName", workOrder.getName());
        payload.put("productId", workOrder.getProductId());
        payload.put("quantity", workOrder.getQuantity());
        payload.put("requestDate", workOrder.getRequestDate());
        payload.put("status", workOrder.getStatus());
        payload.put("temporaryFrozen", workOrder.getTemporaryFrozen());
        return JsonUtils.toJsonString(payload);
    }

    private String buildRouteSnapshot(MesProRouteDO route, List<MesProRouteProcessDO> routeProcesses) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("routeId", route.getId());
        payload.put("routeCode", route.getCode());
        payload.put("routeName", route.getName());
        List<Map<String, Object>> processes = new ArrayList<>(routeProcesses.size());
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            Map<String, Object> process = new LinkedHashMap<>();
            process.put("routeProcessId", routeProcess.getId());
            process.put("processId", routeProcess.getProcessId());
            process.put("sort", routeProcess.getSort());
            processes.add(process);
        }
        payload.put("processes", processes);
        return JsonUtils.toJsonString(payload);
    }

}
