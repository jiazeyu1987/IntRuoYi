package cn.iocoder.yudao.module.dcc.dal.mysql.file;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileSignatureDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DccControlledFileSignatureMapper extends BaseMapperX<DccControlledFileSignatureDO> {

    default List<DccControlledFileSignatureDO> selectListByControlledFileId(Long controlledFileId) {
        return selectList(DccControlledFileSignatureDO::getControlledFileId, controlledFileId);
    }
}
