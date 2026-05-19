package cn.iocoder.yudao.module.showroom.dal.mysql.content;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.showroom.dal.dataobject.content.ShowroomProductRevisionDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ShowroomProductRevisionMapper extends BaseMapperX<ShowroomProductRevisionDO> {

    default ShowroomProductRevisionDO selectLatestByProductId(Long productId) {
        return selectOne(new LambdaQueryWrapperX<ShowroomProductRevisionDO>()
                .eq(ShowroomProductRevisionDO::getProductId, productId)
                .orderByDesc(ShowroomProductRevisionDO::getRevisionNo)
                .orderByDesc(ShowroomProductRevisionDO::getId)
                .last("LIMIT 1"));
    }

}
