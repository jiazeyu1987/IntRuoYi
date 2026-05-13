package cn.iocoder.yudao.module.mes.service.md.workstation;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationMachineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationWorkerDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workrecord.MesProWorkRecordDO;
import cn.iocoder.yudao.module.mes.enums.pro.MesProWorkRecordTypeEnum;
import cn.iocoder.yudao.module.mes.service.dv.machinery.MesDvMachineryService;
import cn.iocoder.yudao.module.mes.service.pro.workrecord.MesProWorkRecordService;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMultiMap;

@Service
public class MesMdWorkstationCapacityServiceImpl implements MesMdWorkstationCapacityService {

    private static final BigDecimal DEFAULT_EFFECTIVE_HOURS = BigDecimal.valueOf(8);

    @Resource
    private MesMdWorkstationWorkerService workstationWorkerService;
    @Resource
    private MesMdWorkstationMachineService workstationMachineService;
    @Resource
    private MesDvMachineryService machineryService;
    @Resource
    private MesProWorkRecordService workRecordService;

    @Override
    public Map<Long, MesMdWorkstationCapacityMetrics> getCapacityMetrics(Collection<MesMdWorkstationDO> workstations,
                                                                         BigDecimal effectiveHours) {
        if (CollUtil.isEmpty(workstations)) {
            return Collections.emptyMap();
        }
        BigDecimal safeEffectiveHours = effectiveHours != null ? effectiveHours : DEFAULT_EFFECTIVE_HOURS;
        List<Long> workstationIds = workstations.stream().map(MesMdWorkstationDO::getId).toList();

        Map<Long, List<MesMdWorkstationWorkerDO>> workerMap = convertMultiMap(
                workstationWorkerService.getWorkstationWorkerListByWorkstationIds(workstationIds),
                MesMdWorkstationWorkerDO::getWorkstationId);
        Map<Long, List<MesMdWorkstationMachineDO>> machineMap = convertMultiMap(
                workstationMachineService.getWorkstationMachineListByWorkstationIds(workstationIds),
                MesMdWorkstationMachineDO::getWorkstationId);
        Map<Long, Integer> currentWorkerCountMap = convertMap(
                workRecordService.getClockInWorkRecordListByWorkstationIds(workstationIds),
                MesProWorkRecordDO::getWorkstationId,
                record -> 1,
                Integer::sum);

        List<Long> machineryIds = machineMap.values().stream()
                .flatMap(List::stream)
                .map(MesMdWorkstationMachineDO::getMachineryId)
                .distinct()
                .toList();
        Map<Long, MesDvMachineryDO> machineryMap = machineryService.getMachineryMap(machineryIds);

        return convertMap(workstations, MesMdWorkstationDO::getId, workstation -> {
            int configuredWorkerCount = workerMap.getOrDefault(workstation.getId(), Collections.emptyList()).stream()
                    .map(MesMdWorkstationWorkerDO::getQuantity)
                    .filter(quantity -> quantity != null)
                    .reduce(0, Integer::sum);
            int currentWorkerCount = currentWorkerCountMap.getOrDefault(workstation.getId(), 0);

            List<MesMdWorkstationMachineDO> machines = machineMap.getOrDefault(workstation.getId(), Collections.emptyList());
            BigDecimal machineryStandardHourlyCapacity = machines.stream()
                    .map(machine -> calculateMachineryCapacity(machine, machineryMap))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal todayCapacity;
            if (CollUtil.isNotEmpty(machines)) {
                todayCapacity = machineryStandardHourlyCapacity.multiply(safeEffectiveHours);
            } else if (workstation.getSingleStandardHourlyCapacity() != null) {
                todayCapacity = workstation.getSingleStandardHourlyCapacity()
                        .multiply(BigDecimal.valueOf(currentWorkerCount))
                        .multiply(safeEffectiveHours);
            } else {
                todayCapacity = BigDecimal.ZERO;
            }

            return MesMdWorkstationCapacityMetrics.builder()
                    .configuredWorkerCount(configuredWorkerCount)
                    .currentWorkerCount(currentWorkerCount)
                    .machineryStandardHourlyCapacity(machineryStandardHourlyCapacity)
                    .todayCapacity(todayCapacity)
                    .build();
        });
    }

    private BigDecimal calculateMachineryCapacity(MesMdWorkstationMachineDO machineBinding,
                                                  Map<Long, MesDvMachineryDO> machineryMap) {
        MesDvMachineryDO machinery = machineryMap.get(machineBinding.getMachineryId());
        if (machinery == null || machinery.getStandardHourlyCapacity() == null || machineBinding.getQuantity() == null) {
            return BigDecimal.ZERO;
        }
        return machinery.getStandardHourlyCapacity().multiply(BigDecimal.valueOf(machineBinding.getQuantity()));
    }
}
