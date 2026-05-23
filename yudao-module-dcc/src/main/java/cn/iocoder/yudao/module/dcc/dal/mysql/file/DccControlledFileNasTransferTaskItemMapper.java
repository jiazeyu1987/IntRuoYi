package cn.iocoder.yudao.module.dcc.dal.mysql.file;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileNasTransferTaskItemDO;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DccControlledFileNasTransferTaskItemMapper extends BaseMapperX<DccControlledFileNasTransferTaskItemDO> {

    default List<DccControlledFileNasTransferTaskItemDO> selectListByTaskId(Long taskId) {
        return selectList(new LambdaQueryWrapperX<DccControlledFileNasTransferTaskItemDO>()
                .eq(DccControlledFileNasTransferTaskItemDO::getTaskId, taskId)
                .orderByAsc(DccControlledFileNasTransferTaskItemDO::getId));
    }

    default DccControlledFileNasTransferTaskItemDO selectFirstWaitingItemByTaskId(Long taskId) {
        return selectOne(new LambdaQueryWrapperX<DccControlledFileNasTransferTaskItemDO>()
                .eq(DccControlledFileNasTransferTaskItemDO::getTaskId, taskId)
                .eq(DccControlledFileNasTransferTaskItemDO::getStatus, "WAITING")
                .orderByAsc(DccControlledFileNasTransferTaskItemDO::getId)
                .last("LIMIT 1"));
    }

    default List<DccControlledFileNasTransferTaskItemDO> selectRunningItemsByTaskId(Long taskId) {
        return selectList(new LambdaQueryWrapperX<DccControlledFileNasTransferTaskItemDO>()
                .eq(DccControlledFileNasTransferTaskItemDO::getTaskId, taskId)
                .eq(DccControlledFileNasTransferTaskItemDO::getStatus, "RUNNING")
                .orderByAsc(DccControlledFileNasTransferTaskItemDO::getId));
    }

    default List<DccControlledFileNasTransferTaskItemDO> selectFailedItemsByTaskId(Long taskId) {
        return selectList(new LambdaQueryWrapperX<DccControlledFileNasTransferTaskItemDO>()
                .eq(DccControlledFileNasTransferTaskItemDO::getTaskId, taskId)
                .eq(DccControlledFileNasTransferTaskItemDO::getStatus, "FAILED")
                .orderByAsc(DccControlledFileNasTransferTaskItemDO::getId));
    }

    default int claimWaitingItem(Long itemId) {
        return update(null, new LambdaUpdateWrapper<DccControlledFileNasTransferTaskItemDO>()
                .eq(DccControlledFileNasTransferTaskItemDO::getId, itemId)
                .eq(DccControlledFileNasTransferTaskItemDO::getStatus, "WAITING")
                .set(DccControlledFileNasTransferTaskItemDO::getStatus, "RUNNING"));
    }

    default int recoverRunningItemsToWaiting(Long taskId) {
        return update(null, new LambdaUpdateWrapper<DccControlledFileNasTransferTaskItemDO>()
                .eq(DccControlledFileNasTransferTaskItemDO::getTaskId, taskId)
                .eq(DccControlledFileNasTransferTaskItemDO::getStatus, "RUNNING")
                .set(DccControlledFileNasTransferTaskItemDO::getStatus, "WAITING")
                .set(DccControlledFileNasTransferTaskItemDO::getCompletedAt, null));
    }
}
