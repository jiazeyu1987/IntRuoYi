package cn.iocoder.yudao.module.mes.dal.mysql.pro.feedback;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.feedback.MesProFeedbackImportRecordDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MesProFeedbackImportRecordMapper extends BaseMapperX<MesProFeedbackImportRecordDO> {

    default MesProFeedbackImportRecordDO selectBySourceFingerprint(String sourceFileSha256, String sheetName, Integer rowNo) {
        return selectOne(new LambdaQueryWrapperX<MesProFeedbackImportRecordDO>()
                .eq(MesProFeedbackImportRecordDO::getSourceFileSha256, sourceFileSha256)
                .eq(MesProFeedbackImportRecordDO::getSheetName, sheetName)
                .eq(MesProFeedbackImportRecordDO::getRowNo, rowNo));
    }
}
