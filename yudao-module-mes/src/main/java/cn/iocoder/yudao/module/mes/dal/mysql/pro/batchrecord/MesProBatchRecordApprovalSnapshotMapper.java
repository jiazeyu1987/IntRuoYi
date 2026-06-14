package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordApprovalSnapshotDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MesProBatchRecordApprovalSnapshotMapper extends BaseMapperX<MesProBatchRecordApprovalSnapshotDO> {

    default MesProBatchRecordApprovalSnapshotDO selectByExecutionId(Long executionId) {
        return selectOne(new LambdaQueryWrapperX<MesProBatchRecordApprovalSnapshotDO>()
                .eq(MesProBatchRecordApprovalSnapshotDO::getExecutionId, executionId));
    }

    default MesProBatchRecordApprovalSnapshotDO selectLatestByExecutionId(Long executionId) {
        return selectOne(new LambdaQueryWrapperX<MesProBatchRecordApprovalSnapshotDO>()
                .eq(MesProBatchRecordApprovalSnapshotDO::getExecutionId, executionId)
                .orderByDesc(MesProBatchRecordApprovalSnapshotDO::getCreateTime)
                .orderByDesc(MesProBatchRecordApprovalSnapshotDO::getId)
                .last("LIMIT 1"));
    }

    default MesProBatchRecordApprovalSnapshotDO selectByProcessInstanceId(String processInstanceId) {
        return selectOne(new LambdaQueryWrapperX<MesProBatchRecordApprovalSnapshotDO>()
                .eq(MesProBatchRecordApprovalSnapshotDO::getProcessInstanceId, processInstanceId));
    }
}
