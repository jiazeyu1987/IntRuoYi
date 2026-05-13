package cn.iocoder.yudao.module.mes.service.md.workstation.importer;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil;
import cn.iocoder.yudao.module.mes.controller.admin.md.workstation.vo.BalloonProcessDeviceMappingImportRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.md.workstation.vo.MesMdWorkstationSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryTypeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkshopDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationMachineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryTypeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkshopMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMachineMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.enums.dv.MesDvMachineryStatusEnum;
import cn.iocoder.yudao.module.mes.enums.wm.BarcodeBizTypeEnum;
import cn.iocoder.yudao.module.mes.service.dv.machinery.Sheet1MachineryProcessExcelParser;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.wm.barcode.MesWmBarcodeService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@Validated
public class BalloonProcessDeviceMappingImportServiceImpl implements BalloonProcessDeviceMappingImportService {

    private static final String DEFAULT_WORKSHOP_CODE = "AUTO-WSHOP";
    private static final String DEFAULT_TYPE_CODE = "DEFAULT-MACHINERY-TYPE";
    private static final String DEFAULT_TYPE_NAME = "默认设备类型";
    private static final String WORKSTATION_REMARK = "球囊扩张导管工序设备关系同步";
    private static final String MACHINE_BINDING_REMARK = "球囊扩张导管工序设备关系同步";

    @Resource
    private Sheet1MachineryProcessExcelParser parser;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesMdWorkshopMapper workshopMapper;
    @Resource
    private MesMdWorkstationMapper workstationMapper;
    @Resource
    private MesMdWorkstationMachineMapper workstationMachineMapper;
    @Resource
    private MesDvMachineryMapper machineryMapper;
    @Resource
    private MesDvMachineryProcessMapper machineryProcessMapper;
    @Resource
    private MesDvMachineryTypeMapper machineryTypeMapper;
    @Resource
    private MesMdWorkstationService workstationService;
    @Resource
    private MesWmBarcodeService barcodeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BalloonProcessDeviceMappingImportRespVO importMapping(MultipartFile file, Long workshopId) {
        MesMdWorkshopDO targetWorkshop = workshopMapper.selectById(workshopId);
        if (targetWorkshop == null) {
            throw ServiceExceptionUtil.invalidParamException("目标车间不存在: {}", workshopId);
        }

        NormalizedSheet normalizedSheet = normalize(parser.parse(file));
        Map<String, MesProProcessDO> processMap = resolveProcessMap(normalizedSheet.processNames());
        MachineryUpsertResult machineryUpsertResult = upsertTargetMachineries(normalizedSheet.deviceRows());
        syncMachineryProcessRows(normalizedSheet.deviceRows(), processMap, machineryUpsertResult.machineryByCode());
        WorkstationSyncResult workstationSyncResult = syncWorkstations(normalizedSheet, processMap, targetWorkshop);
        int machineryBindingCount = rebuildWorkstationMachineBindings(
                normalizedSheet.deviceRows(), processMap, machineryUpsertResult.machineryByCode(),
                workstationSyncResult.workstationIdByProcessId());

        return BalloonProcessDeviceMappingImportRespVO.builder()
                .processCount(normalizedSheet.processNames().size())
                .machineryCount(machineryUpsertResult.machineryByCode().size())
                .machineryProcessCount(normalizedSheet.deviceRows().size())
                .reusedWorkstationCount(workstationSyncResult.reusedCount())
                .createdWorkstationCount(workstationSyncResult.createdCount())
                .machineryBindingCount(machineryBindingCount)
                .manualProcessCount(normalizedSheet.manualRows().size())
                .ignoredPlaceholderRowCount(normalizedSheet.ignoredPlaceholderRowCount())
                .createdMachineryCount(machineryUpsertResult.createdCount())
                .updatedMachineryCount(machineryUpsertResult.updatedCount())
                .build();
    }

