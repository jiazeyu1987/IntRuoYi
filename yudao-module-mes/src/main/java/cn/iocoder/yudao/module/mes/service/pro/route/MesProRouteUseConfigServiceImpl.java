package cn.iocoder.yudao.module.mes.service.pro.route;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.useconfig.MesProRouteUseProcessConfigSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseConfigDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessConfigDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseConfigMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteUseProcessConfigMapper;
import cn.iocoder.yudao.module.mes.enums.pro.MesProRouteUseTypeEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_CONFIG_ROUTE_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_USE_TYPE_INVALID;

@Service
@Validated
public class MesProRouteUseConfigServiceImpl implements MesProRouteUseConfigService {

    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProRouteProcessMapper routeProcessMapper;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesProRouteUseConfigMapper routeUseConfigMapper;
    @Resource
    private MesProRouteUseProcessConfigMapper routeUseProcessConfigMapper;

    @Override
    public List<MesProRouteUseProcessConfigRespVO> getRouteUseProcessConfigList(Long routeId, String useType) {
        MesProRouteUseTypeEnum routeUseType = validateUseType(useType);
        validateRouteExists(routeId);
        List<MesProRouteProcessDO> routeProcesses = routeProcessMapper.selectListByRouteId(routeId);
        Map<Long, MesProProcessDO> processMap = convertMap(
                processMapper.selectBatchIds(convertSet(routeProcesses, MesProRouteProcessDO::getProcessId)),
                MesProProcessDO::getId);
        Map<Long, MesProRouteUseProcessConfigDO> useProcessConfigMap = convertMap(
                routeUseProcessConfigMapper.selectListByRouteIdAndUseType(routeId, routeUseType.getType()),
                MesProRouteUseProcessConfigDO::getRouteProcessId);
        List<MesProRouteUseProcessConfigRespVO> result = new ArrayList<>(routeProcesses.size());
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            MesProRouteUseProcessConfigRespVO vo = new MesProRouteUseProcessConfigRespVO();
            vo.setRouteProcessId(routeProcess.getId());
            vo.setSort(routeProcess.getSort());
            vo.setUseType(routeUseType.getType());
            vo.setBaseBatchRecordReportId(routeProcess.getBatchRecordReportId());
            MesProProcessDO process = processMap.get(routeProcess.getProcessId());
            if (process != null) {
                vo.setProcessCode(process.getCode());
                vo.setProcessName(process.getName());
            }
            MesProRouteUseProcessConfigDO config = useProcessConfigMap.get(routeProcess.getId());
            if (config == null) {
                vo.setEnabled(Boolean.TRUE);
                vo.setBatchRecordReportId(routeUseType == MesProRouteUseTypeEnum.BATCH
                        ? routeProcess.getBatchRecordReportId() : null);
                result.add(vo);
                continue;
            }
            vo.setEnabled(config.getEnabled());
            vo.setBatchRecordReportId(config.getBatchRecordReportId());
            vo.setRemark(config.getRemark());
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRouteUseConfig(MesProRouteUseConfigSaveReqVO saveReqVO) {
        MesProRouteUseTypeEnum routeUseType = validateUseType(saveReqVO.getUseType());
        MesProRouteDO route = validateRouteExists(saveReqVO.getRouteId());
        List<MesProRouteProcessDO> routeProcesses = routeProcessMapper.selectListByRouteId(saveReqVO.getRouteId());
        Map<Long, MesProRouteProcessDO> routeProcessMap =
                convertMap(routeProcesses, MesProRouteProcessDO::getId);
        for (MesProRouteUseProcessConfigSaveReqVO processConfig : saveReqVO.getProcessConfigs()) {
            if (!routeProcessMap.containsKey(processConfig.getRouteProcessId())) {
                throw exception(PRO_ROUTE_USE_CONFIG_PROCESS_REQUIRED);
            }
        }

        MesProRouteUseConfigDO useConfig =
                routeUseConfigMapper.selectByRouteIdAndUseType(saveReqVO.getRouteId(), routeUseType.getType());
        if (useConfig == null) {
            useConfig = MesProRouteUseConfigDO.builder()
                    .routeId(route.getId())
                    .useType(routeUseType.getType())
                    .configVersion(saveReqVO.getConfigVersion())
                    .remark(saveReqVO.getRemark())
                    .build();
            routeUseConfigMapper.insert(useConfig);
        } else {
            routeUseConfigMapper.updateById(MesProRouteUseConfigDO.builder()
                    .id(useConfig.getId())
                    .configVersion(saveReqVO.getConfigVersion())
                    .remark(saveReqVO.getRemark())
                    .build());
        }

        Map<Long, MesProRouteUseProcessConfigSaveReqVO> saveMap = new LinkedHashMap<>();
        for (MesProRouteUseProcessConfigSaveReqVO processConfig : saveReqVO.getProcessConfigs()) {
            saveMap.put(processConfig.getRouteProcessId(), processConfig);
        }
        for (MesProRouteProcessDO routeProcess : routeProcesses) {
            MesProRouteUseProcessConfigSaveReqVO saveConfig = saveMap.get(routeProcess.getId());
            if (saveConfig == null) {
                continue;
            }
            MesProRouteUseProcessConfigDO existingConfig =
                    routeUseProcessConfigMapper.selectByRouteProcessIdAndUseType(routeProcess.getId(), routeUseType.getType());
            if (existingConfig == null) {
                routeUseProcessConfigMapper.insert(MesProRouteUseProcessConfigDO.builder()
                        .routeUseConfigId(useConfig.getId())
                        .routeId(route.getId())
                        .routeProcessId(routeProcess.getId())
                        .useType(routeUseType.getType())
                        .enabled(saveConfig.getEnabled())
                        .batchRecordReportId(routeUseType == MesProRouteUseTypeEnum.BATCH
                                ? saveConfig.getBatchRecordReportId() : null)
                        .remark(saveConfig.getRemark())
                        .build());
                continue;
            }
            routeUseProcessConfigMapper.updateById(MesProRouteUseProcessConfigDO.builder()
                    .id(existingConfig.getId())
                    .enabled(saveConfig.getEnabled())
                    .batchRecordReportId(routeUseType == MesProRouteUseTypeEnum.BATCH
                            ? saveConfig.getBatchRecordReportId() : null)
                    .remark(saveConfig.getRemark())
                    .build());
        }
    }

    private MesProRouteUseTypeEnum validateUseType(String useType) {
        MesProRouteUseTypeEnum routeUseType = MesProRouteUseTypeEnum.valueOfType(useType);
        if (routeUseType == null) {
            throw exception(PRO_ROUTE_USE_TYPE_INVALID);
        }
        return routeUseType;
    }

    private MesProRouteDO validateRouteExists(Long routeId) {
        MesProRouteDO route = routeMapper.selectById(routeId);
        if (route == null) {
            throw exception(PRO_ROUTE_USE_CONFIG_ROUTE_REQUIRED);
        }
        return route;
    }

}
