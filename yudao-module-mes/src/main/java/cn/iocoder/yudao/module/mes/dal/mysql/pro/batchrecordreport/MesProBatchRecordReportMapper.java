package cn.iocoder.yudao.module.mes.dal.mysql.pro.batchrecordreport;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.batchrecordreport.MesProBatchRecordReportDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MesProBatchRecordReportMapper extends BaseMapperX<MesProBatchRecordReportDO> {

    default MesProBatchRecordReportDO selectBySampleKeyAndSourceTableIndex(String sampleKey, Integer sourceTableIndex) {
        return selectOne(new LambdaQueryWrapperX<MesProBatchRecordReportDO>()
                .eq(MesProBatchRecordReportDO::getSampleKey, sampleKey)
                .eq(MesProBatchRecordReportDO::getSourceTableIndex, sourceTableIndex)
                .orderByDesc(MesProBatchRecordReportDO::getId));
    }

    default MesProBatchRecordReportDO selectByReportId(String reportId) {
        return selectOne(MesProBatchRecordReportDO::getReportId, reportId);
    }

    default List<MesProBatchRecordReportDO> selectListBySampleKey(String sampleKey) {
        return selectList(new LambdaQueryWrapperX<MesProBatchRecordReportDO>()
                .eq(MesProBatchRecordReportDO::getSampleKey, sampleKey)
                .orderByAsc(MesProBatchRecordReportDO::getSourceTableIndex));
    }
}