    private NormalizedSheet normalize(Sheet1MachineryProcessExcelParser.ParsedSheet parsedSheet) {
        Map<String, NormalizedDeviceRow> deviceRowMap = new LinkedHashMap<>();
        for (Sheet1MachineryProcessExcelParser.DeviceRow deviceRow : parsedSheet.deviceRows()) {
            Integer quantity = toPositiveInt(deviceRow.deviceQuantity(), "设备数量", deviceRow.sourceRowNo());
            String key = buildProcessDeviceKey(deviceRow.processName(), deviceRow.machineryCode());
            NormalizedDeviceRow existing = deviceRowMap.get(key);
            NormalizedDeviceRow normalized = new NormalizedDeviceRow(deviceRow.sourceRowNo(), deviceRow.machineryCode(),
                    deviceRow.processName(), deviceRow.deviceName(), quantity,
                    deviceRow.tenHalfHourDailyCapacity(), deviceRow.standardHourlyCapacity());
            if (existing == null) {
                deviceRowMap.put(key, normalized);
                continue;
            }
            if (!Objects.equals(existing.deviceName(), normalized.deviceName())
                    || !Objects.equals(existing.deviceQuantity(), normalized.deviceQuantity())
                    || existing.tenHalfHourDailyCapacity().compareTo(normalized.tenHalfHourDailyCapacity()) != 0) {
                throw ServiceExceptionUtil.invalidParamException(
                        "Excel 第 {} 行与第 {} 行的工序设备配置冲突: 工序 [{}], 设备编码 [{}]",
                        existing.sourceRowNo(), normalized.sourceRowNo(), normalized.processName(), normalized.machineryCode());
            }
        }

        Map<String, NormalizedManualRow> manualRowMap = new LinkedHashMap<>();
        for (Sheet1MachineryProcessExcelParser.ManualRow manualRow : parsedSheet.manualRows()) {
            NormalizedManualRow existing = manualRowMap.get(manualRow.processName());
            NormalizedManualRow normalized = new NormalizedManualRow(manualRow.sourceRowNo(), manualRow.processName(),
                    manualRow.manualDailyCapacity(), manualRow.singleStandardHourlyCapacity());
            if (existing == null) {
                manualRowMap.put(normalized.processName(), normalized);
                continue;
            }
            if (existing.manualDailyCapacity().compareTo(normalized.manualDailyCapacity()) != 0) {
                throw ServiceExceptionUtil.invalidParamException(
                        "Excel 第 {} 行与第 {} 行的人工产能冲突: 工序 [{}]",
                        existing.sourceRowNo(), normalized.sourceRowNo(), normalized.processName());
            }
        }

        Set<String> processNames = new LinkedHashSet<>();
        deviceRowMap.values().forEach(item -> processNames.add(item.processName()));
        manualRowMap.values().forEach(item -> processNames.add(item.processName()));
        for (String processName : manualRowMap.keySet()) {
            if (deviceRowMap.values().stream().anyMatch(item -> processName.equals(item.processName()))) {
                throw ServiceExceptionUtil.invalidParamException("工序 [{}] 同时存在设备产能和人工产能，无法同步", processName);
            }
        }
        return new NormalizedSheet(new ArrayList<>(deviceRowMap.values()),
                new LinkedHashMap<>(manualRowMap), processNames, parsedSheet.ignoredPlaceholderRowCount());
    }

    private Map<String, MesProProcessDO> resolveProcessMap(Collection<String> processNames) {
        List<MesProProcessDO> enabledProcesses = processMapper.selectListByStatus(CommonStatusEnum.ENABLE.getStatus());
        Map<String, MesProProcessDO> processMap = new LinkedHashMap<>();
        for (MesProProcessDO process : enabledProcesses) {
            if (!processNames.contains(process.getName())) {
                continue;
            }
            MesProProcessDO existing = processMap.putIfAbsent(process.getName(), process);
            if (existing != null) {
                throw ServiceExceptionUtil.invalidParamException("启用工序中存在重名记录: {}", process.getName());
            }
        }
        if (processMap.size() != processNames.size()) {
            Set<String> missing = new LinkedHashSet<>(processNames);
            missing.removeAll(processMap.keySet());
            throw ServiceExceptionUtil.invalidParamException("以下工序不存在或未启用: {}", String.join(", ", missing));
        }
        return processMap;
    }

