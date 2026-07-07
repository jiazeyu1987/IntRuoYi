package cn.iocoder.yudao.module.showroom.dal.mysql.content;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomProductFrozenHallMappingDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ShowroomProductFrozenHallMappingMapper extends BaseMapperX<ShowroomProductFrozenHallMappingDO> {

    default List<ShowroomProductFrozenHallMappingDO> selectListByProductId(Long productId) {
        return selectListByProductIds(List.of(productId));
    }

    default List<ShowroomProductFrozenHallMappingDO> selectListByProductIds(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return List.of();
        }
        return selectList(new LambdaQueryWrapperX<ShowroomProductFrozenHallMappingDO>()
                .eq(ShowroomProductFrozenHallMappingDO::getTenantId, TenantContextHolder.getRequiredTenantId())
                .in(ShowroomProductFrozenHallMappingDO::getProductId, productIds)
                .orderByAsc(ShowroomProductFrozenHallMappingDO::getProductId)
                .orderByAsc(ShowroomProductFrozenHallMappingDO::getHallId)
                .orderByAsc(ShowroomProductFrozenHallMappingDO::getDisplayOrder)
                .orderByAsc(ShowroomProductFrozenHallMappingDO::getId));
    }

    @Delete("""
            DELETE FROM showroom_product_frozen_hall_mapping
            WHERE tenant_id = #{tenantId}
              AND product_id = #{productId}
            """)
    int deleteByProductIdForce(@Param("tenantId") Long tenantId, @Param("productId") Long productId);
}
