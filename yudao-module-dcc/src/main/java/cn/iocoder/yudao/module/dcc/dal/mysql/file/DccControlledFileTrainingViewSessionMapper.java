package cn.iocoder.yudao.module.dcc.dal.mysql.file;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileTrainingViewSessionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DccControlledFileTrainingViewSessionMapper extends BaseMapperX<DccControlledFileTrainingViewSessionDO> {

    default DccControlledFileTrainingViewSessionDO selectActiveByProgressIdAndClientSessionId(Long progressId,
                                                                                               String clientSessionId) {
        return selectOne(DccControlledFileTrainingViewSessionDO::getTrainingProgressId, progressId,
                DccControlledFileTrainingViewSessionDO::getClientSessionId, clientSessionId,
                DccControlledFileTrainingViewSessionDO::getEndedAt, null);
    }

    default List<DccControlledFileTrainingViewSessionDO> selectActiveListByProgressId(Long progressId) {
        return selectList(DccControlledFileTrainingViewSessionDO::getTrainingProgressId, progressId,
                DccControlledFileTrainingViewSessionDO::getEndedAt, null);
    }
}