    private MachineryUpsertResult upsertTargetMachineries(List<NormalizedDeviceRow> deviceRows) {
        Map<String, MachineryAggregate> aggregateMap = aggregateByMachineryCode(deviceRows);
        Map<String, MesDvMachineryDO> existingMap = new LinkedHashMap<>();
        for (MesDvMachineryDO machinery : machineryMapper.selectListByCodes(aggregateMap.keySet())) {
            existingMap.put(machinery.getCode(), machinery);
        }

        Long defaultTypeId = null;
        Long defaultWorkshopId = null;
        int createdCount = 0;
        int updatedCount = 0;
        Map<String, MesDvMachineryDO> result = new LinkedHashMap<>();
        for (MachineryAggregate aggregate : aggregateMap.values()) {
            MesDvMachineryDO existing = existingMap.get(aggregate.code());
            if (existing == null) {
                if (defaultTypeId == null) {
                    defaultTypeId = resolveOrCreateDefaultType().getId();
                }
                if (defaultWorkshopId == null) {
                    MesMdWorkshopDO defaultWorkshop = workshopMapper.selectByCode(DEFAULT_WORKSHOP_CODE);
                    if (defaultWorkshop == null) {
                        throw ServiceExceptionUtil.invalidParamException("默认设备车间 {} 不存在", DEFAULT_WORKSHOP_CODE);
                    }
                    defaultWorkshopId = defaultWorkshop.getId();
                }
            }
            MesDvMachineryDO target = buildMachineryTarget(existing, aggregate, defaultTypeId, defaultWorkshopId);
            if (existing == null) {
                machineryMapper.insert(target);
                barcodeService.autoGenerateBarcode(BarcodeBizTypeEnum.MACHINERY.getValue(),
                        target.getId(), target.getCode(), target.getName());
                createdCount++;
            } else {
                machineryMapper.updateById(target);
                updatedCount++;
            }
            result.put(aggregate.code(), target);
        }
        return new MachineryUpsertResult(result, createdCount, updatedCount);
    }

    private void syncMachineryProcessRows(List<NormalizedDeviceRow> deviceRows,
                                          Map<String, MesProProcessDO> processMap,
                                          Map<String, MesDvMachineryDO> machineryByCode) {
        List<Long> machineryIds = machineryByCode.values().stream().map(MesDvMachineryDO::getId).toList();
        machineryProcessMapper.deleteByMachineryIds(machineryIds);

        List<MesDvMachineryProcessDO> processRows = new ArrayList<>();
        for (NormalizedDeviceRow deviceRow : deviceRows) {
            MesDvMachineryDO machinery = machineryByCode.get(deviceRow.machineryCode());
            MesProProcessDO process = processMap.get(deviceRow.processName());
            processRows.add(MesDvMachineryProcessDO.builder()
                    .machineryId(machinery.getId())
                    .processId(process.getId())
                    .machineryCode(deviceRow.machineryCode())
                    .processName(deviceRow.processName())
                    .deviceName(deviceRow.deviceName())
                    .deviceQuantity(BigDecimal.valueOf(deviceRow.deviceQuantity()))
                    .tenHalfHourDailyCapacity(deviceRow.tenHalfHourDailyCapacity())
                    .standardHourlyCapacity(deviceRow.standardHourlyCapacity())
                    .sourceRowNo(deviceRow.sourceRowNo())
                    .remark(null)
                    .build());
        }
        if (CollUtil.isNotEmpty(processRows)) {
            machineryProcessMapper.insertBatch(processRows);
        }
    }

    private WorkstationSyncResult syncWorkstations(NormalizedSheet normalizedSheet,
                                                   Map<String, MesProProcessDO> processMap,
                                                   MesMdWorkshopDO targetWorkshop) {
        Map<Long, List<MesMdWorkstationDO>> workstationMap = new LinkedHashMap<>();
        List<MesMdWorkstationDO> existingWorkstations = workstationMapper.selectListByProcessIds(
                processMap.values().stream().map(MesProProcessDO::getId).toList());
        for (MesMdWorkstationDO workstation : existingWorkstations) {
            workstationMap.computeIfAbsent(workstation.getProcessId(), key -> new ArrayList<>()).add(workstation);
        }

        int reusedCount = 0;
        int createdCount = 0;
        Map<Long, Long> workstationIdByProcessId = new LinkedHashMap<>();
        for (String processName : normalizedSheet.processNames()) {
            MesProProcessDO process = processMap.get(processName);
            List<MesMdWorkstationDO> candidates = workstationMap.getOrDefault(process.getId(), List.of());
            if (candidates.size() > 1) {
                throw ServiceExceptionUtil.invalidParamException("工序 [{}] 存在多个有效工作站，无法自动同步", processName);
            }
            MesMdWorkstationSaveReqVO reqVO = buildWorkstationSaveReq(process, targetWorkshop,
                    normalizedSheet.manualRows().get(processName));
            if (candidates.isEmpty()) {
                createdCount++;
                Long workstationId = workstationService.createWorkstation(reqVO);
                workstationIdByProcessId.put(process.getId(), workstationId);
            } else {
                reusedCount++;
                reqVO.setId(candidates.get(0).getId());
                workstationService.updateWorkstation(reqVO);
                workstationIdByProcessId.put(process.getId(), candidates.get(0).getId());
            }
        }
        return new WorkstationSyncResult(workstationIdByProcessId, reusedCount, createdCount);
    }

