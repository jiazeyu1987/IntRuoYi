package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProBatchRecordExecutionDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MesProBatchRecordExecutionMapper extends BaseMapperX<MesProBatchRecordExecutionDO> {

    default PageResult<MesProBatchRecordExecutionDO> selectPage(MesProBatchRecordExecutionPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<MesProBatchRecordExecutionDO>()
                .eqIfPresent(MesProBatchRecordExecutionDO::getTemplateId, reqVO.getTemplateId())
                .eqIfPresent(MesProBatchRecordExecutionDO::getWorkOrderId, reqVO.getWorkOrderId())
                .likeIfPresent(MesProBatchRecordExecutionDO::getBatchCode, reqVO.getBatchCode())
                .eqIfPresent(MesProBatchRecordExecutionDO::getStatus, reqVO.getStatus())
                .orderByDesc(MesProBatchRecordExecutionDO::getId));
    }
}
