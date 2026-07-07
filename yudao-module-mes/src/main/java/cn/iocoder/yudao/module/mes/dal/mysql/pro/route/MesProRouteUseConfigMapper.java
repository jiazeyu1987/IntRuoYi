package cn.iocoder.yudao.module.mes.dal.mysql.pro.route;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseConfigDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Mapper
public interface MesProRouteUseConfigMapper extends BaseMapperX<MesProRouteUseConfigDO> {

    default MesProRouteUseConfigDO selectByRouteIdAndUseType(Long routeId, String useType) {
        return selectOne(MesProRouteUseConfigDO::getRouteId, routeId,
                MesProRouteUseConfigDO::getUseType, useType);
    }

    default List<MesProRouteUseConfigDO> selectListByRouteIds(Collection<Long> routeIds) {
        if (routeIds == null || routeIds.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapperX<MesProRouteUseConfigDO>()
                .in(MesProRouteUseConfigDO::getRouteId, routeIds));
    }

}
