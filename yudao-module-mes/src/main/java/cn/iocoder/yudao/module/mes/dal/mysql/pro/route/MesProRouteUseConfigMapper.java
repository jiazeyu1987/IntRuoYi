package cn.iocoder.yudao.module.mes.dal.mysql.pro.route;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteUseConfigDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MesProRouteUseConfigMapper extends BaseMapperX<MesProRouteUseConfigDO> {

    default MesProRouteUseConfigDO selectByRouteIdAndUseType(Long routeId, String useType) {
        return selectOne(MesProRouteUseConfigDO::getRouteId, routeId,
                MesProRouteUseConfigDO::getUseType, useType);
    }

}
