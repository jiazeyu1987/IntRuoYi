package cn.iocoder.yudao.module.dcc.dal.mysql.permission;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DccProductVisibilityMapper {

    @Select("""
            SELECT COUNT(1) > 0
            FROM dcc_product_visibility_group_member member
            JOIN dcc_product_visibility_group product_group
              ON product_group.id = member.group_id
             AND product_group.tenant_id = member.tenant_id
             AND product_group.active = b'1'
             AND product_group.deleted = b'0'
            JOIN dcc_product_visibility_group_product product
              ON product.group_id = member.group_id
             AND product.tenant_id = member.tenant_id
             AND product.active = b'1'
             AND product.deleted = b'0'
            WHERE member.tenant_id = #{tenantId}
              AND member.user_id = #{userId}
              AND product.product_master_id = #{productMasterId}
              AND member.active = b'1'
              AND member.deleted = b'0'
            """)
    boolean existsActiveProductBinding(@Param("tenantId") Long tenantId,
                                       @Param("userId") Long userId,
                                       @Param("productMasterId") Long productMasterId);

}