    private MesMdWorkstationSaveReqVO buildWorkstationSaveReq(MesProProcessDO process,
                                                              MesMdWorkshopDO targetWorkshop,
                                                              NormalizedManualRow manualRow) {
        MesMdWorkstationSaveReqVO reqVO = new MesMdWorkstationSaveReqVO();
        reqVO.setCode("WS-" + process.getCode());
        reqVO.setName(process.getName() + "-工位");
        reqVO.setAddress(targetWorkshop.getName());
        reqVO.setWorkshopId(targetWorkshop.getId());
        reqVO.setProcessId(process.getId());
        reqVO.setStatus(CommonStatusEnum.ENABLE.getStatus());
        reqVO.setRemark(WORKSTATION_REMARK);
        if (manualRow != null) {
            reqVO.setSingleStandardHourlyCapacity(
                    manualRow.singleStandardHourlyCapacity().setScale(2, RoundingMode.HALF_UP));
        } else {
            reqVO.setSingleStandardHourlyCapacity(null);
        }
        return reqVO;
    }

    private int rebuildWorkstationMachineBindings(List<NormalizedDeviceRow> deviceRows,
                                                  Map<String, MesProProcessDO> processMap,
                                                  Map<String, MesDvMachineryDO> machineryByCode,
                                                  Map<Long, Long> workstationIdByProcessId) {
        for (Long workstationId : workstationIdByProcessId.values()) {
            workstationMachineMapper.deleteByWorkstationId(workstationId);
        }
        int count = 0;
        for (NormalizedDeviceRow deviceRow : deviceRows) {
            MesProProcessDO process = processMap.get(deviceRow.processName());
            MesDvMachineryDO machinery = machineryByCode.get(deviceRow.machineryCode());
            workstationMachineMapper.insert(MesMdWorkstationMachineDO.builder()
                    .workstationId(workstationIdByProcessId.get(process.getId()))
                    .machineryId(machinery.getId())
                    .quantity(deviceRow.deviceQuantity())
                    .remark(MACHINE_BINDING_REMARK)
                    .build());
            count++;
        }
        return count;
    }

    private Map<String, MachineryAggregate> aggregateByMachineryCode(List<NormalizedDeviceRow> deviceRows) {
        Map<String, MachineryAggregate> aggregateMap = new LinkedHashMap<>();
        for (NormalizedDeviceRow row : deviceRows) {
            aggregateMap.computeIfAbsent(row.machineryCode(), MachineryAggregate::new).add(row);
        }
        return aggregateMap;
    }

    private MesDvMachineryDO buildMachineryTarget(MesDvMachineryDO existing,
                                                  MachineryAggregate aggregate,
                                                  Long defaultTypeId,
                                                  Long defaultWorkshopId) {
        return MesDvMachineryDO.builder()
                .id(existing != null ? existing.getId() : null)
                .code(aggregate.code())
                .name(aggregate.deviceName())
                .brand(existing != null ? existing.getBrand() : null)
                .specification(existing != null ? existing.getSpecification() : null)
                .machineryTypeId(existing != null && existing.getMachineryTypeId() != null
                        ? existing.getMachineryTypeId() : defaultTypeId)
                .workshopId(existing != null && existing.getWorkshopId() != null
                        ? existing.getWorkshopId() : defaultWorkshopId)
                .processName(aggregate.singleProcessName())
                .standardHourlyCapacity(aggregate.singleStandardHourlyCapacity())
                .status(existing != null && existing.getStatus() != null
                        ? existing.getStatus() : MesDvMachineryStatusEnum.PRODUCING.getStatus())
                .lastMaintenTime(existing != null ? existing.getLastMaintenTime() : null)
                .lastCheckTime(existing != null ? existing.getLastCheckTime() : null)
                .remark(existing != null ? existing.getRemark() : null)
                .build();
    }

