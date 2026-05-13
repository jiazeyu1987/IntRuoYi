package cn.iocoder.yudao.module.dcc.dal.mysql.route;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.dcc.dal.dataobject.route.DccCategoryApprovalRouteDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Comparator;

/**
 * DCC category approval route mapper.
 */
@Mapper
public interface DccCategoryApprovalRouteMapper extends BaseMapperX<DccCategoryApprovalRouteDO> {

    default DccCategoryApprovalRouteDO selectLatestActiveByCategoryId(Long categoryId) {
        return selectList(DccCategoryApprovalRouteDO::getCategoryId, categoryId).stream()
                .filter(item -> Boolean.TRUE.equals(item.getActive()))
                .max(Comparator.comparing(DccCategoryApprovalRouteDO::getVersionNo))
                .orElse(null);
    }
}
