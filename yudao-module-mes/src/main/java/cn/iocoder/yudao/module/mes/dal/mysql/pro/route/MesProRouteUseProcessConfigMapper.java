package cn.iocoder.yudao.module.mes.dal.mysql.pro.route;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseProcessConfigDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MesProRouteUseProcessConfigMapper extends BaseMapperX<MesProRouteUseProcessConfigDO> {

    default List<MesProRouteUseProcessConfigDO> selectListByRouteIdAndUseType(Long routeId, String useType) {
        return selectList(new LambdaQueryWrapperX<MesProRouteUseProcessConfigDO>()
                .eq(MesProRouteUseProcessConfigDO::getRouteId, routeId)
                .eq(MesProRouteUseProcessConfigDO::getUseType, useType)
                .orderByAsc(MesProRouteUseProcessConfigDO::getRouteProcessId));
    }

    default MesProRouteUseProcessConfigDO selectByRouteProcessIdAndUseType(Long routeProcessId, String useType) {
        return selectOne(MesProRouteUseProcessConfigDO::getRouteProcessId, routeProcessId,
                MesProRouteUseProcessConfigDO::getUseType, useType);
    }

}
