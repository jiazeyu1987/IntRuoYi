package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecord;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.EdhrBatchExecutionPageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecord.MesProEdhrBatchExecutionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MesProEdhrBatchExecutionMapper extends BaseMapperX<MesProEdhrBatchExecutionDO> {

    default MesProEdhrBatchExecutionDO selectByContext(Long workOrderId, String batchCode, Long routeId) {
        return selectOne(new LambdaQueryWrapperX<MesProEdhrBatchExecutionDO>()
                .eq(MesProEdhrBatchExecutionDO::getWorkOrderId, workOrderId)
                .eq(MesProEdhrBatchExecutionDO::getBatchCode, batchCode)
                .eq(MesProEdhrBatchExecutionDO::getRouteId, routeId)
                .orderByDesc(MesProEdhrBatchExecutionDO::getId));
    }

    default PageResult<MesProEdhrBatchExecutionDO> selectPage(EdhrBatchExecutionPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<MesProEdhrBatchExecutionDO>()
                .likeIfPresent(MesProEdhrBatchExecutionDO::getBatchExecutionCode, reqVO.getBatchExecutionCode())
                .eqIfPresent(MesProEdhrBatchExecutionDO::getWorkOrderId, reqVO.getWorkOrderId())
                .likeIfPresent(MesProEdhrBatchExecutionDO::getWorkOrderCode, reqVO.getWorkOrderCode())
                .likeIfPresent(MesProEdhrBatchExecutionDO::getBatchCode, reqVO.getBatchCode())
                .likeIfPresent(MesProEdhrBatchExecutionDO::getProductCode, reqVO.getProductCode())
                .eqIfPresent(MesProEdhrBatchExecutionDO::getRouteId, reqVO.getRouteId())
                .likeIfPresent(MesProEdhrBatchExecutionDO::getRouteCode, reqVO.getRouteCode())
                .eqIfPresent(MesProEdhrBatchExecutionDO::getStatus, reqVO.getStatus())
                .betweenIfPresent(MesProEdhrBatchExecutionDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(MesProEdhrBatchExecutionDO::getId));
    }

    default List<MesProEdhrBatchExecutionDO> selectUnarchivedListByBatchCode(String batchCode) {
        return selectList(new LambdaQueryWrapperX<MesProEdhrBatchExecutionDO>()
                .eq(MesProEdhrBatchExecutionDO::getBatchCode, batchCode)
                .notIn(MesProEdhrBatchExecutionDO::getStatus, 40, 50)
                .orderByDesc(MesProEdhrBatchExecutionDO::getId));
    }
}
