package cn.iocoder.yudao.module.mes.controller.admin.pro.route;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.collection.MapUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.process.MesProRouteProcessMachineryRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.process.MesProRouteProcessRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.process.MesProRouteProcessSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationMachineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationWorkerDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport.MesProBatchRecordReportMapper;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.service.dv.machinery.MesDvMachineryProcessService;
import cn.iocoder.yudao.module.mes.service.dv.machinery.MesDvMachineryService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationMachineService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationWorkerService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMultiMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;

@Tag(name = "管理后台 - MES 工艺路线工序")
@RestController
@RequestMapping("/mes/pro/route-process")
@Validated
public class MesProRouteProcessController {

    private static final BigDecimal SHIFT_HOURS = new BigDecimal("10.5");
    private static final int DEFAULT_WORKER_QUANTITY = 5;
    private static final String CAPACITY_SOURCE_MACHINE = "MACHINE";
    private static final String CAPACITY_SOURCE_WORKER = "WORKER";
    private static final String CAPACITY_SOURCE_UNCONFIGURED = "UNCONFIGURED";

    @Resource
    private MesProRouteProcessService routeProcessService;
    @Resource
    private MesProProcessService processService;
    @Resource
    private MesMdWorkstationService workstationService;
    @Resource
    private MesMdWorkstationMachineService workstationMachineService;
    @Resource
    private MesMdWorkstationWorkerService workstationWorkerService;
    @Resource
    private MesDvMachineryService machineryService;
    @Resource
    private MesDvMachineryProcessService machineryProcessService;
    @Resource
    private MesProBatchRecordReportMapper batchRecordReportMapper;

