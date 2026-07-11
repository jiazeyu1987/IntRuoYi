package cn.iocoder.yudao.module.mes.service.dv.machinery;

import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryProcessMapper;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
@Validated
public class MesDvMachineryProcessServiceImpl implements MesDvMachineryProcessService {

    @Resource
    private MesDvMachineryProcessMapper machineryProcessMapper;
    @Resource
    private MesProRouteProcessService routeProcessService;

    @Override
    public List<MesDvMachineryProcessDO> getMachineryProcessListByMachineryId(Long machineryId) {
        return machineryProcessMapper.selectListByMachineryId(machineryId);
    }

    @Override
    public List<MesDvMachineryProcessDO> getMachineryProcessListByMachineryIds(Collection<Long> machineryIds) {
        if (machineryIds == null || machineryIds.isEmpty()) {
            return Collections.emptyList();
        }
        return machineryProcessMapper.selectListByMachineryIds(machineryIds);
    }

    @Override
    public List<MesDvMachineryProcessDO> getMachineryProcessListByMachineryIdsAndProcessIds(
            Collection<Long> machineryIds, Collection<Long> processIds) {
        if (machineryIds == null || machineryIds.isEmpty()
                || processIds == null || processIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Long> identityMap = routeProcessService.getProcessIdentityMap(processIds);
        if (identityMap.isEmpty()) {
            return Collections.emptyList();
        }
        return machineryProcessMapper.selectListByMachineryIds(machineryIds).stream()
                .filter(row -> identityMap.containsKey(row.getProcessId()))
                .peek(row -> row.setProcessId(identityMap.get(row.getProcessId())))
                .toList();
    }
}
