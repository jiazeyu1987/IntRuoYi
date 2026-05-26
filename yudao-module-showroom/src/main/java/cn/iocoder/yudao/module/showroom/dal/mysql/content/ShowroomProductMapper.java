package cn.iocoder.yudao.module.showroom.dal.mysql.content;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomProductDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ShowroomProductMapper extends BaseMapperX<ShowroomProductDO> {

    default List<ShowroomProductDO> selectListOrdered() {
        return selectList(new LambdaQueryWrapperX<ShowroomProductDO>()
                .eq(ShowroomProductDO::getTenantId, TenantContextHolder.getRequiredTenantId())
                .orderByAsc(ShowroomProductDO::getId));
    }

}
