package cn.iocoder.yudao.module.mes.dal.mysql.pro.route;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteFlowConfigDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Mapper
public interface MesProRouteFlowConfigMapper extends BaseMapperX<MesProRouteFlowConfigDO> {

    default MesProRouteFlowConfigDO selectByRouteIdAndUseType(Long routeId, String useType) {
        return selectOne(MesProRouteFlowConfigDO::getRouteId, routeId,
                MesProRouteFlowConfigDO::getUseType, useType);
    }

    default List<MesProRouteFlowConfigDO> selectListByRouteIds(Collection<Long> routeIds) {
        if (routeIds == null || routeIds.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapperX<MesProRouteFlowConfigDO>()
                .in(MesProRouteFlowConfigDO::getRouteId, routeIds));
    }

    default void deleteByRouteIdAndUseType(Long routeId, String useType) {
        delete(new LambdaQueryWrapperX<MesProRouteFlowConfigDO>()
                .eq(MesProRouteFlowConfigDO::getRouteId, routeId)
                .eq(MesProRouteFlowConfigDO::getUseType, useType));
    }

}