    @PostMapping("/create")
    @Operation(summary = "创建工艺路线工序")
    @PreAuthorize("@ss.hasPermission('mes:pro-route:update')")
    public CommonResult<Long> createRouteProcess(@Valid @RequestBody MesProRouteProcessSaveReqVO createReqVO) {
        return success(routeProcessService.createRouteProcess(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新工艺路线工序")
    @PreAuthorize("@ss.hasPermission('mes:pro-route:update')")
    public CommonResult<Boolean> updateRouteProcess(@Valid @RequestBody MesProRouteProcessSaveReqVO updateReqVO) {
        routeProcessService.updateRouteProcess(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除工艺路线工序")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('mes:pro-route:update')")
    public CommonResult<Boolean> deleteRouteProcess(@RequestParam("id") Long id) {
        routeProcessService.deleteRouteProcess(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得工艺路线工序")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('mes:pro-route:query')")
    public CommonResult<MesProRouteProcessRespVO> getRouteProcess(@RequestParam("id") Long id) {
        MesProRouteProcessDO routeProcess = routeProcessService.getRouteProcess(id);
        return success(buildRouteProcessRespVO(routeProcess));
    }

    @GetMapping("/list-by-product")
    @Operation(summary = "按产品获得工序列表", description = "根据产品查找关联的工艺路线，返回该路线的工序列表")
    @Parameter(name = "productId", description = "产品编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('mes:pro-route:query')")
    public CommonResult<List<MesProRouteProcessRespVO>> getRouteProcessListByProduct(@RequestParam("productId") Long productId) {
        List<MesProRouteProcessDO> list = routeProcessService.getRouteProcessListByProductId(productId);
        return success(buildRouteProcessRespVOList(list));
    }

    @GetMapping("/list-by-route")
    @Operation(summary = "按工艺路线获得工序列表")
    @Parameter(name = "routeId", description = "工艺路线编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('mes:pro-route:query')")
    public CommonResult<List<MesProRouteProcessRespVO>> getRouteProcessListByRoute(@RequestParam("routeId") Long routeId) {
        List<MesProRouteProcessDO> list = routeProcessService.getRouteProcessListByRouteId(routeId);
        return success(buildRouteProcessRespVOList(list));
    }

    @GetMapping("/get-by-route-and-process")
    @Operation(summary = "按工艺路线+工序获得工序配置")
    @Parameter(name = "routeId", description = "工艺路线编号", required = true, example = "1")
    @Parameter(name = "processId", description = "工序编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('mes:pro-route:query')")
    public CommonResult<MesProRouteProcessRespVO> getRouteProcessByRouteAndProcess(
            @RequestParam("routeId") Long routeId,
            @RequestParam("processId") Long processId) {
        MesProRouteProcessDO routeProcess = routeProcessService.getRouteProcessByRouteIdAndProcessId(routeId, processId);
        return success(buildRouteProcessRespVO(routeProcess));
    }

    private List<MesProRouteProcessRespVO> buildRouteProcessRespVOList(List<MesProRouteProcessDO> list) {
        if (CollUtil.isEmpty(list)) {
            return Collections.emptyList();
        }
        Set<Long> routeProcessIds = convertSet(list, MesProRouteProcessDO::getProcessId);
        Set<Long> processIds = new LinkedHashSet<>(routeProcessIds);
        list.forEach(item -> {
            if (item.getNextProcessId() != null) {
                processIds.add(item.getNextProcessId());
            }
        });
        Map<Long, MesProProcessDO> processMap = convertMap(
                processService.getProcessList(new ArrayList<>(processIds)), MesProProcessDO::getId);
        List<MesMdWorkstationDO> workstations = workstationService.getWorkstationListByProcessIds(routeProcessIds);
        Map<Long, List<MesMdWorkstationDO>> workstationListMap = convertMultiMap(
                workstations, MesMdWorkstationDO::getProcessId);
        Map<Long, MesMdWorkstationDO> workstationMap = convertMap(
                workstations,
                MesMdWorkstationDO::getProcessId,
                workstation -> workstation,
                (existing, current) -> existing.getId() <= current.getId() ? existing : current);
        Map<Long, List<MesProRouteProcessMachineryRespVO>> machineryListMap =
                buildMachineryListMap(workstations);
        Map<Long, List<MesMdWorkstationWorkerDO>> workerBindingMap = buildWorkerBindingMap(workstations);
        Set<String> batchRecordReportIds = new LinkedHashSet<>();
        list.stream()
                .map(MesProRouteProcessDO::getBatchRecordReportId)
                .filter(StrUtil::isNotBlank)
                .forEach(batchRecordReportIds::add);
        Map<String, MesProBatchRecordReportDO> batchRecordReportMap = convertMap(
                batchRecordReportMapper.selectListByReportIds(batchRecordReportIds),
                MesProBatchRecordReportDO::getReportId);
        return BeanUtils.toBean(list, MesProRouteProcessRespVO.class, vo -> {
            MapUtils.findAndThen(processMap, vo.getProcessId(),
                    process -> vo.setProcessCode(process.getCode()).setProcessName(process.getName()));
            MapUtils.findAndThen(processMap, vo.getNextProcessId(),
                    nextProcess -> vo.setNextProcessName(nextProcess.getName()));
            MapUtils.findAndThen(workstationMap, vo.getProcessId(),
                    workstation -> vo.setWorkstationId(workstation.getId())
                            .setWorkstationCode(workstation.getCode())
                            .setWorkstationName(workstation.getName()));
            List<MesProRouteProcessMachineryRespVO> machineryList =
                    machineryListMap.getOrDefault(vo.getProcessId(), Collections.emptyList());
            vo.setMachineryList(machineryList);
            vo.setMachineryQuantityTotal(machineryList.stream()
                    .mapToInt(MesProRouteProcessMachineryRespVO::getQuantity)
                    .sum());
            fillCapacitySummary(vo, workstationListMap.getOrDefault(vo.getProcessId(), Collections.emptyList()),
                    machineryList, workerBindingMap);
            MapUtils.findAndThen(batchRecordReportMap, vo.getBatchRecordReportId(),
                    report -> vo.setBatchRecordReportCode(report.getReportCode())
                            .setBatchRecordReportName(report.getReportName()));
        });
    }

    private Map<Long, List<MesMdWorkstationWorkerDO>> buildWorkerBindingMap(List<MesMdWorkstationDO> workstations) {
        if (CollUtil.isEmpty(workstations)) {
            return Collections.emptyMap();
        }
        Set<Long> workstationIds = convertSet(workstations, MesMdWorkstationDO::getId);
        return convertMultiMap(
                workstationWorkerService.getWorkstationWorkerListByWorkstationIds(workstationIds),
                MesMdWorkstationWorkerDO::getWorkstationId);
    }

    private void fillCapacitySummary(MesProRouteProcessRespVO vo,
                                     List<MesMdWorkstationDO> workstations,
                                     List<MesProRouteProcessMachineryRespVO> machineryList,
                                     Map<Long, List<MesMdWorkstationWorkerDO>> workerBindingMap) {
        if (CollUtil.isNotEmpty(machineryList)) {
            BigDecimal hourlyCapacity = BigDecimal.ZERO;
            for (MesProRouteProcessMachineryRespVO machinery : machineryList) {
                if (machinery.getMachineryHourlyCapacityTotal() != null) {
                    hourlyCapacity = hourlyCapacity.add(machinery.getMachineryHourlyCapacityTotal());
                }
            }
            vo.setCapacitySource(CAPACITY_SOURCE_MACHINE);
            vo.setWorkerQuantityTotal(0);
            vo.setProcessHourlyCapacityTotal(hourlyCapacity);
            vo.setProcessShiftCapacityTotal(hourlyCapacity.multiply(SHIFT_HOURS));
            return;
        }

        if (CollUtil.isNotEmpty(workstations)) {
            BigDecimal hourlyCapacity = BigDecimal.ZERO;
            int workerQuantityTotal = 0;
            for (MesMdWorkstationDO workstation : workstations) {
                int workstationWorkerQuantity = resolveWorkerQuantity(workstation,
                        workerBindingMap.getOrDefault(workstation.getId(), Collections.emptyList()));
                workerQuantityTotal += workstationWorkerQuantity;
                if (workstation.getSingleStandardHourlyCapacity() != null) {
                    hourlyCapacity = hourlyCapacity.add(workstation.getSingleStandardHourlyCapacity()
                            .multiply(BigDecimal.valueOf(workstationWorkerQuantity)));
                }
            }
            vo.setCapacitySource(CAPACITY_SOURCE_WORKER);
            vo.setWorkerQuantityTotal(workerQuantityTotal);
            vo.setProcessHourlyCapacityTotal(hourlyCapacity);
            vo.setProcessShiftCapacityTotal(hourlyCapacity.multiply(SHIFT_HOURS));
            return;
        }

        vo.setCapacitySource(CAPACITY_SOURCE_UNCONFIGURED);
        vo.setWorkerQuantityTotal(0);
        vo.setProcessHourlyCapacityTotal(BigDecimal.ZERO);
        vo.setProcessShiftCapacityTotal(BigDecimal.ZERO);
    }

    private int resolveWorkerQuantity(MesMdWorkstationDO workstation, List<MesMdWorkstationWorkerDO> workers) {
        if (CollUtil.isEmpty(workers)) {
            return DEFAULT_WORKER_QUANTITY;
        }
        int workerQuantityTotal = 0;
        for (MesMdWorkstationWorkerDO worker : workers) {
            if (worker.getQuantity() == null) {
                throw new IllegalStateException("Missing worker quantity: workstationId="
                        + workstation.getId() + ", workstationWorkerId=" + worker.getId());
            }
            workerQuantityTotal += worker.getQuantity();
        }
        return workerQuantityTotal;
    }

    private Map<Long, List<MesProRouteProcessMachineryRespVO>> buildMachineryListMap(
            List<MesMdWorkstationDO> workstations) {
        if (CollUtil.isEmpty(workstations)) {
            return Collections.emptyMap();
        }
        Set<Long> workstationIds = convertSet(workstations, MesMdWorkstationDO::getId);
        List<MesMdWorkstationMachineDO> machineBindings =
                workstationMachineService.getWorkstationMachineListByWorkstationIds(workstationIds);
        if (CollUtil.isEmpty(machineBindings)) {
            return Collections.emptyMap();
        }
        Map<Long, List<MesMdWorkstationMachineDO>> machineBindingMap =
                convertMultiMap(machineBindings, MesMdWorkstationMachineDO::getWorkstationId);
        Set<Long> machineryIds = convertSet(machineBindings, MesMdWorkstationMachineDO::getMachineryId);
        Map<Long, MesDvMachineryDO> machineryMap = machineryService.getMachineryMap(machineryIds);
        Map<String, MesDvMachineryProcessDO> machineryProcessMap = buildMachineryProcessMap(
                machineryProcessService.getMachineryProcessListByMachineryIds(machineryIds));

        Map<Long, List<MesProRouteProcessMachineryRespVO>> result = new LinkedHashMap<>();
        for (MesMdWorkstationDO workstation : workstations) {
            List<MesMdWorkstationMachineDO> workstationMachines =
                    machineBindingMap.getOrDefault(workstation.getId(), Collections.emptyList());
            for (MesMdWorkstationMachineDO machineBinding : workstationMachines) {
                MesProRouteProcessMachineryRespVO machinery = buildMachineryRespVO(
                        workstation, machineBinding, machineryMap, machineryProcessMap);
                result.computeIfAbsent(workstation.getProcessId(), key -> new ArrayList<>()).add(machinery);
            }
        }
        result.values().forEach(machineryList -> machineryList.sort(machineryComparator()));
        return result;
    }

    private MesProRouteProcessMachineryRespVO buildMachineryRespVO(MesMdWorkstationDO workstation,
                                                                    MesMdWorkstationMachineDO machineBinding,
                                                                    Map<Long, MesDvMachineryDO> machineryMap,
                                                                    Map<String, MesDvMachineryProcessDO> machineryProcessMap) {
        Long machineryId = machineBinding.getMachineryId();
        if (machineBinding.getQuantity() == null) {
            throw new IllegalStateException("Missing machinery quantity: workstationMachineId="
                    + machineBinding.getId() + ", machineryId=" + machineryId);
        }
        MesDvMachineryDO machinery = machineryMap.get(machineryId);
        if (machinery == null) {
            throw new IllegalStateException("Missing machinery master: workstationMachineId="
                    + machineBinding.getId() + ", machineryId=" + machineryId);
        }

        MesProRouteProcessMachineryRespVO vo = new MesProRouteProcessMachineryRespVO();
        vo.setWorkstationMachineId(machineBinding.getId());
        vo.setWorkstationId(workstation.getId());
        vo.setWorkstationCode(workstation.getCode());
        vo.setWorkstationName(workstation.getName());
        vo.setMachineryId(machinery.getId());
        vo.setMachineryCode(machinery.getCode());
        vo.setMachineryName(machinery.getName());
        vo.setQuantity(machineBinding.getQuantity());
        MesDvMachineryProcessDO machineryProcess = machineryProcessMap.get(
                buildMachineryProcessKey(machineryId, workstation.getProcessId()));
        BigDecimal standardHourlyCapacity = machineryProcess == null ? null
                : machineryProcess.getStandardHourlyCapacity();
        vo.setMachineryStandardHourlyCapacity(standardHourlyCapacity);
        vo.setMachineryHourlyCapacityTotal(standardHourlyCapacity == null ? null
                : standardHourlyCapacity.multiply(BigDecimal.valueOf(machineBinding.getQuantity())));
        return vo;
    }

    private Map<String, MesDvMachineryProcessDO> buildMachineryProcessMap(List<MesDvMachineryProcessDO> rows) {
        if (CollUtil.isEmpty(rows)) {
            return Collections.emptyMap();
        }
        Map<String, MesDvMachineryProcessDO> result = new LinkedHashMap<>();
        for (MesDvMachineryProcessDO row : rows) {
            result.merge(buildMachineryProcessKey(row.getMachineryId(), row.getProcessId()), row,
                    this::pickConsistentMachineryProcess);
        }
        return result;
    }

    private MesDvMachineryProcessDO pickConsistentMachineryProcess(MesDvMachineryProcessDO existing,
                                                                   MesDvMachineryProcessDO current) {
        if (existing.getStandardHourlyCapacity() == null) {
            return current;
        }
        if (current.getStandardHourlyCapacity() == null
                || existing.getStandardHourlyCapacity().compareTo(current.getStandardHourlyCapacity()) == 0) {
            return existing;
        }
        throw new IllegalStateException(String.format(Locale.ROOT,
                "设备工序产能存在冲突: machineryId=%s, processId=%s",
                current.getMachineryId(), current.getProcessId()));
    }

    private String buildMachineryProcessKey(Long machineryId, Long processId) {
        return machineryId + ":" + processId;
    }

    private Comparator<MesProRouteProcessMachineryRespVO> machineryComparator() {
        return Comparator
                .comparing(MesProRouteProcessMachineryRespVO::getWorkstationId,
                        Comparator.nullsLast(Long::compareTo))
                .thenComparing(MesProRouteProcessMachineryRespVO::getMachineryCode,
                        Comparator.nullsLast(String::compareTo))
                .thenComparing(MesProRouteProcessMachineryRespVO::getMachineryId,
                        Comparator.nullsLast(Long::compareTo));
    }

    private MesProRouteProcessRespVO buildRouteProcessRespVO(MesProRouteProcessDO routeProcess) {
        if (routeProcess == null) {
            return null;
        }
        return buildRouteProcessRespVOList(ListUtil.of(routeProcess)).get(0);
    }
}
