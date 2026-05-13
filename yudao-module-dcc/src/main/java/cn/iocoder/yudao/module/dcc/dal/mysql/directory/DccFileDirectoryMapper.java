package cn.iocoder.yudao.module.dcc.dal.mysql.directory;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.dcc.dal.dataobject.directory.DccFileDirectoryDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * DCC file directory mapper.
 */
@Mapper
public interface DccFileDirectoryMapper extends BaseMapperX<DccFileDirectoryDO> {

    default List<DccFileDirectoryDO> selectEnabledList() {
        LambdaQueryWrapperX<DccFileDirectoryDO> query = new LambdaQueryWrapperX<>();
        query.eq(DccFileDirectoryDO::getActive, Boolean.TRUE);
        query.orderByAsc(DccFileDirectoryDO::getSort);
        query.orderByDesc(DccFileDirectoryDO::getId);
        return selectList(query);
    }

    default List<DccFileDirectoryDO> selectEnabledListByParentId(Long parentId) {
        LambdaQueryWrapperX<DccFileDirectoryDO> query = new LambdaQueryWrapperX<>();
        query.orderByAsc(DccFileDirectoryDO::getSort);
        query.orderByDesc(DccFileDirectoryDO::getId);
        if (parentId == null) {
            query.isNull(DccFileDirectoryDO::getParentId);
        } else {
            query.eq(DccFileDirectoryDO::getParentId, parentId);
        }
        query.eq(DccFileDirectoryDO::getActive, Boolean.TRUE);
        return selectList(query);
    }

}