    private MesDvMachineryTypeDO resolveOrCreateDefaultType() {
        MesDvMachineryTypeDO type = machineryTypeMapper.selectByCode(DEFAULT_TYPE_CODE);
        if (type != null) {
            return type;
        }
        MesDvMachineryTypeDO create = MesDvMachineryTypeDO.builder()
                .code(DEFAULT_TYPE_CODE)
                .name(DEFAULT_TYPE_NAME)
                .parentId(MesDvMachineryTypeDO.PARENT_ID_ROOT)
                .status(CommonStatusEnum.ENABLE.getStatus())
                .sort(1)
                .remark("Balloon process device mapping default machinery type")
                .build();
        machineryTypeMapper.insert(create);
        return create;
    }

    private Integer toPositiveInt(BigDecimal value, String fieldName, Integer sourceRowNo) {
        if (value == null) {
            throw ServiceExceptionUtil.invalidParamException("Excel 第 {} 行{} 不能为空", sourceRowNo, fieldName);
        }
        try {
            int intValue = value.intValueExact();
            if (intValue <= 0) {
                throw ServiceExceptionUtil.invalidParamException("Excel 第 {} 行{} 必须大于 0", sourceRowNo, fieldName);
            }
            return intValue;
        } catch (ArithmeticException exception) {
            throw ServiceExceptionUtil.invalidParamException("Excel 第 {} 行{} 必须为正整数", sourceRowNo, fieldName);
        }
    }

    private String buildProcessDeviceKey(String processName, String machineryCode) {
        return processName + "::" + machineryCode;
    }

    private record NormalizedSheet(List<NormalizedDeviceRow> deviceRows,
                                   Map<String, NormalizedManualRow> manualRows,
                                   Set<String> processNames,
                                   Integer ignoredPlaceholderRowCount) {
    }

    private record NormalizedDeviceRow(Integer sourceRowNo,
                                       String machineryCode,
                                       String processName,
                                       String deviceName,
                                       Integer deviceQuantity,
                                       BigDecimal tenHalfHourDailyCapacity,
                                       BigDecimal standardHourlyCapacity) {
    }

    private record NormalizedManualRow(Integer sourceRowNo,
                                       String processName,
                                       BigDecimal manualDailyCapacity,
                                       BigDecimal singleStandardHourlyCapacity) {
    }

    private record MachineryUpsertResult(Map<String, MesDvMachineryDO> machineryByCode,
                                         Integer createdCount,
                                         Integer updatedCount) {
    }

    private record WorkstationSyncResult(Map<Long, Long> workstationIdByProcessId,
                                         Integer reusedCount,
                                         Integer createdCount) {
    }

    private static final class MachineryAggregate {
        private final String code;
        private final Set<String> deviceNames = new LinkedHashSet<>();
        private final Set<String> processNames = new LinkedHashSet<>();
        private final Set<BigDecimal> standardHourlyCapacities = new LinkedHashSet<>();

        private MachineryAggregate(String code) {
            this.code = code;
        }

        private void add(NormalizedDeviceRow row) {
            deviceNames.add(row.deviceName());
            processNames.add(row.processName());
            standardHourlyCapacities.add(row.standardHourlyCapacity());
            if (deviceNames.size() > 1) {
                throw ServiceExceptionUtil.invalidParamException(
                        "设备编码 {} 对应了多个设备名称: {}", code, String.join(", ", deviceNames));
            }
        }

        private String code() {
            return code;
        }

        private String deviceName() {
            return deviceNames.iterator().next();
        }

        private String singleProcessName() {
            return processNames.size() == 1 && standardHourlyCapacities.size() == 1
                    ? processNames.iterator().next() : null;
        }

        private BigDecimal singleStandardHourlyCapacity() {
            return processNames.size() == 1 && standardHourlyCapacities.size() == 1
                    ? standardHourlyCapacities.iterator().next() : null;
        }
    }
}
