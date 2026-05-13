package cn.iocoder.yudao.module.mes.service.dv.machinery;

import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryProcessMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Service
@Validated
public class MesDvMachineryProcessServiceImpl implements MesDvMachineryProcessService {

    @Resource
    private MesDvMachineryProcessMapper machineryProcessMapper;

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
}
