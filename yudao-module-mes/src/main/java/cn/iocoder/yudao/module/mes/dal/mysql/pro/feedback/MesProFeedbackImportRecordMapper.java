package cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Mapper
public interface MesProFeedbackImportRecordMapper extends BaseMapperX<MesProFeedbackImportRecordDO> {

    default MesProFeedbackImportRecordDO selectBySourceFingerprint(String sourceFileSha256, String sheetName, Integer rowNo) {
        return selectOne(new LambdaQueryWrapperX<MesProFeedbackImportRecordDO>()
                .eq(MesProFeedbackImportRecordDO::getSourceFileSha256, sourceFileSha256)
                .eq(MesProFeedbackImportRecordDO::getSheetName, sheetName)
                .eq(MesProFeedbackImportRecordDO::getRowNo, rowNo));
    }

    default PageResult<MesProFeedbackImportRecordDO> selectPage(PageParam pageParam, String attributionStatus) {
        return selectPage(pageParam, new LambdaQueryWrapperX<MesProFeedbackImportRecordDO>()
                .eqIfPresent(MesProFeedbackImportRecordDO::getAttributionStatus, attributionStatus)
                .orderByDesc(MesProFeedbackImportRecordDO::getId));
    }

    default List<MesProFeedbackImportRecordDO> selectListByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapperX<MesProFeedbackImportRecordDO>()
                .in(MesProFeedbackImportRecordDO::getId, ids));
    }
}
